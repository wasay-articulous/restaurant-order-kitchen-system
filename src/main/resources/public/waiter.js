// Waiter screen: the web version of WaiterFrame.
// READY food (Pick up = READY -> SERVING), ON ITS WAY (Served = SERVING -> SERVED), bill requests, End table.
(function () {
  'use strict';

  const $ = id => document.getElementById(id);
  const ages = UI.Ages('restaurant.ages.waiter');
  const courses = new Map();   // only READY and SERVING courses
  const busy = new Set();
  const visit = StaffUI.VisitPanel($('wBills'), $('wEndTable'), $('wEndBtn'), ages);
  let timer = null;

  function show() {
    document.title = 'Waiter';
    $('waiterPage').classList.remove('hidden');
    clearInterval(timer);
    timer = setInterval(() => { renderTickets(); visit.tick(); }, 30000);
  }

  function hide() {
    clearInterval(timer);
    $('waiterPage').classList.add('hidden');
  }

  function refresh() {
    courses.clear();
    busy.clear();
    visit.reset();
    renderTickets();
    Conn.send('GET_ACTIVE');
    Conn.send('GET_TABLES');
  }

  function onMessage(p) {
    switch (p[0]) {
      case 'COURSE_NEW':
      case 'COURSE_UPDATE': {
        const c = UI.parseCourse(p);
        busy.delete(c.id);
        if (c.status === 'READY' || c.status === 'SERVING') {
          courses.set(c.id, c);
        } else {
          courses.delete(c.id);
          ages.forget(c.id + ':READY');
          ages.forget(c.id + ':SERVING');
        }
        renderTickets();
        break;
      }
      case 'BILL_REQUEST':
        visit.billRequested(parseInt(p[1], 10));
        break;
      case 'TABLE_CLOSED':
        visit.tableClosed(parseInt(p[1], 10), parseFloat(p[2]));
        break;
      case 'TABLES':
        visit.setTables(p[1]);
        break;
    }
  }

  function onError() {
    busy.clear();
    visit.onError();
    renderTickets();
  }

  // Ages here count from when the food reached that column (how long it's been waiting)
  function renderColumn(list, kind, actions, listEl, countEl, emptyText) {
    countEl.textContent = StaffUI.count(list.length, 'ticket');
    listEl.innerHTML = list.length === 0 ? '<p class="col-empty">' + emptyText + '</p>' :
      list.map(c => StaffUI.ticket(c, kind, ages.since(c.id + ':' + c.status), actions, busy.has(c.id))).join('');
  }

  function renderTickets() {
    const list = [...courses.values()].sort((a, b) => a.id - b.id);
    renderColumn(list.filter(c => c.status === 'READY'), 'ready',
      [{ label: 'Pick up', status: 'SERVING', cls: 'btn-primary' }],
      $('wReady'), $('wReadyCount'), 'Nothing ready yet');
    renderColumn(list.filter(c => c.status === 'SERVING'), 'serving',
      [{ label: 'Served', status: 'SERVED', cls: 'btn-success' }],
      $('wServing'), $('wServingCount'), 'Nothing on its way');
  }

  function changeStatus(id, status) {
    busy.add(id);
    renderTickets();
    if (!Conn.send('STATUS|' + id + '|' + status)) { busy.delete(id); renderTickets(); return; }
    setTimeout(() => { if (busy.delete(id)) renderTickets(); }, 5000);
  }

  $('waiterPage').querySelector('.board').addEventListener('click', e => {
    const b = e.target.closest('button[data-status]');
    if (b) changeStatus(parseInt(b.dataset.id, 10), b.dataset.status);
  });

  StaffScreens.WAITER = { show, hide, refresh, onMessage, onError };
})();
