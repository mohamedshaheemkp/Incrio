// CLI helper to send commands to the running Incrio Figma Bridge server.
// Examples:
//   node design/logo-redesign/bridge-cli.js status
//   node design/logo-redesign/bridge-cli.js build all
//   node design/logo-redesign/bridge-cli.js inspect
//   node design/logo-redesign/bridge-cli.js snapshot
//   node design/logo-redesign/bridge-cli.js js "return figma.root.children.map(p => p.name)"
//   node design/logo-redesign/bridge-cli.js push path/to/spec.json

const http = require('http');
const fs = require('fs');

const HOST = 'localhost';
const PORT = 4182;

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

async function waitForResult(id, timeoutMs = 30000) {
  const start = Date.now();
  while (Date.now() - start < timeoutMs) {
    const res = await req('GET', `/result/${id}`);
    if (!res.pending) return res;
    await new Promise(r => setTimeout(r, 400));
  }
  throw new Error('Timed out waiting for Figma Desktop plugin to reply. Is the plugin open with Live Auto-Bridge ON?');
}

async function main() {
  const [, , cmd, arg] = process.argv;
  if (!cmd || cmd === 'status') {
    console.log(JSON.stringify(await req('GET', '/status'), null, 2));
    return;
  }

  let body;
  if (cmd === 'build') body = { type: 'build', target: arg || 'all' };
  else if (cmd === 'inspect') body = { type: 'inspect' };
  else if (cmd === 'selection') body = { type: 'inspect-selection' };
  else if (cmd === 'svg') body = { type: 'export-selection' };
  else if (cmd === 'snapshot') body = arg ? { type: 'snapshot', nodeName: arg } : { type: 'snapshot' };
  else if (cmd === 'js') body = { type: 'run-js', code: arg };
  else if (cmd === 'push') {
    const spec = JSON.parse(fs.readFileSync(arg, 'utf8'));
    body = { type: 'bridge-apply', concept: spec };
  } else {
    throw new Error(`Unknown command "${cmd}". Use: status | build | inspect | selection | svg | snapshot | js | push`);
  }

  const enq = await req('POST', '/enqueue', body);
  if (!enq.ok) throw new Error(enq.error || 'Enqueue failed');
  const result = await waitForResult(enq.id);
  console.log(JSON.stringify(result, null, 2));
}

main().catch(err => {
  console.error(err.message);
  process.exit(1);
});
