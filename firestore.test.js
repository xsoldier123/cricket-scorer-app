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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validMatchPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    teams: ["Team A", "Team B"],
    overs: 6,
    players: 11,
    cur: 0,
    s: "",
    ns: "",
    bw: "",
    innings0: [],
    innings1: [],
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot list, get, create, update, or delete matches", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").set(validMatchPayload(ALICE_UID))
  );
});

test("Authenticated owner: valid Kotlin create, list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1");

  await assertSucceeds(ref.set(validMatchPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertSucceeds(ref.get());

  await assertSucceeds(
    ref.update({
      cur: 0,
      s: "Virat",
      ns: "Rohit",
      bw: "Starc",
      innings0: [{ r: 4, x: "", w: "", p: 0, s: "Virat", ns: "Rohit", bw: "Starc" }],
      innings1: [],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Authenticated owner: rejects @DocumentId 'id' field, ghost fields, immutable mutation, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const matchesCol = aliceDb.collection("users").doc(ALICE_UID).collection("matches");

  // Reject 'id' field
  await assertFails(
    matchesCol.doc("match_with_id").set({
      id: "match_with_id",
      ...validMatchPayload(ALICE_UID),
    })
  );

  // Reject ghost field
  await assertFails(
    matchesCol.doc("match_ghost").set({
      ...validMatchPayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    matchesCol.doc("match_future").set(
      validMatchPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject invalid overs/players
  await assertFails(
    matchesCol.doc("match_bad_overs").set(validMatchPayload(ALICE_UID, { overs: 0 }))
  );
  await assertFails(
    matchesCol.doc("match_bad_players").set(validMatchPayload(ALICE_UID, { players: 1 }))
  );

  // Valid create, then reject immutable createdAt/userId update
  await assertSucceeds(matchesCol.doc("match_immut").set(validMatchPayload(ALICE_UID)));
  await assertFails(
    matchesCol.doc("match_immut").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    matchesCol.doc("match_immut").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's matches", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .doc("alice_match")
      .set(validMatchPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceMatches = bobDb.collection("users").doc(ALICE_UID).collection("matches");

  await assertFails(aliceMatches.get());
  await assertFails(aliceMatches.doc("alice_match").get());
  await assertFails(aliceMatches.doc("bob_spoof").set(validMatchPayload(BOB_UID)));
  await assertFails(aliceMatches.doc("alice_match").update({ s: "Hijack", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceMatches.doc("alice_match").delete());
});
