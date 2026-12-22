import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { readFileSync } from 'fs';
import { doc, setDoc, getDoc, getDocs, collection, writeBatch, deleteDoc, updateDoc, query, where, documentId } from 'firebase/firestore';

const env = await initializeTestEnvironment({
  projectId: 'guilt-trip-927c4',
  firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 },
});
const db = (u) => env.authenticatedContext(u).firestore();
const anon = env.unauthenticatedContext().firestore();
const A = db('alice'), B = db('bob'), M = db('mallory');
let pass = 0, fail = 0;
async function t(name, p) { try { await p; pass++; } catch (e) { fail++; console.log('FAIL', name, e.message.split('\n')[0]); } }
async function join(f, uid, code, nick) {
  const b = writeBatch(f);
  b.set(doc(f, 'codes', code), { uid });
  b.set(doc(f, 'users', uid), { nick, code, lang: 0, created: 1, updated: 1 });
  return b.commit();
}
await t('alice joins', assertSucceeds(join(A, 'alice', 'ALICE2', 'Alice')));
await t('bob joins', assertSucceeds(join(B, 'bob', 'BOBBY3', 'Bob')));
await t('mallory joins', assertSucceeds(join(M, 'mallory', 'MALL77', 'Mal')));
await t('cannot steal a taken code', assertFails(setDoc(doc(M, 'codes', 'ALICE2'), { uid: 'mallory' })));
await t('bad code format', assertFails(setDoc(doc(M, 'codes', 'abc'), { uid: 'mallory' })));
await t('code for someone else', assertFails(setDoc(doc(M, 'codes', 'ZZZZZ2'), { uid: 'alice' })));
await t('profile with others code', assertFails(setDoc(doc(M, 'users', 'mallory'), { nick: 'x', code: 'ALICE2', created: 1, updated: 1 })));
await t('profile extra field', assertFails(setDoc(doc(M, 'users', 'mallory'), { nick: 'x', code: 'MALL77', apps: 'insta' })));
await t('nick too long', assertFails(setDoc(doc(M, 'users', 'mallory'), { nick: 'x'.repeat(21), code: 'MALL77' })));
await t('write other profile', assertFails(setDoc(doc(M, 'users', 'alice'), { nick: 'hacked', code: 'MALL77' })));
await t('signed out read', assertFails(getDoc(doc(anon, 'users', 'alice'))));
await t('stranger reads profile', assertFails(getDoc(doc(M, 'users', 'alice'))));
await t('list users', assertFails(getDocs(collection(M, 'users'))));
await t('list codes', assertFails(getDocs(collection(M, 'codes'))));
await t('look up a code', assertSucceeds(getDoc(doc(B, 'codes', 'ALICE2'))));
// Mallory tries to befriend Alice with a wrong code
async function befriend(f, me, them, code) {
  const b = writeBatch(f);
  b.set(doc(f, 'users', me, 'friends', them), { code, since: 1 });
  b.set(doc(f, 'users', them, 'friends', me), { code, since: 1 });
  return b.commit();
}
await t('befriend with wrong code', assertFails(befriend(M, 'mallory', 'alice', 'MALL77')));
await t('befriend with made-up code', assertFails(befriend(M, 'mallory', 'alice', 'QQQQQQ')));
await t('add self only into other list', assertFails(setDoc(doc(M, 'users', 'alice', 'friends', 'bob'), { code: 'ALICE2', since: 1 })));
await t('bob befriends alice with her code', assertSucceeds(befriend(B, 'bob', 'alice', 'ALICE2')));
await t('bob reads alice', assertSucceeds(getDoc(doc(B, 'users', 'alice'))));
await t('alice reads bob', assertSucceeds(getDoc(doc(A, 'users', 'bob'))));
await t('alice lists her friends', assertSucceeds(getDocs(collection(A, 'users', 'alice', 'friends'))));
await t('mallory lists alice friends', assertFails(getDocs(collection(M, 'users', 'alice', 'friends'))));
await t('friend doc cannot be edited', assertFails(updateDoc(doc(B, 'users', 'bob', 'friends', 'alice'), { since: 5 })));
// days
const day = { total: 3600000, unlocks: 40, tier: 2, goal: 7200000, streak: 3, updated: 1 };
await t('alice writes her day', assertSucceeds(setDoc(doc(A, 'users', 'alice', 'days', '2026-12-22'), day)));
await t('bad day id', assertFails(setDoc(doc(A, 'users', 'alice', 'days', 'today'), day)));
await t('app names refused', assertFails(setDoc(doc(A, 'users', 'alice', 'days', '2026-12-23'), { ...day, apps: 'insta' })));
await t('negative total', assertFails(setDoc(doc(A, 'users', 'alice', 'days', '2026-12-23'), { ...day, total: -5 })));
await t('bob reads alice day', assertSucceeds(getDoc(doc(B, 'users', 'alice', 'days', '2026-12-22'))));
await t('bob lists alice days', assertSucceeds(getDocs(collection(B, 'users', 'alice', 'days'))));
await t('mallory reads alice day', assertFails(getDoc(doc(M, 'users', 'alice', 'days', '2026-12-22'))));
await t('bob writes alice day', assertFails(setDoc(doc(B, 'users', 'alice', 'days', '2026-12-22'), day)));
// unfriend
await t('alice removes bob (both sides)', assertSucceeds((async () => { const b = writeBatch(A); b.delete(doc(A, 'users', 'alice', 'friends', 'bob')); b.delete(doc(A, 'users', 'bob', 'friends', 'alice')); await b.commit(); })()));
await t('bob no longer reads alice', assertFails(getDoc(doc(B, 'users', 'alice'))));
await t('bob no longer reads alice day', assertFails(getDoc(doc(B, 'users', 'alice', 'days', '2026-12-22'))));
await t('mallory cannot delete bob friend', assertFails(deleteDoc(doc(M, 'users', 'bob', 'friends', 'alice'))));
// change code
await t('alice changes code', assertSucceeds((async () => { const b = writeBatch(A); b.set(doc(A, 'codes', 'NEWAL5'), { uid: 'alice' }); b.update(doc(A, 'users', 'alice'), { code: 'NEWAL5', updated: 2 }); b.delete(doc(A, 'codes', 'ALICE2')); await b.commit(); })()));
await t('old code is gone', assertSucceeds((async () => { const s = await getDoc(doc(B, 'codes', 'ALICE2')); if (s.exists()) throw new Error('still there'); })()));
await t('old code no longer works', assertFails(befriend(B, 'bob', 'alice', 'ALICE2')));
await t('new code works', assertSucceeds(befriend(B, 'bob', 'alice', 'NEWAL5')));
// delete account
await t('mallory cannot delete alice code', assertFails(deleteDoc(doc(M, 'codes', 'NEWAL5'))));
await t('alice deletes everything', assertSucceeds((async () => {
  const b = writeBatch(A);
  b.delete(doc(A, 'users', 'alice', 'days', '2026-12-22'));
  b.delete(doc(A, 'users', 'alice', 'friends', 'bob'));
  b.delete(doc(A, 'users', 'bob', 'friends', 'alice'));
  b.delete(doc(A, 'codes', 'NEWAL5'));
  b.delete(doc(A, 'users', 'alice'));
  await b.commit(); })()));

