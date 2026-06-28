// ── State ──────────────────────────────────────────────────────────────────
let alertCount = 0;
let sseSource  = null;

const COLORS = [
  { bg: 'rgba(0,212,170,0.15)',  fg: '#00d4aa', border: 'rgba(0,212,170,0.2)'  },
  { bg: 'rgba(79,172,254,0.15)', fg: '#4facfe', border: 'rgba(79,172,254,0.2)' },
  { bg: 'rgba(168,85,247,0.15)', fg: '#a855f7', border: 'rgba(168,85,247,0.2)' },
  { bg: 'rgba(255,159,67,0.15)', fg: '#ff9f43', border: 'rgba(255,159,67,0.2)' },
  { bg: 'rgba(255,59,92,0.15)',  fg: '#ff3b5c', border: 'rgba(255,59,92,0.2)'  },
  { bg: 'rgba(255,214,10,0.15)', fg: '#ffd60a', border: 'rgba(255,214,10,0.2)' },
];

function colorFor(id) { return COLORS[Number(id) % COLORS.length]; }

function initials(name) {
  if (!name) return '?';
  const parts = name.trim().split(/\s+/);
  if (parts.length === 1) return parts[0][0].toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

// ── Toast ───────────────────────────────────────────────────────────────────
function toast(msg, type) {
  type = type || 'info';
  const el = document.createElement('div');
  el.className = 'toast ' + type;
  el.textContent = msg;
  document.getElementById('toast-container').appendChild(el);
  setTimeout(function() { el.remove(); }, 3500);
}

// ── SSE ─────────────────────────────────────────────────────────────────────
function connectSSE() {
  const statusDot = document.getElementById('sse-status');
  statusDot.className = 'reconnecting';

  sseSource = new EventSource('/api/fraud/stream');

  sseSource.onopen = function() {
    statusDot.className = 'connected';
  };

  sseSource.onmessage = function(event) {
    try {
      const alert = JSON.parse(event.data);
      if (alert.alertType === 'HEARTBEAT') return;
      prependAlertCard(alert);
      alertCount++;
      document.getElementById('alert-count').textContent = alertCount;
    } catch (e) {
      console.warn('SSE parse error', e);
    }
  };

  sseSource.onerror = function() {
    statusDot.className = 'reconnecting';
    sseSource.close();
    setTimeout(connectSSE, 3000);
  };
}

// ── Render alert card ────────────────────────────────────────────────────────
function fmtAmount(amount) {
  if (!amount) return '';
  return '$' + parseFloat(amount).toLocaleString('en-US');
}

function prependAlertCard(alert) {
  const feed = document.getElementById('fraud-feed');
  const empty = feed.querySelector('.empty-feed');
  if (empty) empty.remove();

  const isTravel  = alert.alertType === 'IMPOSSIBLE_TRAVEL';
  const cssClass  = isTravel ? 'impossible-travel' : 'high-amount';
  const typeLabel = isTravel ? '⚡ IMPOSSIBLE TRAVEL' : '💰 HIGH AMOUNT';
  const name      = alert.personName || 'Unknown';
  const time      = alert.detectedAt ? new Date(alert.detectedAt).toLocaleTimeString() : '';

  var stats = '';
  if (!isTravel) {
    var loc = alert.fromLocation || alert.toLocation || '';
    stats = '<div class="alert-stats">'
      + '<span class="stat-pill">💵 ' + fmtAmount(alert.amount) + '</span>'
      + (loc ? '<span class="stat-pill">📍 ' + loc + '</span>' : '')
      + '</div>';
  } else {
    var route = (alert.fromLocation && alert.toLocation)
      ? '<span class="stat-pill">📍 ' + alert.fromLocation + ' → ' + alert.toLocation + '</span>' : '';
    var dist  = alert.distanceKm   != null ? '<span class="stat-pill">📏 ' + Math.round(alert.distanceKm).toLocaleString() + ' km</span>' : '';
    var speed = alert.speedKmh     != null ? '<span class="stat-pill">💨 ' + Math.round(alert.speedKmh).toLocaleString() + ' km/h</span>' : '';
    var secs  = alert.elapsedSeconds != null ? '<span class="stat-pill">⏱ ' + Math.round(alert.elapsedSeconds) + 's</span>' : '';
    stats = '<div class="alert-stats">' + route + dist + speed + secs + '</div>';
  }

  const card = document.createElement('div');
  card.className = 'alert-card ' + cssClass + ' new';
  card.innerHTML =
    '<div class="alert-avatar">' + initials(name) + '</div>' +
    '<div class="alert-body">' +
      '<div class="alert-header">' +
        '<span class="alert-type-badge">' + typeLabel + '</span>' +
        '<span class="alert-name">' + name + '</span>' +
        '<span class="alert-time">' + time + '</span>' +
      '</div>' +
      stats +
    '</div>';

  feed.insertBefore(card, feed.firstChild);

  const cards = feed.querySelectorAll('.alert-card');
  if (cards.length > 30) cards[cards.length - 1].remove();
}

// ── Person helpers ───────────────────────────────────────────────────────────
function addPersonCard(p) {
  const grid = document.getElementById('persons-grid');
  const nop  = grid.querySelector('.no-persons');
  if (nop) nop.remove();

  const c = colorFor(p.id);
  const card = document.createElement('div');
  card.className = 'person-card';
  card.id = 'person-' + p.id;
  card.style.borderColor = c.border;
  card.innerHTML =
    '<div class="person-avatar" style="background:' + c.bg + ';color:' + c.fg + '">' + initials(p.name) + '</div>' +
    '<div class="person-name">' + p.name + '</div>' +
    '<div class="person-location">📍 ' + p.location + '</div>';
  grid.appendChild(card);
}

function addPersonToDropdowns(p) {
  var sel1 = document.getElementById('transfer-person');
  var sel2 = document.getElementById('city-person');
  sel1.appendChild(new Option(p.name + ' (' + p.location + ')', p.id));
  sel2.appendChild(new Option(p.name, p.id));
}

function updatePersonLocation(personId, city) {
  const card = document.getElementById('person-' + personId);
  if (card) {
    const loc = card.querySelector('.person-location');
    if (loc) loc.textContent = '📍 ' + city;
  }
  var opt = document.querySelector('#transfer-person option[value="' + personId + '"]');
  if (opt) {
    var n = opt.textContent.split(' (')[0];
    opt.textContent = n + ' (' + city + ')';
  }
}

// ── API calls ────────────────────────────────────────────────────────────────
async function createPerson() {
  try {
    const res = await fetch('/api/persons/random', { method: 'POST' });
    if (!res.ok) throw new Error(await res.text());
    const p = await res.json();
    addPersonCard(p);
    addPersonToDropdowns(p);
    toast('✅ Created ' + p.name + ' in ' + p.location, 'success');
  } catch (e) {
    toast('❌ Error: ' + e.message, 'error');
  }
}

async function makeTransfer() {
  const personId = document.getElementById('transfer-person').value;
  const amount   = document.getElementById('transfer-amount').value;
  const city     = document.getElementById('transfer-city').value;

  if (!personId) { toast('Select a person first!', 'error'); return; }
  if (!amount || amount <= 0) { toast('Enter a valid amount!', 'error'); return; }

  try {
    const res = await fetch('/api/transfers', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ personId: parseInt(personId), amount: parseFloat(amount), city: city })
    });
    if (!res.ok) throw new Error(await res.text());
    const t = await res.json();
    toast('💸 Transfer $' + parseFloat(t.amount).toLocaleString() + ' → ' + t.city, 'info');
  } catch (e) {
    toast('❌ ' + e.message, 'error');
  }
}

