package com.example.gaming

/**
 * Self-contained offline HTML5 Canvas + JS Aviator crash game served directly by
 * [LocalAviatorServer] on `http://127.0.0.1:<port>/`.
 *
 * Includes:
 * - Smooth HTML5 Canvas Wave trajectory curve + animated plane marker
 * - Live Wave & DC (Decision Controller) Cash-Out window gauge & CASH OUT NOW pulse
 * - Manual Bet / Cash-Out, Configurable Auto Cash-Out, and Wave Auto-Cashout toggle
 * - Dedicated Game OFF & Server OFF control buttons ("বাটনে অফ করে দেবে")
 * - Zero external CDN dependencies (works 100% offline inside OnionShield WebView)
 */
object LocalAviatorWebAssets {

    fun buildIndexHtml(): String = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<title>OnionShield Local Aviator Server</title>
<style>
  :root {
    --bg: #090d14;
    --surface: #111824;
    --surface-2: #172133;
    --border: #25344f;
    --text: #eef4ff;
    --muted: #8fa3c4;
    --green: #18e08a;
    --gold: #ffb838;
    --red: #ff4d6d;
    --cyan: #38bdf8;
  }
  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
  body {
    margin: 0;
    padding: 12px;
    background: radial-gradient(circle at top, #121c2e 0%, var(--bg) 68%);
    color: var(--text);
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  }
  .wrap { max-width: 720px; margin: 0 auto; display: flex; flex-direction: column; gap: 10px; }
  .topbar {
    display: flex; align-items: center; justify-content: space-between; gap: 8px;
    background: var(--surface); border: 1px solid var(--border); border-radius: 14px;
    padding: 10px 12px;
  }
  .brand { display: flex; flex-direction: column; gap: 2px; }
  .brand-title { font-weight: 800; font-size: 15px; letter-spacing: 0.3px; }
  .brand-sub { font-size: 11px; color: var(--muted); }
  .pill-row { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
  .pill {
    font-size: 11px; font-weight: 700; padding: 5px 9px; border-radius: 999px;
    border: 1px solid var(--border); background: var(--surface-2);
  }
  .pill.live { color: var(--green); border-color: rgba(24,224,138,0.45); background: rgba(24,224,138,0.12); }
  .pill.off { color: var(--red); border-color: rgba(255,77,109,0.5); background: rgba(255,77,109,0.14); }
  .btn-power-off {
    border: 1px solid rgba(255,77,109,0.6); background: rgba(255,77,109,0.18);
    color: #ff7a92; font-weight: 800; font-size: 12px; padding: 8px 12px;
    border-radius: 10px; cursor: pointer; min-height: 36px;
  }
  .history-strip {
    display: flex; gap: 6px; overflow-x: auto; padding-bottom: 2px;
  }
  .hist-chip {
    flex: 0 0 auto; font-size: 11px; font-weight: 700; padding: 4px 8px; border-radius: 8px;
    background: var(--surface); border: 1px solid var(--border);
  }
  .hist-low { color: var(--cyan); }
  .hist-mid { color: var(--green); }
  .hist-high { color: var(--gold); }
  .stage-card {
    position: relative; background: var(--surface); border: 1px solid var(--border);
    border-radius: 16px; overflow: hidden; padding: 10px;
  }
  canvas {
    width: 100%; height: 220px; display: block; border-radius: 12px;
    background: linear-gradient(180deg, #0b1220 0%, #070b12 100%);
  }
  .overlay-center {
    position: absolute; inset: 10px; display: flex; flex-direction: column;
    align-items: center; justify-content: center; pointer-events: none;
  }
  .mult-text {
    font-size: 46px; font-weight: 900; letter-spacing: -1px;
    text-shadow: 0 4px 20px rgba(0,0,0,0.65);
  }
  .phase-sub {
    margin-top: 4px; font-size: 12px; font-weight: 700; padding: 4px 10px; border-radius: 999px;
    background: rgba(9,13,20,0.78); border: 1px solid var(--border);
  }
  .dc-bar {
    display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px;
  }
  .metric-box {
    background: var(--surface); border: 1px solid var(--border); border-radius: 12px;
    padding: 9px 10px; display: flex; flex-direction: column; gap: 3px;
  }
  .metric-label { font-size: 10px; color: var(--muted); text-transform: uppercase; letter-spacing: 0.4px; }
  .metric-val { font-size: 14px; font-weight: 800; }
  .alert-banner {
    border-radius: 12px; padding: 10px 12px; font-size: 13px; font-weight: 800;
    display: flex; align-items: center; justify-content: space-between;
    border: 1px solid var(--border); background: var(--surface-2);
  }
  .alert-cashnow {
    background: rgba(24,224,138,0.16); border-color: var(--green); color: var(--green);
  }
  .alert-warn {
    background: rgba(255,184,56,0.14); border-color: var(--gold); color: var(--gold);
  }
  .controls-card {
    background: var(--surface); border: 1px solid var(--border); border-radius: 16px;
    padding: 12px; display: flex; flex-direction: column; gap: 10px;
  }
  .row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
  .stake-btn {
    flex: 1 1 56px; min-height: 40px; border-radius: 10px; font-weight: 700; font-size: 13px;
    background: var(--surface-2); color: var(--text); border: 1px solid var(--border); cursor: pointer;
  }
  .stake-btn.active { border-color: var(--cyan); color: var(--cyan); background: rgba(56,189,248,0.14); }
  .input-box {
    flex: 1 1 120px; display: flex; align-items: center; justify-content: space-between;
    background: var(--surface-2); border: 1px solid var(--border); border-radius: 10px; padding: 6px 10px;
  }
  .input-box input {
    width: 72px; background: transparent; border: none; color: var(--text);
    font-weight: 800; font-size: 14px; text-align: right; outline: none;
  }
  .action-main {
    width: 100%; min-height: 52px; border-radius: 12px; border: none;
    font-size: 16px; font-weight: 900; cursor: pointer; letter-spacing: 0.3px;
  }
  .btn-bet { background: linear-gradient(135deg, #22c55e, #16a34a); color: #05130a; }
  .btn-cash { background: linear-gradient(135deg, #fbbf24, #f59e0b); color: #191002; }
  .btn-wait { background: var(--surface-2); color: var(--muted); border: 1px solid var(--border); }
  .btn-toggle {
    flex: 1 1 130px; min-height: 44px; border-radius: 10px; font-weight: 700; font-size: 12px;
    border: 1px solid var(--border); background: var(--surface-2); color: var(--text); cursor: pointer;
  }
  .btn-toggle.on { border-color: var(--green); color: var(--green); background: rgba(24,224,138,0.12); }
  .footer-note { text-align: center; font-size: 11px; color: var(--muted); padding: 2px 4px 8px; }
</style>
</head>
<body>
<div class="wrap">
  <div class="topbar">
    <div class="brand">
      <div class="brand-title">Aviator Local Gaming Server</div>
      <div class="brand-sub" id="serverEndpoint">127.0.0.1 • Virtual Demo Credits</div>
    </div>
    <div class="pill-row">
      <span class="pill live" id="serverPill">SERVER ON</span>
      <span class="pill" id="balancePill">10,000 CR</span>
      <button class="btn-power-off" id="turnOffBtn" onclick="powerAction('stop_game')">OFF</button>
    </div>
  </div>

  <div class="history-strip" id="historyStrip"></div>

  <div class="stage-card">
    <canvas id="waveCanvas" width="680" height="240"></canvas>
    <div class="overlay-center">
      <div class="mult-text" id="multText">1.00x</div>
      <div class="phase-sub" id="phaseSub">READY • ROUND #1</div>
    </div>
  </div>

  <div class="alert-banner" id="dcAlert">
    <span id="dcLabel">Wave &amp; DC Standby</span>
    <span id="dcTarget">Target: --</span>
  </div>

  <div class="dc-bar">
    <div class="metric-box">
      <span class="metric-label">Wave Energy</span>
      <span class="metric-val" id="waveEnergyVal" style="color: var(--cyan)">0%</span>
    </div>
    <div class="metric-box">
      <span class="metric-label">DC Safe Cash-Out</span>
      <span class="metric-val" id="dcSuggestedVal" style="color: var(--green)">--</span>
    </div>
    <div class="metric-box">
      <span class="metric-label">Round Profit</span>
      <span class="metric-val" id="profitVal">0 CR</span>
    </div>
  </div>

  <div class="controls-card">
    <div class="row">
      <button class="stake-btn" onclick="setStake(50)">50</button>
      <button class="stake-btn active" onclick="setStake(100)">100</button>
      <button class="stake-btn" onclick="setStake(250)">250</button>
      <button class="stake-btn" onclick="setStake(500)">500</button>
      <button class="stake-btn" onclick="setStake(1000)">1K</button>
    </div>

    <div class="row">
      <div class="input-box">
        <span style="font-size:12px;color:var(--muted);">Auto Cash-Out (x)</span>
        <input id="autoCashInput" type="number" step="0.1" min="1.1" max="50" value="2.0" onchange="pushConfig()">
      </div>
      <button class="btn-toggle on" id="waveAutoBtn" onclick="toggleWaveAuto()">Wave Auto Cash: ON</button>
    </div>

    <button class="action-main btn-bet" id="mainActionBtn" onclick="handleMainAction()">PLACE VIRTUAL BET (100 CR)</button>

    <div class="row">
      <button class="btn-toggle" id="togglePowerBtn" onclick="toggleGamePower()">Pause / Turn OFF Game</button>
      <button class="btn-toggle" onclick="powerAction('reset_balance')">Reset Demo Credits</button>
      <button class="btn-power-off" style="flex:1 1 130px; min-height:44px;" onclick="powerAction('stop_server')">Shutdown Server</button>
    </div>
  </div>

  <div class="footer-note">
    Local Sandbox Engine on 127.0.0.1 • Simulated Virtual Credits Only (No Real Money)
  </div>
</div>

<script>
  let currentStake = 100;
  let waveAuto = true;
  let lastState = null;
  let polling = true;

  function setStake(val) {
    currentStake = val;
    document.querySelectorAll('.stake-btn').forEach(btn => {
      const txt = btn.textContent.trim();
      const btnVal = txt === '1K' ? 1000 : parseInt(txt, 10);
      btn.classList.toggle('active', btnVal === val);
    });
    if (lastState) renderControls(lastState);
  }

  async function postJson(path, body) {
    try {
      const res = await fetch(path, {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify(body || {})
      });
      if (res.ok) {
        const s = await res.json();
        renderState(s);
      }
    } catch (e) {
      markOffline();
    }
  }

  function pushConfig() {
    const val = parseFloat(document.getElementById('autoCashInput').value) || 2.0;
    postJson('/api/config', { autoCashOutX: val, waveAutoCashOut: waveAuto });
  }

  function toggleWaveAuto() {
    waveAuto = !waveAuto;
    pushConfig();
  }

  function handleMainAction() {
    if (!lastState) return;
    if (lastState.phase === 'FLYING' && lastState.activeBet > 0 && !lastState.cashedOutAt) {
      postJson('/api/cashout', {});
    } else if (lastState.phase === 'BETTING' || lastState.phase === 'PAUSED' || lastState.phase === 'CRASHED') {
      const val = parseFloat(document.getElementById('autoCashInput').value) || 2.0;
      postJson('/api/bet', { amount: currentStake, autoCashOutX: val, waveAutoCashOut: waveAuto });
    }
  }

  function toggleGamePower() {
    if (!lastState) return;
    const action = lastState.gameEnabled ? 'stop_game' : 'start_game';
    postJson('/api/power', { action });
  }

  function powerAction(action) {
    if (action === 'stop_server') {
      polling = false;
    }
    postJson('/api/power', { action });
    if (action === 'stop_server') markOffline();
  }

  function markOffline() {
    const pill = document.getElementById('serverPill');
    pill.className = 'pill off';
    pill.textContent = 'SERVER OFF';
    document.getElementById('multText').textContent = 'OFF';
    document.getElementById('phaseSub').textContent = 'LOCAL SERVER STOPPED BY USER';
    document.getElementById('dcLabel').textContent = 'Local Gaming Server Turned OFF';
  }

  function renderControls(s) {
    const mainBtn = document.getElementById('mainActionBtn');
    if (!s.serverRunning) {
      mainBtn.className = 'action-main btn-wait';
      mainBtn.textContent = 'SERVER STOPPED';
      return;
    }
    if (!s.gameEnabled) {
      mainBtn.className = 'action-main btn-bet';
      mainBtn.textContent = 'GAME TURNED OFF — TAP TO RESUME';
      mainBtn.onclick = () => powerAction('start_game');
      return;
    }
    mainBtn.onclick = handleMainAction;
    if (s.phase === 'FLYING' && s.activeBet > 0 && !s.cashedOutAt) {
      const winNow = Math.round(s.activeBet * s.multiplier);
      mainBtn.className = 'action-main btn-cash';
      mainBtn.textContent = 'CASH OUT NOW (' + winNow + ' CR)';
    } else if (s.activeBet > 0 && s.cashedOutAt) {
      mainBtn.className = 'action-main btn-wait';
      mainBtn.textContent = 'CASHED OUT @ ' + s.cashedOutAt.toFixed(2) + 'x (+' + Math.round(s.lastPayout) + ' CR)';
    } else if (s.activeBet > 0) {
      mainBtn.className = 'action-main btn-wait';
      mainBtn.textContent = 'BET LOCKED (' + s.activeBet + ' CR)';
    } else {
      mainBtn.className = 'action-main btn-bet';
      mainBtn.textContent = 'PLACE VIRTUAL BET (' + currentStake + ' CR)';
    }
  }

  function drawWaveCanvas(s) {
    const canvas = document.getElementById('waveCanvas');
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);

    // Grid lines
    ctx.strokeStyle = 'rgba(143, 163, 196, 0.12)';
    ctx.lineWidth = 1;
    for (let i = 1; i <= 4; i++) {
      const y = (h / 5) * i;
      ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(w, y); ctx.stroke();
    }

    const samples = s.wavePoints || [];
    if (samples.length < 2) return;

    const maxMult = Math.max(2.2, s.multiplier * 1.15);
    const padX = 24;
    const padY = 24;
    const plotW = w - padX * 2;
    const plotH = h - padY * 2;

    // Suggested DC safe line
    if (s.suggestedCashOutX > 1.05 && s.suggestedCashOutX <= maxMult) {
      const normY = (s.suggestedCashOutX - 1.0) / (maxMult - 1.0);
      const sy = h - padY - normY * plotH;
      ctx.save();
      ctx.setLineDash([6, 5]);
      ctx.strokeStyle = 'rgba(24, 224, 138, 0.55)';
      ctx.beginPath(); ctx.moveTo(padX, sy); ctx.lineTo(w - padX, sy); ctx.stroke();
      ctx.restore();
    }

    const lineColor = s.phase === 'CRASHED' ? '#ff4d6d' : (s.dcSignal === 'CASH_OUT_NOW' ? '#18e08a' : '#ffb838');
    ctx.beginPath();
    samples.forEach((pt, idx) => {
      const x = padX + (idx / Math.max(1, samples.length - 1)) * plotW;
      const normY = Math.min(1, Math.max(0, (pt.m - 1.0) / (maxMult - 1.0)));
      const y = h - padY - normY * plotH;
      if (idx === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
    });
    ctx.strokeStyle = lineColor;
    ctx.lineWidth = 3.5;
    ctx.stroke();

    // Area fill under wave curve
    const lastIdx = samples.length - 1;
    const endX = padX + plotW;
    const endNormY = Math.min(1, Math.max(0, (samples[lastIdx].m - 1.0) / (maxMult - 1.0)));
    const endY = h - padY - endNormY * plotH;

    ctx.lineTo(endX, h - padY);
    ctx.lineTo(padX, h - padY);
    ctx.closePath();
    const grad = ctx.createLinearGradient(0, padY, 0, h - padY);
    grad.addColorStop(0, s.phase === 'CRASHED' ? 'rgba(255,77,109,0.28)' : 'rgba(255,184,56,0.28)');
    grad.addColorStop(1, 'rgba(9,13,20,0.02)');
    ctx.fillStyle = grad;
    ctx.fill();

    // Glowing plane marker
    ctx.beginPath();
    ctx.arc(endX, endY, 7, 0, Math.PI * 2);
    ctx.fillStyle = lineColor;
    ctx.fill();
  }

  function renderState(s) {
    lastState = s;
    waveAuto = !!s.waveAutoCashOut;
    document.getElementById('serverEndpoint').textContent = (s.endpointUrl || 'http://127.0.0.1') + ' • Virtual Demo';
    const pill = document.getElementById('serverPill');
    pill.className = s.serverRunning && s.gameEnabled ? 'pill live' : 'pill off';
    pill.textContent = !s.serverRunning ? 'SERVER OFF' : (s.gameEnabled ? 'SERVER ON' : 'GAME OFF');

    document.getElementById('balancePill').textContent = Math.round(s.balance).toLocaleString() + ' CR';
    const multEl = document.getElementById('multText');
    multEl.textContent = s.phase === 'PAUSED' ? 'GAME OFF' : s.multiplier.toFixed(2) + 'x';
    multEl.style.color = s.phase === 'CRASHED' ? 'var(--red)' : (s.cashedOutAt ? 'var(--green)' : '#ffffff');

    const phaseLabel = s.phase === 'BETTING'
      ? 'NEXT FLIGHT IN ' + (s.countdownMs / 1000).toFixed(1) + 's • ROUND #' + s.roundNumber
      : s.phase + ' • ROUND #' + s.roundNumber;
    document.getElementById('phaseSub').textContent = phaseLabel;

    document.getElementById('waveEnergyVal').textContent = s.waveEnergy + '%';
    document.getElementById('dcSuggestedVal').textContent = s.suggestedCashOutX > 1 ? s.suggestedCashOutX.toFixed(2) + 'x' : '--';
    const profit = s.cashedOutAt ? Math.round(s.lastPayout - s.activeBet) : 0;
    const profitEl = document.getElementById('profitVal');
    profitEl.textContent = (profit >= 0 ? '+' : '') + profit + ' CR';
    profitEl.style.color = profit > 0 ? 'var(--green)' : 'var(--text)';

    const alertEl = document.getElementById('dcAlert');
    document.getElementById('dcLabel').textContent = s.dcSignalLabel || 'Wave & DC Ready';
    document.getElementById('dcTarget').textContent = s.suggestedCashOutX > 1 ? ('DC Safe: ' + s.suggestedCashOutX.toFixed(2) + 'x') : '';
    alertEl.className = 'alert-banner' + (s.dcSignal === 'CASH_OUT_NOW' ? ' alert-cashnow' : (s.dcSignal === 'HIGH_RISK' ? ' alert-warn' : ''));

    const waveBtn = document.getElementById('waveAutoBtn');
    waveBtn.className = 'btn-toggle' + (waveAuto ? ' on' : '');
    waveBtn.textContent = 'Wave Auto Cash: ' + (waveAuto ? 'ON' : 'OFF');

    const toggleBtn = document.getElementById('togglePowerBtn');
    toggleBtn.textContent = s.gameEnabled ? 'Turn OFF Game' : 'Turn ON Game';
    toggleBtn.className = 'btn-toggle' + (s.gameEnabled ? '' : ' on');

    const strip = document.getElementById('historyStrip');
    strip.innerHTML = '';
    (s.history || []).slice(0, 12).forEach(h => {
      const chip = document.createElement('span');
      const cls = h.crashAt >= 5 ? 'hist-high' : (h.crashAt >= 2 ? 'hist-mid' : 'hist-low');
      chip.className = 'hist-chip ' + cls;
      chip.textContent = h.crashAt.toFixed(2) + 'x';
      strip.appendChild(chip);
    });

    renderControls(s);
    drawWaveCanvas(s);
  }

  async function pollLoop() {
    while (polling) {
      try {
        const res = await fetch('/api/state', { cache: 'no-store' });
        if (res.ok) {
          const s = await res.json();
          renderState(s);
        }
      } catch (e) {
        markOffline();
      }
      await new Promise(r => setTimeout(r, 90));
    }
  }
  pollLoop();
</script>
</body>
</html>
""".trimIndent()
}
