const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const ADMIN_UID = "super_admin_uid";
const ADMIN_EMAIL = "eternalai@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
}

function validUserPayload(uid, overrides = {}) {
  const ts = nowMinus(5000);
  return {
    userId: uid,
    memberId: "DFBM10001",
    displayName: "Rajesh Sharma",
    email: "rajesh@example.com",
    emailOtpVerified: true,
    mobileNumber: "+919876543210",
    mobileVerified: true,
    whatsappConsent: true,
    welcomeMessageSent: false,
    userType: "INDIVIDUAL",
    state: "Maharashtra",
    district: "Pune",
    city: "Pune",
    locality: "Kothrud",
    businessVerified: false,
    profileStatus: "ACTIVE",
    subscriptionPlan: "NONE",
    subscriptionStatus: "NONE",
    subscriptionExpiryMillis: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAdPayload(uid, overrides = {}) {
  const ts = nowMinus(5000);
  return {
    sellerUid: uid,
    sellerMemberId: "DFBM10001",
    sellerName: "Rajesh Sharma",
    sellerPhone: "+919876543210",
    modelType: "PRODUCT",
    condition: "USED",
    title: "iPhone 15 Pro 256GB",
    description: "Excellent condition, bill and box available in Pune.",
    category: "Mobiles",
    price: 82000,
    priceLabel: "₹82,000",
    state: "Maharashtra",
    district: "Pune",
    city: "Pune",
    locality: "Kothrud",
    businessVerified: false,
    status: "ACTIVE",
    featured: false,
    boostPlan: "NONE",
    boostExpiryMillis: 0,
    rating: 0,
    reviewCount: 0,
    expiryMillis: Date.now() + 30 * 86400000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("advertisements").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("transactions").get());
  await assertFails(unauthDb.collection("admin_logs").get());
});

test("Only verified eternalai@gmail.com can access Super Admin operations; spoofed or other Gmail accounts rejected", async () => {
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  const otherGmailDb = testEnv.authenticatedContext(BOB_UID, {
    email: "urk.eternalai@gmail.com",
    email_verified: true,
  }).firestore();

  // Verified admin can write app_config, admin_logs, and list all users
  const ts = nowMinus(1000);
  await assertSucceeds(
    verifiedAdminDb.collection("admin_logs").doc("log_1").set({
      action: "ADMIN_LOGIN",
      adminEmail: ADMIN_EMAIL,
      affectedId: ADMIN_UID,
      previousStatus: "LOGGED_OUT",
      newStatus: "LOGGED_IN",
      reason: "Super Admin Google Sign-In",
      createdAt: ts,
    })
  );
  await assertSucceeds(verifiedAdminDb.collection("users").get());

  // Spoofed email_verified=false rejected
  await assertFails(spoofedAdminDb.collection("users").get());
  await assertFails(spoofedAdminDb.collection("admin_logs").get());

  // Other Gmail rejected
  await assertFails(otherGmailDb.collection("users").get());
  await assertFails(otherGmailDb.collection("admin_logs").get());
  await assertFails(
    otherGmailDb.collection("admin_logs").doc("log_2").set({
      action: "ADMIN_LOGIN",
      adminEmail: ADMIN_EMAIL,
      affectedId: BOB_UID,
      previousStatus: "NONE",
      newStatus: "HACK",
      reason: "Attempted escalation",
      createdAt: ts,
    })
  );
});

test("User profile isolation, anti-self-escalation, and atomic subscription purchase", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "rajesh@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  // Cannot self-assign businessVerified = true or free PREMIUM plan on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(ALICE_UID, { businessVerified: true })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(ALICE_UID, { subscriptionPlan: "PREMIUM" })
    )
  );

  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // PII isolation: Bob cannot read Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Atomic batch: create transaction + activate Starter plan succeeds
  const batch = aliceDb.batch();
  const txRef = aliceDb.collection("transactions").doc("tx_starter_1");
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const ts = nowMinus(1000);
  batch.set(txRef, {
    userId: ALICE_UID,
    memberId: "DFBM10001",
    memberName: "Rajesh Sharma",
    productType: "SUBSCRIPTION",
    planName: "Starter",
    amount: 100,
    gatewayCharges: 2,
    refundAmount: 0,
    paymentMethod: "UPI",
    paymentGateway: "RAZORPAY",
    gatewayReference: "pay_Rzp123456",
    paymentStatus: "SUCCESSFUL",
    refundStatus: "NONE",
    state: "Maharashtra",
    city: "Pune",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.update(userRef, {
    subscriptionPlan: "STARTER",
    subscriptionStatus: "ACTIVE",
    subscriptionExpiryMillis: Date.now() + 10 * 86400000,
    lastTransactionId: "tx_starter_1",
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());
});

test("Suspended profile cannot publish ads; filtered marketplace queries succeed", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
    await db.collection("users").doc(BOB_UID).set(
      validUserPayload(BOB_UID, { memberId: "DFBM10002", profileStatus: "SUSPENDED" })
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  // Active Alice can publish ad
  await assertSucceeds(
    aliceDb.collection("advertisements").doc("ad_1").set(validAdPayload(ALICE_UID))
  );

  // Suspended Bob cannot publish ad
  await assertFails(
    bobDb.collection("advertisements").doc("ad_2").set(
      validAdPayload(BOB_UID, { sellerMemberId: "DFBM10002" })
    )
  );

  // Filtered active query succeeds; unfiltered query fails for regular users
  await assertSucceeds(
    bobDb.collection("advertisements").where("status", "==", "ACTIVE").get()
  );
  await assertFails(bobDb.collection("advertisements").get());

  // Transactions cannot be deleted even by Admin
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    aliceDb.collection("transactions").doc("tx_keep").set({
      userId: ALICE_UID,
      memberId: "DFBM10001",
      memberName: "Rajesh Sharma",
      productType: "SUBSCRIPTION",
      planName: "Basic",
      amount: 500,
      gatewayCharges: 10,
      refundAmount: 0,
      paymentMethod: "UPI",
      paymentGateway: "RAZORPAY",
      gatewayReference: "pay_Rzp999",
      paymentStatus: "SUCCESSFUL",
      refundStatus: "NONE",
      state: "Maharashtra",
      city: "Pune",
      createdAt: nowMinus(1000),
      updatedAt: nowMinus(1000),
    })
  );
  await assertFails(adminDb.collection("transactions").doc("tx_keep").delete());
});
