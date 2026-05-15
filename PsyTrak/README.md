# PsyTrak — AI-Powered Digital Behavior & Mental Wellness Monitor

A production-ready Android application built with **Kotlin**, **MVVM**, **Room Database**, **Firebase**, and **MPAndroidChart**.

---

## 📁 Project Structure

```
PsyTrak/
├── build.gradle                        ← Root Gradle config
├── settings.gradle                     ← JitPack + module config
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
├── firestore.rules                     ← Firebase security rules
└── app/
    ├── build.gradle                    ← All dependencies here
    ├── google-services.json            ← ⚠️ REPLACE with your own
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/psytrak/app/
        │   ├── PsyTrakApp.kt           ← Application class, notification channels
        │   ├── model/
        │   │   ├── UserProfile.kt
        │   │   ├── MoodLog.kt          ← @Entity, MoodType enum
        │   │   ├── WellnessScore.kt    ← @Entity, RiskLevel enum
        │   │   ├── AppUsageStat.kt     ← @Entity, AppCategory enum
        │   │   └── Recommendation.kt
        │   ├── data/
        │   │   ├── local/
        │   │   │   ├── AppDatabase.kt  ← Room DB singleton
        │   │   │   ├── RoomTypeConverters.kt
        │   │   │   └── dao/
        │   │   │       ├── MoodLogDao.kt
        │   │   │       ├── WellnessScoreDao.kt
        │   │   │       └── AppUsageStatDao.kt
        │   │   ├── remote/
        │   │   │   └── FirebaseRepository.kt
        │   │   └── repository/
        │   │       └── MainRepository.kt   ← Single source of truth
        │   ├── viewmodel/
        │   │   ├── AuthViewModel.kt
        │   │   ├── DashboardViewModel.kt
        │   │   ├── MoodViewModel.kt
        │   │   └── AnalyticsViewModel.kt
        │   ├── ui/
        │   │   ├── auth/
        │   │   │   ├── SplashActivity.kt
        │   │   │   ├── AuthActivity.kt
        │   │   │   ├── LoginFragment.kt
        │   │   │   ├── RegisterFragment.kt
        │   │   │   └── ForgotPasswordFragment.kt
        │   │   ├── dashboard/
        │   │   │   ├── MainActivity.kt
        │   │   │   ├── DashboardFragment.kt
        │   │   │   └── adapters/
        │   │   │       ├── AppUsageAdapter.kt
        │   │   │       └── RecommendationAdapter.kt
        │   │   ├── analytics/
        │   │   │   └── AnalyticsFragment.kt
        │   │   ├── mood/
        │   │   │   └── MoodFragment.kt
        │   │   ├── profile/
        │   │   │   └── ProfileFragment.kt
        │   │   └── permissions/
        │   │       └── PermissionsActivity.kt
        │   └── utils/
        │       ├── UsageStatsHelper.kt     ← UsageStatsManager wrapper
        │       ├── WellnessEngine.kt       ← Scoring algorithm
        │       ├── DateUtils.kt
        │       ├── NotificationWorkers.kt  ← WorkManager workers
        │       └── Receivers.kt            ← FCM + BootReceiver
        └── res/
            ├── layout/         ← 13 XML layouts
            ├── navigation/     ← nav_graph.xml
            ├── menu/           ← bottom_nav_menu.xml
            ├── drawable/       ← Vector icons + backgrounds
            ├── values/         ← colors, strings, themes
            └── values-night/   ← Dark mode themes
```

---

## ⚙️ Prerequisites

| Tool | Minimum Version | Notes |
|------|----------------|-------|
| Android Studio | Hedgehog (2023.1.1) or newer | Download from developer.android.com/studio |
| JDK | 17 | Bundled with Android Studio |
| Android SDK | API 26 (Oreo 8.0) minimum | API 34 target |
| Android Device or Emulator | API 26+ | Physical device recommended for usage stats |
| Firebase Account | Free Spark plan works | console.firebase.google.com |

---

## 🔥 STEP 1 — Firebase Project Setup

### 1.1 Create Firebase Project
1. Go to **https://console.firebase.google.com**
2. Click **"Add project"**
3. Name it: `PsyTrak` → Click Continue
4. Disable Google Analytics (optional) → Click **"Create project"**

