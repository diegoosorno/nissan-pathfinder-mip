#pragma once
/*
 * web_ui.h — Dashboard HTML embebido en Flash (PROGMEM)
 *
 * Mejoras frente a v1.1.1:
 *   - Polling incremental de logs vía `/api/log?since=<seq>` (sin reemplazar el DOM completo)
 *   - Respeta el scroll del usuario (checkbox Auto-scroll + detección de posición)
 *   - Envío de payload binario en Hex (por defecto, acorde al protocolo HMSP real) o UTF-8
 *   - Botones de control rápido: Pausar/Reanudar BT (clave antes de OTA), Reconectar BT,
 *     Toggle Auto-Reply HMSP y Limpiar Log
 *   - Panel de telemetría JSON (`/api/status.json`): Heap libre, RX/CRC y HU_INFO
 */

#include <Arduino.h>

const char INDEX_HTML[] PROGMEM = R"HTML(<!doctype html>
<html lang="es"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>ESP32 MIP Emulator</title>
<style>
 body{font-family:system-ui,sans-serif;margin:16px;background:#111;color:#eee}
 h1{font-size:1.15em;margin:0 0 6px}
 .meta{margin:0 0 12px;color:#8ab4f8;font-size:.85em}
 .grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:8px;margin-bottom:12px}
 .card{background:#1c1c1e;border:1px solid #2c2c2e;border-radius:8px;padding:8px 10px;font-size:.85em}
 .card b{display:block;color:#999;font-size:.75em;margin-bottom:2px}
 .ok{color:#34c759} .warn{color:#ff9f0a} .err{color:#ff453a}
 .toolbar{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin-bottom:10px}
 form{margin:8px 0;display:flex;gap:8px;flex-wrap:wrap;align-items:center}
 input,select,button{padding:6px 8px;font-size:13px;border-radius:6px;border:1px solid #3a3a3c;background:#1c1c1e;color:#eee}
 input[type=text]{flex:1;min-width:180px}
 button{background:#0a84ff;border:0;color:#fff;cursor:pointer;font-weight:500}
 button.sec{background:#3a3a3c} button.warnbtn{background:#ff9f0a;color:#111}
 #msg{font-size:.85em;min-height:1.2em;color:#8ab4f8;margin:4px 0}
 #log{background:#000;border:1px solid #333;border-radius:6px;padding:8px;height:48vh;
      overflow-y:auto;font-family:ui-monospace,Consolas,monospace;font-size:12px;white-space:pre-wrap;line-height:1.35}
 label.chk{font-size:.85em;display:flex;align-items:center;gap:4px;cursor:pointer}
</style></head><body>
<h1>ESP32 MIP Emulator — Nissan Connect (Clarion IT Gen 5)</h1>
<p class="meta">Firmware <b id="fw">...</b> ·
 <a href="/api/status.json" style="color:#8ab4f8">status.json</a> ·
 <a href="/api/log" style="color:#8ab4f8">log</a> ·
 OTA: <code>POST /api/firmware</code> (header <code>X-Key</code> + <code>.ino.bin</code>)</p>

<div class="grid">
 <div class="card"><b>Bluetooth</b><span id="bt">cargando...</span></div>
 <div class="card"><b>WiFi / IP</b><span id="wifi">-</span></div>
 <div class="card"><b>Heap / Uptime</b><span id="sys">-</span></div>
 <div class="card"><b>HMSP RX / CRC err</b><span id="hmsp">-</span></div>
 <div class="card"><b>Head Unit (0x0014)</b><span id="hu">sin capturar</span></div>
</div>

<div class="toolbar">
 <button id="btnPause" class="warnbtn" onclick="toggleBtPause()">Pausar BT</button>
 <button class="sec" onclick="postAction('/api/bt/scan')">Escanear BT + SDP HU</button>
 <button class="sec" onclick="postAction('/api/bt/reconnect')">Reconectar BT</button>
 <button id="btnAuto" class="sec" onclick="toggleAutoReply()">Auto-Reply: ON</button>
 <button class="sec" onclick="clearLog()">Limpiar log</button>
 <label class="chk"><input type="checkbox" id="autoscroll" checked> Auto-scroll</label>
</div>

<form onsubmit="return sendCmd(event)">
 <select id="preset" onchange="onPresetChange()">
  <option value="2101">0x2101 DISPLAY_TEXT_DATA_RSP (bin)</option>
  <option value="0004">0x0004 SET_HUP_SCREEN (bin)</option>
  <option value="0017">0x0017 SET_SYSTEM_SCREEN (bin)</option>
  <option value="0010">0x0010 HANDSFREE_DIAL_REQ (bin)</option>
  <option value="0103">0x0103 EXIT_APP_RSP (vacío)</option>
  <option value="1002">0x1002 AUDIO_DATA_TX</option>
  <option value="">ID personalizado...</option>
 </select>
 <input type="text" id="msgid" value="2101" style="flex:0 0 80px" placeholder="ID hex">
 <select id="mode">
  <option value="hex">Payload HEX (binario)</option>
  <option value="text">Payload Texto UTF-8</option>
 </select>
 <input type="text" id="payload" placeholder="ej. 00 01 00 00 (hex) o texto">
 <button type="submit">SEND HMSP</button>
</form>

<form onsubmit="return sendRaw(event)">
 <input type="text" id="rawhex" placeholder="RAW bytes hex: 48 4D 53 50 01 01 ...">
 <button type="submit" class="sec">SEND RAW</button>
</form>

<div id="msg"></div>
<div id="log"></div>

<script>
let lastSeq = 0;
let btPaused = false;
let autoReply = true;

function onPresetChange(){
  const v = document.getElementById('preset').value;
  if(v) document.getElementById('msgid').value = v;
}

async function postAction(url){
  try{
    const r = await fetch(url, {method:'POST'});
    document.getElementById('msg').textContent = await r.text();
    refresh();
  }catch(e){
    document.getElementById('msg').textContent = 'Error: ' + e;
  }
}

async function toggleBtPause(){
  await postAction(btPaused ? '/api/bt/resume' : '/api/bt/pause');
}

async function toggleAutoReply(){
  await postAction('/api/bt/autoreply?enabled=' + (autoReply ? '0' : '1'));
}

async function clearLog(){
  await postAction('/api/log/clear');
  document.getElementById('log').textContent = '';
}

async function refresh(){
  try{
    const st = await (await fetch('/api/status.json')).json();
    document.getElementById('fw').textContent = 'v' + st.fw;

    btPaused = !!st.bt_paused;
    autoReply = !!st.auto_reply;

    const btEl = document.getElementById('bt');
    if(st.bt_connected){ btEl.textContent = 'CONECTADO AL HU'; btEl.className = 'ok'; }
    else if(st.bt_paused){ btEl.textContent = 'PAUSADO (listo p/ OTA)'; btEl.className = 'warn'; }
    else if(st.bt_connecting){ btEl.textContent = 'conectando...'; btEl.className = 'warn'; }
    else { btEl.textContent = 'esperando HU'; btEl.className = ''; }

    document.getElementById('btnPause').textContent = btPaused ? 'Reanudar BT' : 'Pausar BT';
    document.getElementById('btnAuto').textContent = 'Auto-Reply: ' + (autoReply ? 'ON' : 'OFF');

    document.getElementById('wifi').textContent =
      (st.wifi_ok ? st.ip + ' (' + st.rssi + ' dBm)' : 'AP fallback / sin STA');
    document.getElementById('sys').textContent =
      Math.round(st.free_heap / 1024) + ' KB libre · ' + st.uptime_s + ' s';
    document.getElementById('hmsp').textContent =
      st.rx_frames + ' frames / ' + st.crc_errors + ' err';
    document.getElementById('hu').textContent =
      st.hu_info ? st.hu_info : 'sin capturar';

    // Si el ESP32 se reinició, reseteamos lastSeq
    if(st.log_seq < lastSeq){
      lastSeq = 0;
      document.getElementById('log').textContent = '';
    }

    const lr = await fetch('/api/log?since=' + lastSeq);
    const hdrSeq = parseInt(lr.headers.get('X-Log-Last-Seq') || '0', 10);
    const chunk = await lr.text();
    if(hdrSeq > lastSeq) lastSeq = hdrSeq;

    if(chunk.length > 0){
      const el = document.getElementById('log');
      const nearBottom = (el.scrollHeight - el.scrollTop - el.clientHeight) < 40;
      el.textContent += chunk;
      // Limitar tamaño en DOM para sesiones largas en el navegador
      if(el.textContent.length > 120000){
        el.textContent = el.textContent.slice(-90000);
      }
      if(document.getElementById('autoscroll').checked && nearBottom){
        el.scrollTop = el.scrollHeight;
      }
    }
  }catch(e){
    document.getElementById('bt').textContent = 'sin conexión HTTP';
    document.getElementById('bt').className = 'err';
  }
}

async function sendCmd(ev){
  ev.preventDefault();
  const id = document.getElementById('msgid').value.trim();
  const mode = document.getElementById('mode').value;
  const p = document.getElementById('payload').value;
  const param = (mode === 'hex') ? ('hex=' + encodeURIComponent(p))
                                 : ('payload=' + encodeURIComponent(p));
  const r = await fetch('/api/send?id=' + encodeURIComponent(id) + '&' + param);
  document.getElementById('msg').textContent = await r.text();
  refresh();
  return false;
}

async function sendRaw(ev){
  ev.preventDefault();
  const h = document.getElementById('rawhex').value;
  const r = await fetch('/api/raw?hex=' + encodeURIComponent(h));
  document.getElementById('msg').textContent = await r.text();
  refresh();
  return false;
}

refresh();
setInterval(refresh, 2000);
</script></body></html>)HTML";
