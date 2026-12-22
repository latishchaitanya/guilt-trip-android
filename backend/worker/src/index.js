// Guilt Trip push worker (Cloudflare Workers, free plan).
//
// The app never sends pushes itself. It calls this worker, which:
//   1. checks the caller's Firebase sign-in (ID token),
//   2. checks they really are friends,
//   3. limits how often (nudges and goal alerts),
//   4. asks Firebase Cloud Messaging to deliver a small data message.
// The receiving phone turns it into a roast in its own language and tone.
//
// Secret: FIREBASE_SERVICE_ACCOUNT (the service account JSON), set by GitHub Actions.

const PROJECT = 'guilt-trip-927c4';
const NUDGES_PER_FRIEND_PER_DAY = 5;
const NUDGES_PER_DAY = 40;
const GOAL_ALERTS_PER_DAY = 1;

export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    if (req.method === 'GET' && url.pathname === '/') {
      return json(200, { ok: true, service: 'guilt-trip-push' });
    }
    if (req.method !== 'POST') return json(405, { message: 'POST only.' });
    try {
      const uid = await verifyIdToken(req.headers.get('Authorization'));
      if (!uid) return json(401, { message: 'Sign in again: turn Friends off and on.' });
      const body = await req.json().catch(() => ({}));
      const g = await google(env);
      if (url.pathname === '/nudge') return await nudge(g, uid, body.to);
      if (url.pathname === '/goal') return await goal(g, uid);
      return json(404, { message: 'Unknown action.' });
    } catch (e) {
      console.log('error', e && e.stack || e);
      return json(500, { message: "Couldn't send it. Try again in a bit." });
    }
  },
};

// ---------------------------------------------------------------- actions

async function nudge(g, from, to) {
  if (typeof to !== 'string' || !/^[A-Za-z0-9]{10,128}$/.test(to) || to === from) {
    return json(400, { message: 'Nudge who?' });
  }
  if (!(await exists(g, `users/${to}/friends/${from}`))) return json(403, { message: "You're not friends any more." });
  const day = today();
  if (!(await allow(g, `nudge_${from}_${to}_${day}`, NUDGES_PER_FRIEND_PER_DAY)))
    return json(429, { message: `That's ${NUDGES_PER_FRIEND_PER_DAY} nudges today. Let them scroll in peace.` });
  if (!(await allow(g, `nudges_${from}_${day}`, NUDGES_PER_DAY)))
    return json(429, { message: "That's enough nudging for today." });
  const nick = await nickOf(g, from);
  const r = await push(g, to, { type: 'nudge', from: nick });
  return json(200, { sent: r === true ? 1 : 0, reason: r === true ? undefined : r,
    message: r === true ? 'Sent.' : "They'll see it when they open the app." });
}

async function goal(g, from) {
  if (!(await allow(g, `goal_${from}_${today()}`, GOAL_ALERTS_PER_DAY))) return json(200, { sent: 0, message: 'Already told them today.' });
  const nick = await nickOf(g, from);
  const friends = await list(g, `users/${from}/friends`);
  let sent = 0;
  // 3 calls per friend; the free plan allows 50 per request, so alert the first 14.
  for (const fid of friends.slice(0, 14)) {
    // Only real friendships (both sides) get alerts.
    if (!(await exists(g, `users/${fid}/friends/${from}`))) continue;
    if ((await push(g, fid, { type: 'goal', from: nick })) === true) sent++;
  }
  return json(200, { sent, message: 'Sent.' });
}

// ---------------------------------------------------------------- FCM

/** true when delivered to Google, otherwise a short reason ("no-token", "INVALID_ARGUMENT", …). */
async function push(g, uid, data) {
  const doc = await get(g, `users/${uid}/private/push`);
  const token = doc && doc.fields && doc.fields.token && doc.fields.token.stringValue;
  if (!token) return 'no-token';
  const r = await fetch(`https://fcm.googleapis.com/v1/projects/${PROJECT}/messages:send`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${g.token}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ message: { token, data, android: { priority: 'high', ttl: '3600s' } } }),
  });
  if (r.ok) return true;
  const err = await r.text();
  console.log('fcm', r.status, err.slice(0, 300));
  // A dead token (app uninstalled): forget it.
  if (r.status === 404 || err.includes('UNREGISTERED')) await del(g, `users/${uid}/private/push`);
  const m = err.match(/"status":\s*"([A-Z_]+)"/);
  return m ? m[1] : `http-${r.status}`;
}

// ---------------------------------------------------------------- Firestore (REST, as the service account)

const DOCS = `https://firestore.googleapis.com/v1/projects/${PROJECT}/databases/(default)/documents`;

async function get(g, path) {
  const r = await fetch(`${DOCS}/${path}`, { headers: { Authorization: `Bearer ${g.token}` } });
  if (r.status === 404) return null;
  if (!r.ok) throw new Error(`get ${path}: ${r.status} ${(await r.text()).slice(0, 200)}`);
  return r.json();
}

async function exists(g, path) { return (await get(g, path)) !== null; }

async function del(g, path) {
  await fetch(`${DOCS}/${path}`, { method: 'DELETE', headers: { Authorization: `Bearer ${g.token}` } });
}

