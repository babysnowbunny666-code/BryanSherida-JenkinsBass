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

test("Unauthenticated user: cannot read or write profiles, journalEntries, or meditationLogs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("journalEntries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meditationLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauthorized",
      totalMeditationMinutes: 0,
      sessionsCompleted: 0,
      favoriteChantIds: [],
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("UserProfile: owner create, partial updates, and security boundaries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Morning Spirit",
      spiritFocus: "Gratitude & Grounding",
      totalMeditationMinutes: 0,
      sessionsCompleted: 0,
      favoriteChantIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Action: update profile focus
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Cedar Listener",
      spiritFocus: "Walking in Balance",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action: update favorite chants
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      favoriteChantIds: ["chant_dawn_cedar", "chant_earth_heartbeat"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action: increment meditation stats
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalMeditationMinutes: 15,
      sessionsCompleted: 1,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacker",
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      spiritFocus: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("JournalEntry: owner create, list, update, delete, and schema enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const journalRef = aliceDb.collection("users").doc(ALICE_UID).collection("journalEntries");

  // Create without optional fields (null values stripped by Kotlin .filterValues { it != null })
  await assertSucceeds(
    journalRef.doc("entry_1").set({
      userId: ALICE_UID,
      title: "Sunrise Cedar Breath",
      reflectionText: "Sat quietly facing East, grateful for morning light.",
      direction: "EAST",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create with optional fields
  await assertSucceeds(
    journalRef.doc("entry_2").set({
      userId: ALICE_UID,
      title: "River Patience",
      reflectionText: "Listening to the water teaching patience and flow.",
      direction: "SOUTH",
      wisdomPrompt: "Walk gently upon Mother Earth.",
      aiInsight: "Deep contemplation reflection.",
      chantId: "chant_river_blessing",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection
  await assertSucceeds(journalRef.get());

  // Partial update: edit reflection
  await assertSucceeds(
    journalRef.doc("entry_1").update({
      title: "Sunrise Cedar Breath (Updated)",
      reflectionText: "Renewed stillness and warmth.",
      direction: "CENTER",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: attach AI insight
  await assertSucceeds(
    journalRef.doc("entry_1").update({
      aiInsight: "Contemplating the Eastern light brings clarity.",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    journalRef.doc("entry_bad_id").set({
      id: "entry_bad_id",
      userId: ALICE_UID,
      title: "Bad",
      reflectionText: "Should fail",
      direction: "EAST",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid direction enum
  await assertFails(
    journalRef.doc("entry_bad_dir").set({
      userId: ALICE_UID,
      title: "Bad Dir",
      reflectionText: "Should fail",
      direction: "UPWARD",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(journalRef.doc("entry_2").delete());
});

test("MeditationLog: owner create, list, delete; reject update and invalid duration", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const logsRef = aliceDb.collection("users").doc(ALICE_UID).collection("meditationLogs");

  await assertSucceeds(
    logsRef.doc("log_1").set({
      userId: ALICE_UID,
      chantId: "chant_dawn_cedar",
      chantTitle: "Dawn Cedar Greeting",
      durationMinutes: 10,
      direction: "EAST",
      createdAt: created,
    })
  );

  await assertSucceeds(logsRef.get());

  // Meditation logs are immutable once recorded
  await assertFails(
    logsRef.doc("log_1").update({
      durationMinutes: 99,
    })
  );

  // Invalid duration (0 minutes) rejected
  await assertFails(
    logsRef.doc("log_2").set({
      userId: ALICE_UID,
      chantId: "chant_dawn_cedar",
      chantTitle: "Dawn Cedar Greeting",
      durationMinutes: 0,
      direction: "EAST",
      createdAt: created,
    })
  );

  await assertSucceeds(logsRef.doc("log_1").delete());
});

test("Cross-user isolation: Alice cannot read or write Bob's documents", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Spirit",
      totalMeditationMinutes: 20,
      sessionsCompleted: 2,
      favoriteChantIds: [],
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("journalEntries").doc("bob_entry").set({
      userId: BOB_UID,
      title: "Bob Private",
      reflectionText: "Private reflection",
      direction: "NORTH",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("meditationLogs").doc("bob_log").set({
      userId: BOB_UID,
      chantId: "chant_north_star",
      chantTitle: "Northern Stillness",
      durationMinutes: 12,
      direction: "NORTH",
      createdAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ displayName: "Hijack" }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("journalEntries").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("journalEntries").doc("bob_entry").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("journalEntries").doc("bob_entry").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("meditationLogs").get());
});