### 1.2 Register Your Android App
1. In Firebase Console, click the **Android icon** (➕ Add app)
2. Enter package name: **`com.psytrak.app`**
3. App nickname: `PsyTrak` (optional)
4. Click **"Register app"**
5. Click **"Download google-services.json"**
6. **Replace** the placeholder file at `app/google-services.json` with your downloaded file

### 1.3 Enable Authentication
1. In Firebase Console → **Build → Authentication**
2. Click **"Get started"**
3. Click **"Email/Password"** → Toggle **Enable** → Save

### 1.4 Create Firestore Database
1. In Firebase Console → **Build → Firestore Database**
2. Click **"Create database"**
3. Choose **"Start in test mode"** (for development)
4. Select a region closest to you → Click **"Enable"**

### 1.5 Apply Security Rules (for production)
1. In Firestore → **Rules** tab
2. Replace the default rules with the content of `firestore.rules`:
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
      match /mood_logs/{logId} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
      match /wellness_history/{scoreId} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }
  }
}
```
3. Click **"Publish"**

---

## 📂 STEP 2 — Open Project in Android Studio

1. **Unzip** `PsyTrak.zip` to a folder of your choice
2. Open **Android Studio**
3. Click **"Open"** (not "New Project")
4. Navigate to the unzipped `PsyTrak/` folder and click **"OK"**
5. Android Studio will start **Gradle sync** — wait for it to complete
   - First sync downloads ~400–600 MB of dependencies
   - This can take 3–10 minutes depending on your internet speed

### If Gradle Sync Fails:
- **Error: "Could not resolve com.github.PhilJay:MPAndroidChart"**
  → Check that `settings.gradle` has `maven { url 'https://jitpack.io' }` in repositories ✅ (already included)

- **Error: "google-services.json not found"**
  → Make sure you replaced `app/google-services.json` with your real Firebase file

- **Error: "SDK not found"**
  → Go to **File → Project Structure → SDK Location** and set correct Android SDK path

- **General Gradle failure:**
  → Try **File → Invalidate Caches → Invalidate and Restart**

---

## 🖼️ STEP 3 — Generate Launcher Icons (Required)

The project includes XML adaptive icon definitions. You must generate PNG launcher icons:

1. In Android Studio, right-click **`res/`** folder
2. Select **New → Image Asset**
3. In the dialog:
   - Icon type: **Launcher Icons (Adaptive and Legacy)**
   - Name: `ic_launcher`
   - Foreground layer: Choose any icon (brain/mind emoji or your own)
   - Background layer: Set color to `#5C6BC0` (project primary color)
4. Click **Next → Finish**

This auto-generates all `mipmap-*/ic_launcher.png` files.

---

## 📱 STEP 4 — Run the App

### Option A: Physical Device (Recommended)
1. Enable **Developer Options** on your Android phone:
   - Go to Settings → About Phone → tap "Build Number" 7 times
2. Enable **USB Debugging** in Developer Options
3. Connect phone via USB
4. In Android Studio, select your device from the dropdown
5. Click ▶️ **Run** (Shift+F10)

### Option B: Emulator
1. In Android Studio → **Device Manager** (right panel or Tools menu)
2. Click **"Create Device"**
3. Choose **Pixel 6** → Next
4. Select **API 34 (Android 14)** system image → Download if needed → Next → Finish
5. Click ▶️ **Run** → Select the emulator

> ⚠️ **Note:** Usage stats (app screen time data) are **not available on emulators**. The wellness score will show 0 for screen time metrics. Use a physical device for full functionality.

---

## 🔐 STEP 5 — Grant Usage Access Permission

This is the most important permission for PsyTrak to work.

### On First Launch:
1. App opens → Splash screen → Login/Register
2. After login, the **Permissions screen** appears automatically
3. Tap **"Grant Permission"** → This opens Android System Settings
4. Find **"PsyTrak"** in the list
5. Toggle it **ON**
6. Press Back → App resumes with full functionality

### Manual Permission Grant:
```
Android Settings → Apps → Special App Access → Usage Access → PsyTrak → Enable
```

> ⚠️ Without this permission, screen time data cannot be collected and the wellness score will be based only on mood data.

---

## 🚀 STEP 6 — First Run Walkthrough

