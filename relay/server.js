// ranuL relay: keeps the latest loadout of every ranuL user for a few seconds. No dependencies, Node 14+.
const http = require('http');
const users = new Map(); // uuid -> {state, at}
const TTL = 20000;
const UUID = /^[0-9a-f-]{32,36}$/i;

setInterval(() => { const now = Date.now(); for (const [k, v] of users) if (now - v.at > TTL) users.delete(k); }, 5000);

function clean(b) {
  return {
    cosmetics: (Array.isArray(b.cosmetics) ? b.cosmetics : []).slice(0, 12).map(s => String(s).slice(0, 24)),
    cape: String(b.cape || '').slice(0, 120),
    bandana: String(b.bandana || '').slice(0, 120),
    nametag: !!b.nametag,
    color: (b.color | 0) & 0xFFFFFF,
    emote: b.emote | 0,
    age: Math.max(0, Math.min(100000, +b.age || 0)),
  };
}

http.createServer((req, res) => {
  if (req.method === 'GET') { res.end('ranuL relay: ' + users.size + ' online'); return; }
  if (req.method !== 'POST' || req.url !== '/sync') { res.writeHead(404); res.end(); return; }
  let body = '';
  req.on('data', d => { body += d; if (body.length > 20000) req.destroy(); });
  req.on('end', () => {
    try {
      const b = JSON.parse(body);
      if (!UUID.test(b.uuid || '')) { res.writeHead(400); res.end(); return; }
      users.set(b.uuid.toLowerCase(), { state: clean(b), at: Date.now() });
      const out = {};
      for (const id of (Array.isArray(b.ids) ? b.ids : []).slice(0, 200)) {
        const u = users.get(String(id).toLowerCase());
        if (u) out[id] = u.state;
      }
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ players: out }));
    } catch (e) { res.writeHead(400); res.end(); }
  });
}).listen(process.env.PORT || 3000);
