# Energia Cooling — Architecture, Shopify, Firebase, Backend API & Release Guide

This document provides the operational, backend, security, and release documentation for the **Energia Cooling** Android application (`com.aistudio.energiacooling.hxkmpz`, connected to `https://www.energiacooling.store`).

---

## 1. Backend API Requirements (Production Deployment)

The Android application is architected so **no sensitive server secrets (Shopify Admin API tokens, FCM service-account keys, or SMTP/WhatsApp business credentials) ever ship in the APK**. To connect full production server-side automation, deploy a thin HTTPS backend (e.g., Cloud Functions for Firebase or Cloud Run) exposing the following endpoints at `ENERGIA_BACKEND_BASE_URL`:

| Endpoint | Method | Auth | Purpose |
| --- | --- | --- | --- |
| `/v1/webhooks/shopify/orders-create` | `POST` | Shopify HMAC-SHA256 header | Receives Shopify order webhooks, writes order status to Firestore, and dispatches FCM order confirmation push notifications. |
| `/v1/webhooks/shopify/orders-fulfilled` | `POST` | Shopify HMAC-SHA256 header | Updates shipping/tracking status and triggers FCM shipment notifications. |
| `/v1/notifications/dispatch` | `POST` | Firebase ID Token (`isAdmin` claim/verified owner) | Sends FCM push messages when an owner updates a quotation stage (e.g. `Quotation prepared`, `Awaiting customer approval`) or approves a marketing campaign (sent strictly to users with `marketingOptIn == true`). |
| `/v1/uploads/scan-and-store` | `POST` | Firebase ID Token + App Check Token | Server-side MIME verification, malware scanning, EXIF stripping, and signed Cloud Storage URLs for large nameplate/document attachments. |
| `/v1/shopify/storefront-proxy` | `POST` | Firebase App Check Token | Optional production proxy for Shopify Storefront GraphQL so Storefront tokens can be rotated server-side without updating the APK. |