```
Launch App
    ↓
Splash Screen (1.8 seconds)
    ↓
Login Screen
    ↓ (tap "Don't have an account?")
Register Screen → Enter name, email, password → Tap "Create Account"
    ↓ (auto-login after registration)
Permissions Screen → Tap "Grant Permission" → Enable in Settings → Back
    ↓
Dashboard
    - Shows today's Wellness Score (0–100)
    - Screen Time card
    - Top Apps list
    - Recommendations
    ↓
Tap "Mood" in bottom nav
    - Select your mood (Happy/Neutral/Sad/Stressed/Anxious)
    - Optionally add a note
    - Tap "Save Mood"
    ↓
Tap "Analytics" in bottom nav
    - View 7-day wellness trend chart
    - See screen time breakdown
    ↓
Pull down on Dashboard to refresh
    - Score recalculates with latest data
```

---

## 🔔 STEP 7 — Enable Notifications (Optional)

Add this call in `MainActivity.kt` inside `onCreate()` to activate WorkManager reminders:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // ... existing code ...
    NotificationScheduler.scheduleAll(this)  // Add this line
}
```

This schedules:
- **Daily mood reminder** — after 12 hours, every 24h
- **Screen time check** — every 4 hours
- **Weekly summary** — every 7 days

On Android 13+, the app will request notification permission automatically on first launch.

---

## 🐛 Known Issues & Solutions

| Issue | Cause | Solution |
|-------|-------|----------|
| Wellness Score shows 0 | Usage Access not granted | Grant permission in Settings |
| Score not updating | Data not refreshed | Pull down to refresh on Dashboard |
| Firestore sync fails | Not connected to internet | App works offline via Room DB |
| Emulator shows no app usage | Emulators don't expose UsageStats | Test on a real device |
| Build error: "Duplicate class" | Dependency conflict | Add `resolutionStrategy` or use BOM |
| Dark mode colors wrong | values-night not applied | Ensure device is in dark mode |

---

## 🧪 Testing Checklist

- [ ] App installs without crash
- [ ] Register a new account
- [ ] Login with existing account  
- [ ] Forgot Password email sends
- [ ] Usage Access permission granted
- [ ] Dashboard loads and shows score
- [ ] Pull-to-refresh updates data
- [ ] Mood logging saves and shows streak
- [ ] Analytics chart renders
- [ ] Logout works
- [ ] App reopens to Dashboard when already logged in

---

## 📦 Dependencies Reference

```gradle
// Core
androidx.core:core-ktx:1.12.0
androidx.appcompat:appcompat:1.6.1
com.google.android.material:material:1.11.0

// Architecture
androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0
androidx.lifecycle:lifecycle-livedata-ktx:2.7.0
androidx.navigation:navigation-fragment-ktx:2.7.6

// Room (local DB)
androidx.room:room-runtime:2.6.1
androidx.room:room-ktx:2.6.1

// Firebase
firebase-bom:32.7.1
firebase-auth-ktx
firebase-firestore-ktx
firebase-messaging-ktx

// Charts
com.github.PhilJay:MPAndroidChart:v3.1.0  (via JitPack)

// Background work
androidx.work:work-runtime-ktx:2.9.0

// Coroutines
kotlinx-coroutines-android:1.7.3
kotlinx-coroutines-play-services:1.7.3
```

---

## 🔒 Privacy Notes

- Raw app usage data is **processed locally only** and never sent to Firebase
- Only wellness scores and mood logs are synced to Firestore
- All Firestore data is scoped to the authenticated user via security rules
- Users can skip cloud sync (toggle in Profile → Settings)

---

## 📈 Wellness Score Formula

```
Score = 100 - Total Penalty

Penalties:
├── Screen Time Penalty   (0–30 pts)  — excess over 2hr/day goal
├── Late Night Penalty    (0–20 pts)  — phone use after 11 PM
├── App Addiction Score   (0–20 pts)  — social media ratio of total time
├── Mood Weight           (0–20 pts)  — based on logged mood
└── Anomaly Penalty       (0–10 pts)  — behavioral spike detection

Risk Levels:
├── 75–100 → Healthy       (green)
├── 50–74  → Mild Concern  (yellow)
├── 30–49  → Moderate      (orange)
└── 0–29   → High Concern  (red)
```

---

## 🛠️ Build Variants

| Variant | Description |
|---------|-------------|
| `debug` | Development build, logs enabled |
| `release` | Minified build with ProGuard rules |

To build a release APK:
```
Build → Generate Signed Bundle/APK → APK → Create new keystore → Build
```

---

*PsyTrak v1.0 — Built with Kotlin + Firebase + Room + MVVM*
