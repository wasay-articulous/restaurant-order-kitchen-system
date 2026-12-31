// Staff login and session: the web version of LoginFrame + LoginController + StaffApp.
// After LOGIN_OK it opens the screen for the role. The login is kept in memory only (never stored),
// so after a reconnect it can sign in again by itself; a page refresh asks for it again.
(function () {
  'use strict';

  const $ = id => document.getElementById(id);
  let creds = null;          // {username, password} of the signed-in user
  let current = null;        // {role, username, screen}
  let loginWaiting = false;  // a LOGIN is on its way and the answer belongs to the login form

  function showLogin(message) {
    if (current) { current.screen.hide(); current = null; }
    document.body.classList.remove('theme-dark');
    document.title = 'Staff login';
    $('loginPass').value = '';
    $('loginStatus').textContent = message || '';
    $('loginPage').classList.remove('hidden');
  }

  function openScreen(role, username) {
    const screen = StaffScreens[role];
    if (!screen) { creds = null; showLogin('This account has no screen here'); return; }
    if (current && current.screen !== screen) current.screen.hide();
    $('loginPage').classList.add('hidden');
    document.querySelectorAll('[data-who]').forEach(el => { el.textContent = username; });
    current = { role: role, username: username, screen: screen };
    screen.show(username);
    screen.refresh();
  }

  function submitLogin(e) {
    e.preventDefault();
    const user = $('loginUser').value.trim();
    const pass = $('loginPass').value;
    if (!user || !pass.trim()) { $('loginStatus').textContent = 'Enter username and password'; return; }
    if (user.includes('|') || pass.includes('|')) { $('loginStatus').textContent = 'Invalid characters'; return; }
    $('loginStatus').textContent = '';
    creds = { username: user, password: pass };
    loginWaiting = Conn.send('LOGIN|' + user + '|' + pass);
    if (!loginWaiting) { creds = null; $('loginStatus').textContent = 'Lost connection to server'; }
  }

  function logout() {
    if (Conn.isOpen()) Conn.send('LOGOUT');
    creds = null;
    loginWaiting = false;
    showLogin('');
  }

  // After every (re)connect: a signed-in user is signed in again on the new connection
  Conn.onReady(function () {
    if (creds) loginWaiting = Conn.send('LOGIN|' + creds.username + '|' + creds.password);
  });

  Conn.onMessage(function (p) {
    switch (p[0]) {
      case 'LOGIN_OK':                     // LOGIN_OK|ROLE|username
        loginWaiting = false;
        if (!creds) { Conn.send('LOGOUT'); return; }   // logged out while the answer was on its way
        openScreen(p[1], p[2]);
        return;

      case 'LOGIN_FAIL': {
        loginWaiting = false;
        const wasSignedIn = current !== null;
        creds = null;
        showLogin(wasSignedIn ? 'Please sign in again' : 'Wrong username or password');
        return;
      }

      case 'FORCED_LOGOUT':                // this account was deleted by the manager
        creds = null;
        loginWaiting = false;
        showLogin('Your account was removed by the manager.');
        return;

      case 'LOGGED_OUT':
        return;

      case 'ERROR':
        if (loginWaiting) {                // e.g. the database is down during login
          loginWaiting = false;
          creds = null;
          showLogin(p[1]);
          return;
        }
        UI.toast(p[1], 'error');
        if (current) current.screen.onError(p[1]);
        return;

      default:
        if (current) current.screen.onMessage(p);
    }
  });

  $('loginBrand').innerHTML = UI.icon('utensils') + '<span>Restaurant Order System</span>';
  $('loginForm').addEventListener('submit', submitLogin);
  document.querySelectorAll('[data-logout]').forEach(b => b.addEventListener('click', logout));

  showLogin('');
  Conn.start();
})();
