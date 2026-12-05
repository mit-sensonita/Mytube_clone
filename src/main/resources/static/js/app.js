// ---------- Shared helpers for every page ----------

const Auth = {
  get token() { return localStorage.getItem('token'); },
  get user() { try { return JSON.parse(localStorage.getItem('user')); } catch { return null; } },
  save(res) { localStorage.setItem('token', res.token); localStorage.setItem('user', JSON.stringify(res.user)); },
  logout() { localStorage.removeItem('token'); localStorage.removeItem('user'); location.href = '/'; },
  require() { if (!this.token) location.href = '/login.html?next=' + encodeURIComponent(location.pathname + location.search); }
};

/** fetch() wrapper: adds the JWT, parses JSON, throws Error(message) on failure. */
async function api(path, { method = 'GET', body, form } = {}) {
  const headers = {};
  if (Auth.token) headers['Authorization'] = 'Bearer ' + Auth.token;
  let payload;
  if (form) payload = form;
  else if (body !== undefined) { headers['Content-Type'] = 'application/json'; payload = JSON.stringify(body); }

  const res = await fetch(path, { method, headers, body: payload });
  if (res.status === 401 && Auth.token) {           // token expired
    localStorage.removeItem('token'); localStorage.removeItem('user');
  }
  if (res.status === 204) return null;
  const data = await res.json().catch(() => null);
  if (!res.ok) throw new Error((data && data.message) || ('Request failed (' + res.status + ')'));
  return data;
}

/** Adds ?token= so <video>/<img> can load private media. */
function withToken(url) {
  return Auth.token ? url + (url.includes('?') ? '&' : '?') + 'token=' + encodeURIComponent(Auth.token) : url;
}

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function formatCount(n) {
  if (n >= 1e9) return (n / 1e9).toFixed(1).replace(/\.0$/, '') + 'B';
  if (n >= 1e6) return (n / 1e6).toFixed(1).replace(/\.0$/, '') + 'M';
  if (n >= 1e3) return (n / 1e3).toFixed(1).replace(/\.0$/, '') + 'K';
  return String(n);
}

function timeAgo(iso) {
  const s = Math.floor((Date.now() - new Date(iso).getTime()) / 1000);
  const units = [['year', 31536000], ['month', 2592000], ['week', 604800], ['day', 86400], ['hour', 3600], ['minute', 60]];
  for (const [name, sec] of units) {
    const v = Math.floor(s / sec);
    if (v >= 1) return v + ' ' + name + (v > 1 ? 's' : '') + ' ago';
  }
  return 'just now';
}

function avatar(name) {
  const letter = esc((name || '?').charAt(0).toUpperCase());
  let hash = 0;
  for (const ch of name || '') hash = (hash * 31 + ch.charCodeAt(0)) % 360;
  return `<span class="avatar" style="background:hsl(${hash},55%,45%)">${letter}</span>`;
}

function videoCard(v) {
  const thumb = v.thumbnailUrl
    ? `<img src="${esc(withToken(v.thumbnailUrl))}" alt="" loading="lazy">`
    : `<div class="thumb-placeholder">▶</div>`;
  const badge = v.visibility !== 'PUBLIC' ? `<span class="badge">${esc(v.visibility.toLowerCase())}</span>` : '';
  return `
    <a class="card" href="/watch.html?v=${v.id}">
      <div class="thumb">${thumb}${badge}</div>
      <div class="card-body">
        ${avatar(v.channel.channelName)}
        <div>
          <div class="card-title">${esc(v.title)}</div>
          <div class="muted">${esc(v.channel.channelName)}</div>
          <div class="muted">${formatCount(v.viewCount)} views · ${timeAgo(v.createdAt)}</div>
        </div>
      </div>
    </a>`;
}

function renderGrid(el, page, emptyText) {
  el.innerHTML = page.content.length
    ? page.content.map(videoCard).join('')
    : `<p class="muted empty">${esc(emptyText || 'No videos yet.')}</p>`;
}

/** Top bar shared by all pages. */
function renderHeader() {
  const u = Auth.user;
  const q = new URLSearchParams(location.search).get('q') || '';
  const right = u
    ? `<a class="btn" href="/upload.html">＋ Upload</a>
       <a href="/channel.html?u=${encodeURIComponent(u.username)}" title="Your channel">${avatar(u.channelName)}</a>
       <button class="btn ghost" id="logoutBtn">Sign out</button>`
    : `<a class="btn" href="/login.html">Sign in</a>`;

  document.body.insertAdjacentHTML('afterbegin', `
    <header class="topbar">
      <a class="logo" href="/"><span class="logo-icon">▶</span>MyTube</a>
      <form class="search" action="/index.html">
        <input name="q" placeholder="Search" value="${esc(q)}">
        <button>🔍</button>
      </form>
      <div class="right">${right}</div>
    </header>`);
  const btn = document.getElementById('logoutBtn');
  if (btn) btn.onclick = () => Auth.logout();
}

function showError(el, err) {
  el.innerHTML = `<p class="error">${esc(err.message || err)}</p>`;
}

document.addEventListener('DOMContentLoaded', renderHeader);