**Server-side security requirements:**
- Enforce HTTPS/TLS 1.2+ only (`usesCleartextTraffic="false"` is enforced in `AndroidManifest.xml`).
- Validate Firebase Auth ID tokens (`verifyIdToken`) and App Check tokens (`verifyAppCheckToken`) on every authenticated endpoint.
- Enforce per-IP and per-UID rate limits (mirroring the app's client-side `SlidingWindowRateLimiter`).

---

## 2. Shopify Integration Structure

The Android client integrates directly with **Shopify Storefront GraphQL API (`2024-10`)** in `com.example.data.shopify.ShopifyStorefrontApi` and `CatalogRepository`:

- **Read Catalogue (`products` query):** Fetches live product titles, handles, SKU/part numbers (preserving exact leading zeros such as `032F1206` and `00PPG000012000`), vendors/manufacturers, product types, tags (mapped to Energia Cooling's 9 HVAC equipment categories), confirmed AED prices, verified stock status (`availableForSale` / `quantityAvailable`), and product images.
- **No Invented Data:** If price, stock, delivery estimate, or equipment compatibility is absent from Shopify metafields/tags, the app renders `"Request Quotation"` and omits unconfirmed stock/delivery claims.
- **Cart & Checkout (`cartCreate` mutation):** Builds a live Shopify cart with selected merchandise variant IDs, quantities, and optional discount codes, returning Shopify's hosted HTTPS `checkoutUrl`.
- **Trusted Checkout Launch:** `ExternalIntents.isTrustedCheckoutUrl()` verifies HTTPS and restricts checkout launch exclusively to `energiacooling.store`, `*.myshopify.com`, `shop.app`, and `*.shopify.com` via Android Custom Tabs.
- **Test Fallback Mode:** When `SHOPIFY_STORE_DOMAIN` or `SHOPIFY_STOREFRONT_ACCESS_TOKEN` is left at its placeholder value, `CatalogRepository` serves `TestCatalogData` and displays a prominent **`TEST DATA`** banner across Home and Parts screens.
- **Zero Admin Keys in Client:** Shopify Admin API credentials are **never** placed in `.env`, `BuildConfig`, or the APK.

### Connecting Live Shopify Credentials
1. In Shopify Admin → **Apps and sales channels → Develop apps**, create a custom app with **Storefront API** read-only product & checkout scopes (`unauthenticated_read_product_listings`, `unauthenticated_read_product_inventory`, `unauthenticated_write_checkouts`, `unauthenticated_read_checkouts`).
2. Add these keys in the **Secrets panel in AI Studio** (matching `.env.example`):
   - `SHOPIFY_STORE_DOMAIN=www.energiacooling.store` (or your `*.myshopify.com` storefront domain)
   - `SHOPIFY_STOREFRONT_ACCESS_TOKEN=<your-storefront-token>`
   - `ENERGIA_BACKEND_BASE_URL=<your-https-backend-url>`

---

## 3. Firebase & FCM Configuration Instructions

### Already Provisioned Automatically
- **Firebase Project:** `cs-project-pxvw9c2e` (`app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`)
- **Cloud Firestore Enterprise Database:** `ai-studio-android-energiac-ed26f66c-4520-4524-9b86-9d45ffb3db48`
- **Zero-Trust Security Rules:** `/firestore.rules` & `/firebase-blueprint.json` covering `/users/{uid}`, `/quotations/{quotationId}`, `/ownerWorkflows/{itemId}`, `/adminAuditLogs/{logId}`, `/notifications/{notificationId}`, and `/admins/{uid}`.
- **Firebase Authentication:** Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption` / `GetGoogleIdOption`). Anonymous and email/password auth are disabled.
- **Firebase AI Logic (`Firebase.ai`):** Keyless Gemini integration (`gemini-4-hydrogen` primary + `gemini-3.5-flash-lite` fallback) protected by Firebase App Check.

### Manual Firebase Console Steps for Production & FCM Push
1. **Register Release Keystore Fingerprints:** In Firebase Console → Project Settings → Your Android App (`com.aistudio.energiacooling.hxkmpz`), add your production Play App Signing / upload keystore **SHA-1** and **SHA-256** fingerprints and download the updated `google-services.json`.
2. **Enable Play Integrity for App Check:** In Firebase Console → App Check, register the Play Integrity provider for release builds (replacing debug tokens used during development).
3. **Configure FCM Server Dispatch:**
   - The app already requests Android 13+ `POST_NOTIFICATIONS` permission and renders local status alerts + in-app notification center (`/notifications/{id}`).
   - To enable remote server-push via Firebase Cloud Messaging (FCM), add `firebase-messaging` in `app/build.gradle.kts`, register a `FirebaseMessagingService` to save FCM registration tokens to `/users/{uid}`, and call the **FCM HTTP v1 API** from your backend `/v1/notifications/dispatch` endpoint using a server-side Google Cloud service account.

---

## 4. Signed Release Preparation Instructions

1. **Generate Upload Keystore (locally, never commit to Git):**
   ```bash
   keytool -genkey -v -keystore energia-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. **Provide Release Signing Environment Variables in CI/CD:**
   - `KEYSTORE_PATH=/path/to/energia-upload-key.jks`
   - `STORE_PASSWORD=...`
   - `KEY_PASSWORD=...`
3. **Verify Live Mode:** Ensure real `SHOPIFY_STORE_DOMAIN` and `SHOPIFY_STOREFRONT_ACCESS_TOKEN` are set so `TEST DATA` fallback is never active in production.
4. **Enable R8 / Shrinking for Production Releases (Optional):** Before Play Store submission, verify `@Keep` / `proguard-rules.pro` rules for Firestore POJOs (`QuotationRequest`, `UserProfile`, `OwnerWorkflowItem`, `AdminAuditLog`, `AppNotificationItem`) before turning on `isMinifyEnabled = true`.
5. **Build Android App Bundle (`.aab`):**
   ```bash
   ./gradlew :app:bundleRelease
   ```

---

## 5. Google Play Store Publishing Checklist

- [ ] **App Identity:** Package `com.aistudio.energiacooling.hxkmpz`, title `Energia Cooling` (15 chars, ≤ 30 char limit, no emojis or promotional buzzwords).
- [ ] **Target API Level:** `targetSdk = 36` and `compileSdk = 36` verified.
- [ ] **Permissions Audit:** Only `INTERNET`, `ACCESS_NETWORK_STATE`, `CAMERA` (optional hardware), and `POST_NOTIFICATIONS` declared. Media selection uses zero-permission Android Photo Picker (`PickVisualMedia`); broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`) are strictly absent.
- [ ] **Account & Data Deletion:** In-app `Delete Account & Data` flow is available under **Account → Privacy & Data**, and provide a matching web deletion request URL (`https://www.energiacooling.store/pages/account-deletion`) in Play Console Data Safety.
- [ ] **Data Safety Declaration:** Declare Google Sign-In identity (email, name), customer-submitted quotation details (phone, company, optional nameplate photos), encrypted local preferences, and Firebase Crash/App Check diagnostics. Confirm data is encrypted in transit (HTTPS/TLS) and not sold to third parties.
- [ ] **Content Rating & Privacy Policy:** Publish live privacy policy URL (`https://www.energiacooling.store/policies/privacy-policy`) and complete IARC questionnaire.
- [ ] **Store Listing Assets:** Upload 512×512 PNG icon (matching adaptive launcher icon), 1024×500 feature graphic, phone screenshots (Home, Parts Catalogue, AI Parts Finder, Requests Tracker, Arabic RTL), and 7"/10" tablet screenshots showing adaptive `NavigationRail`.
- [ ] **Owner Access Security Review:** Confirm Owner Dashboard is invisible to standard customer accounts and protected server-side by `/firestore.rules` (`isAdmin()`). Provide a standard customer test account for Play Review.
