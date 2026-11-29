"use strict";

const crypto = require("node:crypto");

const DEFAULT_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-ivaa-9d6b743f-e2fa-4ba5-9ccc-c43cb2c91969";

const DEFAULT_PRIMARY_ADMIN = {
  adminId: "local_admin_ahmed",
  displayName: "Ahmed Ali",
  email: "mayahmed79@gmail.com",
  phone: "+91 93447 88139",
  active: true,
  isPrimary: true,
};

const DEFAULT_SECOND_ADMIN = {
  adminId: "local_admin_imaya",
  displayName: "Imaya",
  email: "imaya@ivaa.in",
  phone: "+91 98400 10002",
  active: true,
  isPrimary: false,
};

const INVALID_FCM_ERROR_CODES = new Set([
  "messaging/invalid-registration-token",
  "messaging/registration-token-not-registered",
  "messaging/unregistered",
]);

function normalizeEmail(raw) {
  let clean = String(raw || "").trim();
  while (clean.startsWith("@")) clean = clean.slice(1).trim();
  return clean.toLowerCase();
}

function normalizeDigits(phone) {
  return String(phone || "").replace(/\D+/g, "");
}

function buildDedupKey({ phone, category, serviceOrTitle, source, dedupKey }) {
  if (dedupKey && String(dedupKey).trim().length >= 4) {
    return String(dedupKey).trim().slice(0, 120);
  }
  const phoneKey = normalizeDigits(phone).slice(-10) || "unknown";
  const cat = String(category || "Service Enquiry").trim().toLowerCase();
  const subj = String(serviceOrTitle || "general").trim().toLowerCase().slice(0, 48);
  const src = String(source || "External App").trim().toLowerCase();
  return `${src}|${cat}|${phoneKey}|${subj}`;
}

