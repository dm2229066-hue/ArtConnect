# ArtConnect — Artist Commission & Physical Artwork Marketplace

A native Android two-sided marketplace built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Firebase** for buying original physical artwork and commissioning custom drawings and paintings across India (INR `₹`).

## Key Features
- **Luxury Dark UI**: Obsidian Black (`#0B0B0D`), Dark Charcoal (`#17171B`), Luxury Gold (`#D4AF37`), `Cormorant Garamond` display typography, and `Plus Jakarta Sans` body typography.
- **Role-Based Experience**:
  - **Collector / Client**: Home, Explore, Wishlist, Orders, Profile — browse artists/artwork, add to wishlist/cart, request custom commissions, manage Indian delivery addresses, apply coupons, track courier shipments, chat per order, submit verified-purchase reviews, and request refunds.
  - **Fine Artist**: Dashboard, Portfolio, Orders, Earnings, Profile — create studio profile, publish original physical artwork, manage stock/sold status, accept/quote commissions, upload progress/final links, manage manual courier shipping & tracking IDs, view real ledger earnings, and request payouts.
  - **Admin Console**: Protected server-side by verified admin claim / email & Firestore rules (`admins/{uid}`) — verify/suspend artists, monitor verified GMV & 10% commission, approve/complete payouts, create promo coupons, and resolve reports.
- **Transparent 10% Commission**: Applied strictly to the eligible artwork subtotal (after coupon discount). Shipping charges and separately disclosed taxes are never included in the commission base.
- **Physical Artwork Only**: Includes protective packaging checklist and courier tracking workflow (manual mode until Shiprocket credentials are configured server-side).

## Backend & Security Architecture
- **Firebase Authentication**: Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`).
- **Cloud Firestore**: Named Enterprise database configured via `R.string.firestore_database_id` in `app/src/main/res/values/firebase_applet_config.xml`.
- **Zero-Trust Security Rules**: `/firestore.rules` and `/storage.rules` enforce per-user ownership, participant-only order chats, immutable fields, timestamp bounds, and block client-side payment forgery or self-verification.
- **Cloud Functions (`/functions/index.js`)**:
  - `createRazorpayOrder` & `verifyRazorpayPayment` (HMAC-SHA256 verification)
  - `razorpayWebhook` (authoritative async confirmations)
  - `createShiprocketShipment` (returns safe notice when credentials are unset)
  - `onCommissionCreated` (in-app & FCM notifications)

## Manual Console Setup Required
AI Studio automatically provisions **Cloud Firestore** and **Google Sign-In**. Complete these steps manually in your Firebase Console for full production capability:
1. **Firebase Storage**: Enable Storage and deploy `storage.rules`.
2. **Firebase Cloud Messaging (FCM)**: Enable FCM API and deploy `functions/index.js` on the Blaze plan.
3. **Razorpay Secrets**: Store `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_WEBHOOK_SECRET` in Google Cloud Secret Manager / Firebase Functions secrets. **Never put secret keys in the Android APK.**
4. **Shiprocket Credentials**: Store `SHIPROCKET_EMAIL` and `SHIPROCKET_PASSWORD` in Firebase Functions secrets to enable automated AWB generation.
5. **Email/Password Auth (Optional)**: Enable manually in Firebase Auth if desired.

## Local Build & Testing
```bash
# Run unit tests (commission math, INR formatting, validation)
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Run Firestore Security Rules tests (requires emulator running on port 8085)
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js

# Build Release APK (supply your release keystore via CI environment variables)
KEYSTORE_PATH=/path/to/upload.jks STORE_PASSWORD=*** KEY_PASSWORD=*** ./gradlew :app:assembleRelease
```

## CI/CD
`.github/workflows/build-apk.yml` verifies AGP `9.1.1` in `gradle/libs.versions.toml`, sets up Temurin Java 17 and Gradle `9.3.1`, builds the debug APK, and uploads it as a GitHub Actions artifact on push to `main` or manual dispatch.
