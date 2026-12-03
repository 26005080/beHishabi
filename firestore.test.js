const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function validTxCreatePayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateEpochDay: 20422,
    type: "EXPENSE",
    category: "দৈনিক বাজার",
    description: "চাল ও ডাল",
    amountPaisa: 15050,
    account: "Cash",
    clientCreatedAt: 1764590000000,
    clientUpdatedAt: 1764590000000,
    deleted: false,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write user profiles or transactions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@gmail.com",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set(
      validTxCreatePayload(ALICE_UID)
    )
  );
});

test("Owner can create and partially update user profile; PII and list are locked down", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com" }).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@gmail.com",
      displayName: "Alice",
      createdAt: created,
      updatedAt: created,
      lastSyncedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSyncedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Listing /users collection is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Bob cannot read or mutate Alice's profile (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid Kotlin transaction create, list (including empty), partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions");

  // Empty collection list succeeds without undefined existing() property errors
  await assertSucceeds(colRef.get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(colRef.doc("tx_seed_001").set(validTxCreatePayload(ALICE_UID)));

  // Populated list succeeds
  await assertSucceeds(colRef.get());

  // Valid partial update (preserves createdAt, userId, clientCreatedAt)
  await assertSucceeds(
    colRef.doc("tx_seed_001").update({
      amountPaisa: 25000,
      description: "আপডেট বাজার",
      clientUpdatedAt: 1764590050000,
      deleted: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid soft delete update
  await assertSucceeds(
    colRef.doc("tx_seed_001").update({
      deleted: true,
      clientUpdatedAt: 1764590060000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Security & schema enforcement rejects invalid payloads, ghost fields, immutable edits, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCol = aliceDb.collection("users").doc(ALICE_UID).collection("transactions");

  await assertSucceeds(aliceCol.doc("tx_valid_1").set(validTxCreatePayload(ALICE_UID)));

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_valid_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bob_inject").set(
      validTxCreatePayload(BOB_UID)
    )
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_valid_1").delete()
  );

  // Reject `@DocumentId` `id` field or ghost field in payload
  await assertFails(aliceCol.doc("tx_bad_id").set(validTxCreatePayload(ALICE_UID, { id: "tx_bad_id" })));
  await assertFails(aliceCol.doc("tx_ghost").set(validTxCreatePayload(ALICE_UID, { isAdmin: true })));

  // Reject invalid doc ID characters
  await assertFails(aliceCol.doc("bad id with spaces!").set(validTxCreatePayload(ALICE_UID)));

  // Reject amountPaisa <= 0 or invalid type
  await assertFails(aliceCol.doc("tx_zero").set(validTxCreatePayload(ALICE_UID, { amountPaisa: 0 })));
  await assertFails(aliceCol.doc("tx_bad_type").set(validTxCreatePayload(ALICE_UID, { type: "TRANSFER" })));

  // Reject future createdAt timestamp (> request.time)
  await assertFails(
    aliceCol.doc("tx_future").set(
      validTxCreatePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject immutable field modification on update (createdAt, clientCreatedAt, userId)
  await assertFails(
    aliceCol.doc("tx_valid_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceCol.doc("tx_valid_1").update({
      clientCreatedAt: 12345,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceCol.doc("tx_valid_1").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