async function changeCity() {
  const personId = document.getElementById('city-person').value;
  const city     = document.getElementById('city-target').value;
  if (!personId) { toast('Select a person first!', 'error'); return; }

  try {
    const res = await fetch('/api/persons/' + personId + '/city', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ city: city })
    });
    if (!res.ok) throw new Error(await res.text());
    updatePersonLocation(personId, city);
    toast('✈️ Moved to ' + city, 'success');
  } catch (e) {
    toast('❌ ' + e.message, 'error');
  }
}

async function startSimulator() {
  try {
    const res = await fetch('/api/simulator/start', { method: 'POST' });
    if (!res.ok) throw new Error(await res.text());
    setSimRunning(true);
    toast('🤖 Simulator started', 'success');
  } catch (e) {
    toast('❌ ' + e.message, 'error');
  }
}

async function stopSimulator() {
  try {
    const res = await fetch('/api/simulator/stop', { method: 'POST' });
    if (!res.ok) throw new Error(await res.text());
    setSimRunning(false);
    toast('🤖 Simulator stopped', 'info');
  } catch (e) {
    toast('❌ ' + e.message, 'error');
  }
}

function setSimRunning(running) {
  const badge  = document.getElementById('sim-badge');
  const dot    = document.getElementById('sim-dot');
  const label  = document.getElementById('sim-label');
  const text   = document.getElementById('sim-text');
  if (running) {
    badge.classList.remove('stopped');
    dot.classList.add('pulse');
    label.textContent = 'SIMULATOR ON';
    text.className = 'running';
    text.textContent = 'RUNNING';
  } else {
    badge.classList.add('stopped');
    dot.classList.remove('pulse');
    label.textContent = 'SIMULATOR OFF';
    text.className = 'stopped';
    text.textContent = 'STOPPED';
  }
}

// ── Init ─────────────────────────────────────────────────────────────────────
document.addEventListener('DOMContentLoaded', function() {
  alertCount = parseInt(document.getElementById('alert-count').textContent) || 0;
  connectSSE();
  fetch('/api/simulator/status')
    .then(function(r) { return r.json(); })
    .then(function(s) { setSimRunning(s.running); })
    .catch(function() {});
});
