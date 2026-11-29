const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "mayahmed79@gmail.com";
const STAFF_UID = "staff_001";
const CUSTOMER_A_UID = "cust_alpha";
const CUSTOMER_B_UID = "cust_beta";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (ms = 5000) => new Date(Date.now() - ms);
const futureDate = () => new Date(Date.now() + 120000);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedAdminDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function staffDb() {
  return testEnv
    .authenticatedContext(STAFF_UID, {
      email: "architect@ivaa.studio",
      email_verified: true,
    })
    .firestore();
}

function custADb() {
  return testEnv
    .authenticatedContext(CUSTOMER_A_UID, {
      email: "client.a@example.com",
      email_verified: true,
    })
    .firestore();
}

function custBDb() {
  return testEnv
    .authenticatedContext(CUSTOMER_B_UID, {
      email: "client.b@example.com",
      email_verified: true,
    })
    .firestore();
}

test("Unauthenticated users are denied across all core collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(CUSTOMER_A_UID).get());
  await assertFails(unauth.collection("customers").get());
  await assertFails(unauth.collection("projects").get());
  await assertFails(unauth.collection("enquiries").get());
  await assertFails(unauth.collection("expenses").get());
  await assertFails(unauth.collection("companySettings").doc("default").get());
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoof = spoofedAdminDb();
  await assertFails(spoof.collection("customers").get());
  await assertFails(
    spoof.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      displayName: "Spoof",
      email: ADMIN_EMAIL,
      role: "ADMIN",
      approvalStatus: "APPROVED",
      language: "en",
      notificationsEnabled: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Users: Customer self-registration & Staff pending request succeed; Admin self-assignment & role escalation fail", async () => {
  const cDb = custADb();
  const sDb = staffDb();
  const aDb = adminDb();
  const ts = pastDate(10000);

  // Customer self-registration succeeds
  await assertSucceeds(
    cDb.collection("users").doc(CUSTOMER_A_UID).set({
      userId: CUSTOMER_A_UID,
      displayName: "Ananya Krishnan",
      email: "client.a@example.com",
      phone: "+91 98401 11223",
      role: "CUSTOMER",
      approvalStatus: "APPROVED",
      language: "en",
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer cannot escalate own role to ADMIN or inject ghost field
  await assertFails(
    cDb.collection("users").doc(CUSTOMER_A_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    cDb.collection("users").doc(CUSTOMER_A_UID).update({
      isVerified: true,
      updatedAt: pastDate(1000),
    })
  );

  // Customer can update allowed profile preferences
  await assertSucceeds(
    cDb.collection("users").doc(CUSTOMER_A_UID).update({
      language: "ta",
      notificationsEnabled: false,
      updatedAt: pastDate(1000),
    })
  );

  // Staff cannot self-approve
  await assertFails(
    sDb.collection("users").doc(STAFF_UID).set({
      userId: STAFF_UID,
      displayName: "Karthik Raja",
      email: "architect@ivaa.studio",
      role: "STAFF",
      approvalStatus: "APPROVED",
      language: "en",
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Staff pending request succeeds
  await assertSucceeds(
    sDb.collection("users").doc(STAFF_UID).set({
      userId: STAFF_UID,
      displayName: "Karthik Raja",
      email: "architect@ivaa.studio",
      role: "STAFF",
      approvalStatus: "PENDING",
      language: "en",
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can approve staff
  await assertSucceeds(
    aDb.collection("users").doc(STAFF_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp & @DocumentId 'id' key
  await assertFails(
    custBDb().collection("users").doc(CUSTOMER_B_UID).set({
      id: CUSTOMER_B_UID,
      userId: CUSTOMER_B_UID,
      displayName: "Bad Payload",
      email: "client.b@example.com",
      role: "CUSTOMER",
      approvalStatus: "APPROVED",
      language: "en",
      notificationsEnabled: true,
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );
});

test("Customers & Enquiries: PII isolation and Kotlin query alignment", async () => {
  const aDb = adminDb();
  const cADb = custADb();
  const cBDb = custBDb();
  const ts = pastDate(10000);

  await assertSucceeds(
    cADb.collection("customers").doc(CUSTOMER_A_UID).set({
      customerCode: "IVAA-CUS-1001",
      userId: CUSTOMER_A_UID,
      name: "Ananya Krishnan",
      email: "client.a@example.com",
      phone: "+91 98401 11223",
      city: "Chennai",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer B cannot read Customer A or run unfiltered list
  await assertFails(cBDb.collection("customers").doc(CUSTOMER_A_UID).get());
  await assertFails(cBDb.collection("customers").get());

  // Customer A scoped query succeeds; Admin unfiltered list succeeds
  await assertSucceeds(
    cADb.collection("customers").where("userId", "==", CUSTOMER_A_UID).get()
  );
  await assertSucceeds(aDb.collection("customers").get());

  // Customer A submits enquiry
  await assertSucceeds(
    cADb.collection("enquiries").doc("enq_001").set({
      enquiryCode: "IVAA-ENQ-2001",
      userId: CUSTOMER_A_UID,
      customerName: "Ananya Krishnan",
      email: "client.a@example.com",
      phone: "+91 98401 11223",
      serviceRequired: "Interior Design",
      projectLocation: "Boat Club Road, Chennai",
      propertyType: "Villa",
      approxBudget: 4500000,
      description: "Minimalist limestone & oak interiors",
      referenceImageUris: [],
      status: "New",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer B cannot read A's enquiry; Admin can update status
  await assertFails(cBDb.collection("enquiries").doc("enq_001").get());
  await assertSucceeds(
    aDb.collection("enquiries").doc("enq_001").update({
      status: "Discussion",
      followUpNotes: "Site visit scheduled",
      updatedAt: pastDate(1000),
    })
  );
});

test("Projects, Milestones & Updates: Customer only sees approved items; Staff sees assigned only", async () => {
  const aDb = adminDb();
  const sDb = staffDb();
  const cADb = custADb();
  const cBDb = custBDb();
  const ts = pastDate(10000);

  // Admin creates project assigned to STAFF_UID for CUSTOMER_A_UID
  await assertSucceeds(
    aDb.collection("projects").doc("proj_001").set({
      projectCode: "IVAA-PRJ-3001",
      name: "Adyar Limestone Residence",
      customerUserId: CUSTOMER_A_UID,
      customerName: "Ananya Krishnan",
      location: "Adyar, Chennai",
      category: "Architecture",
      status: "In Progress",
      budget: 18500000,
      startDate: "2026-09-01",
      expectedCompletion: "2027-06-30",
      assignedStaffUids: [STAFF_UID],
      assignedStaffNames: "Karthik Raja",
      description: "Bespoke modern courtyard villa",
      progressPercent: 45,
      customerVisible: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer A scoped query (must include customerVisible == true) succeeds
  await assertSucceeds(
    cADb
      .collection("projects")
      .where("customerUserId", "==", CUSTOMER_A_UID)
      .where("customerVisible", "==", true)
      .get()
  );
  // Customer B cannot read
  await assertFails(cBDb.collection("projects").doc("proj_001").get());

  // Staff assigned query succeeds & Staff can update progressPercent
  await assertSucceeds(
    sDb
      .collection("projects")
      .where("assignedStaffUids", "array-contains", STAFF_UID)
      .get()
  );
  await assertSucceeds(
    sDb.collection("projects").doc("proj_001").update({
      progressPercent: 55,
      updatedAt: pastDate(1000),
    })
  );
  // Staff cannot edit budget
  await assertFails(
    sDb.collection("projects").doc("proj_001").update({
      budget: 99999999,
      updatedAt: pastDate(500),
    })
  );

  // Staff cannot create pre-approved update for customer
  await assertFails(
    sDb.collection("projectUpdates").doc("upd_bad").set({
      projectId: "proj_001",
      projectName: "Adyar Limestone Residence",
      customerUserId: CUSTOMER_A_UID,
      assignedStaffUids: [STAFF_UID],
      authorUserId: STAFF_UID,
      authorName: "Karthik Raja",
      authorRole: "STAFF",
      title: "Unapproved bypass",
      summary: "Should fail",
      approvedForCustomer: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Staff creates unapproved update; Customer cannot see until Admin approves
  await assertSucceeds(
    sDb.collection("projectUpdates").doc("upd_001").set({
      projectId: "proj_001",
      projectName: "Adyar Limestone Residence",
      customerUserId: CUSTOMER_A_UID,
      assignedStaffUids: [STAFF_UID],
      authorUserId: STAFF_UID,
      authorName: "Karthik Raja",
      authorRole: "STAFF",
      title: "Slab casting completed",
      summary: "First floor cantilevered slab poured and cured.",
      approvedForCustomer: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(cADb.collection("projectUpdates").doc("upd_001").get());

  await assertSucceeds(
    aDb.collection("projectUpdates").doc("upd_001").update({
      approvedForCustomer: true,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(cADb.collection("projectUpdates").doc("upd_001").get());
  await assertSucceeds(
    cADb
      .collection("projectUpdates")
      .where("customerUserId", "==", CUSTOMER_A_UID)
      .where("approvedForCustomer", "==", true)
      .get()
  );
});

test("Finance, Vendors, Quotations, Invoices & Consultation double-booking prevention", async () => {
  const aDb = adminDb();
  const cADb = custADb();
  const cBDb = custBDb();
  const ts = pastDate(10000);

  // Expenses & Vendors are Admin-only
  await assertSucceeds(
    aDb.collection("vendors").doc("ven_001").set({
      vendorCode: "IVAA-VEN-101",
      name: "Deccan Italian Marbles",
      contactPerson: "Suresh Babu",
      phone: "+91 98400 22334",
      materialSpecialty: "Honed Travertine & Statuario",
      totalPurchased: 1200000,
      totalPaid: 900000,
      pendingBalance: 300000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(cADb.collection("vendors").get());
  await assertFails(staffDb().collection("expenses").get());

  // Quotation created by Admin, customer can view & approve when Sent
  await assertSucceeds(
    aDb.collection("quotations").doc("quo_001").set({
      documentNumber: "IVAA-QT-2026-001",
      customerUserId: CUSTOMER_A_UID,
      customerName: "Ananya Krishnan",
      projectName: "Adyar Limestone Residence",
      lineItems: [{ description: "Architectural Concept", qty: 1, unitPrice: 500000 }],
      materialCharges: 200000,
      labourCharges: 150000,
      discount: 25000,
      gstPercent: 18,
      gstAmount: 148500,
      grandTotal: 973500,
      status: "Sent",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    cADb.collection("quotations").doc("quo_001").update({
      status: "Approved",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(cBDb.collection("quotations").doc("quo_001").get());

  // Consultation booking & double-booking slot lock
  const slotKey = "2026-12-10_1100AM";
  await assertSucceeds(
    cADb.collection("consultationBookings").doc("bk_001").set({
      bookingCode: "IVAA-CON-101",
      userId: CUSTOMER_A_UID,
      customerName: "Ananya Krishnan",
      phone: "+91 98401 11223",
      serviceType: "Architecture Consultation",
      preferredDate: "2026-12-10",
      timeSlot: "11:00 AM",
      slotKey,
      status: "Pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Admin locks confirmed slot
  await assertSucceeds(
    aDb.collection("confirmedSlots").doc(slotKey).set({
      bookingId: "bk_001",
      preferredDate: "2026-12-10",
      timeSlot: "11:00 AM",
      createdAt: ts,
    })
  );
  // Customer can query confirmedSlots using the exact Kotlin filter to display unavailable slots
  await assertSucceeds(
    cBDb.collection("confirmedSlots").where("preferredDate", ">=", "").get()
  );
  // Customer B cannot book the confirmed slot!
  await assertFails(
    cBDb.collection("consultationBookings").doc("bk_002").set({
      bookingCode: "IVAA-CON-102",
      userId: CUSTOMER_B_UID,
      customerName: "Vikram",
      phone: "+91 98409 88776",
      serviceType: "Interior Design",
      preferredDate: "2026-12-10",
      timeSlot: "11:00 AM",
      slotKey,
      status: "Pending",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Multi-Admin RBAC, enquiryIntake write-only dropbox, Real Estate public catalog, adminDevices & mailQueue", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const a1Db = adminDb();
  const a2Uid = "admin_002_imaya";
  const a2Db = testEnv
    .authenticatedContext(a2Uid, { email: "imaya@ivaa.in", email_verified: true })
    .firestore();
  const cADb = custADb();
  const ts = pastDate(8000);

  // Admin 1 grants Admin 2 equal Firestore privileges via /admins/{uid}
  await assertSucceeds(
    a1Db.collection("admins").doc(a2Uid).set({
      userId: a2Uid,
      email: "imaya@ivaa.in",
      createdAt: ts,
    })
  );

  // Customer (even without Google Auth) can submit a strictly schema-validated enquiry into write-only enquiryIntake
  await assertSucceeds(
    unauth.collection("enquiryIntake").doc("intake_001").set({
      enquiryCode: "IVAA-ENQ-5001",
      userId: "cust_phone_9840155443",
      customerName: "Mother Phone 2",
      email: "mother@example.com",
      phone: "+91 98401 55443",
      serviceRequired: "Architecture Enquiry",
      projectLocation: "Chennai",
      propertyType: "Villa",
      approxBudget: 6500000,
      description: "Need custom villa elevation & interiors",
      status: "New",
      source: "IVAA App",
      sourceAppName: "IVAA Architects & Interiors",
      enquiryCategory: "Service Enquiry",
      propertyId: "",
      propertyTitle: "",
      dedupKey: "ivaa app|service enquiry|9840155443|architecture enquiry",
      submittedAtDisplay: "28 Nov 2026, 10:30 AM",
      createdAt: ts,
    })
  );

  // Unauthenticated & non-admin users CANNOT read, list, update, or delete enquiryIntake (strict PII isolation)
  await assertFails(unauth.collection("enquiryIntake").doc("intake_001").get());
  await assertFails(unauth.collection("enquiryIntake").get());
  await assertFails(cADb.collection("enquiryIntake").get());

  // Malformed intake (e.g. non-New status or missing customerName) is rejected
  await assertFails(
    unauth.collection("enquiryIntake").doc("intake_bad").set({
      enquiryCode: "IVAA-ENQ-BAD",
      userId: "x",
      customerName: "",
      phone: "12",
      serviceRequired: "Hack",
      status: "Converted",
      source: "IVAA App",
      createdAt: ts,
    })
  );

  // BOTH Admin 1 and Admin 2 can read enquiryIntake and promote/delete it
  await assertSucceeds(a1Db.collection("enquiryIntake").get());
  await assertSucceeds(a2Db.collection("enquiryIntake").get());

  // Real Estate: Admin 1 & Admin 2 can create/update/delete; Customers & unauth can read/list ONLY
  await assertSucceeds(
    a1Db.collection("realEstateProperties").doc("prop_001").set({
      propertyCode: "IVAA-RE-101",
      title: "ECR Sea-Facing Luxury Villa",
      propertyType: "Villa",
      listingCategory: "For Sale",
      price: 38500000,
      priceDisplay: "₹3,85,00,000",
      location: "East Coast Road, Chennai",
      areaSqFt: "4200 sq.ft",
      bedrooms: "4 BHK",
      bathrooms: "5 Bath",
      description: "Bespoke courtyard villa by IVAA",
      highlights: "Private pool, landscaped lawn",
      imageUris: [],
      coverDrawableKey: "villa",
      availabilityStatus: "Available",
      featured: true,
      createdByAdminId: "local_admin_ahmed",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(unauth.collection("realEstateProperties").get());
  await assertSucceeds(cADb.collection("realEstateProperties").doc("prop_001").get());
  await assertFails(
    cADb.collection("realEstateProperties").doc("prop_001").update({
      price: 100,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    a2Db.collection("realEstateProperties").doc("prop_001").update({
      availabilityStatus: "Reserved",
      updatedAt: pastDate(500),
    })
  );

  // Admin Accounts, Admin Devices & Mail Queue are strictly Admin-only (both Admin 1 & Admin 2 allowed)
  await assertSucceeds(
    a1Db.collection("adminAccounts").doc("local_admin_ahmed").set({
      adminId: "local_admin_ahmed",
      displayName: "Ahmed Ali",
      email: "mayahmed79@gmail.com",
      phone: "+91 93447 88139",
      linkedAuthUid: ADMIN_UID,
      active: true,
      isPrimary: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    a2Db.collection("adminDevices").doc("local_admin_imaya_dev1").set({
      adminUserId: "local_admin_imaya",
      adminName: "Imaya",
      deviceId: "dev1",
      fcmToken: "fcm_token_imaya_device_1234567890",
      platform: "android",
      active: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    a1Db.collection("mailQueue").doc("mail_001").set({
      toEmails: ["mayahmed79@gmail.com", "imaya@ivaa.in"],
      subject: "NEW CUSTOMER ENQUIRY",
      body: "Customer submitted an enquiry",
      enquiryId: "intake_001",
      source: "IVAA App",
      status: "Queued",
      createdAt: ts,
    })
  );

  await assertFails(unauth.collection("adminAccounts").get());
  await assertFails(cADb.collection("adminAccounts").get());
  await assertFails(unauth.collection("adminDevices").get());
  await assertFails(cADb.collection("adminDevices").get());
  await assertFails(unauth.collection("mailQueue").get());
  await assertFails(cADb.collection("mailQueue").get());
  await assertFails(unauth.collection("customerActivities").get());
  await assertFails(cADb.collection("customerActivities").get());
});

