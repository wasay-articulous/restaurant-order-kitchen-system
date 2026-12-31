// Small helpers shared by every web screen: formatting, protocol parsing, toasts, dialogs, icons.
(function () {
  'use strict';

  const CATEGORIES = ['STARTER', 'MAIN', 'DESSERT', 'DRINK'];
  const CATEGORY_NAMES = { STARTER: 'Starter', MAIN: 'Main', DESSERT: 'Dessert', DRINK: 'Drink' };
  const CATEGORY_PLURALS = { STARTER: 'Starters', MAIN: 'Mains', DESSERT: 'Desserts', DRINK: 'Drinks' };

  // Customer tablet wording; staff screens show the plain status names
  const FRIENDLY = {
    PLACED: 'Order placed', PREPARING: 'Being prepared', READY: 'Ready',
    SERVING: 'On its way', SERVED: 'Served', CANCELLED: 'Cancelled'
  };

  // Stroke icons (stroke="currentColor", width 2), no emoji
  const ICONS = {
    plus: '<path d="M12 5v14M5 12h14"/>',
    minus: '<path d="M5 12h14"/>',
    gear: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>',
    tablet: '<rect x="4" y="2" width="16" height="20" rx="2"/><path d="M11 18h2"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
    check: '<path d="M20 6 9 17l-5-5"/>',
    utensils: '<path d="M4 3v7a3 3 0 0 0 6 0V3M7 3v18M17 3c-2 2-3 5-3 8h3v10"/>',
    back: '<path d="M15 18l-6-6 6-6"/>'
  };

  function icon(name) {
    return '<svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" ' +
           'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + (ICONS[name] || '') + '</svg>';
  }

  function esc(value) {
    return String(value).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);
  }

  // 2600 -> "Rs 2,600", 450.5 -> "Rs 450.50"
  function money(amount) {
    const n = Number(amount) || 0;
    const whole = Math.abs(n - Math.round(n)) < 0.005;
    return 'Rs ' + n.toLocaleString('en-US', {
      minimumFractionDigits: whole ? 0 : 2, maximumFractionDigits: whole ? 0 : 2
    });
  }

  // "PREPARING" -> "Preparing"
  function titleCase(word) {
    const s = String(word || '').toLowerCase();
    return s.charAt(0).toUpperCase() + s.slice(1);
  }

  function badge(status, friendly) {
    const label = friendly ? (FRIENDLY[status] || status) : titleCase(status);
    return '<span class="badge st-' + esc(status) + '">' + esc(label) + '</span>';
  }

  // MENU payload: "id,name,price,category,needsPrep,available;..." (name is URL-encoded by the server)
  function parseMenu(payload) {
    const items = [];
    (payload || '').split(';').forEach(entry => {
      if (!entry.trim()) return;
      const f = entry.split(',');
      items.push({
        id: parseInt(f[0], 10),
        name: decodeURIComponent(f[1].replace(/\+/g, ' ')),
        price: parseFloat(f[2]),
        category: f[3],
        needsPrep: f[4] === 'true',
        available: f[5] === 'true'
      });
    });
    return items;
  }

  // COURSE_NEW|id|table|category|status|needsPrep|items  and  COURSE_UPDATE|id|table|status|category|items
  function parseCourse(p) {
    if (p[0] === 'COURSE_NEW') {
      return { id: parseInt(p[1], 10), table: parseInt(p[2], 10), category: p[3], status: p[4],
               itemsText: p.slice(6).join('|') };
    }
    return { id: parseInt(p[1], 10), table: parseInt(p[2], 10), status: p[3], category: p[4],
             itemsText: p.slice(5).join('|') };
  }

  // "Beef Burger x1, Chicken Biryani x2" -> [{name, qty}]
  function parseItems(text) {
    const out = [];
    let buf = '';
    (text || '').split(', ').forEach(part => {
      buf = buf ? buf + ', ' + part : part;
      const m = /^(.*) x(\d+)$/.exec(buf);
      if (m) { out.push({ name: m[1], qty: parseInt(m[2], 10) }); buf = ''; }
    });
    if (buf.trim()) out.push({ name: buf, qty: 1 });
    return out;
  }

  // ---------- Toasts ----------

  function toast(text, kind) {
    let wrap = document.getElementById('toasts');
    if (!wrap) {
      wrap = document.createElement('div');
      wrap.id = 'toasts';
      wrap.className = 'toast-wrap';
      wrap.setAttribute('aria-live', 'polite');
      document.body.appendChild(wrap);
    }
    const el = document.createElement('div');
    el.className = 'toast' + (kind === 'error' ? ' error' : '');
    el.setAttribute('role', kind === 'error' ? 'alert' : 'status');
    el.textContent = text;
    wrap.appendChild(el);
    while (wrap.children.length > 3) wrap.removeChild(wrap.firstChild);
    setTimeout(() => el.classList.add('leaving'), kind === 'error' ? 4500 : 3000);
    setTimeout(() => el.remove(), kind === 'error' ? 4800 : 3300);
  }

  function clearToasts() {
    const wrap = document.getElementById('toasts');
    if (wrap) wrap.innerHTML = '';
  }

  // ---------- Dialogs (never alert/confirm) ----------

  // actions: [{label, value, kind: 'primary'|'outline'|'danger'}]; resolves with the value, or null if dismissed
  function modal(opts) {
    return new Promise(resolve => {
      const overlay = document.createElement('div');
      overlay.className = 'overlay';
      const box = document.createElement('div');
      box.className = 'modal';
      box.setAttribute('role', 'dialog');
      box.setAttribute('aria-modal', 'true');
      box.innerHTML = (opts.title ? '<h2>' + esc(opts.title) + '</h2>' : '') + (opts.html || '') +
        '<div class="modal-actions">' + (opts.actions || []).map((a, i) =>
          '<button type="button" class="btn btn-' + (a.kind || 'outline') + '" data-i="' + i + '">' + esc(a.label) + '</button>'
        ).join('') + '</div>';
      overlay.appendChild(box);
      document.body.appendChild(overlay);

      function close(value) {
        document.removeEventListener('keydown', onKey);
        overlay.remove();
        resolve(value);
      }
      function onKey(e) { if (e.key === 'Escape') close(null); }
      document.addEventListener('keydown', onKey);
      overlay.addEventListener('click', e => {
        if (e.target === overlay && opts.dismissable !== false) close(null);
        const b = e.target.closest('button[data-i]');
        if (b) close(opts.actions[+b.dataset.i].value);
      });
      const buttons = box.querySelectorAll('.modal-actions button');
      if (buttons.length) buttons[buttons.length - 1].focus();
    });
  }

  // ---------- Ticket / bill ages ----------

  // Remembers when this device first saw something (a course, a bill request), so ages survive a
  // page reload. The protocol has no timestamps, so a different device starts counting from when it opened.
  function Ages(storageKey) {
    let seen = {};
    try { seen = JSON.parse(localStorage.getItem(storageKey) || '{}') || {}; } catch (e) { seen = {}; }
    const now = Date.now();
    Object.keys(seen).forEach(k => { if (now - seen[k] > 12 * 3600 * 1000) delete seen[k]; });
    function save() { try { localStorage.setItem(storageKey, JSON.stringify(seen)); } catch (e) { /* private mode */ } }
    save();
    return {
      since(key) {
        if (!(key in seen)) { seen[key] = Date.now(); save(); }
        return seen[key];
      },
      forget(key) {
        if (key in seen) { delete seen[key]; save(); }
      }
    };
  }

  function minutesSince(ts) { return Math.max(0, Math.floor((Date.now() - ts) / 60000)); }

  window.UI = {
    CATEGORIES, CATEGORY_NAMES, CATEGORY_PLURALS, FRIENDLY,
    icon, esc, money, titleCase, badge, parseMenu, parseCourse, parseItems,
    toast, clearToasts, modal, Ages, minutesSince
  };
})();
