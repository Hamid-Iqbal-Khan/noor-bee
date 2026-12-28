# Parent sign-in, profile and Google Drive backup: setup

What goes where
- **Your Firebase (Firestore `users/{uid}`)**: the parent's name, email, optional mobile number, small profile photo, sign-in method and dates. Nothing about the child.
- **The parent's own Google Drive** (hidden app folder, scope `drive.appdata`): the progress backup `noorbee-backup.zip` (Room database, progress settings, dua recordings).

Until `firebase.properties` is filled in, the app hides sign-in and backup completely.

## 1. Firebase project (free Spark plan)
1. https://console.firebase.google.com → Add project → name `Noor Bee` → Google Analytics off → Create.
2. Project settings → General → Add app → Android
   - Package: `com.aistudio.noorbee.newwhiteboard`, nickname `Noor Bee`
   - SHA-1: the **App signing key** SHA-1 from Play Console → Test and release → App integrity → App signing. Also add the **Upload key** SHA-1 from the same page.
   - Register (skip downloading the file and the SDK steps).
3. Add a second Android app for test builds:
   - Package: `com.aistudio.noorbee.newwhiteboard.test`
   - SHA-1: `A5:E3:85:9B:DB:27:ED:BC:73:21:00:87:5D:3E:7F:0B:76:BC:DE:A8`

## 2. Sign-in methods
Build → Authentication → Get started → Sign-in method:
- **Google** → Enable → support email → Save. Open it again and copy the **Web client ID** (`….apps.googleusercontent.com`).
- **Email/Password** → Enable (not the email link) → Save.

## 3. Firestore
Build → Firestore Database → Create database → Standard → location `asia-south1 (Mumbai)` → Production mode.
Rules tab → paste `firestore.rules` from this repo → Publish.

## 4. Google Drive API (same Google Cloud project)
1. https://console.cloud.google.com → pick the Noor Bee project.
2. APIs & Services → Library → **Google Drive API** → Enable.
3. Google Auth Platform → Branding: app name Noor Bee, support email, home page `https://noorbee.hamidiqbal.com`, privacy policy `https://noorbee.hamidiqbal.com/privacy.html`, authorized domain `hamidiqbal.com`.
4. Data access → Add scope `…/auth/drive.appdata` (non-sensitive, no Google review needed).
5. Audience → Publish app (External, In production).

## 5. Send these five values
From Project settings → General → Your apps:
- `FIREBASE_PROJECT_ID`
- `FIREBASE_API_KEY` (Web API key)
- `FIREBASE_APP_ID` (Play app, `1:…:android:…`)
- `FIREBASE_APP_ID_TEST` (test app)
- `GOOGLE_WEB_CLIENT_ID`

They go in `firebase.properties`. They are not secret: they ship inside every APK. Access is protected by the Firestore rules.

## 6. Google Play Console (before publishing this version)
- App content → **Data safety**: collected and shared? Collected, not shared:
  - Personal info → Name, Email address, Phone number (optional): App functionality, Account management.
  - Photos → Optional: App functionality.
  - Encrypted in transit: yes. Users can request deletion: yes.
  - Progress backup goes to the user's own Google Drive, not to you.
- **Account deletion** URL: `https://noorbee.hamidiqbal.com/delete-account.html`.
- **Privacy policy** URL: `https://noorbee.hamidiqbal.com/privacy.html`.
- Sign-in is optional and only for parents (behind a grown-ups check), so App access → "All functionality is available without special access".
