// Customer tablet: the web version of CustomerFrame + CustomerController (+ the table setup dialog).
// Same messages and rules as the Swing tablet; the server checks everything again anyway.
(function () {
  'use strict';

  const TABLE_KEY = 'restaurant.tableNumber';   // which table this tablet is (kept across refreshes)
  const RESET_SECONDS = 15;                     // thank-you screen, then ready for the next guests

  let table = readSavedTable();
  const menu = new Map();      // itemId -> {id, name, price, category, needsPrep, available}
  const cart = new Map();      // itemId -> quantity, in the order the dishes were added
  const courses = new Map();   // this table's courses: id -> {id, category, status, itemsText}
  let billRequested = false;
  let category = 'ALL';
  let setup = null;            // setup form while open: {mode: 'first' | 'change', pendingTable, waitingLogin}
  let thanksTimer = null;

  const $ = id => document.getElementById(id);

  function readSavedTable() {
    try {
      const n = parseInt(localStorage.getItem(TABLE_KEY), 10);
      return n > 0 ? n : 0;
    } catch (e) { return 0; }
  }

  function saveTable(n) {
    try { localStorage.setItem(TABLE_KEY, String(n)); } catch (e) { /* storage blocked: works until reload */ }
  }

  // ---------- Talking to the server ----------

  // Say which table we are and load everything (also after every reconnect)
  function register() {
    courses.clear();
    billRequested = false;
    render();
    Conn.send('TABLE|' + table);
    Conn.send('GET_MENU');
    Conn.send('GET_ACTIVE');
  }

  Conn.onReady(function () {
    if (setup) {
      if (setup.waitingLogin) {
        setup.waitingLogin = false;
        setupStatus('Lost connection to server. Please try again');
      }
      Conn.send('GET_TABLES');
    }
    if (table > 0) register();
  });

  Conn.onMessage(function (p) {
    switch (p[0]) {
      case 'MENU':
        menu.clear();
        UI.parseMenu(p[1]).forEach(m => menu.set(m.id, m));
        for (const id of [...cart.keys()]) if (!menu.has(id)) cart.delete(id);   // dish removed from the menu
        render();
        break;

      case 'MENU_UPDATE': {   // itemId|available (switched on/off by the kitchen or manager)
        const item = menu.get(parseInt(p[1], 10));
        if (item) {
          item.available = p[2] === 'true';
          render();
        }
        break;
      }

      case 'COURSE_NEW':
      case 'COURSE_UPDATE': {
        const c = UI.parseCourse(p);
        if (c.table !== table) break;   // another table's food
        courses.set(c.id, { id: c.id, category: c.category, status: c.status, itemsText: c.itemsText });
        render();
        break;
      }

      case 'BILL_REQUEST':    // the server accepted a bill request for this table
        if (parseInt(p[1], 10) === table && !billRequested) {
          billRequested = true;
          render();
          UI.toast('A waiter is bringing your bill');
        }
        break;

      case 'TABLE_CLOSED':    // table|total: visit over, get ready for the next guests
        if (parseInt(p[1], 10) === table) {
          courses.clear();
          cart.clear();
          billRequested = false;
          category = 'ALL';
          render();
          showThanks(parseFloat(p[2]));
        }
        break;

      case 'TABLES':
        if (setup) fillTableChoices(p[1]);
        break;

      case 'LOGIN_OK':        // only used by the setup form: a manager confirms the table
        Conn.send('LOGOUT');  // the tablet must not stay logged in as staff
        if (setup && setup.waitingLogin) {
          setup.waitingLogin = false;
          if (p[1] === 'MANAGER') finishSetup(setup.pendingTable);
          else setupStatus('Only a manager can set up a tablet');
        }
        break;

      case 'LOGIN_FAIL':
        if (setup && setup.waitingLogin) {
          setup.waitingLogin = false;
          setupStatus('Wrong username or password');
        }
        break;

      case 'ERROR':
        if (setup && setup.waitingLogin) {   // e.g. the database is down during the manager login
          setup.waitingLogin = false;
          setupStatus(p[1]);
        } else {
          UI.toast(p[1], 'error');
        }
        break;
    }
  });

  // ---------- Cart and orders ----------

  function addToCart(id) {
    const item = menu.get(id);
    if (!item || billRequested) return;
    if (!item.available) { UI.toast(item.name + ' is not available', 'error'); return; }
    cart.set(id, (cart.get(id) || 0) + 1);
    render();
  }

  function changeQty(id, delta) {
    if (billRequested || !cart.has(id)) return;
    const qty = cart.get(id) + delta;
    if (qty <= 0) cart.delete(id);
    else cart.set(id, qty);
    render();
  }

  // Sends one course per category (starters, mains, desserts, drinks), like the Swing tablet
  function placeOrder() {
    if (billRequested) return;
    if (cart.size === 0) { UI.toast('Your cart is empty', 'error'); return; }
    // A dish may have been switched off since it was added: keep the cart and say which one
    for (const id of cart.keys()) {
      const item = menu.get(id);
      if (!item.available) { UI.toast(item.name + ' is no longer available. Please remove it', 'error'); return; }
    }
    const byCategory = new Map();
    for (const id of cart.keys()) {
      const cat = menu.get(id).category;
      if (!byCategory.has(cat)) byCategory.set(cat, []);
      byCategory.get(cat).push(id);
    }
    for (const [cat, ids] of byCategory) {
      const items = ids.map(id => id + ':' + cart.get(id)).join(',');
      if (!Conn.send('PLACE|' + table + '|' + cat + '|' + items)) { render(); return; }   // offline: keep what wasn't sent
      ids.forEach(id => cart.delete(id));
    }
    render();
    UI.toast('Order sent!');
  }

  function cancelCourse(id) {
    Conn.send('STATUS|' + id + '|CANCELLED');
  }

  // Bill: only when something was ordered and all of it is served or cancelled
  function billAllowed() {
    const list = [...courses.values()];
    return list.length > 0 && !billRequested &&
           list.every(c => c.status === 'SERVED' || c.status === 'CANCELLED');
  }

  function requestBill() {
    if (billAllowed()) Conn.send('BILL|' + table);
  }

  // ---------- Drawing ----------

  function render() {
    if (!table) return;
    $('tableTitle').textContent = 'Table ' + table;
    document.title = 'Restaurant Menu - Table ' + table;
    renderPills();
    renderMenu();
    renderCart();
    renderOrders();
    renderBillButton();
  }

  function renderPills() {
    const choices = [['ALL', 'All']].concat(UI.CATEGORIES.map(c => [c, UI.CATEGORY_PLURALS[c]]));
    $('pills').innerHTML = choices.map(([value, label]) =>
      '<button type="button" class="pill' + (value === category ? ' active' : '') + '" data-cat="' + value +
      '" aria-pressed="' + (value === category) + '">' + label + '</button>').join('');
  }

  function dishCard(m) {
    const name = UI.esc(m.name);
    if (!m.available) {
      return '<div class="dish unavailable" aria-disabled="true"><div><div class="dish-name">' + name +
             '</div><div class="dish-price">Unavailable today</div></div></div>';
    }
    return '<div class="dish' + (billRequested ? ' locked' : '') + '" data-id="' + m.id + '"><div>' +
           '<div class="dish-name">' + name + '</div><div class="dish-price">' + UI.money(m.price) + '</div></div>' +
           '<button type="button" class="add-btn" aria-label="Add ' + name + '"' + (billRequested ? ' disabled' : '') + '>' +
           UI.icon('plus') + '</button></div>';
  }

  function renderMenu() {
    const items = [...menu.values()];
    let html = '';
    if (items.length === 0) {
      html = '<p class="muted">Loading the menu...</p>';
    } else if (category === 'ALL') {
      UI.CATEGORIES.forEach(cat => {
        const inCat = items.filter(m => m.category === cat);
        if (inCat.length === 0) return;
        html += '<section class="menu-group"><h3 class="section-label">' + UI.CATEGORY_PLURALS[cat] + '</h3>' +
                '<div class="dish-grid">' + inCat.map(dishCard).join('') + '</div></section>';
      });
    } else {
      const inCat = items.filter(m => m.category === category);
      html = inCat.length ? '<div class="dish-grid">' + inCat.map(dishCard).join('') + '</div>'
                          : '<p class="muted">Nothing here today.</p>';
    }
    $('menu').innerHTML = html;
  }

  function renderCart() {
    let total = 0;
    const rows = [];
    for (const [id, qty] of cart) {
      const m = menu.get(id);
      if (!m) continue;
      total += m.price * qty;
      const name = UI.esc(m.name);
      rows.push('<div class="cart-row"><div>' +
        '<div class="cart-row-name">' + name + '</div>' +
        (m.available ? '<div class="cart-row-total">' + UI.money(m.price * qty) + '</div>'
                     : '<div class="cart-row-warn">No longer available</div>') +
        '</div><div class="qty">' +
        '<button type="button" class="icon-btn" data-act="dec" data-id="' + id + '" aria-label="One less ' + name + '"' +
          (billRequested ? ' disabled' : '') + '>' + UI.icon('minus') + '</button>' +
        '<span class="qty-num" aria-label="Quantity">' + qty + '</span>' +
        '<button type="button" class="icon-btn" data-act="inc" data-id="' + id + '" aria-label="One more ' + name + '"' +
          (billRequested || !m.available ? ' disabled' : '') + '>' + UI.icon('plus') + '</button>' +
        '</div></div>');
    }
    $('cartRows').innerHTML = rows.length ? rows.join('')
      : '<p class="cart-empty">' + (billRequested ? 'Ordering is closed for this visit.' : 'Your cart is empty. Tap a dish to add it.') + '</p>';
    $('cartTotal').textContent = UI.money(total);
    $('placeBtn').disabled = cart.size === 0 || billRequested;
    $('billNote').innerHTML = billRequested ? '<p class="bill-note">A waiter is bringing your bill</p>' : '';
  }

  function renderOrders() {
    const list = [...courses.values()].sort((a, b) => a.id - b.id);
    $('orders').innerHTML = list.length === 0 ? '<p class="orders-empty">Nothing ordered yet.</p>' :
      list.map(c => '<div class="order-card">' +
        '<div class="order-top"><span class="section-label">' + UI.esc(UI.CATEGORY_NAMES[c.category] || c.category) + '</span>' +
        UI.badge(c.status, true) + '</div>' +
        '<div class="order-items">' + UI.esc(c.itemsText) + '</div>' +
        (c.status === 'PLACED'   // the kitchen hasn't started yet: guests may still cancel it
          ? '<div class="order-actions"><button type="button" class="btn btn-outline" data-cancel="' + c.id + '">Cancel</button></div>'
          : '') +
        '</div>').join('');
  }

  function renderBillButton() {
    const btn = $('billBtn');
    if (billRequested) {
      btn.className = 'btn btn-lg btn-block';
      btn.disabled = true;
      btn.textContent = 'Bill requested';
    } else if (billAllowed()) {
      btn.className = 'btn btn-primary btn-lg btn-block';
      btn.disabled = false;
      btn.textContent = 'Request bill';
    } else {
      btn.className = 'btn btn-lg btn-block';
      btn.disabled = true;
      btn.textContent = 'Request bill (after everything is served)';
    }
  }

  // ---------- Thank-you screen ----------

  function showThanks(total) {
    UI.clearToasts();   // nothing left over from the previous guests
    $('thanksTotal').textContent = UI.money(total);
    $('thanks').classList.remove('hidden');
    let left = RESET_SECONDS;
    const tick = () => { $('thanksCountdown').textContent = 'Ready for the next guests in ' + left + ' s'; };
    tick();
    clearInterval(thanksTimer);
    thanksTimer = setInterval(() => {
      left--;
      if (left <= 0) hideThanks(); else tick();
    }, 1000);
  }

  function hideThanks() {
    clearInterval(thanksTimer);
    thanksTimer = null;
    $('thanks').classList.add('hidden');
  }

  // ---------- Table setup (first run, or the gear button) ----------

  function openSetup(mode) {
    setup = { mode: mode, pendingTable: null, waitingLogin: false };
    $('setupUser').value = '';
    $('setupPass').value = '';
    setupStatus('');
    $('setupCancel').classList.toggle('hidden', mode !== 'change');
    $('tabletPage').classList.add('hidden');
    $('setupPage').classList.remove('hidden');
    $('setupUser').focus();
    if (Conn.isOpen()) Conn.send('GET_TABLES');   // otherwise onReady asks once connected
  }

  function closeSetup() {
    setup = null;
    $('setupPass').value = '';
    $('setupPage').classList.add('hidden');
    $('tabletPage').classList.remove('hidden');
  }

  function setupStatus(text) {
    $('setupStatus').textContent = text;
  }

  function fillTableChoices(csv) {
    const select = $('setupTable');
    const previous = parseInt(select.value, 10) || table;
    const numbers = csv.split(',').filter(t => t.trim()).map(t => parseInt(t, 10));
    select.innerHTML = numbers.map(n => '<option value="' + n + '">Table ' + n + '</option>').join('');
    if (numbers.includes(previous)) select.value = String(previous);
  }

  function submitSetup(event) {
    event.preventDefault();
    if (!setup || setup.waitingLogin) return;
    const user = $('setupUser').value.trim();
    const pass = $('setupPass').value;
    const chosen = parseInt($('setupTable').value, 10);
    if (!(chosen > 0)) { setupStatus('Pick a table'); return; }
    if (!user || !pass.trim()) { setupStatus('Manager login required'); return; }
    if (user.includes('|') || pass.includes('|')) { setupStatus('Invalid characters'); return; }
    setupStatus('');
    setup.pendingTable = chosen;
    setup.waitingLogin = Conn.send('LOGIN|' + user + '|' + pass);
    if (!setup.waitingLogin) setupStatus('Lost connection to server');
  }

  // A manager confirmed: remember the table and start (or restart) as that table
  function finishSetup(newTable) {
    closeSetup();
    saveTable(newTable);
    table = newTable;
    cart.clear();
    category = 'ALL';
    register();
  }

  // ---------- Wiring ----------

  $('gearBtn').innerHTML = UI.icon('gear');
  $('thanksIcon').innerHTML = UI.icon('check');
  $('gearBtn').addEventListener('click', () => openSetup('change'));
  $('setupForm').addEventListener('submit', submitSetup);
  $('setupCancel').addEventListener('click', closeSetup);
  $('placeBtn').addEventListener('click', placeOrder);
  $('billBtn').addEventListener('click', requestBill);
  $('thanksDone').addEventListener('click', hideThanks);

  $('pills').addEventListener('click', e => {
    const b = e.target.closest('[data-cat]');
    if (!b) return;
    category = b.dataset.cat;
    renderPills();
    renderMenu();
  });
  $('menu').addEventListener('click', e => {
    const card = e.target.closest('.dish[data-id]');
    if (card) addToCart(parseInt(card.dataset.id, 10));
  });
  $('cartRows').addEventListener('click', e => {
    const b = e.target.closest('button[data-act]');
    if (b) changeQty(parseInt(b.dataset.id, 10), b.dataset.act === 'inc' ? 1 : -1);
  });
  $('orders').addEventListener('click', e => {
    const b = e.target.closest('button[data-cancel]');
    if (b) cancelCourse(parseInt(b.dataset.cancel, 10));
  });

  if (table > 0) {
    $('tabletPage').classList.remove('hidden');
    render();
  } else {
    openSetup('first');
  }
  Conn.start();
})();
