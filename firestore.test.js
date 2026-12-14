const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_A = "cust_ahmed_101";
const CUSTOMER_B = "cust_sara_202";
const OWNER_UID = "owner_energia_001";
const OWNER_EMAIL = "yahyahamdieh50@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserProfile(uid, email = "ahmed@hvac.ae") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    fullName: "Ahmed Al Mansoori",
    email,
    phone: "+971501234567",
    company: "Emirates MEP LLC",
    deliveryLocation: "Al Quoz Industrial Area 3, Dubai",
    language: "en",
    notifyQuotations: true,
    notifyOrders: true,
    notifyShipping: true,
    notifyReplies: true,
    notifyPromotions: false,
    favouritePartIds: ["ec-danfoss-032f1206"],
    recentSearches: ["032F1206"],
    recentPartIds: ["ec-danfoss-032f1206"],
    documentNotes: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validQuotation(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    referenceNumber: "EC-2026-4821",
    customerName: "Ahmed Al Mansoori",
    phoneNumber: "+971501234567",
    email: "ahmed@hvac.ae",
    company: "Emirates MEP LLC",
    deliveryLocation: "Dubai Marina",
    equipmentType: "Air-cooled chillers",
    manufacturer: "Danfoss",
    modelNumber: "30XA-352",
    serialNumber: "SN-992014",
    partNumber: "032F1206",
    partName: "EVR 6 Solenoid Valve",
    quantity: 2,
    errorCode: "E42",
    customerNotes: "Urgent rooftop chiller replacement.",
    attachmentLabels: ["nameplate_30xa.jpg"],
    aiMatchStatus: "POSSIBLE_MATCH",
    aiExtractedSummary: "OCR detected 30XA-352 and valve 032F1206",
    aiMatchApproved: false,
    status: "SUBMITTED",
    createdAt: now,
    updatedAt: now,
  };
}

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(CUSTOMER_A).get());
  await assertFails(db.collection("quotationRequests").get());
  await assertFails(db.collection("ownerWorkflows").get());
  await assertFails(db.collection("adminAuditLogs").get());
  await assertFails(
    db.collection("quotationRequests").doc("req_1").set(validQuotation(CUSTOMER_A))
  );
});

