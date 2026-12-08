const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_123";
const WORKER_UID = "worker_456";
const OTHER_UID = "other_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("inventory").get());
  await assertFails(unauthDb.collection("leads").get());
  await assertFails(unauthDb.collection("users").doc(WORKER_UID).get());
  await assertFails(
    unauthDb.collection("inventory").doc("inv_1").set({
      sku: "SKU-1",
      name: "Panel",
      category: "Panels",
      unit: "pcs",
      unitPrice: 1000,
      onHand: 10,
      reserved: 0,
      reorderThreshold: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Worker can create own worker profile, cannot self-escalate to admin, and cannot read other users", async () => {
  const workerDb = testEnv.authenticatedContext(WORKER_UID, {
    email: "worker@klspowersolar.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    workerDb.collection("users").doc(WORKER_UID).set({
      uid: WORKER_UID,
      email: "worker@klspowersolar.com",
      displayName: "Field Worker",
      role: "worker",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-escalation on create
  await assertFails(
    workerDb.collection("users").doc(OTHER_UID).set({
      uid: OTHER_UID,
      email: "worker@klspowersolar.com",
      displayName: "Escalated",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-escalation on update
  await assertFails(
    workerDb.collection("users").doc(WORKER_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject reading another user's profile or listing all users
  await assertFails(workerDb.collection("users").doc(ADMIN_UID).get());
  await assertFails(workerDb.collection("users").get());
});

test("Unverified bootstrap admin email is rejected", async () => {
  const spoofedDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "klspowersolar@klspowersolar.com",
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofedDb.collection("admins").doc(OTHER_UID).set({
      uid: OTHER_UID,
      email: "klspowersolar@klspowersolar.com",
      createdAt: now,
    })
  );
});

test("Verified bootstrap admin can bootstrap admin marker and manage inventory, leads, allocations", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "klspowersolar@klspowersolar.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: "klspowersolar@klspowersolar.com",
      createdAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("inventory").doc("inv_waaree_540").set({
      sku: "KLS-PNL-W540",
      name: "Waaree Bi-33 Bifacial Mono PERC",
      category: "Panels",
      manufacturer: "Waaree Energies",
      wattageOrCapacity: "540 Wp",
      unit: "pcs",
      unitPrice: 14850.0,
      onHand: 120,
      reserved: 20,
      reorderThreshold: 30,
      warehouseLocation: "Bay A1",
      customValues: { dcr_compliant: "true" },
      updatedBy: "klspowersolar@klspowersolar.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject reserved > onHand
  await assertFails(
    adminDb.collection("inventory").doc("inv_waaree_540").update({
      reserved: 150,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Worker can read inventory but cannot write
  const workerDb = testEnv.authenticatedContext(WORKER_UID, {
    email: "worker@klspowersolar.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(workerDb.collection("inventory").get());
  await assertFails(
    workerDb.collection("inventory").doc("inv_waaree_540").update({
      onHand: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("New bootstrap admin ac2113800@gmail.com is allowed and removed email ri96414693@gmail.com is denied", async () => {
  const newAdminDb = testEnv.authenticatedContext("new_admin_uid", {
    email: "ac2113800@gmail.com",
    email_verified: true,
  }).firestore();
  const removedEmailDb = testEnv.authenticatedContext("removed_uid", {
    email: "ri96414693@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    newAdminDb.collection("admins").doc("new_admin_uid").set({
      uid: "new_admin_uid",
      email: "ac2113800@gmail.com",
      createdAt: now,
    })
  );

  await assertFails(
    removedEmailDb.collection("admins").doc("removed_uid").set({
      uid: "removed_uid",
      email: "ri96414693@gmail.com",
      createdAt: now,
    })
  );
});
