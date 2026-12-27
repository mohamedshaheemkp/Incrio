// Pushes the Incrio Widget Dot-Matrix Motion Storyboard into Figma Desktop
// via the local Incrio Figma Bridge (zero MCP, zero rate limits).
//
// Usage:
//   1. Start bridge: node design/logo-redesign/bridge-server.js
//   2. In Figma Desktop: Plugins -> Development -> Incrio Figma Bridge (Live Auto-Bridge ON)
//   3. Run: node design/widget-motion/push-to-figma.js

const http = require('http');

const HOST = 'localhost';
const PORT = 4182;

const FIGMA_SCRIPT = `
const FONTS = await resolveFonts();
const pageName = 'Widget Motion Storyboard';
let page = figma.root.children.find(p => p.name === pageName);
if (!page) {
  page = figma.createPage();
  page.name = pageName;
}
await figma.setCurrentPageAsync(page);
if (typeof page.loadAsync === 'function') {
  await page.loadAsync();
}

// Clean any prior board with the same name so re-running stays tidy
for (const old of page.children.filter(n => n.name === 'Incrio — Widget Dot-Matrix Motion Board')) {
  old.remove();
}

const COLS = 5, ROWS = 7, GAP = 2;
const DIGITS = {
  '0': [0b01110, 0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b01110],
  '1': [0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110],
  '2': [0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111],
  '3': [0b01110, 0b10001, 0b00001, 0b00110, 0b00001, 0b10001, 0b01110],
  '4': [0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010],
  '5': [0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110],
  '6': [0b01110, 0b10000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110],
  '7': [0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000],
  '8': [0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110],
  '9': [0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00001, 0b01110],
};

const PRESETS = {
  obsidian: { name: 'Obsidian', surface: '#111113', count: '#F5F5F7', label: '#9E9EA6', border: '#2A2A2F', done: '#34C759', crest: '#C8FBE3', isLight: false },
  pure_void: { name: 'Void', surface: '#000000', count: '#FFFFFF', label: '#8E8E96', border: '#232327', done: '#34C759', crest: '#C8FBE3', isLight: false },
  paper_ink: { name: 'Paper', surface: '#F5F5F7', count: '#0B0B0D', label: '#5A5A62', border: '#DCDCE2', done: '#16793B', crest: '#16793B', isLight: true },
  slate_mist: { name: 'Slate', surface: '#1C1E22', count: '#ECEEF2', label: '#9AA1AD', border: '#32363E', done: '#5CE07D', crest: '#C8FBE3', isLight: false },
};

function hex(h) {
  const n = parseInt(h.slice(1), 16);
  return { r: ((n >> 16) & 255) / 255, g: ((n >> 8) & 255) / 255, b: (n & 255) / 255 };
}
function mix(a, b, t) {
  t = Math.max(0, Math.min(1, t));
  return { r: a.r + (b.r - a.r) * t, g: a.g + (b.g - a.g) * t, b: a.b + (b.b - a.b) * t };
}
function easeOutCubic(x) { return 1 - Math.pow(1 - Math.max(0, Math.min(1, x)), 3); }
function isOn(ch, r, c) { return ((DIGITS[ch][r] >> (COLS - 1 - c)) & 1) === 1; }

function sampleDots(oldText, newText, t, opts) {
  const len = Math.max(oldText.length, newText.length);
  const a = oldText.padStart(len, '0');
  const b = newText.padStart(len, '0');
  const totalCols = len * COLS + (len - 1) * GAP;
  const stride = COLS + GAP;
  const socketAlpha = opts.sockets === 'always' ? (opts.isLight ? 0.11 : 0.10) : 0;

  const active = [];
  let minCol = totalCols, maxCol = 0;
  for (let d = 0; d < len; d++) {
    const chg = opts.scope === 'all' || a[d] !== b[d];
    active.push(chg);
    if (chg) {
      minCol = Math.min(minCol, d * stride);
      maxCol = Math.max(maxCol, d * stride + COLS - 1);
    }
  }
  if (minCol > maxCol) { minCol = 0; maxCol = totalCols - 1; }
  const spanCol = Math.max(1, maxCol - minCol);
  const midCol = (minCol + maxCol) / 2;
  const midRow = (ROWS - 1) / 2;
  const maxRad = Math.hypot(spanCol / 2 + 0.5, midRow) || 1;

  const dots = [];
  for (let d = 0; d < len; d++) {
    const isAct = active[d];
    const col0 = d * stride;
    for (let r = 0; r < ROWS; r++) {
      for (let c = 0; c < COLS; c++) {
        const absCol = col0 + c;
        const oOn = isOn(a[d], r, c);
        const nOn = isOn(b[d], r, c);
        let phase = 0;
        if (opts.wave === 'diagonal') phase = Math.max(0, Math.min(1, ((absCol - minCol) / spanCol) * 0.58 + (r / (ROWS - 1)) * 0.42));
        else if (opts.wave === 'rise') phase = 1 - r / (ROWS - 1);
        else phase = Math.min(1, Math.hypot(absCol - midCol, r - midRow) / maxRad);

        const s0 = phase * 0.42;
        const lt = t <= 0 ? 0 : t >= 1 ? 1 : easeOutCubic((t - s0) / 0.44);
        const cd = (t - (s0 + 0.14)) / 0.22;
        const crest = (t > 0 && t < 1 && isAct) ? Math.exp(-cd * cd * 2.2) : 0;

        let intensity = 0, glow = 0, wake = 0;
        if (!isAct || t <= 0) intensity = oOn ? 1 : 0;
        else if (t >= 1) intensity = nOn ? 1 : 0;
        else if (oOn && nOn) { intensity = 1; glow = crest * 0.55; }
        else if (!oOn && nOn) { intensity = lt; glow = crest * 0.95; }
        else if (oOn && !nOn) { intensity = 1 - lt; glow = crest * 0.35; }
        else { wake = crest * 0.45; }

        const alpha = Math.min(1, Math.max(socketAlpha, intensity * 0.98 + wake * 0.42));
        const rRatio = Math.min(0.92, intensity <= 0.01 && wake <= 0.01 ? 0.36 : 0.42 + 0.34 * intensity + 0.14 * wake + 0.12 * glow);
        const tint = Math.min(1, glow * (opts.isDone ? 1.0 : 0.72));
        dots.push({ col: absCol, row: r, alpha, rRatio, tint });
      }
    }
  }
  return { totalCols, rows: ROWS, dots };
}

function makeText(str, size, color, weight) {
  const t = figma.createText();
  const key = weight === 'Bold' ? 'bold' : weight === 'Semi Bold' ? 'semiBold' : weight === 'Medium' ? 'medium' : 'regular';
  t.fontName = FONTS[key] || FONTS.regular;
  t.characters = str;
  t.fontSize = size;
  t.fills = [{ type: 'SOLID', color: hex(color) }];
  return t;
}

function makeWidgetFrame(label, modeText, oldText, newText, t, opts, width, height) {
  const p = PRESETS[opts.preset];
  const card = figma.createFrame();
  card.name = label + ' (' + Math.round(t * 360) + 'ms)';
  card.resize(width, height);
  card.cornerRadius = 26;
  card.fills = [{ type: 'SOLID', color: hex(p.surface) }];
  card.strokes = [{ type: 'SOLID', color: hex(p.border) }];
  card.strokeWeight = 1;
  card.clipsContent = true;

  const lbl = makeText(label, 9, p.label, 'Medium');
  lbl.letterSpacing = { value: 12, unit: 'PERCENT' };
  lbl.x = Math.round((width - lbl.width) / 2);
  lbl.y = 18;
  card.appendChild(lbl);

  const cell = 7;
  const data = sampleDots(oldText, newText, t, { ...opts, isLight: p.isLight });
  const matW = data.totalCols * cell;
  const matH = data.rows * cell;
  const ox = (width - matW) / 2;
  const oy = (height - matH) / 2;
  const baseC = hex(p.count);
  const crestC = hex(opts.isDone ? p.done : p.crest);

  for (const d of data.dots) {
    if (d.alpha <= 0.005) continue;
    const e = figma.createEllipse();
    const dia = cell * d.rRatio;
    e.resize(dia, dia);
    e.x = ox + (d.col + 0.5) * cell - dia / 2;
    e.y = oy + (d.row + 0.5) * cell - dia / 2;
    e.fills = [{ type: 'SOLID', color: mix(baseC, crestC, d.tint), opacity: d.alpha }];
    card.appendChild(e);
  }

  const mode = makeText(modeText, 9, opts.isDone ? p.done : p.label, 'Medium');
  mode.letterSpacing = { value: 12, unit: 'PERCENT' };
  mode.x = Math.round((width - mode.width) / 2);
  mode.y = height - 28;
  card.appendChild(mode);
  return card;
}

const board = figma.createFrame();
board.name = 'Incrio — Widget Dot-Matrix Motion Board';
board.fills = [{ type: 'SOLID', color: hex('#050506') }];
board.layoutMode = 'VERTICAL';
board.primaryAxisSizingMode = 'AUTO';
board.counterAxisSizingMode = 'AUTO';
board.itemSpacing = 36;
board.paddingTop = 40;
board.paddingBottom = 40;
board.paddingLeft = 40;
board.paddingRight = 40;
board.cornerRadius = 28;

const h1 = makeText('Incrio. — Widget Dot-Matrix Motion Storyboard', 26, '#F5F5F7', 'Bold');
const sub = makeText('7 discrete frames over 360 ms via AppWidgetManager.partiallyUpdateAppWidget() · Always-on socket bed · Continuous radius + opacity falloff', 13, '#9E9EA6', 'Regular');
board.appendChild(h1);
board.appendChild(sub);

function addRow(title, desc, framesFn) {
  const sec = figma.createFrame();
  sec.name = title;
  sec.fills = [];
  sec.layoutMode = 'VERTICAL';
  sec.primaryAxisSizingMode = 'AUTO';
  sec.counterAxisSizingMode = 'AUTO';
  sec.itemSpacing = 14;
  sec.appendChild(makeText(title, 15, '#F5F5F7', 'Semi Bold'));
  sec.appendChild(makeText(desc, 12, '#8E8E96', 'Regular'));

  const row = figma.createFrame();
  row.fills = [];
  row.layoutMode = 'HORIZONTAL';
  row.primaryAxisSizingMode = 'AUTO';
  row.counterAxisSizingMode = 'AUTO';
  row.itemSpacing = 14;
  framesFn(row);
  sec.appendChild(row);
  board.appendChild(sec);
}

const names = ['Rest', 'F1', 'F2', 'F3', 'F4', 'F5', 'Settle'];
function makeStrip(row, oldText, newText, opts, modeLabel) {
  for (let i = 0; i < 7; i++) {
    const t = i / 6;
    const col = figma.createFrame();
    col.fills = [];
    col.layoutMode = 'VERTICAL';
    col.primaryAxisSizingMode = 'AUTO';
    col.counterAxisSizingMode = 'AUTO';
    col.itemSpacing = 8;
    const w = makeWidgetFrame('WORKOUT', opts.isDone ? 'DONE TODAY' : modeLabel, oldText, newText, t, opts, 176, 156);
    col.appendChild(w);
    col.appendChild(makeText(names[i] + ' · ' + Math.round(t * 360) + ' ms  (t=' + t.toFixed(2) + ')', 10, '#8E8E96', 'Regular'));
    row.appendChild(col);
  }
}

addRow(
  '01 · Standard +1 (024 → 025) — Diagonal Wave (Changed Digit Only)',
  'Only the ones digit sweeps top-left → bottom-right with soft ice-mint phosphor crest; 0 and 2 stay rock-steady.',
  row => makeStrip(row, '024', '025', { wave: 'diagonal', sockets: 'always', scope: 'changed', preset: 'obsidian', isDone: false }, 'FREQUENCY')
);

addRow(
  '02 · Carry Transition (029 → 030) — Two Digits Sweeping',
  'Diagonal wave extends smoothly across both changing digits while the leading 0 anchors the frame.',
  row => makeStrip(row, '029', '030', { wave: 'diagonal', sockets: 'always', scope: 'changed', preset: 'obsidian', isDone: false }, 'FREQUENCY')
);

addRow(
  '03 · Daily Completion (024 → 025) — Green Crest Accent',
  'Same timing and geometry, tinted with doneAccent (#34C759) on the wave crest as status flips to DONE TODAY.',
  row => makeStrip(row, '024', '025', { wave: 'diagonal', sockets: 'always', scope: 'changed', preset: 'obsidian', isDone: true }, 'DAILY')
);

addRow(
  '04 · Mid-Wave Comparison Across Presets (t = 0.50 · 180 ms)',
  'Exact standard palettes from WidgetThemePresets.kt: Obsidian, Void, Paper, Slate.',
  row => {
    for (const id of ['obsidian', 'pure_void', 'paper_ink', 'slate_mist']) {
      const col = figma.createFrame();
      col.fills = []; col.layoutMode = 'VERTICAL';
      col.primaryAxisSizingMode = 'AUTO'; col.counterAxisSizingMode = 'AUTO'; col.itemSpacing = 8;
      col.appendChild(makeWidgetFrame('WORKOUT', 'FREQUENCY', '024', '025', 0.5, { wave: 'diagonal', sockets: 'always', scope: 'changed', preset: id, isDone: false }, 176, 156));
      col.appendChild(makeText(PRESETS[id].name + ' · mid-wave', 10, '#8E8E96', 'Regular'));
      row.appendChild(col);
    }
  }
);

addRow(
  '05 · Wave Direction Comparison (t = 0.50 · 180 ms)',
  'Compare Diagonal (closest to reference video), Bottom-to-Top Rise, and Radial Ripple.',
  row => {
    for (const [w, lbl] of [['diagonal', 'Diagonal sweep'], ['rise', 'Bottom-to-top rise'], ['radial', 'Radial ripple']]) {
      const col = figma.createFrame();
      col.fills = []; col.layoutMode = 'VERTICAL';
      col.primaryAxisSizingMode = 'AUTO'; col.counterAxisSizingMode = 'AUTO'; col.itemSpacing = 8;
      col.appendChild(makeWidgetFrame('WORKOUT', 'FREQUENCY', '024', '025', 0.5, { wave: w, sockets: 'always', scope: 'changed', preset: 'obsidian', isDone: false }, 176, 156));
      col.appendChild(makeText(lbl, 10, '#8E8E96', 'Regular'));
      row.appendChild(col);
    }
  }
);

page.appendChild(board);
figma.viewport.scrollAndZoomIntoView([board]);
return { page: page.name, boardId: board.id, children: board.children.length };
`;

