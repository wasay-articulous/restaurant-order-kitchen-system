// Pieces shared by the kitchen, waiter and manager screens.
// Each role screen registers itself in StaffScreens with: show(username), hide(), refresh(),
// onMessage(parts) and onError(text). staff.js picks the screen after LOGIN_OK.
(function () {
  'use strict';

  window.StaffScreens = {};

  // "3 tickets" / "1 ticket"
  function count(n, word) {
    return n + ' ' + word + (n === 1 ? '' : 's');
  }

  // Age badge on a ticket: normal under 8 min, warning from 8, late from 15
  function ageBadge(since) {
    const mins = UI.minutesSince(since);
    const cls = mins >= 15 ? ' late' : mins >= 8 ? ' warn' : '';
    return '<span class="age' + cls + '">' + (mins < 1 ? '<1 min' : mins + ' min') + '</span>';
  }

  // A kitchen/waiter ticket. kind: new | preparing | ready | serving. actions: [{label, status, cls}]
  function ticket(course, kind, since, actions, busy) {
    const items = UI.parseItems(course.itemsText).map(i =>
      '<li><span class="ticket-qty">' + i.qty + '\u00D7</span><span>' + UI.esc(i.name) + '</span></li>').join('');
    const buttons = actions.map(a =>
      '<button type="button" class="btn ' + a.cls + '" data-id="' + course.id + '" data-status="' + a.status + '"' +
      (busy ? ' disabled' : '') + '>' + UI.esc(a.label) + '</button>').join('');
    return '<article class="ticket t-' + kind + '">' +
      '<div class="ticket-head"><div>' +
        '<div class="ticket-table">Table ' + course.table + '</div>' +
        '<div class="ticket-meta">#' + course.id + ' \u00B7 ' + UI.esc(UI.CATEGORY_NAMES[course.category] || course.category) + '</div>' +
      '</div>' + ageBadge(since) + '</div>' +
      '<ul class="ticket-items">' + items + '</ul>' +
      '<div class="ticket-actions">' + buttons + '</div></article>';
  }

  // Rows for the menu availability table (kitchen + manager)
  function menuRows(items) {
    if (items.length === 0) return '<tr><td colspan="4" class="muted">Loading the menu...</td></tr>';
    const order = UI.CATEGORIES;
    return items.slice().sort((a, b) => order.indexOf(a.category) - order.indexOf(b.category) || a.id - b.id)
      .map(m => '<tr>' +
        '<td class="item-name">' + UI.esc(m.name) + '</td>' +
        '<td class="muted">' + UI.esc(UI.CATEGORY_NAMES[m.category] || m.category) + '</td>' +
        '<td>' + UI.money(m.price) + '</td>' +
        '<td><button type="button" class="switch" role="switch" aria-checked="' + m.available + '" data-item="' + m.id + '"' +
          ' aria-label="' + UI.esc(m.name) + ' available">' +
          '<span class="switch-track"></span><span class="switch-label">' + (m.available ? 'Available' : 'Off today') + '</span>' +
        '</button></td></tr>').join('');
  }

  // Click on a switch: ask the server to flip it; the MENU_UPDATE broadcast updates every screen
  function wireMenuToggles(tbody, menu) {
    tbody.addEventListener('click', e => {
      const b = e.target.closest('button[data-item]');
      if (!b) return;
      const item = menu.get(parseInt(b.dataset.item, 10));
      if (item) Conn.send('AVAILABLE|' + item.id + '|' + !item.available);
    });
  }

  // "Bill requests" list + "End a visit" form, used by the waiter and the manager
  function VisitPanel(billsEl, selectEl, buttonEl, ages) {
    const bills = new Map();      // table -> time first seen
    let tables = [];
    let chosenByUser = false;
    let pendingClose = null;      // the table THIS screen asked to close (gets the bill dialog)

    function render() {
      const list = [...bills.entries()].sort((a, b) => a[1] - b[1]);
      billsEl.innerHTML = list.length === 0 ? '<p class="empty-note">No bill requests</p>' :
        list.map(([t, since]) => {
          const mins = UI.minutesSince(since);
          return '<button type="button" class="bill-row" data-table="' + t + '"><strong>Table ' + t + '</strong>' +
                 '<span>' + (mins < 1 ? 'just now' : mins + ' min ago') + '</span></button>';
        }).join('');

      const current = parseInt(selectEl.value, 10);
      selectEl.innerHTML = tables.map(n => '<option value="' + n + '">Table ' + n + '</option>').join('');
      if (tables.includes(current) && (chosenByUser || list.length === 0)) selectEl.value = String(current);
      else if (list.length > 0 && tables.includes(list[0][0])) selectEl.value = String(list[0][0]);   // oldest bill first
      buttonEl.disabled = tables.length === 0;
    }

    billsEl.addEventListener('click', e => {
      const b = e.target.closest('[data-table]');
      if (!b) return;
      selectEl.value = b.dataset.table;
      chosenByUser = true;
    });
    selectEl.addEventListener('change', () => { chosenByUser = true; });
    buttonEl.addEventListener('click', () => {
      const t = parseInt(selectEl.value, 10);
      if (!t) { UI.toast('Pick a table first', 'error'); return; }
      pendingClose = Conn.send('CLOSE|' + t) ? t : null;
    });

    return {
      reset() { bills.clear(); pendingClose = null; render(); },
      setTables(csv) {
        tables = csv.split(',').filter(t => t.trim()).map(t => parseInt(t, 10));
        render();
      },
      billRequested(t) { bills.set(t, ages.since('bill:' + t)); render(); },
      hasBill(t) { return bills.has(t); },
      tableClosed(t, total) {
        bills.delete(t);
        ages.forget('bill:' + t);
        chosenByUser = false;
        render();
        if (pendingClose === t) {
          pendingClose = null;
          UI.modal({
            title: 'Table ' + t + ' closed',
            html: '<p>Bill total</p><div class="bill-amount">' + UI.money(total) + '</div>',
            actions: [{ label: 'Done', value: true, kind: 'primary' }]
          });
        } else {
          UI.toast('Table ' + t + ' closed \u00B7 ' + UI.money(total));
        }
      },
      onError() { pendingClose = null; },
      tick: render
    };
  }

  window.StaffUI = { count, ticket, menuRows, wireMenuToggles, VisitPanel };
})();
