const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CLIENT_UID = "client_123";
const ARTIST_UID = "artist_456";
const OTHER_UID = "other_789";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write marketplace data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("artworks").where("status", "==", "AVAILABLE").get());
  await assertFails(db.collection("users").doc(CLIENT_UID).get());
  await assertFails(db.collection("orders").doc("ord_1").get());
});

test("User profile isolation and admin self-escalation prevention", async () => {
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    clientDb.collection("users").doc(CLIENT_UID).set({
      userId: CLIENT_UID,
      displayName: "Meera Kapoor",
      role: "CLIENT",
      suspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user read
  await assertFails(otherDb.collection("users").doc(CLIENT_UID).get());

  // Reject ghost field / invalid role
  await assertFails(
    clientDb.collection("users").doc(CLIENT_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    clientDb.collection("users").doc(CLIENT_UID).update({
      suspended: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Artist cannot self-verify; valid artwork listing and query alignment", async () => {
  const artistDb = testEnv.authenticatedContext(ARTIST_UID).firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    artistDb.collection("artists").doc(ARTIST_UID).set({
      userId: ARTIST_UID,
      studioName: "Studio Atelier",
      bio: "Fine art studio",
      location: "Jaipur, India",
      categories: ["Oil Painting"],
      availableForCommission: true,
      verified: true, // forbidden self-verification
      suspended: false,
      ratingAvg: 0,
      reviewCount: 0,
      completedOrdersCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    artistDb.collection("artists").doc(ARTIST_UID).set({
      userId: ARTIST_UID,
      studioName: "Studio Atelier",
      bio: "Fine art studio",
      location: "Jaipur, India",
      categories: ["Oil Painting"],
      availableForCommission: true,
      verified: false,
      suspended: false,
      ratingAvg: 0,
      reviewCount: 0,
      completedOrdersCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    artistDb.collection("artworks").doc("art_1").set({
      artistId: ARTIST_UID,
      artistName: "Studio Atelier",
      title: "Monsoon Courtyard",
      description: "Original oil painting on linen canvas.",
      category: "Oil Painting",
      medium: "Oil on linen",
      dimensions: "24 x 36 in",
      priceInr: 12000,
      shippingFeeInr: 650,
      stock: 1,
      status: "AVAILABLE",
      processingDays: 5,
      imageUrls: [],
      featured: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned query succeeds, unfiltered query fails
  await assertSucceeds(clientDb.collection("artworks").where("status", "==", "AVAILABLE").get());
  await assertFails(clientDb.collection("artworks").get());
});

test("Order enforces 10% commission formula on eligible subtotal and blocks fake payment verification", async () => {
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid order: subtotal 2000, commission 200 (10%), artist share 1800, shipping excluded
  await assertSucceeds(
    clientDb.collection("orders").doc("ord_1").set({
      clientId: CLIENT_UID,
      clientName: "Meera",
      artistId: ARTIST_UID,
      artistName: "Atelier",
      orderType: "MARKETPLACE",
      title: "Charcoal Study",
      subtotalInr: 2000,
      shippingFeeInr: 300,
      taxInr: 360,
      discountInr: 0,
      totalInr: 2660,
      platformCommissionRatePct: 10,
      platformCommissionInr: 200,
      artistShareInr: 1800,
      paymentStatus: "PENDING",
      status: "PAYMENT_PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client cannot forge VERIFIED payment status on create or update
  await assertFails(
    clientDb.collection("orders").doc("ord_2").set({
      clientId: CLIENT_UID,
      clientName: "Meera",
      artistId: ARTIST_UID,
      artistName: "Atelier",
      orderType: "MARKETPLACE",
      title: "Charcoal Study",
      subtotalInr: 2000,
      shippingFeeInr: 300,
      taxInr: 360,
      discountInr: 0,
      totalInr: 2660,
      platformCommissionRatePct: 10,
      platformCommissionInr: 200,
      artistShareInr: 1800,
      paymentStatus: "VERIFIED",
      status: "PAYMENT_PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    clientDb.collection("orders").doc("ord_1").update({
      paymentStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Third party cannot read private order or messages
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(otherDb.collection("orders").doc("ord_1").get());
  await assertFails(
    clientDb.collection("payments").doc("pay_1").set({
      orderId: "ord_1",
      clientId: CLIENT_UID,
      artistId: ARTIST_UID,
      amountInr: 2660,
      status: "VERIFIED",
      createdAt: now,
    })
  );
});

test("Messages strictly scoped to order participants", async () => {
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const artistDb = testEnv.authenticatedContext(ARTIST_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    clientDb.collection("messages").doc("msg_1").set({
      orderId: "ord_1",
      senderId: CLIENT_UID,
      senderName: "Meera",
      clientId: CLIENT_UID,
      artistId: ARTIST_UID,
      memberUids: [CLIENT_UID, ARTIST_UID],
      text: "Could we frame this in walnut?",
      readBy: [CLIENT_UID],
      createdAt: now,
    })
  );

  await assertSucceeds(
    artistDb.collection("messages")
      .where("orderId", "==", "ord_1")
      .where("memberUids", "array-contains", ARTIST_UID)
      .get()
  );

  await assertFails(otherDb.collection("messages").doc("msg_1").get());
  await assertFails(
    otherDb.collection("messages")
      .where("orderId", "==", "ord_1")
      .get()
  );
  const otherSnap = await assertSucceeds(
    otherDb.collection("messages")
      .where("orderId", "==", "ord_1")
      .where("memberUids", "array-contains", OTHER_UID)
      .get()
  );
  if (!otherSnap.empty) throw new Error("Non-participant received private messages!");
});