function req(method, path, body) {
  return new Promise((resolve, reject) => {
    const payload = body ? JSON.stringify(body) : null;
    const r = http.request({
      host: HOST, port: PORT, path, method,
      headers: payload ? { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(payload) } : {}
    }, res => {
      const chunks = [];
      res.on('data', c => chunks.push(c));
      res.on('end', () => {
        try { resolve(JSON.parse(Buffer.concat(chunks).toString('utf8'))); }
        catch (err) { reject(err); }
      });
    });
    r.on('error', reject);
    if (payload) r.write(payload);
    r.end();
  });
}

async function waitForResult(id, timeoutMs = 90000) {
  const start = Date.now();
  while (Date.now() - start < timeoutMs) {
    const res = await req('GET', `/result/${id}`);
    if (!res.pending) return res;
    await new Promise(r => setTimeout(r, 400));
  }
  throw new Error('Timed out waiting for Figma Desktop plugin. Open Figma -> Plugins -> Development -> Incrio Figma Bridge (Live Auto-Bridge ON).');
}

async function main() {
  let status;
  try {
    status = await req('GET', '/status');
  } catch (_) {
    console.error('Bridge server is not running at http://localhost:4182.');
    console.error('Start it first:  node design/logo-redesign/bridge-server.js');
    process.exit(1);
  }
  if (!status.pluginConnected) {
    console.warn('Bridge server is running, waiting for Figma Desktop plugin (Live Auto-Bridge ON)...');
  }
  const enq = await req('POST', '/enqueue', { type: 'run-js', code: FIGMA_SCRIPT });
  if (!enq.ok) throw new Error(enq.error || 'Enqueue failed');
  const res = await waitForResult(enq.id);
  console.log(JSON.stringify(res, null, 2));
}

main().catch(err => {
  console.error(err.message);
  process.exit(1);
});