async function list(g, path) {
  const ids = [];
  let page = '';
  for (let i = 0; i < 5; i++) {
    const r = await fetch(`${DOCS}/${path}?pageSize=100&mask.fieldPaths=since${page ? `&pageToken=${page}` : ''}`,
      { headers: { Authorization: `Bearer ${g.token}` } });
    if (!r.ok) throw new Error(`list ${path}: ${r.status}`);
    const d = await r.json();
    for (const doc of d.documents || []) ids.push(doc.name.split('/').pop());
    if (!d.nextPageToken) break;
    page = encodeURIComponent(d.nextPageToken);
  }
  return ids;
}

async function nickOf(g, uid) {
  const d = await get(g, `users/${uid}`);
  const n = d && d.fields && d.fields.nick && d.fields.nick.stringValue;
  return (n || 'A friend').slice(0, 20);
}

/** Counts one use of `key` today; false once `max` is reached. Counters live in limits/ (closed to apps). */
async function allow(g, key, max) {
  const path = `limits/${key}`;
  const d = await get(g, path);
  const n = d && d.fields && d.fields.n ? Number(d.fields.n.integerValue) : 0;
  if (n >= max) return false;
  const r = await fetch(`${DOCS}/${path}`, {
    method: 'PATCH',
    headers: { Authorization: `Bearer ${g.token}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ fields: { n: { integerValue: String(n + 1) }, day: { stringValue: today() } } }),
  });
  if (!r.ok) throw new Error(`limit ${key}: ${r.status}`);
  return true;
}

// ---------------------------------------------------------------- Google access token (service account)

let cached = null; // { token, exp }

async function google(env) {
  const now = Math.floor(Date.now() / 1000);
  if (cached && cached.exp - 120 > now) return cached;
  const sa = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT);
  const header = { alg: 'RS256', typ: 'JWT' };
  const claims = {
    iss: sa.client_email,
    scope: 'https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/firebase.messaging',
    aud: 'https://oauth2.googleapis.com/token',
    iat: now,
    exp: now + 3600,
  };
  const unsigned = `${b64url(JSON.stringify(header))}.${b64url(JSON.stringify(claims))}`;
  const key = await crypto.subtle.importKey('pkcs8', pemToDer(sa.private_key),
    { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['sign']);
  const sig = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', key, new TextEncoder().encode(unsigned));
  const jwt = `${unsigned}.${b64url(sig)}`;
  const r = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: `grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=${jwt}`,
  });
  if (!r.ok) throw new Error(`token: ${r.status} ${(await r.text()).slice(0, 200)}`);
  const t = await r.json();
  cached = { token: t.access_token, exp: now + (t.expires_in || 3600) };
  return cached;
}

// ---------------------------------------------------------------- Firebase ID token check

let keys = null; // { exp, byKid }

async function verifyIdToken(auth) {
  if (!auth || !auth.startsWith('Bearer ')) return null;
  const parts = auth.slice(7).trim().split('.');
  if (parts.length !== 3) return null;
  let header, claims;
  try {
    header = JSON.parse(new TextDecoder().decode(unb64url(parts[0])));
    claims = JSON.parse(new TextDecoder().decode(unb64url(parts[1])));
  } catch { return null; }
  if (header.alg !== 'RS256' || !header.kid) return null;
  const now = Math.floor(Date.now() / 1000);
  if (claims.aud !== PROJECT || claims.iss !== `https://securetoken.google.com/${PROJECT}`) return null;
  if (!claims.sub || typeof claims.sub !== 'string' || claims.exp < now - 60 || claims.iat > now + 300) return null;
  const jwk = await keyFor(header.kid);
  if (!jwk) return null;
  const key = await crypto.subtle.importKey('jwk', jwk, { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['verify']);
  const ok = await crypto.subtle.verify('RSASSA-PKCS1-v1_5', key, unb64url(parts[2]),
    new TextEncoder().encode(`${parts[0]}.${parts[1]}`));
  return ok ? claims.sub : null;
}

async function keyFor(kid) {
  const now = Date.now();
  if (!keys || keys.exp < now || !keys.byKid[kid]) {
    const r = await fetch('https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com');
    if (!r.ok) return null;
    const d = await r.json();
    const byKid = {};
    for (const k of d.keys || []) byKid[k.kid] = { kty: k.kty, n: k.n, e: k.e, alg: 'RS256', ext: true };
    keys = { exp: now + 3_600_000, byKid };
  }
  return keys.byKid[kid] || null;
}

// ---------------------------------------------------------------- helpers

function today() { return new Date(Date.now() + 5.5 * 3_600_000).toISOString().slice(0, 10); } // India time

function json(status, body) {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

function b64url(data) {
  const bytes = typeof data === 'string' ? new TextEncoder().encode(data) : new Uint8Array(data);
  let s = '';
  for (const b of bytes) s += String.fromCharCode(b);
  return btoa(s).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function unb64url(s) {
  const p = s.replace(/-/g, '+').replace(/_/g, '/') + '==='.slice((s.length + 3) % 4);
  const bin = atob(p);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function pemToDer(pem) {
  const b = pem.replace(/-----[^-]+-----/g, '').replace(/\s+/g, '');
  const bin = atob(b);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out.buffer;
}
