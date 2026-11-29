"use strict";

const { test } = require("node:test");
const assert = require("node:assert/strict");
const crypto = require("node:crypto");

const {
  verifyApiKey,
  verifyHmacSignature,
  validateExternalPayload,
  buildNotificationPayload,
  dispatchEnquiryNotifications,
} = require("../index.js");

function createFakeFirestore(seed = {}) {
  const store = new Map();
  for (const [col, docs] of Object.entries(seed)) {
    const colMap = new Map();
    for (const [id, data] of Object.entries(docs)) {
      colMap.set(id, { ...data });
    }
    store.set(col, colMap);
  }
  function getCol(name) {
    if (!store.has(name)) store.set(name, new Map());
    return store.get(name);
  }
  return {
    _store: store,
    collection(name) {
      const col = getCol(name);
      return {
        doc(id) {
          return {
            id,
            async set(data, opts) {
              const prev = opts && opts.merge ? col.get(id) || {} : {};
              col.set(id, { ...prev, ...data });
            },
            async get() {
              return { exists: col.has(id), id, data: () => col.get(id) };
            },
          };
        },
        where(field, op, value) {
          return {
            async get() {
              const matches = [];
              for (const [id, data] of col.entries()) {
                if (op === "==" && data[field] === value) {
                  matches.push({ id, data: () => data });
                }
              }
              return {
                forEach(cb) {
                  matches.forEach(cb);
                },
              };
            },
          };
        },
      };
    },
  };
}

test("External App API key & HMAC-SHA256 authentication rejects invalid requests and accepts valid ones", () => {
  const secretKey = "ivaa_live_external_secret_key_2026_secure";
  assert.equal(verifyApiKey(secretKey, secretKey), true);
  assert.equal(verifyApiKey("wrong_key", secretKey), false);
  assert.equal(verifyApiKey("", secretKey), false);
  assert.equal(verifyApiKey("short", "short"), false); // enforces min length 16

  const hmacSecret = "ivaa_cross_project_hmac_secret_2026";
  const body = JSON.stringify({ customerName: "Ramesh", phone: "+919840012345" });
  const validSig = crypto.createHmac("sha256", hmacSecret).update(body).digest("hex");
  assert.equal(verifyHmacSignature(body, `sha256=${validSig}`, hmacSecret), true);
  assert.equal(verifyHmacSignature(body, "sha256=deadbeef", hmacSecret), false);
  assert.equal(verifyHmacSignature(body, "", hmacSecret), false);
});

test("External App payload validation enforces schema and tags Source as External App", () => {
  const bad = validateExternalPayload({ customerName: "A", phone: "123", serviceRequired: "" });
  assert.equal(bad.ok, false);

  const valid = validateExternalPayload({
    customerName: "Suresh Kumar",
    phone: "+91 98400 77889",
    requestType: "Villa Renovation Consultation",
    message: "Need structural renovation for 3200 sq.ft villa",
    sourceAppName: "Partner Home Services App",
    externalRequestId: "ext_req_9001",
  });
  assert.equal(valid.ok, true);
  assert.equal(valid.data.source, "External App");
  assert.equal(valid.data.enquiryCategory, "Service Request");
  assert.equal(valid.data.dedupKey, "ext_req_9001");

  const notif = buildNotificationPayload(valid.data);
  assert.equal(notif.title, "NEW SERVICE REQUEST");
  assert.match(notif.body, /Source: External App/);
  assert.match(notif.body, /Customer: Suresh Kumar/);
});

test("Multi-Admin Dispatcher notifies BOTH Admins, pushes to all active devices, cleans invalid tokens, and emails BOTH Admin addresses", async () => {
  const db = createFakeFirestore({
    adminAccounts: {
      local_admin_ahmed: {
        adminId: "local_admin_ahmed",
        displayName: "Ahmed Ali",
        email: "mayahmed79@gmail.com",
        phone: "+91 93447 88139",
        active: true,
      },
      local_admin_imaya: {
        adminId: "local_admin_imaya",
        displayName: "Imaya",
        email: "imaya@ivaa.in",
        phone: "+91 98400 10002",
        active: true,
      },
    },
    adminDevices: {
      dev_ahmed_1: {
        adminUserId: "local_admin_ahmed",
        fcmToken: "token_ahmed_phone_1_valid_9999999999",
        active: true,
      },
      dev_imaya_1: {
        adminUserId: "local_admin_imaya",
        fcmToken: "token_imaya_phone_1_valid_9999999999",
        active: true,
      },
      dev_imaya_old: {
        adminUserId: "local_admin_imaya",
        fcmToken: "token_imaya_old_expired_999999999999",
        active: true,
      },
    },
  });

  let capturedMulticast = null;
  const fakeMessaging = {
    async sendEachForMulticast(msg) {
      capturedMulticast = msg;
      return {
        successCount: 2,
        responses: [
          { success: true },
          { success: true },
          { success: false, error: { code: "messaging/registration-token-not-registered" } },
        ],
      };
    },
  };

  let capturedEmail = null;
  const fakeMailer = {
    async sendMail(mail) {
      capturedEmail = mail;
    },
  };

  const result = await dispatchEnquiryNotifications({
    db,
    messaging: fakeMessaging,
    mailer: fakeMailer,
    enquiryId: "enq_test_100",
    enquiry: {
      customerName: "Mother Test",
      phone: "+91 98401 55443",
      serviceRequired: "Architecture Enquiry",
      source: "IVAA App",
      enquiryCategory: "Service Enquiry",
      description: "Looking for 4BHK architectural plan",
    },
    serverTimestamp: () => "SERVER_TS",
  });

  // Both Admins received 1 notification record each (zero duplicates)
  assert.deepEqual(result.notifiedAdminIds.sort(), ["local_admin_ahmed", "local_admin_imaya"]);
  assert.equal(db._store.get("notifications").size, 2);

  // Multicast targeted all 3 active tokens; 2 succeeded, 1 expired token auto-deactivated
  assert.equal(capturedMulticast.tokens.length, 3);
  assert.equal(result.pushSentCount, 2);
  assert.deepEqual(result.deactivatedDeviceDocIds, ["dev_imaya_old"]);
  assert.equal(db._store.get("adminDevices").get("dev_imaya_old").active, false);

  // Email delivered to BOTH configured Admin emails
  assert.equal(result.emailStatus, "Sent");
  assert.match(capturedEmail.to, /mayahmed79@gmail\.com/);
  assert.match(capturedEmail.to, /imaya@ivaa\.in/);
});
