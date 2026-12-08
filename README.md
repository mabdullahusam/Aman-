# Aman Studio (Jhang) — Studio Management Android App

Complete Android studio management application (**Aman Studio Jhang • 0308-6300266**) built with Kotlin, Jetpack Compose, Material 3, Google Sign-In (`CredentialManager`), and Cloud Firestore.

## Features
- **Owner Command Center**: Daily, Weekly, Monthly, and Yearly earnings cards, 6-month revenue chart, pending balances, event & booking calendar, sales ledger, staff & salary management, complete cameras/drones/accessories inventory, and external **Shop Orders**.
- **Isolated Staff Portal**: Staff members sign in with their Google Email and see **only their own** staff account, salary slips, sales, and per-day **Day Shift / Night Shift / Full Day** event calendar.
- **Isolated Customer Portal**: Customers sign in with their Google Email and see **only their own** account profile, event bookings, advance/remaining balances, and payment receipts.

---

## Install on Your Android Mobile Phone

### Option 1: Directly from Google AI Studio
1. Open the **Settings / Export menu** in Google AI Studio.
2. Select **Generate APK** (Debug APK).
3. Download the generated `.apk` file to your Android phone and open it to install (*allow "Install unknown apps" if prompted*).

### Option 2: Build Automatically via GitHub Actions
Once uploaded to GitHub, the included workflow (`.github/workflows/build-apk.yml`) automatically builds `app-debug.apk` on every push:
1. Open your GitHub repository → **Actions** tab → **Build Aman Studio APK**.
2. Download **Aman-Studio-Mobile-APK** from the Artifacts section and install on your Android phone.

### Option 3: Build Locally in Android Studio / CLI
```bash
# Restore debug keystore (required so SHA-1 matches Firebase Google Sign-In config)
base64 -d debug.keystore.base64 > debug.keystore

# Build installable APK (use ./gradlew if present, or gradle)
./gradlew :app:assembleDebug || gradle :app:assembleDebug
```
The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Upload to GitHub

1. **Direct from Google AI Studio**: Click **Push to GitHub** in the AI Studio menu and choose your GitHub repository.
2. **Or via Git CLI** (after downloading ZIP):
   ```bash
   git init
   git add .
   git commit -m "Initial commit: Aman Studio Android app"
   git branch -M main
   git remote add origin https://github.com/<your-username>/aman-studio-android.git
   git push -u origin main
   ```

> **Note on Google Sign-In**: `app/google-services.json` is already configured with the project's debug signing SHA-1 (`97:47:D3:5A:E5:33:4D:AF:D2:C8:02:E6:B0:D8:EF:C5:BC:37:19:87`) from `debug.keystore.base64`. If you later create a brand-new Release keystore for Google Play Store publishing, add its SHA-1 fingerprint to your Firebase Project Settings.
