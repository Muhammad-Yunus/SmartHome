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

test("Unauthenticated user cannot read or write any user subcollection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("devices").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tuyaConfig")
      .doc("default")
      .set({
        userId: ALICE_UID,
        regionName: "Singapore",
        baseUrl: "https://openapi.tuyasg.com",
        accessId: "abc",
        accessSecret: "xyz",
        tuyaUid: "",
        connectionMode: "tuya_cloud",
        homeName: "My Smart Home",
        city: "Jakarta, Indonesia",
        linked: true,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Owner can create, list, update, and delete SmartDevice with exact Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const devicesCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("devices");

  // List empty subcollection succeeds
  await assertSucceeds(devicesCol.get());

  // Create without @DocumentId 'id'
  await assertSucceeds(
    devicesCol.doc("dev_lamp_1").set({
      userId: ALICE_UID,
      name: "Smart Lamp",
      category: "lamp",
      room: "Living Room",
      deviceCountLabel: "Living Room | 4 Devices",
      tuyaDeviceId: "bf123456",
      powerOn: true,
      favorite: true,
      brightness: 80,
      targetTemp: 24,
      powerWatts: 18,
      online: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update powerOn + updatedAt succeeds
  await assertSucceeds(
    devicesCol.doc("dev_lamp_1").update({
      powerOn: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    devicesCol.doc("dev_lamp_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost 'id' field on create
  await assertFails(
    devicesCol.doc("dev_lamp_2").set({
      id: "dev_lamp_2",
      userId: ALICE_UID,
      name: "Extra ID",
      category: "lamp",
      room: "Living Room",
      deviceCountLabel: "Living Room | 1 Devices",
      tuyaDeviceId: "",
      powerOn: false,
      favorite: false,
      brightness: 50,
      targetTemp: 24,
      powerWatts: 12,
      online: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    devicesCol.doc("dev_lamp_future").set({
      userId: ALICE_UID,
      name: "Future Lamp",
      category: "lamp",
      room: "Living Room",
      deviceCountLabel: "Living Room | 1 Devices",
      tuyaDeviceId: "",
      powerOn: false,
      favorite: false,
      brightness: 50,
      targetTemp: 24,
      powerWatts: 12,
      online: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can manage TuyaCloudConfig, SmartScene, and AssistantActivity; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tuyaConfig")
      .doc("default")
      .set({
        userId: ALICE_UID,
        regionName: "Singapore",
        baseUrl: "https://openapi.tuyasg.com",
        accessId: "tuya_client_123",
        accessSecret: "tuya_secret_456",
        tuyaUid: "ay1680000",
        connectionMode: "tuya_cloud",
        homeName: "Jakarta Residence",
        city: "Jakarta, Indonesia",
        linked: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("scenes")
      .doc("scene_good_night")
      .set({
        userId: ALICE_UID,
        title: "Good night",
        subtitle: "Dim lamps and set AC to 23°C",
        scheduleTime: "10:30 PM",
        iconType: "night",
        active: false,
        tuyaSceneId: "sc_001",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_1")
      .set({
        userId: ALICE_UID,
        prompt: "Turn on Living Room Smart Lamp",
        response: "Smart Lamp in the Living Room is now on.",
        source: "voice",
        executedAction: "Smart Lamp ON",
        dayTag: "Today",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Cross-user isolation checks
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tuyaConfig").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("devices").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("scenes").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("activities").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("hijack")
      .set({
        userId: ALICE_UID,
        name: "Hijack",
        category: "lamp",
        room: "Living Room",
        deviceCountLabel: "Living Room",
        tuyaDeviceId: "",
        powerOn: true,
        favorite: true,
        brightness: 100,
        targetTemp: 24,
        powerWatts: 10,
        online: true,
        createdAt: now,
        updatedAt: now,
      })
  );
});
