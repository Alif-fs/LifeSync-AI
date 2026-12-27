const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_lifesync_123";
const BOB_UID = "bob_lifesync_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users cannot read or write any LifeSync collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_metrics")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_metrics")
      .doc("m1")
      .set({
        userId: ALICE_UID,
        metricType: "HEART_RATE",
        value: 72,
        unit: "bpm",
        source: "PHONE_MANUAL",
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("UserProfile: owner create, partial update, shadow field & future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayesha",
      preferredLanguage: "bn",
      themeMode: "DARK",
      unitSystem: "METRIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack" })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Listing users denied
  await assertFails(aliceDb.collection("users").get());
});

test("HealthMetrics: valid CRUD, empty list allowed, invalid bounds & extra id field denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Empty subcollection list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_metrics").get()
  );

  // Valid blood pressure entry
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_metrics")
      .doc("bp_1")
      .set({
        userId: ALICE_UID,
        metricType: "BLOOD_PRESSURE",
        value: 118,
        secondaryValue: 76,
        unit: "mmHg",
        note: "Morning check",
        source: "PHONE_MANUAL",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_metrics")
      .doc("hr_bad")
      .set({
        id: "hr_bad",
        userId: ALICE_UID,
        metricType: "HEART_RATE",
        value: 68,
        unit: "bpm",
        source: "PHONE_MANUAL",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Out-of-range value rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_metrics")
      .doc("hr_huge")
      .set({
        userId: ALICE_UID,
        metricType: "HEART_RATE",
        value: 999,
        unit: "bpm",
        source: "PHONE_MANUAL",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_metrics")
      .doc("bp_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_metrics")
      .get()
  );

  // Immutable metricType cannot change on update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("health_metrics")
      .doc("bp_1")
      .update({
        metricType: "HEART_RATE",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("NutritionLogs & ActivityLogs: Kotlin-aligned create, list, delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("nutrition_logs")
      .doc("meal_1")
      .set({
        userId: ALICE_UID,
        title: "Dal & Rice",
        mealType: "LUNCH",
        calories: 480,
        proteinGrams: 18,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("nutrition_logs")
      .orderBy("createdAt", "desc")
      .get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activity_logs")
      .doc("act_1")
      .set({
        userId: ALICE_UID,
        title: "Evening Walk",
        activityType: "WALKING",
        durationMinutes: 30,
        steps: 3200,
        distanceKm: 2.4,
        caloriesBurned: 140,
        source: "PHONE_MANUAL",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activity_logs")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Invalid durationMinutes (0) rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activity_logs")
      .doc("act_bad")
      .set({
        userId: ALICE_UID,
        title: "Zero Walk",
        activityType: "WALKING",
        durationMinutes: 0,
        source: "PHONE_MANUAL",
        createdAt: now,
        updatedAt: now,
      })
  );
});
