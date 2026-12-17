const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validWorldData() {
  return {
    worldName: "Aethelgardia",
    tickDay: 14,
    playerCountryId: "aurelia",
    speed: 1,
    countries: [
      {
        id: "aurelia",
        name: "Aurelia",
        treasury: 12500.0,
      },
    ],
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

test("Unauthenticated user cannot read or write saveSlots or preferences", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saveSlots").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saveSlots")
      .doc("slot_1")
      .set({
        userId: ALICE_UID,
        slotName: "Slot 1",
        autoSave: false,
        playerCountryId: "aurelia",
        playerCountryName: "Aurelia",
        worldName: "Aethelgardia",
        gameDay: 1,
        globalRank: 4,
        treasury: 5000,
        worldData: validWorldData(),
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("preferences").get()
  );
});

test("Owner can create, list, update, and delete saveSlots with Kotlin-mirrored payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const slotRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("saveSlots")
    .doc("manual_slot_1");

  await assertSucceeds(
    slotRef.set({
      userId: ALICE_UID,
      slotName: "Aurelia Campaign",
      autoSave: false,
      playerCountryId: "aurelia",
      playerCountryName: "Aurelia",
      worldName: "Aethelgardia",
      gameDay: 14,
      globalRank: 3,
      treasury: 12500.5,
      worldData: validWorldData(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").get()
  );

  await assertSucceeds(
    slotRef.update({
      slotName: "Aurelia Imperial Era",
      gameDay: 42,
      globalRank: 1,
      treasury: 48200.0,
      worldData: validWorldData(),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(slotRef.delete());
});

test("Cross-user access and payload tampering are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saveSlots")
      .doc("autosave")
      .set({
        userId: ALICE_UID,
        slotName: "Auto Save",
        autoSave: true,
        playerCountryId: "aurelia",
        playerCountryName: "Aurelia",
        worldName: "Aethelgardia",
        gameDay: 10,
        globalRank: 5,
        treasury: 9000,
        worldData: validWorldData(),
        createdAt: created,
        updatedAt: created,
      })
  );

  // Bob cannot read, list, update, or delete Alice's saves
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saveSlots").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saveSlots")
      .doc("autosave")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saveSlots")
      .doc("autosave")
      .update({ slotName: "Hacked", updatedAt: new Date(Date.now() - 500) })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saveSlots")
      .doc("ghost_slot")
      .set({
        userId: ALICE_UID,
        slotName: "Ghost",
        autoSave: false,
        playerCountryId: "aurelia",
        playerCountryName: "Aurelia",
        worldName: "Aethelgardia",
        gameDay: 1,
        globalRank: 1,
        treasury: 100,
        worldData: validWorldData(),
        isAdmin: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saveSlots")
      .doc("future_slot")
      .set({
        userId: ALICE_UID,
        slotName: "Future",
        autoSave: false,
        playerCountryId: "aurelia",
        playerCountryName: "Aurelia",
        worldName: "Aethelgardia",
        gameDay: 1,
        globalRank: 1,
        treasury: 100,
        worldData: validWorldData(),
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );
});

test("Owner can create and update user preferences; invalid enums rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const prefRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("preferences")
    .doc("settings");

  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      themeMode: "DARK",
      languageCode: "BN",
      autoSaveIntervalDays: 30,
      preferredSpeed: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    prefRef.update({
      themeMode: "LIGHT",
      languageCode: "EN",
      preferredSpeed: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    prefRef.update({
      languageCode: "FR",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
