const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_david_001";
const ARTIST_UID = "artist_alice_002";
const OTHER_UID = "artist_bob_003";
const ADMIN_EMAIL = "davidmizengo8@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validBeatPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    title: "Dark Pulse",
    producer: "D60 Studio",
    genre: "Trap",
    mood: "Dark",
    bpm: 140,
    musicalKey: "F Min",
    rootMidi: 41,
    durationSeconds: 180,
    freeDrop: false,
    coverArtName: "TRAP_CITY",
    tintHex: 0x22e5a93b,
    playsCount: "0",
    releaseLabel: "NEW DROP",
    featured: true,
    tags: ["808", "Dark"],
    description: "Original admin-published instrumental.",
    synthPresetName: "TRAP_DARK",
    waveformBars: [0.4, 0.7, 0.5, 0.85, 0.6],
    priceMp3: 29,
    priceWav: 49,
    priceStems: 99,
    priceExclusive: 399,
    createdBy: uid,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validStoreConfigPayload(uid) {
  return {
    heroBadge: "DROP 01",
    heroTitle: "D60 Official Catalog",
    heroSubtitle: "Fresh instrumentals published by D60.",
    brandTagline: "Official Studio",
    updatedBy: uid,
    updatedAt: new Date(Date.now() - 2000),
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("beats").get());
  await assertFails(db.collection("storeConfig").doc("main").get());
  await assertFails(db.collection("orders").get());
  await assertFails(
    db.collection("beats").doc("b1").set(validBeatPayload("x"))
  );
});

test("Verified admin davidmizengo8@gmail.com can publish, edit, and delete beats & storeConfig", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const payload = validBeatPayload(ADMIN_UID);
  await assertSucceeds(adminDb.collection("beats").doc("beat_1").set(payload));

  // Partial update preserving createdAt/createdBy
  await assertSucceeds(
    adminDb.collection("beats").doc("beat_1").update({
      title: "Dark Pulse v2",
      priceWav: 59,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    adminDb.collection("beats").doc("beat_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Storefront config create & update
  await assertSucceeds(
    adminDb
      .collection("storeConfig")
      .doc("main")
      .set(validStoreConfigPayload(ADMIN_UID))
  );
  await assertSucceeds(
    adminDb.collection("storeConfig").doc("main").update({
      heroTitle: "Updated Studio Banner",
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can delete beat
  await assertSucceeds(adminDb.collection("beats").doc("beat_1").delete());
});

test("Unverified spoofed admin email cannot write beats or storeConfig or read all orders", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("beats").doc("b1").set(validBeatPayload("spoof_uid"))
  );
  await assertFails(
    spoofDb
      .collection("storeConfig")
      .doc("main")
      .set(validStoreConfigPayload("spoof_uid"))
  );
  await assertFails(spoofDb.collection("orders").get());
});

test("Regular artist can read beats/storeConfig but cannot mutate catalog", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("beats")
      .doc("beat_1")
      .set(validBeatPayload(ADMIN_UID));
  });

  const artistDb = testEnv
    .authenticatedContext(ARTIST_UID, {
      email: "artist@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(artistDb.collection("beats").get());
  await assertFails(
    artistDb.collection("beats").doc("beat_2").set(validBeatPayload(ARTIST_UID))
  );
  await assertFails(
    artistDb.collection("beats").doc("beat_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(artistDb.collection("beats").doc("beat_1").delete());
});

test("Extra ghost field and @DocumentId id field are rejected", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertFails(
    adminDb
      .collection("beats")
      .doc("b_ghost")
      .set(validBeatPayload(ADMIN_UID, { extraField: true }))
  );
  await assertFails(
    adminDb
      .collection("beats")
      .doc("b_id")
      .set(validBeatPayload(ADMIN_UID, { id: "b_id" }))
  );
  await assertFails(
    adminDb
      .collection("beats")
      .doc("b_future")
      .set(
        validBeatPayload(ADMIN_UID, {
          updatedAt: new Date(Date.now() + 120000),
        })
      )
  );
});

test("User isolation for favorites, cart, licenses, and orders", async () => {
  const artistDb = testEnv
    .authenticatedContext(ARTIST_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const otherDb = testEnv
    .authenticatedContext(OTHER_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const past = new Date(Date.now() - 2000);

  // Favorites
  await assertSucceeds(
    artistDb
      .collection("users")
      .doc(ARTIST_UID)
      .collection("favorites")
      .doc("beat_1")
      .set({ beatId: "beat_1", createdAt: past })
  );
  await assertFails(
    otherDb
      .collection("users")
      .doc(ARTIST_UID)
      .collection("favorites")
      .get()
  );

  // Cart
  await assertSucceeds(
    artistDb
      .collection("users")
      .doc(ARTIST_UID)
      .collection("cart")
      .doc("beat_1")
      .set({
        beatId: "beat_1",
        beatTitle: "Dark Pulse",
        producer: "D60 Studio",
        tierCode: "WAV",
        price: 49,
        bpm: 140,
        musicalKey: "F Min",
        coverArtName: "TRAP_CITY",
        createdAt: past,
        updatedAt: past,
      })
  );
  await assertFails(
    otherDb.collection("users").doc(ARTIST_UID).collection("cart").get()
  );

  // License record
  await assertSucceeds(
    artistDb
      .collection("users")
      .doc(ARTIST_UID)
      .collection("licenses")
      .doc("lic_1")
      .set({
        userId: ARTIST_UID,
        licenseCode: "D60-WAV-2026-1234",
        beatId: "beat_1",
        beatTitle: "Dark Pulse",
        producer: "D60 Studio",
        bpm: 140,
        musicalKey: "F Min",
        tierCode: "WAV",
        buyerArtistName: "Alice",
        buyerEmail: "alice@example.com",
        paymentMethod: "Demo",
        pricePaid: 49,
        termsSummary: "D60 License Certificate",
        createdAt: past,
      })
  );
  await assertFails(
    otherDb.collection("users").doc(ARTIST_UID).collection("licenses").get()
  );

  // Orders: artist creates own, cannot list all orders, admin can list all orders
  await assertSucceeds(
    artistDb.collection("orders").doc("ord_1").set({
      userId: ARTIST_UID,
      licenseCode: "D60-WAV-2026-1234",
      beatId: "beat_1",
      beatTitle: "Dark Pulse",
      tierCode: "WAV",
      buyerArtistName: "Alice",
      buyerEmail: "alice@example.com",
      pricePaid: 49,
      paymentMethod: "Demo",
      createdAt: past,
    })
  );
  await assertFails(artistDb.collection("orders").get());
  await assertSucceeds(
    artistDb.collection("orders").where("userId", "==", ARTIST_UID).get()
  );
  await assertFails(otherDb.collection("orders").doc("ord_1").get());
  await assertSucceeds(adminDb.collection("orders").get());
});
