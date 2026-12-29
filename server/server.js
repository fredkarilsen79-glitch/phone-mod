// Chat-Server fuer HandyMod. Start: node server.js   (optional: PORT=8080 CODE=geheim)
const http = require('http');
const crypto = require('crypto');
const PORT = process.env.PORT || 8080;
const CODE = process.env.CODE || '';
const epoch = Date.now();
const users = new Map(); // name klein -> {name, token, seen, lastSend}
const messages = [];
const photos = new Map(); // id -> {from, to, data}
let nextId = 1;

const online = () => [...users.values()].filter(u => Date.now() - u.seen < 15000);
const byToken = t => [...users.values()].find(u => u.token === t);
const reply = (res, status, obj) => {
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' });
  res.end(JSON.stringify(obj));
};

http.createServer((req, res) => {
  let body = '';
  const max = req.url === '/photo' ? 700000 : 4096;
  req.on('data', c => { body += c; if (body.length > max) req.destroy(); });
  req.on('end', () => {
    let d = {};
    try { d = JSON.parse(body || '{}') || {}; } catch { return reply(res, 400, { error: 'kaputt' }); }
    if (req.method !== 'POST') return reply(res, 404, { error: 'unbekannt' });

    if (req.url === '/login') {
      if (CODE && d.code !== CODE) return reply(res, 403, { error: 'falscher Code' });
      const name = String(d.name || '');
      if (!/^\w{1,16}$/.test(name)) return reply(res, 400, { error: 'ungueltiger Name' });
      const old = users.get(name.toLowerCase());
      if (old && Date.now() - old.seen < 60000) return reply(res, 409, { error: 'Name ist schon online' });
      const u = { name, token: crypto.randomUUID(), seen: Date.now(), lastSend: 0, lastPhoto: 0 };
      users.set(name.toLowerCase(), u);
      return reply(res, 200, { token: u.token });
    }

    const u = byToken(d.token);
    if (!u) return reply(res, 401, { error: 'neu anmelden' });
    u.seen = Date.now();

    if (req.url === '/send') {
      const text = String(d.text || '').replace(/[\u0000-\u001f\u00a7]/g, '').trim().slice(0, 200);
      if (!text) return reply(res, 400, { error: 'leer' });
      if (Date.now() - u.lastSend < 700) return reply(res, 429, { error: 'zu schnell' });
      u.lastSend = Date.now();
      messages.push({ id: nextId++, from: u.name, to: String(d.to || ''), text });
      if (messages.length > 500) messages.shift();
      return reply(res, 200, { ok: true });
    }
    if (req.url === '/photo') {
      const png = Buffer.from(String(d.data || ''), 'base64');
      const ok = png.length > 24 && png.length <= 500000 && png.toString('hex', 0, 8) === '89504e470d0a1a0a'
        && png.readUInt32BE(16) <= 640 && png.readUInt32BE(20) <= 640;
      if (!ok) return reply(res, 400, { error: 'Foto ungueltig' });
      if (Date.now() - u.lastPhoto < 5000) return reply(res, 429, { error: 'Foto: kurz warten' });
      u.lastPhoto = Date.now();
      const id = nextId++;
      const to = String(d.to || '');
      photos.set(id, { from: u.name, to, data: png.toString('base64') });
      if (photos.size > 40) photos.delete(photos.keys().next().value);
      messages.push({ id, from: u.name, to, text: '[Foto ansehen]', photo: id });
      if (messages.length > 500) messages.shift();
      return reply(res, 200, { ok: true });
    }
    if (req.url === '/get') {
      const p = photos.get(Number(d.id));
      const me = u.name.toLowerCase();
      if (!p || (p.to && p.to.toLowerCase() !== me && p.from.toLowerCase() !== me))
        return reply(res, 404, { error: 'Foto nicht mehr da' });
      return reply(res, 200, { data: p.data });
    }
    if (req.url === '/poll') {
      const me = u.name.toLowerCase();
      const since = d.epoch === epoch ? Number(d.since) || 0 : 0;
      const list = messages.filter(m => m.id > since &&
        (!m.to || m.to.toLowerCase() === me || m.from.toLowerCase() === me));
      return reply(res, 200, { epoch, last: nextId - 1, messages: list, online: online().map(x => x.name) });
    }
    reply(res, 404, { error: 'unbekannt' });
  });
}).listen(PORT, () => console.log('HandyMod-Server auf Port ' + PORT));
