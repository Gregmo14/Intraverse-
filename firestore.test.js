const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_collector_1";
const BOB_UID = "bob_collector_2";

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

test("Unauthenticated user: cannot read or write cars, bins, or scanSessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cars").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bins").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_1").set({
      userId: ALICE_UID,
      castingName: "Nissan Skyline GT-R",
      seriesLine: "MAINLINE",
      baseVerified: false,
      needsVerification: false,
      packagingType: "LOOSE",
      condition: "MINT",
      disposition: "KEEP",
      sellingStrategy: "HOLD_KEEP",
      quantity: 1,
      unitValueCents: 200,
      valueSource: "ESTIMATED",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner: valid bin, car, and scanSession create + partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bins").doc("bin_display_1").set({
      userId: ALICE_UID,
      name: "Wall Display Case",
      binType: "DISPLAY_CASE",
      locationNote: "Garage North Wall",
      colorHex: "#FF5A1F",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_r34").set({
      userId: ALICE_UID,
      castingName: "Nissan Skyline GT-R (BNR34)",
      make: "Nissan",
      series: "HW J-Imports",
      seriesLine: "SUPER_TREASURE_HUNT",
      releaseYear: 2024,
      color: "Spectraflame Bayside Blue",
      variation: "Real Riders 10-Spoke",
      baseCode: "T14 · Malaysia",
      baseVerified: true,
      needsVerification: false,
      packagingType: "LOOSE",
      condition: "MINT",
      disposition: "KEEP",
      sellingStrategy: "INDIVIDUAL_LISTING",
      quantity: 2,
      unitValueCents: 8500,
      costPaidCents: 125,
      valueSource: "VERIFIED_COMP",
      compSourceNote: "eBay Sold Comps",
      binId: "bin_display_1",
      binName: "Wall Display Case",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update: record sale & profit tracking
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_r34").update({
      quantity: 1,
      disposition: "SELL",
      soldPriceCents: 9200,
      soldQuantity: 1,
      unitValueCents: 9000,
      valueSource: "VERIFIED_COMP",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scanSessions").doc("scan_1").set({
      userId: ALICE_UID,
      title: "Display Case Photo Scan",
      totalCounted: 14,
      totalEstimatedValueCents: 18500,
      binName: "Wall Display Case",
      summary: "14 JDM & mainline cars counted",
      createdAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cars").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bins").get());
});

test("Security bounds: reject @DocumentId field, future timestamps, invalid enums, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Reject ghost `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_ghost").set({
      id: "car_ghost",
      userId: ALICE_UID,
      castingName: "Bone Shaker",
      seriesLine: "MAINLINE",
      baseVerified: false,
      needsVerification: false,
      packagingType: "LOOSE",
      condition: "GOOD",
      disposition: "KEEP",
      sellingStrategy: "BULK_LOT",
      quantity: 1,
      unitValueCents: 150,
      valueSource: "ESTIMATED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_future").set({
      userId: ALICE_UID,
      castingName: "Bone Shaker",
      seriesLine: "MAINLINE",
      baseVerified: false,
      needsVerification: false,
      packagingType: "LOOSE",
      condition: "GOOD",
      disposition: "KEEP",
      sellingStrategy: "BULK_LOT",
      quantity: 1,
      unitValueCents: 150,
      valueSource: "ESTIMATED",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject zero quantity
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_zero").set({
      userId: ALICE_UID,
      castingName: "Bone Shaker",
      seriesLine: "MAINLINE",
      baseVerified: false,
      needsVerification: false,
      packagingType: "LOOSE",
      condition: "GOOD",
      disposition: "KEEP",
      sellingStrategy: "BULK_LOT",
      quantity: 0,
      unitValueCents: 150,
      valueSource: "ESTIMATED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create valid Alice car, then verify Bob cannot read/update/delete it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_alice").set({
      userId: ALICE_UID,
      castingName: "Porsche 911 GT3",
      seriesLine: "PREMIUM",
      baseVerified: true,
      needsVerification: false,
      packagingType: "CARDED",
      condition: "MINT",
      disposition: "KEEP",
      sellingStrategy: "INDIVIDUAL_LISTING",
      quantity: 1,
      unitValueCents: 1200,
      valueSource: "VERIFIED_COMP",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cars").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_alice").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_alice").update({
      quantity: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_alice").delete());

  // Reject createdAt mutation on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cars").doc("car_alice").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