// ---- v0.7b: friends list each other's days (leaderboard) ----
const C = db('carol');
await t('carol joins', assertSucceeds(join(C, 'carol', 'CAROL4', 'Carol')));
await t('bob befriends carol', assertSucceeds(befriend(B, 'bob', 'carol', 'CAROL4')));
await t('carol writes days', assertSucceeds((async () => { for (const d of ['2026-12-20', '2026-12-21', '2026-12-22']) await setDoc(doc(C, 'users', 'carol', 'days', d), day); })()));
await t('bob queries carol week', assertSucceeds(getDocs(query(collection(B, 'users', 'carol', 'days'), where(documentId(), '>=', '2026-12-16')))));
await t('mallory queries carol week', assertFails(getDocs(query(collection(M, 'users', 'carol', 'days'), where(documentId(), '>=', '2026-12-16')))));

// ---- v0.7c: push token is private ----
await t('carol saves push token', assertSucceeds(setDoc(doc(C, 'users', 'carol', 'private', 'push'), { token: 'tok123', updated: 1 })));
await t('friend cannot read token', assertFails(getDoc(doc(B, 'users', 'carol', 'private', 'push'))));
await t('cannot write other token', assertFails(setDoc(doc(B, 'users', 'carol', 'private', 'push'), { token: 'evil', updated: 1 })));
await t('only the push doc', assertFails(setDoc(doc(C, 'users', 'carol', 'private', 'other'), { token: 'x', updated: 1 })));
await t('token extra fields refused', assertFails(setDoc(doc(C, 'users', 'carol', 'private', 'push'), { token: 'x', updated: 1, apps: 'insta' })));
await t('rate-limit docs closed', assertFails(setDoc(doc(C, 'nudges', 'x'), { n: 1 })));

