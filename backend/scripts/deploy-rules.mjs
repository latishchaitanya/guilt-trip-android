// Publishes firestore.rules with the Firebase Admin SDK.
// Uses the service account in GOOGLE_APPLICATION_CREDENTIALS (the FIREBASE_SERVICE_ACCOUNT secret).
import { readFileSync } from 'fs';
import { initializeApp, applicationDefault } from 'firebase-admin/app';
import { getSecurityRules } from 'firebase-admin/security-rules';

const source = readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8');
initializeApp({ credential: applicationDefault(), projectId: 'guilt-trip-927c4' });
const rules = getSecurityRules();
const ruleset = await rules.releaseFirestoreRulesetFromSource(source);
console.log(`Released Firestore rules: ${ruleset.name} (${ruleset.createTime})`);
