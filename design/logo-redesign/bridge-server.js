// Zero-dependency local HTTP bridge for Incrio Figma Bridge.
// Binds strictly to 127.0.0.1:4182 (no external network access).
// Usage: node design/logo-redesign/bridge-server.js

const http = require('http');
const fs = require('fs');
const path = require('path');

const HOST = 'localhost';
const PORT = 4182;
const BRIDGE_DIR = path.join(__dirname, '.bridge');
const QUEUE_FILE = path.join(BRIDGE_DIR, 'queue.json');
const RESULTS_DIR = path.join(BRIDGE_DIR, 'results');
const SNAP_DIR = path.join(BRIDGE_DIR, 'snapshots');

fs.mkdirSync(RESULTS_DIR, { recursive: true });
fs.mkdirSync(SNAP_DIR, { recursive: true });

let queue = [];
let lastPollAt = 0;

if (fs.existsSync(QUEUE_FILE)) {
  try { queue = JSON.parse(fs.readFileSync(QUEUE_FILE, 'utf8')); } catch (_) { queue = []; }
}

function saveQueue() {
  fs.writeFileSync(QUEUE_FILE, JSON.stringify(queue, null, 2), 'utf8');
}

function sendJson(res, code, data) {
  res.writeHead(code, {
    'Content-Type': 'application/json',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type'
  });
  res.end(JSON.stringify(data));
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    req.on('data', c => chunks.push(c));
    req.on('end', () => {
      try {
        const raw = Buffer.concat(chunks).toString('utf8');
        resolve(raw ? JSON.parse(raw) : {});
      } catch (err) { reject(err); }
    });
    req.on('error', reject);
  });
}

function safeName(name) {
  return String(name || 'snapshot').replace(/[^a-z0-9-_]+/gi, '-').toLowerCase().slice(0, 60);
}

const server = http.createServer(async (req, res) => {
  if (req.method === 'OPTIONS') {
    res.writeHead(204, {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
      'Access-Control-Allow-Headers': 'Content-Type'
    });
    return res.end();
  }

  const url = req.url.split('?')[0];

  try {
    if (req.method === 'GET' && url === '/status') {
      const online = (Date.now() - lastPollAt) < 4500;
      return sendJson(res, 200, { ok: true, pluginConnected: online, lastPollAt, queueLength: queue.length });
    }

    if (req.method === 'GET' && url === '/poll') {
      lastPollAt = Date.now();
      if (!queue.length) return sendJson(res, 200, {});
      const cmd = queue.shift();
      saveQueue();
      console.log(`[→ plugin] ${cmd.id} (${cmd.type})`);
      return sendJson(res, 200, cmd);
    }

    if (req.method === 'POST' && url === '/enqueue') {
      const body = await readBody(req);
      if (!body.type) return sendJson(res, 400, { ok: false, error: 'Missing "type"' });
      const id = body.id || 'cmd-' + Date.now() + '-' + Math.random().toString(36).slice(2, 6);
      const cmd = Object.assign({}, body, { id });
      queue.push(cmd);
      saveQueue();
      console.log(`[+ queue]  ${id} (${cmd.type})`);
      return sendJson(res, 200, { ok: true, id, queueLength: queue.length });
    }

    if (req.method === 'POST' && url === '/result') {
      const body = await readBody(req);
      if (!body.id) return sendJson(res, 400, { ok: false, error: 'Missing "id"' });

      const data = body.data || {};
      const out = Object.assign({}, data);

      if (data.pngBase64) {
        const fname = `${Date.now()}-${safeName(data.name)}.png`;
        const full = path.join(SNAP_DIR, fname);
        fs.writeFileSync(full, Buffer.from(data.pngBase64, 'base64'));
        out.savedPng = full;
        delete out.pngBase64;
        console.log(`[✓ snap]   saved ${full}`);
      }
      if (data.svg) {
        const fname = `${Date.now()}-${safeName(data.name)}.svg`;
        const full = path.join(SNAP_DIR, fname);
        fs.writeFileSync(full, data.svg, 'utf8');
        out.savedSvg = full;
        console.log(`[✓ svg]    saved ${full}`);
      }

      fs.writeFileSync(
        path.join(RESULTS_DIR, `${body.id}.json`),
        JSON.stringify({ id: body.id, ok: body.ok !== false, data: out, receivedAt: Date.now() }, null, 2),
        'utf8'
      );
      console.log(`[← plugin] ${body.id} ${body.ok !== false ? 'OK' : 'ERR'} — ${out.message || ''}`);
      return sendJson(res, 200, { ok: true });
    }

    if (req.method === 'GET' && url.startsWith('/result/')) {
      const id = path.basename(url.slice('/result/'.length));
      const file = path.join(RESULTS_DIR, `${id}.json`);
      if (!fs.existsSync(file)) return sendJson(res, 200, { pending: true });
      return sendJson(res, 200, JSON.parse(fs.readFileSync(file, 'utf8')));
    }

    sendJson(res, 404, { ok: false, error: 'Not found' });
  } catch (err) {
    sendJson(res, 500, { ok: false, error: err.message });
  }
});

server.listen(PORT, HOST, () => {
  console.log(`Incrio Figma Bridge Server running at http://${HOST}:${PORT}`);
  console.log(`Open Figma Desktop → Plugins → Development → Incrio Figma Bridge (Live Auto-Bridge ON).`);
  console.log(`Snapshots saved to: ${SNAP_DIR}`);
});
