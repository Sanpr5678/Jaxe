const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sanpr11";
const ADMIN_EMAIL = "ytr66202@gmail.com";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write wallets, handles, or transactions", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("wallets").doc(ALICE_UID).get());
  await assertFails(db.collection("handles").doc("sanpr11").get());
  await assertFails(
    db.collection("transactions").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice01",
      displayName: "Alice",
      walletCode: "IND-1111-AAAA",
      role: "user",
      balanceJax: 0,
      balanceInr: 0,
      balanceUsd: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Regular user can create zero-balance wallet and cannot self-mint or claim sanpr11", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid create
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice01",
      displayName: "Alice",
      walletCode: "IND-1111-AAAA",
      role: "user",
      balanceJax: 0,
      balanceInr: 0,
      balanceUsd: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Reject self-granted balance
  await assertFails(
    testEnv.authenticatedContext(BOB_UID).firestore().collection("wallets").doc(BOB_UID).set({
      userId: BOB_UID,
      handle: "bob01",
      displayName: "Bob",
      walletCode: "IND-2222-BBBB",
      role: "user",
      balanceJax: 500,
      balanceInr: 0,
      balanceUsd: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Reject claiming sanpr11 or admin role
  await assertFails(
    testEnv.authenticatedContext(BOB_UID).firestore().collection("wallets").doc(BOB_UID).set({
      userId: BOB_UID,
      handle: "sanpr11",
      displayName: "Fake Admin",
      walletCode: "IND-3333-CCCC",
      role: "admin",
      balanceJax: 0,
      balanceInr: 0,
      balanceUsd: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Reject unverified email spoofing admin
  await assertFails(
    spoofedAdminContext().firestore().collection("wallets").doc("spoof_uid").set({
      userId: "spoof_uid",
      handle: "sanpr11",
      displayName: "Spoof",
      walletCode: "IND-4444-DDDD",
      role: "admin",
      balanceJax: 99999,
      balanceInr: 0,
      balanceUsd: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Verified sanpr11 admin can create admin wallet, mint free currency, and log ADMIN_MINT tx", async () => {
  const admDb = adminContext().firestore();

  await assertSucceeds(
    admDb.collection("wallets").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      handle: "sanpr11",
      displayName: "Sanpr11 Admin",
      walletCode: "IND-0001-ADMN",
      role: "admin",
      balanceJax: 0,
      balanceInr: 0,
      balanceUsd: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    admDb.collection("handles").doc("sanpr11").set({
      userId: ADMIN_UID,
      handle: "sanpr11",
      displayName: "Sanpr11 Admin",
      walletCode: "IND-0001-ADMN",
      verifiedAdmin: true,
      directoryVisible: true,
      updatedAt: pastDate(),
    })
  );

  // Seed Alice wallet
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice01",
      displayName: "Alice",
      walletCode: "IND-1111-AAAA",
      role: "user",
      balanceJax: 0,
      balanceInr: 0,
      balanceUsd: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Admin mints 1000 JAX to Alice atomically with ADMIN_MINT ledger entry
  const batch = admDb.batch();
  batch.update(admDb.collection("wallets").doc(ALICE_UID), {
    balanceJax: 1000,
    lastTxId: "tx_mint_001",
    updatedAt: pastDate(),
  });
  batch.set(admDb.collection("transactions").doc("tx_mint_001"), {
    senderId: ADMIN_UID,
    senderHandle: "sanpr11",
    recipientId: ALICE_UID,
    recipientHandle: "alice01",
    participantUids: [ADMIN_UID, ALICE_UID],
    type: "ADMIN_MINT",
    currency: "JAX",
    amount: 1000,
    note: "Free welcome JAX",
    status: "COMPLETED",
    createdAt: pastDate(),
  });
  await assertSucceeds(batch.commit());

  // Non-admin cannot forge ADMIN_MINT
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("transactions").doc("tx_fake_mint").set({
      senderId: ALICE_UID,
      senderHandle: "alice01",
      recipientId: ALICE_UID,
      recipientHandle: "alice01",
      participantUids: [ALICE_UID],
      type: "ADMIN_MINT",
      currency: "INR",
      amount: 50000,
      status: "COMPLETED",
      createdAt: pastDate(),
    })
  );
});

test("Atomic double-entry P2P transfer succeeds; tampered delta or cross-user read fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice01",
      displayName: "Alice",
      walletCode: "IND-1111-AAAA",
      role: "user",
      balanceJax: 200,
      balanceInr: 1000,
      balanceUsd: 50,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("wallets").doc(BOB_UID).set({
      userId: BOB_UID,
      handle: "bob01",
      displayName: "Bob",
      walletCode: "IND-2222-BBBB",
      role: "user",
      balanceJax: 10,
      balanceInr: 0,
      balanceUsd: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cross-user private wallet read denied
  await assertFails(aliceDb.collection("wallets").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("wallets").get());

  // Valid atomic transfer: Alice sends 75 JAX to Bob
  const goodBatch = aliceDb.batch();
  goodBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    balanceJax: 125,
    lastTxId: "tx_send_001",
    updatedAt: pastDate(),
  });
  goodBatch.update(aliceDb.collection("wallets").doc(BOB_UID), {
    balanceJax: 85,
    lastTxId: "tx_send_001",
    updatedAt: pastDate(),
  });
  goodBatch.set(aliceDb.collection("transactions").doc("tx_send_001"), {
    senderId: ALICE_UID,
    senderHandle: "alice01",
    recipientId: BOB_UID,
    recipientHandle: "bob01",
    participantUids: [ALICE_UID, BOB_UID],
    type: "TRANSFER",
    currency: "JAX",
    amount: 75,
    note: "Dinner split",
    status: "COMPLETED",
    createdAt: pastDate(),
  });
  await assertSucceeds(goodBatch.commit());

  // Tampered transfer (credits Bob more than Alice debited) must fail
  const badBatch = aliceDb.batch();
  badBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    balanceJax: 120,
    lastTxId: "tx_bad_001",
    updatedAt: pastDate(),
  });
  badBatch.update(aliceDb.collection("wallets").doc(BOB_UID), {
    balanceJax: 5000,
    lastTxId: "tx_bad_001",
    updatedAt: pastDate(),
  });
  badBatch.set(aliceDb.collection("transactions").doc("tx_bad_001"), {
    senderId: ALICE_UID,
    senderHandle: "alice01",
    recipientId: BOB_UID,
    recipientHandle: "bob01",
    participantUids: [ALICE_UID, BOB_UID],
    type: "TRANSFER",
    currency: "JAX",
    amount: 5,
    status: "COMPLETED",
    createdAt: pastDate(),
  });
  await assertFails(badBatch.commit());

  // Transaction history query scoped to participantUids succeeds; unfiltered fails
  await assertSucceeds(
    aliceDb.collection("transactions").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("transactions").get());

  // Ledger is immutable
  await assertFails(
    aliceDb.collection("transactions").doc("tx_send_001").update({ amount: 1 })
  );
  await assertFails(aliceDb.collection("transactions").doc("tx_send_001").delete());
});

test("Atomic currency swap enforces reference rate and updates wallet atomically", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice01",
      displayName: "Alice",
      walletCode: "IND-1111-AAAA",
      role: "user",
      balanceJax: 0,
      balanceInr: 1000,
      balanceUsd: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid swap: 500 INR -> 50 JAX (rate: 1 JAX = 10 INR)
  const swapBatch = aliceDb.batch();
  swapBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    balanceInr: 500,
    balanceJax: 50,
    lastTxId: "tx_swap_001",
    updatedAt: pastDate(),
  });
  swapBatch.set(aliceDb.collection("transactions").doc("tx_swap_001"), {
    senderId: ALICE_UID,
    senderHandle: "alice01",
    recipientId: ALICE_UID,
    recipientHandle: "alice01",
    participantUids: [ALICE_UID],
    type: "SWAP",
    currency: "INR",
    amount: 500,
    toCurrency: "JAX",
    toAmount: 50,
    note: "Convert INR to JAX",
    status: "COMPLETED",
    createdAt: pastDate(),
  });
  await assertSucceeds(swapBatch.commit());

  // Unfair swap (500 INR -> 9999 JAX) must fail
  const badSwap = aliceDb.batch();
  badSwap.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    balanceInr: 0,
    balanceJax: 10049,
    lastTxId: "tx_swap_bad",
    updatedAt: pastDate(),
  });
  badSwap.set(aliceDb.collection("transactions").doc("tx_swap_bad"), {
    senderId: ALICE_UID,
    senderHandle: "alice01",
    recipientId: ALICE_UID,
    recipientHandle: "alice01",
    participantUids: [ALICE_UID],
    type: "SWAP",
    currency: "INR",
    amount: 500,
    toCurrency: "JAX",
    toAmount: 9999,
    status: "COMPLETED",
    createdAt: pastDate(),
  });
  await assertFails(badSwap.commit());
});

test("Handles directory allows filtered public lookup without exposing unverified list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("handles").doc("alice01").set({
      userId: ALICE_UID,
      handle: "alice01",
      displayName: "Alice",
      walletCode: "IND-1111-AAAA",
      verifiedAdmin: false,
      directoryVisible: true,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("handles").where("directoryVisible", "==", true).get()
  );
  await assertFails(aliceDb.collection("handles").get());
});
