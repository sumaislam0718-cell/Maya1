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

test("Unauthenticated user: cannot read or write any user profile or subcollection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      fact: "Likes tea",
      category: "PREFERENCE",
      pinned: true,
      importance: 4,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid profile, memory, activity, and chat message writes succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ariyan",
      companionName: "Maya",
      preferredLanguage: "AUTO",
      voicePitch: 1.08,
      voiceSpeed: 0.98,
      currentEmotion: "HAPPY",
      totalStepsToday: 120,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentEmotion: "LAUGHING",
      totalStepsToday: 250,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      fact: "Prefers Bangla and English mix",
      category: "PREFERENCE",
      pinned: true,
      importance: 5,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").update({
      pinned: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activities").doc("act_1").set({
      userId: ALICE_UID,
      activityType: "MOVEMENT",
      title: "Morning Walk",
      detail: "Walking steadily indoors",
      motionState: "WALKING",
      emotionTag: "EXCITED",
      stepDelta: 85,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "MAYA",
      text: "Ami tomake dekhchi, tumi hatcho!",
      emotion: "HAPPY",
      motionContext: "WALKING",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("activities").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("messages").get());
});

test("Security bounds: reject cross-user access, ghost fields, future timestamps, and invalid @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_a").set({
      userId: ALICE_UID,
      fact: "Loves music",
      category: "PREFERENCE",
      pinned: false,
      importance: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_a").delete());

  // Ghost field & extra @DocumentId `id` denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_ghost").set({
      id: "mem_ghost",
      userId: ALICE_UID,
      fact: "Injected ID",
      category: "PERSONAL",
      pinned: false,
      importance: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activities").doc("act_future").set({
      userId: ALICE_UID,
      activityType: "MOVEMENT",
      title: "Future event",
      detail: "Tampered timestamp",
      motionState: "STILL",
      emotionTag: "HAPPY",
      stepDelta: 0,
      createdAt: new Date(Date.now() + 60000),
    })
  );
});
