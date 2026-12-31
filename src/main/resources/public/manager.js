// Manager screen: the web version of ManagerFrame.
// Overview (table tiles, active orders, bill requests, End a visit), Menu, Staff and Tables.
(function () {
  'use strict';

  const $ = id => document.getElementById(id);
  const ages = UI.Ages('restaurant.ages.manager');
  const courses = new Map();   // every course still in progress (not served / cancelled)
  const menu = new Map();
  let staff = [];              // [{id, username, role}]
  let tables = [];             // table numbers
  let me = '';
  let page = 'overview';
  let timer = null;
  const visit = StaffUI.VisitPanel($('mBills'), $('mEndTable'), $('mEndBtn'), ages);

  function show(username) {
    me = username;
    document.title = 'Manager';
    $('managerPage').classList.remove('hidden');
    setPage(page);
    clearInterval(timer);
    timer = setInterval(() => visit.tick(), 30000);   // "2 min ago"
  }

  function hide() {
    clearInterval(timer);
    $('managerPage').classList.add('hidden');
  }

  function refresh() {
    courses.clear();
    menu.clear();
    staff = [];
    visit.reset();
    renderAll();
    Conn.send('GET_ACTIVE');
    Conn.send('GET_TABLES');
    Conn.send('LIST_STAFF');
    Conn.send('GET_MENU');
  }

  function onMessage(p) {
    switch (p[0]) {
      case 'COURSE_NEW':
      case 'COURSE_UPDATE': {
        const c = UI.parseCourse(p);
        if (c.status === 'SERVED' || c.status === 'CANCELLED') courses.delete(c.id);
        else courses.set(c.id, c);
        renderOverview();
        break;
      }
      case 'BILL_REQUEST':
        visit.billRequested(parseInt(p[1], 10));
        renderTiles();
        renderTables();
        break;
      case 'TABLE_CLOSED':
        visit.tableClosed(parseInt(p[1], 10), parseFloat(p[2]));
        renderTiles();
        renderTables();
        break;
      case 'TABLES':
        tables = p[1].split(',').filter(t => t.trim()).map(t => parseInt(t, 10));
        visit.setTables(p[1]);
        renderTiles();
        renderTables();
        break;
      case 'STAFF_LIST':   // id,username,role;...
        staff = p[1].split(';').filter(s => s.trim()).map(s => {
          const f = s.split(',');
          return { id: parseInt(f[0], 10), username: f[1], role: f[2] };
        });
        renderStaff();
        break;
      case 'MENU':
        menu.clear();
        UI.parseMenu(p[1]).forEach(m => menu.set(m.id, m));
        renderMenu();
        break;
      case 'MENU_UPDATE': {
        const m = menu.get(parseInt(p[1], 10));
        if (m) { m.available = p[2] === 'true'; renderMenu(); }
        break;
      }
    }
  }

  function onError() {
    visit.onError();
  }

  // ---------- Overview ----------

  function plural(n, word) { return n + ' ' + word + (n === 1 ? '' : 's'); }

  // One tile per table, worked out from what the protocol tells us (active courses + bill requests)
  function tableState(n) {
    if (visit.hasBill(n)) return { cls: 'bill', label: 'Bill requested', detail: 'Everything served' };
    const mine = [...courses.values()].filter(c => c.table === n);
    const by = s => mine.filter(c => c.status === s).length;
    if (by('PLACED')) return { cls: 'ordering', label: 'Ordering', detail: plural(by('PLACED'), 'course') + ' placed' };
    if (by('PREPARING')) return { cls: 'waiting', label: 'Waiting for food', detail: plural(by('PREPARING'), 'course') + ' in the kitchen' };
    if (by('READY')) return { cls: 'waiting', label: 'Waiting for food', detail: plural(by('READY'), 'course') + ' ready to serve' };
    if (by('SERVING')) return { cls: 'waiting', label: 'Waiting for food', detail: plural(by('SERVING'), 'course') + ' on the way' };
    return { cls: 'free', label: 'Free', detail: 'No active orders' };
  }

  function allTables() {
    const set = new Set(tables);
    courses.forEach(c => set.add(c.table));
    return [...set].sort((a, b) => a - b);
  }

  function renderTiles() {
    const list = allTables();
    $('mTiles').innerHTML = list.length === 0 ? '<p class="empty-note">No tables yet. Add them on the Tables page.</p>' :
      list.map(n => {
        const s = tableState(n);
        return '<div class="tile ' + s.cls + '"><div class="tile-head"><span class="tile-name">Table ' + n + '</span>' +
               '<span class="tile-pill">' + s.label + '</span></div><div class="tile-detail">' + s.detail + '</div></div>';
      }).join('');
  }

  function renderOrders() {
    const list = [...courses.values()].sort((a, b) => b.id - a.id);   // newest first
    $('mOrders').innerHTML = list.length === 0 ? '<tr class="empty-row"><td colspan="5">No active orders</td></tr>' :
      list.map(c => '<tr>' +
        '<td class="col-course">#' + c.id + '</td>' +
        '<td class="col-table">Table ' + c.table + '</td>' +
        '<td>' + UI.esc(UI.CATEGORY_NAMES[c.category] || c.category) + '</td>' +
        '<td class="cut" title="' + UI.esc(c.itemsText) + '">' + UI.esc(c.itemsText) + '</td>' +
        '<td>' + UI.badge(c.status, false) + '</td></tr>').join('');
  }

  function renderOverview() {
    renderTiles();
    renderOrders();
    renderTables();
  }

  // ---------- Menu ----------

  function renderMenu() {
    $('mMenuRows').innerHTML = StaffUI.menuRows([...menu.values()]);
  }

  // ---------- Staff ----------

  function renderStaff() {
    $('mStaffRows').innerHTML = staff.length === 0 ? '<tr class="empty-row"><td colspan="3">Loading...</td></tr>' :
      staff.map(s => '<tr>' +
        '<td><strong>' + UI.esc(s.username) + '</strong></td>' +
        '<td>' + UI.esc(UI.titleCase(s.role)) + '</td>' +
        '<td class="actions-cell">' + (s.username === me
          ? '<span class="you-tag">You</span>'
          : '<button type="button" class="btn btn-danger" data-del-staff="' + s.id + '" data-name="' + UI.esc(s.username) + '">Delete</button>') +
        '</td></tr>').join('');
  }

  function addStaff(e) {
    e.preventDefault();
    const user = $('mStaffUser').value;
    const pass = $('mStaffPass').value;
    if (!user.trim() || !pass.trim()) { UI.toast('Enter a username and password', 'error'); return; }
    if (user.includes('|') || pass.includes('|') || user.includes(',') || user.includes(';')) {
      UI.toast("Username/password can't contain | , ;", 'error');
      return;
    }
    if (Conn.send('ADD_STAFF|' + user.trim() + '|' + pass + '|' + $('mStaffRole').value)) {
      $('mStaffUser').value = '';
      $('mStaffPass').value = '';
    }
  }

  async function deleteStaff(id, name) {
    const ok = await UI.modal({
      title: 'Delete ' + name + '?',
      html: '<p>They will be signed out on every screen straight away.</p>',
      actions: [{ label: 'Cancel', value: false, kind: 'outline' }, { label: 'Delete', value: true, kind: 'primary' }]
    });
    if (ok) Conn.send('DELETE_STAFF|' + id);
  }

  // ---------- Tables ----------

  function renderTables() {
    $('mTableRows').innerHTML = tables.length === 0 ? '<tr class="empty-row"><td colspan="3">No tables</td></tr>' :
      tables.map(n => '<tr>' +
        '<td><strong>Table ' + n + '</strong></td>' +
        '<td class="muted">' + tableState(n).label + '</td>' +
        '<td class="actions-cell"><button type="button" class="btn btn-danger" data-del-table="' + n + '">Delete</button></td></tr>').join('');
  }

  function addTable(e) {
    e.preventDefault();
    const text = $('mTableNum').value.trim();
    if (!/^-?\d+$/.test(text)) { UI.toast('Enter a table number', 'error'); return; }
    if (Conn.send('ADD_TABLE|' + parseInt(text, 10))) $('mTableNum').value = '';
  }

  async function deleteTable(n) {
    const ok = await UI.modal({
      title: 'Delete table ' + n + '?',
      html: '<p>Tablets set to this table will need setting up again.</p>',
      actions: [{ label: 'Cancel', value: false, kind: 'outline' }, { label: 'Delete', value: true, kind: 'primary' }]
    });
    if (ok) Conn.send('DELETE_TABLE|' + n);
  }

  // ---------- Pages ----------

  function setPage(name) {
    page = name;
    document.querySelectorAll('[data-mpage]').forEach(b => {
      const active = b.dataset.mpage === name;
      b.classList.toggle('active', active);
      if (active) b.setAttribute('aria-current', 'page'); else b.removeAttribute('aria-current');
    });
    $('mOverview').classList.toggle('hidden', name !== 'overview');
    $('mMenu').classList.toggle('hidden', name !== 'menu');
    $('mStaff').classList.toggle('hidden', name !== 'staff');
    $('mTables').classList.toggle('hidden', name !== 'tables');
  }

  function renderAll() {
    renderOverview();
    renderMenu();
    renderStaff();
  }

  document.querySelectorAll('[data-mpage]').forEach(b => b.addEventListener('click', () => setPage(b.dataset.mpage)));
  StaffUI.wireMenuToggles($('mMenuRows'), menu);
  $('mStaffForm').addEventListener('submit', addStaff);
  $('mTableForm').addEventListener('submit', addTable);
  $('mStaffRows').addEventListener('click', e => {
    const b = e.target.closest('button[data-del-staff]');
    if (b) deleteStaff(parseInt(b.dataset.delStaff, 10), b.dataset.name);
  });
  $('mTableRows').addEventListener('click', e => {
    const b = e.target.closest('button[data-del-table]');
    if (b) deleteTable(parseInt(b.dataset.delTable, 10));
  });

  StaffScreens.MANAGER = { show, hide, refresh, onMessage, onError };
})();
