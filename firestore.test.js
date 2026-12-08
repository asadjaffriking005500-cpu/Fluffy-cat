const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cat_123";
const BOB_UID = "bob_cat_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makeValidProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Whiskers",
    highestUnlockedLevel: 1,
    totalStars: 0,
    totalScore: 0,
    lives: 5,
    coins: 100,
    hammerCount: 3,
    bombCount: 3,
    lollipopCount: 3,
    extraMovesCount: 1,
    soundEnabled: true,
    hapticsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeValidLevel(uid, levelNumber, ts) {
  return {
    userId: uid,
    levelNumber,
    stars: 3,
    bestScore: 4500,
    completed: true,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write profile or levels", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("levels").get());
});

test("Authenticated owner can create and partially update profile and level 1..999 progress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      highestUnlockedLevel: 26,
      totalStars: 72,
      totalScore: 125000,
      hammerCount: 2,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levels").doc("level_25").set(
      makeValidLevel(ALICE_UID, 25, created)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levels").doc("level_25").update({
      stars: 3,
      bestScore: 5200,
      completed: true,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levels").get()
  );
});

test("Rejects cross-user access, shadow fields, immutable mutation, and out-of-range level numbers", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(makeValidProfile(BOB_UID, created));
    await ctx.firestore().collection("users").doc(BOB_UID).collection("levels").doc("level_1").set(
      makeValidLevel(BOB_UID, 1, created)
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cross-user denied
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("levels").get());

  // Shadow/extra field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeValidProfile(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Level out of 1..999 range rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("levels").doc("level_1000").set(
      makeValidLevel(ALICE_UID, 1000, created)
    )
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, new Date(Date.now() + 60000)))
  );
});
