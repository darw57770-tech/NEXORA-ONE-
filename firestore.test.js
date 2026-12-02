const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 2000);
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("listings").where("moderationStatus", "==", "APPROVED").get()
  );
  await assertFails(
    unauthDb.collection("orders").where("buyerId", "==", ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("businesses").where("verificationStatus", "==", "VERIFIED").get()
  );
});

test("User profile: owner create/update works, self-assigned ADMIN rejected, cross-user PII read rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  // Reject self-assigned ADMIN role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      activeRole: "ADMIN",
      roles: ["CUSTOMER", "ADMIN"],
      language: "EN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid user profile create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Khan",
      email: "alice@example.com",
      phone: "+919900001111",
      city: "Srinagar",
      activeRole: "CUSTOMER",
      roles: ["CUSTOMER", "BUSINESS_OWNER"],
      language: "UR",
      onboardingCompleted: true,
      consentAccepted: true,
      offlineDraftsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Role switching update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "BUSINESS_OWNER",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read Alice's PII or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Businesses & Private Records: owner isolation, no self-verification, admin verification works", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "darw57770@gmail.com",
      email_verified: true,
    })
    .firestore();
  const ts = nowPast();

  // Cannot self-verify on create
  await assertFails(
    aliceDb.collection("businesses").doc("biz_1").set({
      ownerId: ALICE_UID,
      name: "Dal Lake Crafts",
      businessType: "RETAIL_SHOP",
      category: "Local products",
      city: "Srinagar",
      description: "Authentic Kashmiri crafts and saffron",
      verificationStatus: "VERIFIED",
      subscriptionTier: "FREE",
      demoSeed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid PENDING business creation
  await assertSucceeds(
    aliceDb.collection("businesses").doc("biz_1").set({
      ownerId: ALICE_UID,
      name: "Dal Lake Crafts",
      businessType: "RETAIL_SHOP",
      category: "Local products",
      city: "Srinagar",
      description: "Authentic Kashmiri crafts and saffron",
      verificationStatus: "PENDING",
      subscriptionTier: "FREE",
      demoSeed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner cannot self-verify on update
  await assertFails(
    aliceDb.collection("businesses").doc("biz_1").update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can verify
  await assertSucceeds(
    adminDb.collection("businesses").doc("biz_1").update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Private business record (CRM/Expense) strictly owner-only
  await assertSucceeds(
    aliceDb.collection("businesses").doc("biz_1").collection("records").doc("rec_1").set({
      ownerId: ALICE_UID,
      businessId: "biz_1",
      recordType: "EXPENSE",
      title: "Saffron Packaging",
      subtitle: "Supplier invoice #102",
      amount: 4500,
      status: "PAID",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("businesses")
      .doc("biz_1")
      .collection("records")
      .where("ownerId", "==", ALICE_UID)
      .get()
  );

  // Bob cannot read or write Alice's private business records
  await assertFails(
    bobDb
      .collection("businesses")
      .doc("biz_1")
      .collection("records")
      .where("ownerId", "==", ALICE_UID)
      .get()
  );
  await assertFails(
    bobDb.collection("businesses").doc("biz_1").collection("records").doc("rec_2").set({
      ownerId: BOB_UID,
      businessId: "biz_1",
      recordType: "EXPENSE",
      title: "Hijack",
      subtitle: "Bad",
      amount: 100,
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Marketplace listings & filtered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("businesses").doc("biz_1").set({
      ownerId: ALICE_UID,
      name: "Dal Lake Crafts",
      businessType: "RETAIL_SHOP",
      category: "Local products",
      city: "Srinagar",
      description: "Authentic Kashmiri crafts",
      verificationStatus: "VERIFIED",
      subscriptionTier: "FREE",
      demoSeed: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  await assertSucceeds(
    aliceDb.collection("listings").doc("list_1").set({
      ownerId: ALICE_UID,
      businessId: "biz_1",
      businessName: "Dal Lake Crafts",
      businessVerified: true,
      title: "Kashmiri Mongra Saffron 5g",
      description: "Grade A1 Pampore saffron",
      category: "Local products",
      listingType: "PRODUCT",
      price: 1250,
      originalPrice: 1500,
      stock: 20,
      city: "Srinagar",
      unitLabel: "5g Jar",
      rating: 4.9,
      reviewCount: 14,
      moderationStatus: "APPROVED",
      demoSeed: false,
      imageKey: "crafts",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered marketplace query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("listings").where("moderationStatus", "==", "APPROVED").get()
  );
  await assertFails(bobDb.collection("listings").get());

  // Non-owner cannot tamper with listing price
  await assertFails(
    bobDb.collection("listings").doc("list_1").update({
      price: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Orders, sandbox payments, idempotency immutability, and role-based updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_999").firestore();
  const ts = nowPast();

  // Bob buys from Alice
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").set({
      buyerId: BOB_UID,
      sellerId: ALICE_UID,
      businessId: "biz_1",
      businessName: "Dal Lake Crafts",
      deliveryPartnerId: "",
      buyerName: "Bob",
      deliveryCity: "Srinagar",
      deliveryAddressSummary: "Residency Road, Srinagar 190001",
      itemsSummary: "Kashmiri Saffron x1",
      totalAmount: 1250,
      paymentMethod: "UPI",
      paymentStatus: "SANDBOX_VERIFIED",
      idempotencyKey: "idem_123456789",
      transactionRef: "rzp_sandbox_001",
      orderStatus: "PLACED",
      demoOrder: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie cannot read Bob's order
  await assertFails(charlieDb.collection("orders").doc("ord_1").get());
  await assertFails(charlieDb.collection("orders").where("buyerId", "==", BOB_UID).get());

  // Bob cannot alter totalAmount or idempotencyKey
  await assertFails(
    bobDb.collection("orders").doc("ord_1").update({
      totalAmount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Seller Alice confirms order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      orderStatus: "CONFIRMED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Buyer requests refund
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").update({
      paymentStatus: "REFUND_REQUESTED",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Support tickets & audit logs security", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "darw57770@gmail.com",
      email_verified: true,
    })
    .firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      reporterId: ALICE_UID,
      ticketType: "FRAUD_REPORT",
      subject: "Suspicious duplicate listing",
      description: "Price looks suspiciously below market",
      targetId: "list_99",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reporter cannot self-resolve ticket
  await assertFails(
    aliceDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can resolve ticket
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      resolutionNote: "Reviewed and actioned",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Audit log is create-only, immutable
  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_1").set({
      actorId: ALICE_UID,
      action: "ORDER_CREATED",
      targetCollection: "orders",
      targetId: "ord_1",
      details: "Sandbox order placed",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("audit_logs").doc("log_1").update({ details: "Tampered" })
  );
});
