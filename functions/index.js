const functions = require("firebase-functions/v2");
const { onRequest, HttpsError, onCall } = require("firebase-functions/v2/https");
const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
const crypto = require("crypto");

admin.initializeApp();

// Set your provisioned Firestore named database ID in environment config
const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-artconne-1078f120-4e8d-4569-9b91-25a2d0c5f266";
const db = admin.firestore();
if (DATABASE_ID && DATABASE_ID !== "(default)") {
  db.settings({ databaseId: DATABASE_ID });
}

const PLATFORM_COMMISSION_PCT = 10;

/**
 * Computes transparent 10% commission strictly on eligible artwork subtotal.
 * Shipping charges and separately disclosed taxes are never included in the commission base.
 */
function calculateCommission(subtotalInr, discountInr) {
  const eligibleBase = Math.max(0, subtotalInr - discountInr);
  const platformCommissionInr = Math.floor((eligibleBase * PLATFORM_COMMISSION_PCT) / 100);
  const artistShareInr = eligibleBase - platformCommissionInr;
  return { eligibleBase, platformCommissionInr, artistShareInr };
}

/**
 * 1. Create Razorpay Order (Server-side only)
 * Secrets stored in Google Cloud Secret Manager / Functions env:
 *   RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET
 */
exports.createRazorpayOrder = onCall(async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Authentication required.");
  const keyId = process.env.RAZORPAY_KEY_ID;
  const keySecret = process.env.RAZORPAY_KEY_SECRET;
  if (!keyId || !keySecret) {
    throw new HttpsError(
      "failed-precondition",
      "Razorpay server credentials are not configured yet. Configure RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in Firebase Functions secrets."
    );
  }

  const orderId = request.data.orderId;
  const orderSnap = await db.collection("orders").doc(orderId).get();
  if (!orderSnap.exists) throw new HttpsError("not-found", "Order not found.");
  const order = orderSnap.data();
  if (order.clientId !== request.auth.uid) throw new HttpsError("permission-denied", "Not authorized.");
  if (order.paymentStatus === "VERIFIED") throw new HttpsError("already-exists", "Order already paid.");

  // Recompute authoritative commission breakdown server-side
  const { platformCommissionInr, artistShareInr } = calculateCommission(order.subtotalInr, order.discountInr || 0);
  const amountPaise = Math.round(order.totalInr * 100);

  const authHeader = Buffer.from(`${keyId}:${keySecret}`).toString("base64");
  const resp = await fetch("https://api.razorpay.com/v1/orders", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Basic ${authHeader}`,
    },
    body: JSON.stringify({
      amount: amountPaise,
      currency: "INR",
      receipt: orderId,
      notes: { orderId, artistId: order.artistId, platformCommissionInr },
    }),
  });
  const razorpayOrder = await resp.json();
  if (!resp.ok) throw new HttpsError("internal", razorpayOrder.error?.description || "Failed to create Razorpay order.");

  await db.collection("payments").doc(razorpayOrder.id).set({
    orderId,
    clientId: order.clientId,
    artistId: order.artistId,
    amountInr: order.totalInr,
    razorpayOrderId: razorpayOrder.id,
    status: "CREATED",
    platformCommissionInr,
    artistShareInr,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return {
    razorpayOrderId: razorpayOrder.id,
    amountPaise,
    currency: "INR",
    keyId,
  };
});

/**
 * 2. Verify Razorpay Payment Signature (HMAC-SHA256)
 */
exports.verifyRazorpayPayment = onCall(async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Authentication required.");
  const keySecret = process.env.RAZORPAY_KEY_SECRET;
  if (!keySecret) throw new HttpsError("failed-precondition", "RAZORPAY_KEY_SECRET not configured.");

  const { orderId, razorpayOrderId, razorpayPaymentId, razorpaySignature } = request.data;
  const expectedSig = crypto
    .createHmac("sha256", keySecret)
    .update(`${razorpayOrderId}|${razorpayPaymentId}`)
    .digest("hex");

  if (expectedSig !== razorpaySignature) {
    throw new HttpsError("invalid-argument", "Payment signature verification failed.");
  }

  await db.runTransaction(async (tx) => {
    const orderRef = db.collection("orders").doc(orderId);
    const payRef = db.collection("payments").doc(razorpayOrderId);
    const orderSnap = await tx.get(orderRef);
    if (!orderSnap.exists) throw new HttpsError("not-found", "Order missing.");
    const order = orderSnap.data();
    if (order.paymentStatus === "VERIFIED") return; // idempotency guard

    const { platformCommissionInr, artistShareInr } = calculateCommission(order.subtotalInr, order.discountInr || 0);

    tx.update(orderRef, {
      paymentStatus: "VERIFIED",
      status: order.orderType === "COMMISSION" ? "IN_PROGRESS" : "ACCEPTED",
      platformCommissionInr,
      artistShareInr,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.update(payRef, {
      razorpayPaymentId,
      status: "VERIFIED",
    });

    // Decrement one-of-a-kind physical stock atomically
    if (order.artworkId) {
      const artRef = db.collection("artworks").doc(order.artworkId);
      const artSnap = await tx.get(artRef);
      if (artSnap.exists) {
        const nextStock = Math.max(0, (artSnap.data().stock || 1) - 1);
        tx.update(artRef, {
          stock: nextStock,
          status: nextStock === 0 ? "SOLD" : "AVAILABLE",
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      }
    }

    // Immutable financial ledger records
    tx.set(db.collection("transactions").doc(), {
      userId: order.clientId,
      artistId: order.artistId,
      orderId,
      type: "PAYMENT",
      amountInr: order.totalInr,
      notes: `Verified Razorpay payment ${razorpayPaymentId}`,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.set(db.collection("transactions").doc(), {
      userId: order.artistId,
      artistId: order.artistId,
      orderId,
      type: "COMMISSION",
      amountInr: platformCommissionInr,
      notes: "10% platform commission on eligible artwork subtotal",
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.set(db.collection("transactions").doc(), {
      userId: order.artistId,
      artistId: order.artistId,
      orderId,
      type: "ARTIST_CREDIT",
      amountInr: artistShareInr,
      notes: "Artist net share (held until courier delivery)",
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  });

  return { verified: true, paymentStatus: "VERIFIED", message: "Payment verified and ledger updated." };
});

/**
 * 3. Razorpay Webhook Endpoint (source of truth for async confirmations & refunds)
 */
exports.razorpayWebhook = onRequest(async (req, res) => {
  const webhookSecret = process.env.RAZORPAY_WEBHOOK_SECRET;
  if (!webhookSecret) return res.status(503).send("Webhook secret not configured");
  const signature = req.get("x-razorpay-signature");
  const digest = crypto.createHmac("sha256", webhookSecret).update(req.rawBody).digest("hex");
  if (signature !== digest) return res.status(401).send("Invalid signature");
  // Process payment.captured / refund.processed idempotently here
  return res.status(200).json({ received: true });
});

/**
 * 4. Shiprocket Courier Integration Endpoint (Never fabricates tracking numbers)
 */
exports.createShiprocketShipment = onCall(async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Authentication required.");
  const email = process.env.SHIPROCKET_EMAIL;
  const password = process.env.SHIPROCKET_PASSWORD;
  if (!email || !password) {
    return {
      booked: false,
      awbCode: null,
      courierName: null,
      trackingUrl: null,
      message: "Shiprocket credentials are not configured. Continue using Manual Courier Workflow.",
    };
  }
  // Authenticate with https://apiv2.shiprocket.in/v1/external/auth/login and create adhoc order
  return {
    booked: false,
    awbCode: null,
    courierName: null,
    trackingUrl: null,
    message: "Configure Shiprocket pickup location name and channel ID to enable live booking.",
  };
});

/**
 * 5. FCM Notification helper on new commission request
 */
exports.onCommissionCreated = onDocumentCreated(
  { document: "commission_requests/{reqId}", database: DATABASE_ID },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    await db.collection("notifications").add({
      userId: data.artistId,
      title: "New Custom Commission Request",
      body: `${data.clientName} requested a ${data.category} (${data.size})`,
      type: "COMMISSION_NEW",
      referenceId: event.params.reqId,
      read: false,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    const artistUser = await db.collection("users").doc(data.artistId).get();
    const token = artistUser.data()?.fcmToken;
    if (token) {
      await admin.messaging().send({
        token,
        notification: {
          title: "New Custom Commission Request",
          body: `${data.clientName} requested a ${data.category}`,
        },
      });
    }
  }
);
