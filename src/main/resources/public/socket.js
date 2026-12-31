// Shared connection to the order server for every web screen.
// It speaks exactly the same text protocol as the Swing apps ("COMMAND|part|part"), over a
// WebSocket at ws://<this host>/ws. If the connection drops it shows a "Reconnecting..." bar and
// tries again with a growing delay; each page re-sends its login / table and re-fetches its data
// in its onReady handler, which runs after every (re)connect.
(function () {
  'use strict';

  const MIN_DELAY = 500;      // ms before the first retry
  const MAX_DELAY = 10000;    // retries never wait longer than this

  const messageHandlers = [];
  const readyHandlers = [];
  let ws = null;
  let delay = MIN_DELAY;
  let retryTimer = null;
  let connectedBefore = false;
  let started = false;

  function serverUrl() {
    return (location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/ws';
  }

  function showBar(show) {
    let bar = document.getElementById('reconnectBar');
    if (!bar) {
      bar = document.createElement('div');
      bar.id = 'reconnectBar';
      bar.className = 'reconnect-bar';
      bar.setAttribute('role', 'status');
      bar.textContent = 'Reconnecting...';
      document.body.appendChild(bar);
    }
    bar.classList.toggle('show', show);
    document.body.classList.toggle('offline', show);
  }

  function safely(fn) {
    try { fn(); } catch (e) { console.error(e); }
  }

  function connect() {
    clearTimeout(retryTimer);
    retryTimer = null;
    let socket;
    try {
      socket = new WebSocket(serverUrl());
    } catch (e) {
      scheduleRetry();
      return;
    }
    ws = socket;

    socket.onopen = function () {
      delay = MIN_DELAY;
      showBar(false);
      const reconnected = connectedBefore;
      connectedBefore = true;
      readyHandlers.forEach(h => safely(() => h(reconnected)));
    };

    socket.onmessage = function (event) {
      const line = String(event.data);
      const parts = line.split('|');      // like Java's split("\\|", -1): keeps empty parts
      messageHandlers.forEach(h => safely(() => h(parts, line)));
    };

    socket.onclose = function () {
      if (ws !== socket) return;          // an old socket closing late
      ws = null;
      showBar(true);
      scheduleRetry();
    };

    socket.onerror = function () { /* onclose always follows and handles it */ };
  }

  function scheduleRetry() {
    if (retryTimer) return;
    const wait = delay + Math.floor(Math.random() * 250);
    delay = Math.min(delay * 2, MAX_DELAY);
    retryTimer = setTimeout(connect, wait);
  }

  // A tablet coming back from sleep shouldn't wait for the next retry
  document.addEventListener('visibilitychange', function () {
    if (document.visibilityState === 'visible' && started && !ws) {
      delay = MIN_DELAY;
      connect();
    }
  });

  window.Conn = {
    // fn(parts, line) for every message from the server
    onMessage(fn) { messageHandlers.push(fn); },

    // fn(reconnected) after every successful (re)connect: send login / TABLE / GET_... here
    onReady(fn) { readyHandlers.push(fn); },

    isOpen() { return ws !== null && ws.readyState === WebSocket.OPEN; },

    // Sends one protocol line. Returns false (and tells the user) if we're offline.
    send(line) {
      if (this.isOpen()) {
        ws.send(line);
        return true;
      }
      if (window.UI) UI.toast('Not connected to the server. Reconnecting...', 'error');
      return false;
    },

    start() {
      if (started) return;
      started = true;
      connect();
    }
  };
})();