// ---- v0.7d: dinner challenges ----
const ch = { host: 'carol', hostNick: 'Carol', stake: 'Pays the bill', minutes: 60, status: 'lobby', created: 1 };
await t('host creates challenge', assertSucceeds(setDoc(doc(C, 'challenges', 'DIN234'), ch)));
await t('bad challenge id', assertFails(setDoc(doc(C, 'challenges', 'din'), ch)));
await t('challenge for someone else', assertFails(setDoc(doc(M, 'challenges', 'DIN999'), { ...ch, host: 'carol' })));
await t('cannot take over a challenge', assertFails(setDoc(doc(M, 'challenges', 'DIN234'), { ...ch, host: 'mallory' })));
await t('too long', assertFails(setDoc(doc(C, 'challenges', 'DIN235'), { ...ch, minutes: 999 })));
await t('anyone signed in can see it', assertSucceeds(getDoc(doc(M, 'challenges', 'DIN234'))));
await t('cannot list challenges', assertFails(getDocs(collection(M, 'challenges'))));
await t('carol joins her own', assertSucceeds(setDoc(doc(C, 'challenges', 'DIN234', 'players', 'carol'), { nick: 'Carol', joined: 1 })));
await t('bob joins', assertSucceeds(setDoc(doc(B, 'challenges', 'DIN234', 'players', 'bob'), { nick: 'Bob', joined: 2 })));
await t('cannot join as someone else', assertFails(setDoc(doc(M, 'challenges', 'DIN234', 'players', 'alice'), { nick: 'Al', joined: 2 })));
await t('outsider cannot see players', assertFails(getDocs(collection(M, 'challenges', 'DIN234', 'players'))));
await t('players see players', assertSucceeds(getDocs(collection(B, 'challenges', 'DIN234', 'players'))));
await t('non-host cannot start', assertFails(updateDoc(doc(B, 'challenges', 'DIN234'), { status: 'live', startAt: 10, endAt: 20 })));
await t('host starts', assertSucceeds(updateDoc(doc(C, 'challenges', 'DIN234'), { status: 'live', startAt: 10, endAt: 3600010 })));
await t('cannot change the stake', assertFails(updateDoc(doc(C, 'challenges', 'DIN234'), { stake: 'nothing' })));
await t('late join refused', assertFails(setDoc(doc(M, 'challenges', 'DIN234', 'players', 'mallory'), { nick: 'Mal', joined: 3 })));
await t('bob records his unlock', assertSucceeds(updateDoc(doc(B, 'challenges', 'DIN234', 'players', 'bob'), { lostAt: 500000 })));
await t('bob cannot undo it', assertFails(updateDoc(doc(B, 'challenges', 'DIN234', 'players', 'bob'), { lostAt: 9999999 })));
await t('bob cannot mark carol', assertFails(updateDoc(doc(B, 'challenges', 'DIN234', 'players', 'carol'), { lostAt: 1 })));
await t('outsider cannot end it', assertFails(updateDoc(doc(M, 'challenges', 'DIN234'), { status: 'ended', endedAt: 1 })));
await t('a player ends it (bill is here)', assertSucceeds(updateDoc(doc(B, 'challenges', 'DIN234'), { status: 'ended', endedAt: 900000 })));
await t('bob leaves', assertSucceeds(deleteDoc(doc(B, 'challenges', 'DIN234', 'players', 'bob'))));
await t('other paths closed', assertFails(setDoc(doc(A, 'stuff', 'x'), { a: 1 })));
console.log(`rules tests: ${pass} passed, ${fail} failed`);
await env.cleanup();
process.exit(fail ? 1 : 0);
