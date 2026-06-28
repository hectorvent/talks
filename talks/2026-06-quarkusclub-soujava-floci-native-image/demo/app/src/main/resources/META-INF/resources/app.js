/* Floci Bank fraud demo — vanilla JS, relative fetch paths (tunnel-transparent). */
(() => {
  "use strict";

  const $ = (sel) => document.querySelector(sel);
  const state = { user: null, pollTimer: null };

  // ── Session ────────────────────────────────────────────────────────────────
  function loadSession() {
    const raw = localStorage.getItem("floci.user");
    if (raw) {
      state.user = JSON.parse(raw);
      showSession();
    }
  }

  function showSession() {
    if (!state.user) return;
    $("#session").textContent = "👤 " + state.user.name;
    $("#no-session").classList.add("hidden");
    $("#txForm").classList.remove("hidden");
  }

  async function createUser() {
    const res = await fetch("/api/users", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({}),
    });
    state.user = await res.json();
    localStorage.setItem("floci.user", JSON.stringify(state.user));
    showSession();
    toast("Account ready: " + state.user.userId, "ok");
  }

  // ── Cities dropdown ─────────────────────────────────────────────────────────
  async function loadCities() {
    const cities = await (await fetch("/api/cities")).json();
    const sel = $("#city");
    sel.innerHTML = "";
    cities.forEach((c) => {
      const opt = document.createElement("option");
      opt.value = c.name;
      opt.textContent = c.name;
      sel.appendChild(opt);
    });
  }

  // ── Submit transaction ──────────────────────────────────────────────────────
  async function submitTx(e) {
    e.preventDefault();
    if (!state.user) return;
    const amount = parseFloat($("#amount").value);
    const city = $("#city").value;
    const res = await fetch("/api/transactions", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ userId: state.user.userId, amount, city }),
    });
    if (res.ok) {
      const data = await res.json();
      toast(`Queued ${data.txId} — verdict pending…`, "queued");
    } else {
      toast("Error: " + (await res.text()), "fraud");
    }
  }

  function toast(msg, kind) {
    const el = $("#toast");
    el.textContent = msg;
    el.className = "toast show " + (kind || "");
    setTimeout(() => (el.className = "toast"), 3200);
  }

  // ── Board ───────────────────────────────────────────────────────────────────
  function fmtTime(ts) {
    if (!ts) return "";
    const d = new Date(ts);
    return d.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" });
  }

  function money(n) {
    return "$" + Number(n || 0).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  }

  async function refreshBoard() {
    let rows;
    try {
      rows = await (await fetch("/api/board")).json();
    } catch (_) {
      return; // transient; try again next tick
    }
    const tbody = $("#txTable tbody");
    tbody.innerHTML = "";
    let fraud = 0;
    rows.forEach((r) => {
      if (r.verdict === "FRAUD") fraud++;
      const tr = document.createElement("tr");
      tr.className = r.verdict === "FRAUD" ? "row-fraud" : "row-ok";
      tr.innerHTML =
        `<td>${fmtTime(r.ts)}</td>` +
        `<td class="mono">${r.userId || ""}</td>` +
        `<td class="num">${money(r.amount)}</td>` +
        `<td>${r.city || ""}</td>` +
        `<td><span class="badge ${r.verdict === "FRAUD" ? "b-fraud" : "b-ok"}">${r.verdict || "…"}</span></td>` +
        `<td class="why">${(r.rules && r.rules.length ? r.rules.join(", ") : "") + (r.reason ? " — " + r.reason : "")}</td>`;
      tbody.appendChild(tr);
    });

    $("#stat-total").textContent = rows.length;
    $("#stat-fraud").textContent = fraud;
    $("#stat-ok").textContent = rows.length - fraud;

    const fl = $("#fraudList");
    fl.innerHTML = "";
    rows.filter((r) => r.verdict === "FRAUD").forEach((r) => {
      const li = document.createElement("li");
      li.innerHTML =
        `<span class="badge b-fraud">${(r.rules || []).join(", ")}</span>` +
        `<div><b>${money(r.amount)}</b> · ${r.city} · <span class="mono">${r.userId}</span></div>` +
        `<div class="muted small">${r.reason || ""}</div>`;
      fl.appendChild(li);
    });
  }

  function startPolling() {
    refreshBoard();
    if (!state.pollTimer) state.pollTimer = setInterval(refreshBoard, 2000);
  }

  // ── Tabs ────────────────────────────────────────────────────────────────────
  function switchView(view) {
    document.querySelectorAll(".tab").forEach((t) => t.classList.toggle("active", t.dataset.view === view));
    $("#view-pay").classList.toggle("active", view === "pay");
    $("#view-board").classList.toggle("active", view === "board");
    if (view === "board") startPolling();
  }

  // ── Wire up ─────────────────────────────────────────────────────────────────
  document.addEventListener("DOMContentLoaded", () => {
    loadSession();
    loadCities();
    $("#createUser").addEventListener("click", createUser);
    $("#txForm").addEventListener("submit", submitTx);
    document.querySelectorAll(".tab").forEach((t) =>
      t.addEventListener("click", () => switchView(t.dataset.view)));
    // Board polls continuously even on the payment tab, so the presenter's
    // projected board is always live.
    startPolling();
  });
})();