function timingSafeEquals(a, b) {
  const bufA = Buffer.from(String(a || ""), "utf8");
  const bufB = Buffer.from(String(b || ""), "utf8");
  if (bufA.length === 0 || bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

function verifyApiKey(providedKey, expectedKey) {
  if (!expectedKey || String(expectedKey).trim().length < 16) return false;
  return timingSafeEquals(String(providedKey || "").trim(), String(expectedKey).trim());
}

function verifyHmacSignature(rawBody, providedSig, secret) {
  if (!secret || String(secret).trim().length < 16) return true; // Optional unless configured
  if (!providedSig) return false;
  const expected = crypto
    .createHmac("sha256", String(secret))
    .update(rawBody || "")
    .digest("hex");
  const cleanProvided = String(providedSig).replace(/^sha256=/i, "").trim();
  return timingSafeEquals(cleanProvided, expected);
}

/**
 * Validates and sanitizes incoming External App enquiry / service request payloads.
 */
function validateExternalPayload(body) {
  if (!body || typeof body !== "object") {
    return { ok: false, error: "Request body must be a JSON object." };
  }
  const customerName = String(body.customerName || "").trim();
  const phone = String(body.phone || "").trim();
  const serviceRequired = String(body.serviceRequired || body.requestType || "").trim();
  const description = String(body.description || body.message || "").trim();
  const email = normalizeEmail(body.email || "");
  const sourceAppName = String(body.sourceAppName || "External Partner App").trim().slice(0, 120);
  const projectLocation = String(body.projectLocation || body.location || "External Submission").trim().slice(0, 200);
  const propertyType = String(body.propertyType || "General").trim().slice(0, 100);
  const propertyId = String(body.propertyId || "").trim().slice(0, 120);
  const propertyTitle = String(body.propertyTitle || "").trim().slice(0, 200);
  const rawCategory = String(body.enquiryCategory || "").trim();
  const enquiryCategory =
    propertyId || rawCategory.toLowerCase() === "real estate"
      ? "Real Estate"
      : rawCategory.toLowerCase() === "service request" || body.requestType
      ? "Service Request"
      : "Service Enquiry";

  const approxBudget = Number(body.approxBudget || 0);

  if (customerName.length < 2 || customerName.length > 120) {
    return { ok: false, error: "customerName must be between 2 and 120 characters." };
  }
  if (normalizeDigits(phone).length < 7 || phone.length > 30) {
    return { ok: false, error: "A valid phone number is required." };
  }
  if (serviceRequired.length < 2 || serviceRequired.length > 120) {
    return { ok: false, error: "serviceRequired (or requestType) is required." };
  }
  if (description.length > 2000) {
    return { ok: false, error: "description exceeds maximum 2000 characters." };
  }
  if (!Number.isFinite(approxBudget) || approxBudget < 0) {
    return { ok: false, error: "approxBudget must be a non-negative number." };
  }

  const dedupKey = buildDedupKey({
    phone,
    category: enquiryCategory,
    serviceOrTitle: propertyTitle || serviceRequired,
    source: "External App",
    dedupKey: body.dedupKey || body.externalRequestId,
  });

  return {
    ok: true,
    data: {
      enquiryCode: `IVAA-EXT-${Date.now().toString().slice(-6)}`,
      userId: String(body.externalCustomerId || `ext_${normalizeDigits(phone).slice(-10)}`).slice(0, 128),
      customerName,
      email: email || "external@ivaa.in",
      phone,
      serviceRequired,
      projectLocation,
      propertyType,
      approxBudget,
      description,
      referenceImageUris: Array.isArray(body.referenceImageUris)
        ? body.referenceImageUris.filter((u) => typeof u === "string").slice(0, 5)
        : [],
      status: "New",
      followUpNotes: "",
      source: "External App",
      sourceAppName,
      enquiryCategory,
      propertyId,
      propertyTitle,
      isRead: false,
      readByAdminIds: [],
      dedupKey,
      submittedAtDisplay: new Date().toISOString(),
    },
  };
}

/**
 * Formats push notification title & body matching IVAA's exact specifications.
 */
function buildNotificationPayload(enquiry) {
  const source = enquiry.source || "IVAA App";
  const isExternal = source.toLowerCase() === "external app";
  const isRealEstate =
    String(enquiry.enquiryCategory || "").toLowerCase() === "real estate" ||
    Boolean(enquiry.propertyId);

  if (isRealEstate) {
    const propLabel = enquiry.propertyTitle || enquiry.serviceRequired;
    return {
      title: "NEW REAL ESTATE ENQUIRY",
      body: [
        `Customer: ${enquiry.customerName}`,
        `Phone: ${enquiry.phone}`,
        `Property: ${propLabel}`,
        `Source: ${source}`,
      ].join("\n"),
      category: "Real Estate Enquiry",
    };
  }
  if (isExternal) {
    const reqDetails = enquiry.description
      ? `${enquiry.serviceRequired} — ${enquiry.description}`
      : enquiry.serviceRequired;
    return {
      title: "NEW SERVICE REQUEST",
      body: [
        `Customer: ${enquiry.customerName}`,
        `Phone: ${enquiry.phone}`,
        `Request: ${reqDetails}`,
        `Source: External App`,
      ].join("\n"),
      category: "External App Request",
    };
  }
  return {
    title: "NEW CUSTOMER ENQUIRY",
    body: [
      `Customer: ${enquiry.customerName}`,
      `Phone: ${enquiry.phone}`,
      `Type: ${enquiry.serviceRequired}`,
      `Source: ${source}`,
    ].join("\n"),
    category: "Customer Enquiry",
  };
}

/**
 * Core Multi-Admin Notification Dispatcher (used by both HTTPS Webhook and Firestore Triggers).
 * - Fetches ALL active Admin accounts dynamically from `adminAccounts` (never hardcodes 1 UID)
 * - Creates 1 notification record per active Admin
 * - Sends FCM push to ALL active registered Admin devices (both Admins, multi-device)
 * - Deactivates expired / invalid FCM tokens cleanly
 * - Sends SMTP email notification to all configured Admin email addresses
 */
async function dispatchEnquiryNotifications({
  db,
  messaging,
  mailer,
  enquiryId,
  enquiry,
  serverTimestamp,
}) {
  // 1. Dynamically load ALL active Admin accounts (preserving existing IDs & contact details)
  const adminSnap = await db.collection("adminAccounts").where("active", "==", true).get();
  const admins = [];
  adminSnap.forEach((doc) => {
    const d = doc.data() || {};
    admins.push({
      adminId: d.adminId || doc.id,
      displayName: d.displayName || "Admin",
      email: normalizeEmail(d.email || ""),
      phone: d.phone || "",
      active: d.active !== false,
    });
  });
  if (admins.length === 0) {
    admins.push(DEFAULT_PRIMARY_ADMIN, DEFAULT_SECOND_ADMIN);
  }

  const payload = buildNotificationPayload(enquiry);
  const nowTs = serverTimestamp();

  // 2. Write 1 deterministic notification document per active Admin (idempotent by docId)
  await Promise.all(
    admins.map((admin) => {
      const notifId = `enq_${enquiryId}_${String(admin.adminId).slice(-8)}`;
      return db.collection("notifications").doc(notifId).set(
        {
          userId: admin.adminId,
          title: payload.title,
          message: payload.body,
          category: payload.category,
          relatedId: enquiryId,
          read: false,
          createdAt: nowTs,
          updatedAt: nowTs,
        },
        { merge: true }
      );
    })
  );

  // 3. Fetch ALL active Admin device FCM tokens across ALL active Admins
  const activeAdminIds = new Set(admins.map((a) => a.adminId));
  const devicesSnap = await db.collection("adminDevices").where("active", "==", true).get();
  const activeDevices = [];
  const seenTokens = new Set();

  devicesSnap.forEach((doc) => {
    const d = doc.data() || {};
    const token = String(d.fcmToken || "").trim();
    if (
      activeAdminIds.has(d.adminUserId) &&
      token.length >= 20 &&
      token !== "pending_token_placeholder" &&
      !seenTokens.has(token)
    ) {
      seenTokens.add(token);
      activeDevices.push({ docId: doc.id, adminUserId: d.adminUserId, token });
    }
  });

  // 4. Send multicast FCM push (works in foreground AND background) & clean up expired tokens
  let pushSentCount = 0;
  const deactivatedDeviceDocIds = [];

  if (messaging && activeDevices.length > 0) {
    const response = await messaging.sendEachForMulticast({
      tokens: activeDevices.map((d) => d.token),
      notification: {
        title: payload.title,
        body: payload.body,
      },
      data: {
        notificationId: `enq_${enquiryId}`,
        enquiryId: String(enquiryId),
        source: String(enquiry.source || "IVAA App"),
        enquiryCategory: String(enquiry.enquiryCategory || "Service Enquiry"),
        customerName: String(enquiry.customerName || ""),
        phone: String(enquiry.phone || ""),
        serviceRequired: String(enquiry.serviceRequired || ""),
        propertyId: String(enquiry.propertyId || ""),
        propertyTitle: String(enquiry.propertyTitle || ""),
        title: payload.title,
        body: payload.body,
      },
      android: {
        priority: "high",
        notification: {
          channelId: "ivaa_admin_alerts_channel",
          priority: "max",
          defaultSound: true,
        },
      },
    });

    pushSentCount = response.successCount || 0;
    const cleanupPromises = [];
    (response.responses || []).forEach((res, idx) => {
      if (!res.success && res.error && INVALID_FCM_ERROR_CODES.has(res.error.code)) {
        const invalidDev = activeDevices[idx];
        deactivatedDeviceDocIds.push(invalidDev.docId);
        cleanupPromises.push(
          db.collection("adminDevices").doc(invalidDev.docId).set(
            {
              active: false,
              invalidatedReason: res.error.code,
              updatedAt: nowTs,
            },
            { merge: true }
          )
        );
      }
    });
    await Promise.all(cleanupPromises);
  }

  // 5. Send Email Notification to ALL configured active Admin emails
  const toEmails = Array.from(
    new Set(admins.map((a) => normalizeEmail(a.email)).filter((e) => e.includes("@")))
  );
  const emailSubject = `[IVAA ${enquiry.source || "IVAA App"}] ${payload.title} — ${enquiry.customerName}`;
  const emailText = [
    payload.title,
    "----------------------------------------",
    `Customer Name: ${enquiry.customerName}`,
    `Phone Number: ${enquiry.phone}`,
    enquiry.email ? `Email: ${enquiry.email}` : null,
    `Type / Service: ${enquiry.serviceRequired}`,
    enquiry.propertyTitle ? `Property: ${enquiry.propertyTitle}` : null,
    enquiry.projectLocation ? `Location: ${enquiry.projectLocation}` : null,
    `Source: ${enquiry.source || "IVAA App"} (${enquiry.sourceAppName || "IVAA Architects & Interiors"})`,
    `Time: ${enquiry.submittedAtDisplay || new Date().toISOString()}`,
    enquiry.description ? `\nMessage:\n${enquiry.description}` : null,
  ]
    .filter(Boolean)
    .join("\n");

  let emailStatus = "Queued";
  if (mailer && toEmails.length > 0) {
    try {
      await mailer.sendMail({
        from: process.env.SMTP_FROM || "IVAA Architects & Interiors <notifications@ivaa.in>",
        to: toEmails.join(", "),
        subject: emailSubject,
        text: emailText,
      });
      emailStatus = "Sent";
    } catch (err) {
      emailStatus = `Failed: ${err.message || "SMTP error"}`;
    }
  }

  await db.collection("mailQueue").doc(`mail_${enquiryId}`).set(
    {
      toEmails,
      subject: emailSubject,
      body: emailText,
      enquiryId,
      source: enquiry.source || "IVAA App",
      status: emailStatus,
      createdAt: nowTs,
    },
    { merge: true }
  );

  return {
    notifiedAdminIds: admins.map((a) => a.adminId),
    pushSentCount,
    deactivatedDeviceDocIds,
    toEmails,
    emailStatus,
  };
}

// Lazy Firebase Functions export so pure helpers remain testable without requiring firebase-functions at test time
function registerCloudFunctions() {
  const admin = require("firebase-admin");
  const { getFirestore, FieldValue } = require("firebase-admin/firestore");
  const { onRequest } = require("firebase-functions/v2/https");
  const { onDocumentCreated } = require("firebase-functions/v2/firestore");
  const nodemailer = require("nodemailer");

  if (!admin.apps.length) {
    admin.initializeApp();
  }

  const db = getFirestore(admin.app(), DEFAULT_DATABASE_ID);
  const messaging = admin.messaging();

  function createMailerOrNull() {
    if (!process.env.SMTP_HOST || !process.env.SMTP_USER || !process.env.SMTP_PASS) {
      return null;
    }
    return nodemailer.createTransport({
      host: process.env.SMTP_HOST,
      port: Number(process.env.SMTP_PORT || 465),
      secure: String(process.env.SMTP_SECURE || "true") === "true",
      auth: {
        user: process.env.SMTP_USER,
        pass: process.env.SMTP_PASS,
      },
    });
  }

  /**
   * Secure External App Integration Endpoint (HTTPS POST)
   * Supports enquiries and service requests from another application or separate Firebase project.
   */
  const externalEnquiryWebhook = onRequest({ cors: false }, async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ ok: false, error: "Method Not Allowed. Use POST." });
      return;
    }

    const providedApiKey = req.get("X-IVAA-API-Key") || "";
    if (!verifyApiKey(providedApiKey, process.env.EXTERNAL_APP_API_KEY)) {
      res.status(401).json({ ok: false, error: "Unauthorized external application key." });
      return;
    }

    const rawBody = req.rawBody ? req.rawBody.toString("utf8") : JSON.stringify(req.body || {});
    if (
      !verifyHmacSignature(
        rawBody,
        req.get("X-IVAA-Signature"),
        process.env.EXTERNAL_APP_HMAC_SECRET
      )
    ) {
      res.status(401).json({ ok: false, error: "Invalid request signature." });
      return;
    }

    const validation = validateExternalPayload(req.body);
    if (!validation.ok) {
      res.status(400).json({ ok: false, error: validation.error });
      return;
    }

    const data = validation.data;
    const dedupHash = crypto.createHash("sha256").update(data.dedupKey).digest("hex").slice(0, 24);
    const enquiryRef = db.collection("enquiries").doc(`ext_${dedupHash}`);

    try {
      const created = await db.runTransaction(async (tx) => {
        const snap = await tx.get(enquiryRef);
        if (snap.exists) {
          return { duplicate: true, enquiryId: enquiryRef.id };
        }
        tx.set(enquiryRef, {
          ...data,
          notifiedByCloudFunction: true,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        return { duplicate: false, enquiryId: enquiryRef.id };
      });

      if (created.duplicate) {
        res.status(200).json({
          ok: true,
          duplicate: true,
          enquiryId: created.enquiryId,
          message: "Duplicate external enquiry ignored cleanly.",
        });
        return;
      }

      const dispatchResult = await dispatchEnquiryNotifications({
        db,
        messaging,
        mailer: createMailerOrNull(),
        enquiryId: created.enquiryId,
        enquiry: data,
        serverTimestamp: () => FieldValue.serverTimestamp(),
      });

      res.status(201).json({
        ok: true,
        duplicate: false,
        enquiryId: created.enquiryId,
        source: "External App",
        notifiedAdmins: dispatchResult.notifiedAdminIds.length,
        pushSentCount: dispatchResult.pushSentCount,
        emailStatus: dispatchResult.emailStatus,
      });
    } catch (err) {
      console.error("externalEnquiryWebhook error:", err);
      res.status(500).json({ ok: false, error: "Internal server error processing enquiry." });
    }
  });

  /**
   * Firestore Trigger: Customer Enquiry Intake Dropbox -> Canonical Enquiries + Dual Admin Push/Email
   */
  const onEnquiryIntakeCreated = onDocumentCreated(
    {
      document: "enquiryIntake/{intakeId}",
      database: DEFAULT_DATABASE_ID,
    },
    async (event) => {
      const snap = event.data;
      if (!snap) return;
      const intake = snap.data() || {};
      const intakeId = event.params.intakeId;
      const dedupKey = buildDedupKey({
        phone: intake.phone,
        category: intake.enquiryCategory || "Service Enquiry",
        serviceOrTitle: intake.propertyTitle || intake.serviceRequired,
        source: intake.source || "IVAA App",
        dedupKey: intake.dedupKey,
      });
      const canonicalRef = db.collection("enquiries").doc(intakeId);

      const result = await db.runTransaction(async (tx) => {
        const existing = await tx.get(canonicalRef);
        if (existing.exists) {
          return { duplicate: true };
        }
        tx.set(canonicalRef, {
          enquiryCode: intake.enquiryCode || `IVAA-ENQ-${Date.now().toString().slice(-6)}`,
          userId: intake.userId || "customer",
          customerName: intake.customerName || "Customer",
          email: normalizeEmail(intake.email || "") || "client@ivaa.in",
          phone: intake.phone || "",
          serviceRequired: intake.serviceRequired || "Architecture",
          projectLocation: intake.projectLocation || "Not specified",
          propertyType: intake.propertyType || "General",
          approxBudget: Number(intake.approxBudget || 0),
          description: intake.description || "",
          referenceImageUris: [],
          status: "New",
          followUpNotes: "",
          source: intake.source || "IVAA App",
          sourceAppName: intake.sourceAppName || "IVAA Architects & Interiors",
          enquiryCategory: intake.enquiryCategory || "Service Enquiry",
          propertyId: intake.propertyId || "",
          propertyTitle: intake.propertyTitle || "",
          isRead: false,
          readByAdminIds: [],
          dedupKey,
          submittedAtDisplay: intake.submittedAtDisplay || new Date().toISOString(),
          notifiedByCloudFunction: true,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        return { duplicate: false };
      });

      if (!result.duplicate) {
        await dispatchEnquiryNotifications({
          db,
          messaging,
          mailer: createMailerOrNull(),
          enquiryId: intakeId,
          enquiry: { ...intake, dedupKey },
          serverTimestamp: () => FieldValue.serverTimestamp(),
        });
      }

      // Clean up processed dropbox entry
      await snap.ref.delete().catch(() => {});
    }
  );

  /**
   * Safety-net Firestore Trigger for direct writes to `enquiries/{enquiryId}`
   * (e.g., if written directly by an authenticated client without going through intake/webhook).
   */
  const onEnquiryCreated = onDocumentCreated(
    {
      document: "enquiries/{enquiryId}",
      database: DEFAULT_DATABASE_ID,
    },
    async (event) => {
      const snap = event.data;
      if (!snap) return;
      const enquiry = snap.data() || {};
      if (enquiry.notifiedByCloudFunction === true) return; // Already dispatched cleanly, zero duplicates

      await snap.ref.set(
        { notifiedByCloudFunction: true, updatedAt: FieldValue.serverTimestamp() },
        { merge: true }
      );

      await dispatchEnquiryNotifications({
        db,
        messaging,
        mailer: createMailerOrNull(),
        enquiryId: event.params.enquiryId,
        enquiry,
        serverTimestamp: () => FieldValue.serverTimestamp(),
      });
    }
  );

  return { externalEnquiryWebhook, onEnquiryIntakeCreated, onEnquiryCreated };
}

let exportedFunctions = {};
try {
  exportedFunctions = registerCloudFunctions();
} catch (_) {
  // Running pure helper tests without Firebase Functions runtime installed locally
}

module.exports = {
  ...exportedFunctions,
  DEFAULT_DATABASE_ID,
  normalizeEmail,
  buildDedupKey,
  verifyApiKey,
  verifyHmacSignature,
  validateExternalPayload,
  buildNotificationPayload,
  dispatchEnquiryNotifications,
};