test("Customer profile: owner create/update works; ghost role field & cross-user read blocked", async () => {
  const custADb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  const custBDb = testEnv.authenticatedContext(CUSTOMER_B).firestore();

  await assertSucceeds(
    custADb.collection("users").doc(CUSTOMER_A).set(validUserProfile(CUSTOMER_A))
  );
  await assertSucceeds(
    custADb.collection("users").doc(CUSTOMER_A).update({
      language: "ar",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow/privilege-escalation field rejected
  await assertFails(
    custADb.collection("users").doc(CUSTOMER_A).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read rejected
  await assertFails(custBDb.collection("users").doc(CUSTOMER_A).get());
});

test("Quotation requests: customer submit + scoped query succeed; unfiltered query & owner-field tampering fail", async () => {
  const custADb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  const custBDb = testEnv.authenticatedContext(CUSTOMER_B).firestore();

  // Valid create
  await assertSucceeds(
    custADb.collection("quotationRequests").doc("req_1001").set(validQuotation(CUSTOMER_A))
  );

  // Customer cannot self-approve AI match or inject @DocumentId 'id'
  await assertFails(
    custADb.collection("quotationRequests").doc("req_bad").set({
      ...validQuotation(CUSTOMER_A),
      aiMatchApproved: true,
    })
  );
  await assertFails(
    custADb.collection("quotationRequests").doc("req_bad_id").set({
      id: "req_bad_id",
      ...validQuotation(CUSTOMER_A),
    })
  );

  // Scoped customer query succeeds
  await assertSucceeds(
    custADb.collection("quotationRequests").where("userId", "==", CUSTOMER_A).get()
  );

  // Unfiltered list query denied for non-owner customer
  await assertFails(custADb.collection("quotationRequests").get());

  // Cross-user read & tamper denied
  await assertFails(custBDb.collection("quotationRequests").doc("req_1001").get());
  await assertFails(
    custADb.collection("quotationRequests").doc("req_1001").update({
      status: "QUOTATION_PREPARED",
      quotedPriceAed: 10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Email spoofing attack: unverified owner email is denied Owner Dashboard access", async () => {
  const spoofedOwnerDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(spoofedOwnerDb.collection("ownerWorkflows").get());
  await assertFails(spoofedOwnerDb.collection("adminAuditLogs").get());
  await assertFails(spoofedOwnerDb.collection("quotationRequests").get());
});

test("Verified Owner Dashboard: full enquiry review, AI match approval, quote draft, workflow & immutable audit log", async () => {
  const custADb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    custADb.collection("quotationRequests").doc("req_2001").set(validQuotation(CUSTOMER_A))
  );

  // Verified owner can list all customer enquiries
  await assertSucceeds(ownerDb.collection("quotationRequests").get());

  // Verified owner approves AI match, drafts AED quote, and updates status
  await assertSucceeds(
    ownerDb.collection("quotationRequests").doc("req_2001").update({
      aiMatchApproved: true,
      aiMatchStatus: "VERIFIED_MATCH",
      status: "AWAITING_CUSTOMER_APPROVAL",
      quotedPriceAed: 485.0,
      quoteDraftNotes: "In stock Dubai Jebel Ali warehouse, same-day dispatch.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer can now approve their awaiting quotation -> ORDERED
  await assertSucceeds(
    custADb.collection("quotationRequests").doc("req_2001").update({
      status: "ORDERED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Owner workflow creation & customer denial
  const wfPayload = {
    kind: "MISSING_PRODUCT_INFO",
    title: "Confirm Danfoss 032F1206 coil voltage",
    detail: "Missing 24V vs 230V coil spec in Shopify metafields.",
    relatedPartNumber: "032F1206",
    workflowState: "OPEN",
    createdByUid: OWNER_UID,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  };
  await assertSucceeds(ownerDb.collection("ownerWorkflows").doc("wf_1").set(wfPayload));
  await assertFails(custADb.collection("ownerWorkflows").get());
  await assertFails(custADb.collection("ownerWorkflows").doc("wf_1").get());

  // Owner creates immutable audit log
  const logPayload = {
    actorUid: OWNER_UID,
    actorEmail: OWNER_EMAIL,
    action: "APPROVE_AI_MATCH",
    targetCollection: "quotationRequests",
    targetId: "req_2001",
    summary: "Verified part 032F1206 and prepared quote AED 485.00",
    createdAt: new Date(Date.now() - 500),
  };
  await assertSucceeds(ownerDb.collection("adminAuditLogs").doc("log_1").set(logPayload));

  // Audit logs are strictly immutable — even owner cannot update or delete them
  await assertFails(
    ownerDb.collection("adminAuditLogs").doc("log_1").update({ summary: "Altered" })
  );
  await assertFails(ownerDb.collection("adminAuditLogs").doc("log_1").delete());
  await assertFails(custADb.collection("adminAuditLogs").get());
});

test("Notifications: owner sends update; customer reads & marks as read", async () => {
  const custADb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();

  const notif = {
    userId: CUSTOMER_A,
    type: "QUOTATION_UPDATE",
    title: "Quotation EC-2026-4821 Ready",
    body: "Your quotation for 032F1206 is ready for approval (AED 485.00).",
    referenceId: "EC-2026-4821",
    read: false,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  };

  await assertSucceeds(ownerDb.collection("notifications").doc("notif_1").set(notif));
  await assertSucceeds(
    custADb.collection("notifications").where("userId", "==", CUSTOMER_A).get()
  );
  await assertSucceeds(
    custADb.collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
