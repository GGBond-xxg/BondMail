import assert from "node:assert/strict";
import { generateKeyPairSync, createHash } from "node:crypto";
import { readFileSync, readdirSync } from "node:fs";
import { DatabaseSync } from "node:sqlite";
import { test } from "node:test";

// Real SQLite executes all production queries; only D1's transport and Google are stubbed.
const privateKey = generateKeyPairSync("rsa", { modulusLength: 2048 }).privateKey
  .export({ type: "pkcs8", format: "pem" });
const NOW = 1_800_000_060; // Minute 1: ordinary ticks should not run cleanup.
const hash = (value) => createHash("sha256").update(value).digest("hex");
let moduleId = 0;

async function fixture(t) {
  const worker = (await import(`../src/index.js?test=${moduleId++}`)).default;
  const sqlite = new DatabaseSync(":memory:");
  for (const file of readdirSync(new URL("../migrations/", import.meta.url)).sort()) {
    sqlite.exec(readFileSync(new URL(`../migrations/${file}`, import.meta.url), "utf8"));
  }
  t.after(() => sqlite.close());
  t.mock.method(Date, "now", () => NOW * 1000);
  const queries = [];
  const db = {
    prepare(sql) {
      const statement = sqlite.prepare(sql.replace(/\?(\d+)/g, ":p$1"));
      let args = {};
      const execute = () => {
        queries.push(sql);
        const results = statement.all(args);
        return { results, meta: { changes: sqlite.prepare("SELECT changes() AS n").get().n } };
      };
      return {
        bind(...values) { args = Object.fromEntries(values.map((v, i) => [`p${i + 1}`, v])); return this; },
        async first() { return execute().results[0] ?? null; },
        async all() { return execute(); },
        async run() { return execute(); },
      };
    },
    async batch(statements) { return Promise.all(statements.map((s) => s.all())); },
  };
  const env = {
    DB: db, pwd: "test-access-key",
    FIREBASE_SERVICE_ACCOUNT_JSON: JSON.stringify({
      project_id: "test-project", client_email: "test@example.invalid", private_key: privateKey,
    }),
  };
  const calls = { oauth: 0, fcm: 0, imports: 0, signatures: 0 };
  const realImport = crypto.subtle.importKey.bind(crypto.subtle);
  const realSign = crypto.subtle.sign.bind(crypto.subtle);
  t.mock.method(crypto.subtle, "importKey", (...args) => { calls.imports++; return realImport(...args); });
  t.mock.method(crypto.subtle, "sign", (...args) => { calls.signatures++; return realSign(...args); });
  let failOauth = false;
  t.mock.method(globalThis, "fetch", async (url) => {
    if (url === "https://oauth2.googleapis.com/token") {
      calls.oauth++;
      return Response.json(failOauth ? { error: "temporarily_unavailable" } : {
        access_token: `token-${calls.oauth}`, expires_in: 3600,
      }, { status: failOauth ? 503 : 200 });
    }
    assert.match(url, /^https:\/\/fcm.googleapis.com\/v1\/projects\//);
    calls.fcm++;
    return Response.json({ name: "test-message" });
  });
  function addDevice(id, overrides = {}) {
    const row = {
      installation_id: id, installation_secret_hash: hash("s".repeat(32)),
      fcm_token: `token-${id}`.padEnd(90, "x"), interval_minutes: 15, enabled: 1,
      next_sync_at: NOW - 1, created_at: NOW, updated_at: NOW,
      access_key_hash: hash(env.pwd), last_registered_at: NOW,
      ...overrides,
    };
    sqlite.prepare(`INSERT INTO devices (${Object.keys(row).join(",")}) VALUES (${Object.keys(row).map(() => "?").join(",")})`)
      .run(...Object.values(row));
    return row;
  }
  async function tick(time = NOW * 1000) {
    let pending;
    await worker.scheduled({ scheduledTime: time }, env, { waitUntil(p) { pending = p; } });
    await pending;
  }
  return { worker, sqlite, env, calls, queries, addDevice, tick, failOauth(value) { failOauth = value; } };
}

test("cold batch shares one RSA import, signature and OAuth request; warm batches reuse token", async (t) => {
  const f = await fixture(t);
  for (let i = 0; i < 20; i++) f.addDevice(`device-${i}`);
  await f.tick();
  assert.deepEqual(f.calls, { oauth: 1, fcm: 20, imports: 1, signatures: 1 });
  assert.equal(f.sqlite.prepare("SELECT COUNT(*) AS n FROM devices WHERE next_sync_at = ?").get(NOW + 900).n, 20);
  f.sqlite.exec(`UPDATE devices SET next_sync_at = ${NOW - 1}`);
  await f.tick();
  assert.deepEqual(f.calls, { oauth: 1, fcm: 40, imports: 1, signatures: 1 });
  t.mock.method(Date, "now", () => (NOW + 3600) * 1000);
  await f.tick();
  assert.deepEqual(f.calls, { oauth: 2, fcm: 60, imports: 1, signatures: 2 });
});

test("empty and stale-only ticks do not sign or contact Google; hourly cleanup removes stale rows", async (t) => {
  const f = await fixture(t);
  f.addDevice("stale", { last_registered_at: NOW - 30 * 86400 - 1 });
  f.addDevice("disabled", { enabled: 0 });
  f.addDevice("revoked", { access_key_hash: hash("old-key") });
  await f.tick();
  assert.equal(f.queries.some((sql) => sql.startsWith("DELETE FROM devices WHERE last_registered_at")), false);
  assert.deepEqual(f.calls, { oauth: 0, fcm: 0, imports: 0, signatures: 0 });
  await f.tick(Math.floor(NOW / 3600) * 3600 * 1000);
  assert.equal(f.sqlite.prepare("SELECT COUNT(*) AS n FROM devices WHERE installation_id = 'stale'").get().n, 0);
});

test("failed OAuth refresh is shared and can recover on the next tick", async (t) => {
  const f = await fixture(t);
  t.mock.method(console, "error", () => {});
  for (let i = 0; i < 3; i++) f.addDevice(`device-${i}`);
  f.failOauth(true);
  await f.tick();
  assert.equal(f.calls.oauth, 1);
  assert.equal(f.calls.fcm, 0);
  assert.equal(f.sqlite.prepare("SELECT MIN(consecutive_failures) AS n FROM devices").get().n, 1);
  f.failOauth(false);
  f.sqlite.exec(`UPDATE devices SET next_sync_at = ${NOW - 1}`);
  await f.tick();
  assert.deepEqual(f.calls, { oauth: 2, fcm: 3, imports: 1, signatures: 2 });
});

test("credential and access-key rotation cannot reuse previous authorization", async (t) => {
  const f = await fixture(t);
  f.addDevice("device");
  await f.tick();
  f.env.pwd = "rotated-key";
  f.sqlite.exec(`UPDATE devices SET next_sync_at = ${NOW - 1}`);
  await f.tick();
  assert.equal(f.calls.fcm, 1);
  f.env.FIREBASE_SERVICE_ACCOUNT_JSON = JSON.stringify({
    project_id: "other-project", client_email: "other@example.invalid", private_key: privateKey,
  });
  f.addDevice("new-device");
  await f.tick();
  assert.deepEqual(f.calls, { oauth: 2, fcm: 2, imports: 2, signatures: 2 });
});

test("large batches leave room for OAuth below the external subrequest limit", async (t) => {
  const f = await fixture(t);
  for (let i = 0; i < 50; i++) f.addDevice(`device-${i}`);
  await f.tick();
  assert.equal(f.calls.fcm, 40);
  assert.equal(f.calls.oauth, 1);
  assert.equal(f.sqlite.prepare("SELECT COUNT(*) AS n FROM devices WHERE next_sync_at <= ?").get(NOW).n, 10);
});

test("registration refresh preserves cadence; changing preferences schedules an early sync", async (t) => {
  const f = await fixture(t);
  const device = f.addDevice("00000000-0000-4000-8000-000000000001", { next_sync_at: NOW + 800 });
  const register = async (intervalMinutes) => {
    const response = await f.worker.fetch(new Request("https://push.example/v1/devices/register", {
      method: "POST", headers: { "Content-Type": "application/json", "X-BondMail-Push-Key": f.env.pwd },
      body: JSON.stringify({ installationId: device.installation_id, installationSecret: "s".repeat(32),
        fcmToken: device.fcm_token, intervalMinutes, enabled: true, appVersion: "test" }),
    }), f.env);
    assert.equal(response.status, 200);
    return response.json();
  };
  assert.equal((await register(15)).nextSyncAt, NOW + 800);
  assert.equal((await register(5)).nextSyncAt, NOW + 30);
});
