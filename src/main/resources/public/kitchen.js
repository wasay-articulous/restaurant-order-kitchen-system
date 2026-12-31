// Kitchen screen (dark): the web version of KitchenFrame + MenuPanel.
// NEW = PLACED courses (Start / Reject), PREPARING = being cooked (Mark ready).
(function () {
  'use strict';

  const $ = id => document.getElementById(id);
  const ages = UI.Ages('restaurant.ages.kitchen');
  const courses = new Map();   // only PLACED and PREPARING courses
  const menu = new Map();
  const busy = new Set();      // courses with a change on its way to the server (buttons disabled)
  let tab = 'orders';
  let timer = null;

  function show() {
    document.body.classList.add('theme-dark');
    document.title = 'Kitchen';
    $('kitchenPage').classList.remove('hidden');
    setTab(tab);
    clearInterval(timer);
    timer = setInterval(renderOrders, 30000);   // ticket ages
  }

  function hide() {
    clearInterval(timer);
    $('kitchenPage').classList.add('hidden');
    document.body.classList.remove('theme-dark');
  }

  // After every login / re-login: start clean and load from the server
  function refresh() {
    courses.clear();
    busy.clear();
    menu.clear();
    renderOrders();
    renderMenu();
    Conn.send('GET_ACTIVE');
    Conn.send('GET_MENU');
  }

  function onMessage(p) {
    switch (p[0]) {
      case 'COURSE_NEW':
      case 'COURSE_UPDATE': {
        const c = UI.parseCourse(p);
        busy.delete(c.id);
        if (c.status === 'PLACED' || c.status === 'PREPARING') {
          courses.set(c.id, c);
        } else {
          courses.delete(c.id);
          ages.forget(c.id);
        }
        renderOrders();
        break;
      }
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
    busy.clear();   // the change was refused: let them try again
    renderOrders();
  }

  function renderColumn(list, kind, actions, listEl, countEl, emptyText) {
    countEl.textContent = StaffUI.count(list.length, 'ticket');
    listEl.innerHTML = list.length === 0 ? '<p class="col-empty">' + emptyText + '</p>' :
      list.map(c => StaffUI.ticket(c, kind, ages.since(c.id), actions, busy.has(c.id))).join('');
  }

  function renderOrders() {
    const list = [...courses.values()].sort((a, b) => a.id - b.id);   // oldest first
    renderColumn(list.filter(c => c.status === 'PLACED'), 'new',
      [{ label: 'Start', status: 'PREPARING', cls: 'btn-start' }, { label: 'Reject', status: 'CANCELLED', cls: 'btn-reject' }],
      $('kNew'), $('kNewCount'), 'No new orders');
    renderColumn(list.filter(c => c.status === 'PREPARING'), 'preparing',
      [{ label: 'Mark ready', status: 'READY', cls: 'btn-ready' }],
      $('kPrep'), $('kPrepCount'), 'Nothing being prepared');
  }

  function renderMenu() {
    $('kMenuRows').innerHTML = StaffUI.menuRows([...menu.values()]);
  }

  function setTab(name) {
    tab = name;
    document.querySelectorAll('[data-ktab]').forEach(b => {
      const active = b.dataset.ktab === name;
      b.classList.toggle('active', active);
      b.setAttribute('aria-selected', String(active));
    });
    $('kOrders').classList.toggle('hidden', name !== 'orders');
    $('kMenu').classList.toggle('hidden', name !== 'menu');
  }

  function changeStatus(id, status) {
    busy.add(id);
    renderOrders();
    if (!Conn.send('STATUS|' + id + '|' + status)) { busy.delete(id); renderOrders(); return; }
    setTimeout(() => { if (busy.delete(id)) renderOrders(); }, 5000);   // never stuck if no answer comes
  }

  document.querySelectorAll('[data-ktab]').forEach(b => b.addEventListener('click', () => setTab(b.dataset.ktab)));
  $('kOrders').addEventListener('click', e => {
    const b = e.target.closest('button[data-status]');
    if (b) changeStatus(parseInt(b.dataset.id, 10), b.dataset.status);
  });
  StaffUI.wireMenuToggles($('kMenuRows'), menu);

  StaffScreens.KITCHEN = { show, hide, refresh, onMessage, onError };
})();
