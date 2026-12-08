<div align="center">

<img src="docs/app-icon.jpg" alt="Smart Home AIoT Icon" width="96" style="border-radius: 24px;" />

# Smart Home AIoT

**AI Voice Assistant & Tuya Cloud Smart Home Controller for Android**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-SDK%2024--36-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20AI%20Logic-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com/)
[![Tuya Cloud](https://img.shields.io/badge/Tuya%20OpenAPI-v2.0%20HMAC--SHA256-FF4800?style=for-the-badge&logo=tuya&logoColor=white)](https://developer.tuya.com/)
[![Google Auth](https://img.shields.io/badge/Google%20Sign--In-Credential%20Manager-EA4335?style=for-the-badge&logo=google&logoColor=white)](https://developer.android.com/identity/sign-in/credential-manager)

</div>

---

## App Preview

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/home-dashboard.png" alt="Smart Home Dashboard" width="230" /><br />
      <sub><b>Home Dashboard</b><br />Live telemetry, weather, energy &amp; quick scenes</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/all-devices.png" alt="All Devices & Rooms" width="230" /><br />
      <sub><b>Devices &amp; Rooms</b><br />Search, room filtering &amp; DP control sheets</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/tuya-quick-connect.png" alt="Tuya Quick Connect" width="230" /><br />
      <sub><b>Tuya Quick Connect</b><br />Zero-OAuth HMAC-SHA256 OpenAPI v2.0 pairing</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/ai-assistant-hub.png" alt="AI Assistant Hub" width="230" /><br />
      <sub><b>AI Assistant Hub</b><br />Upcoming routines, sleep timer &amp; recent logs</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/voice-listening.png" alt="Voice Assistant" width="230" /><br />
      <sub><b>Voice Command Orb</b><br />Speech-to-intent with Gemini TTS readback</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/welcome-auth.jpg" alt="Welcome & Google Auth" width="230" /><br />
      <sub><b>Welcome &amp; Google Auth</b><br />One-tap Credential Manager authentication</sub>
    </td>
  </tr>
</table>

---

## Project Structure

```text
.
├── .github/
│   └── workflows/
│       └── android-build.yml                # GitHub Actions CI: unit tests, Debug APK & Release AAB
├── app/
│   ├── build.gradle.kts                     # Module build config, Compose, Firebase, Secrets plugin
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml          # Permissions (INTERNET, RECORD_AUDIO) & MainActivity
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt          # Entry point, AppCheck init, Auth & main navigation shell
│       │   │   ├── data/
│       │   │   │   ├── ai/
│       │   │   │   │   └── GeminiSmartHomeAssistant.kt   # Structured JSON intent & reply via Firebase AI
│       │   │   │   ├── auth/
│       │   │   │   │   └── GoogleAuthHelper.kt           # Credential Manager + Firebase Auth sign-in
│       │   │   │   ├── model/
│       │   │   │   │   └── SmartHomeModels.kt            # TuyaRegion, SmartDevice, SmartScene, Chat models
│       │   │   │   ├── repository/
│       │   │   │   │   └── SmartHomeRepository.kt        # Firestore streams & Tuya command orchestration
│       │   │   │   ├── tuya/
│       │   │   │   │   └── TuyaCloudClient.kt            # Tuya OpenAPI v2.0 token & DP control client
│       │   │   │   └── weather/
│       │   │   │       └── WeatherTelemetryClient.kt     # Live Open-Meteo geocoding, weather & US AQI
│       │   │   ├── firebase/
│       │   │   │   ├── AppCheckInit.kt                   # Debug & Play/reCAPTCHA App Check setup
│       │   │   │   └── FirestoreErrorHandler.kt          # Structured Firestore diagnostics
│       │   │   └── ui/
│       │   │       ├── components/
│       │   │       │   ├── CommonComponents.kt           # Glassmorphic cards, floating pill nav, chips
│       │   │       │   └── DeviceIllustrations.kt        # Custom vector/Canvas smart device artwork
│       │   │       ├── screens/
│       │   │       │   ├── AuthScreen.kt                 # Welcome screen with Google Sign-In flow
│       │   │       │   ├── HomeDashboardScreen.kt        # Telemetry, weather, timer, scenes & favorites
│       │   │       │   ├── DevicesAndTuyaScreens.kt      # All Devices, Tuya Quick Setup, Profile & sheets
│       │   │       │   ├── AssistantHubScreen.kt         # AI hub, upcoming routines & activity history
│       │   │       │   ├── AssistantChatScreen.kt        # Gemini chat, embedded telemetry card & TTS
│       │   │       │   └── VoiceListeningScreen.kt       # Android SpeechRecognizer & glowing mic orb
│       │   │       ├── theme/
│       │   │       │   ├── Color.kt                      # Unified mesh gradient & glassmorphic tokens
│       │   │       │   ├── Theme.kt                      # Material 3 theme & gradient brushes
│       │   │       │   └── Type.kt                       # Bundled Plus Jakarta Sans & Inter typography
│       │   │       └── viewmodel/
│       │   │           └── SmartHomeViewModel.kt         # StateFlows, sleep timer & AI command execution
│       │   └── res/                         # Adaptive launcher icons, fonts, strings & drawables
│       └── test/                            # Unit & Robolectric test suites
├── docs/                                    # README screenshots & brand media
├── gradle/libs.versions.toml                # Centralized version catalog
├── firebase.json                            # Firestore database & local emulator config
├── firestore.rules                          # Zero-trust per-user Firestore security rules
├── firestore.test.js                        # Security rules emulator test suite
└── .env.example                             # Environment placeholder template
```

---

## Apps System Architecture

```mermaid
flowchart TB
    subgraph UI["Presentation Layer (Jetpack Compose + Material 3)"]
        AUTH["AuthScreen\n(Google Sign-In)"]
        HOME["HomeDashboard & AllDevices\n(Live Telemetry + Device Controls)"]
        AIUI["AssistantHub / Chat / Voice\n(SpeechRecognizer + TextToSpeech)"]
        TUYAUI["TuyaQuickSetup\n(Direct Access ID / Secret)"]
    end

    VM["SmartHomeViewModel\n(StateFlow + Sleep Timer + Command Dispatcher)"]

    subgraph DATA["Domain & Data Layer"]
        REPO["SmartHomeRepository"]
        G_AUTH["GoogleAuthHelper\n(Credential Manager)"]
        GEMINI["GeminiSmartHomeAssistant\n(Firebase AI Logic JSON Schema)"]
        TUYA["TuyaCloudClient\n(HMAC-SHA256 OpenAPI v2.0)"]
        WEATHER["WeatherTelemetryClient\n(Open-Meteo Live API)"]
    end

    subgraph CLOUD["Cloud & External Services"]
        FB_AUTH["Firebase Authentication"]
        FB_DB["Cloud Firestore\n(users/{uid}/*)"]
        FB_AI["Gemini Models\n(gemini-4-hydrogen / fallback)"]
        TUYA_API["Tuya IoT Cloud\n(SG / US / EU / CN / IN)"]
        METEO["Open-Meteo Geocoding,\nForecast & Air Quality"]
    end

    AUTH --> G_AUTH --> FB_AUTH
    HOME & AIUI & TUYAUI --> VM
    VM --> REPO
    VM --> GEMINI --> FB_AI
    VM --> WEATHER --> METEO
    REPO --> FB_DB
    REPO --> TUYA --> TUYA_API
```

### Core Architectural Highlights

- **Single-Activity MVVM + Reactive StateFlow**: `MainActivity` defers heavy SDK initialization until after the first rendered frame and window focus settle, while `SmartHomeViewModel` exposes lifecycle-aware `StateFlow` streams backed by real-time Firestore snapshot listeners.
- **Zero-Redirect Tuya OpenAPI v2.0 Pairing**: `TuyaCloudClient` performs direct `grant_type=1` authentication using `HMAC-SHA256` signed headers (`client_id`, `t`, `nonce`, `sign`) against strict region-allowlisted Tuya endpoints, supporting device discovery, live DP status polling (`cur_power`, `switch_led`, `bright_value_v2`, `temp_set`), and instant command dispatch.
- **Multimodal Gemini AI Control**: `GeminiSmartHomeAssistant` uses Firebase AI Logic structured JSON output schemas with automatic fallback (`gemini-4-hydrogen` -> `gemini-3.5-flash-lite`) to translate Indonesian and English voice/text commands into device toggles, scene activations, and contextual telemetry cards.
- **Zero-Trust User Isolation**: Every Firestore document under `users/{uid}` is protected by strict schema-validated rules (`firestore.rules`) tied to authenticated Google Sign-In sessions and protected by Firebase App Check.

---

## Tech Stack

| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **Language** | Kotlin 2.4 | Primary application language, coroutines & flows |
| **UI Framework** | Jetpack Compose + Material 3 | Declarative glassmorphic UI, Canvas illustrations, adaptive layouts |
| **Typography & Media** | Bundled TTF (`Plus Jakarta Sans`, `Inter`), Coil | Crisp local font rendering & remote Google avatar loading |
| **Authentication** | Jetpack `CredentialManager` + Firebase Auth | Google Sign-In (`GetSignInWithGoogleOption`) & auto-login |
| **Cloud Database** | Cloud Firestore + App Check | Real-time sync for devices, scenes, Tuya config & activity logs |
| **Generative AI** | Firebase AI Logic (`Firebase.ai`) | Natural language smart home intent parsing & voice replies |
| **IoT & Networking** | OkHttp 4 + Tuya OpenAPI v2.0 | Signed HMAC-SHA256 REST calls to regional Tuya IoT endpoints |
| **Live Telemetry** | Open-Meteo API | Real-time city geocoding, temperature, humidity & US AQI |
| **Voice I/O** | Android `SpeechRecognizer` & `TextToSpeech` | On-device voice capture & spoken assistant responses |
| **Testing** | JUnit 4, Robolectric, Compose UI Test | Fast local JVM & Firestore rules emulator verification |

---

## How to Build

### Prerequisites

- **JDK 21** (with Java 11 bytecode target configured in Gradle)
- **Android Studio** (Meerkat / Narwhal or newer) with **Android SDK 36** installed
- A configured Firebase project (`app/google-services.json`) with **Google Sign-In**, **Firestore**, **App Check**, and **Firebase AI Logic** enabled

### Local Setup & Build Commands

1. **Prepare environment configuration** (optional if using Firebase AI Logic without custom secrets):
   ```bash
   cp .env.example .env
   ```

2. **Place Firebase Android config**:
   Ensure `app/google-services.json` is present for package `com.aistudio.smarthome.vxaqkt` (and `R.string.default_web_client_id` + `R.string.firestore_database_id` match your Firebase project).

3. **Run unit tests**:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

4. **Build Debug APK**:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Output APK will be generated at:
   `app/build/outputs/apk/debug/app-debug.apk`

5. **Verify Android Lint (optional)**:
   ```bash
   ./gradlew :app:lintDebug
   ```

6. **Automated CI Build (GitHub Actions)**:
   Every push to `main`/`master` runs `.github/workflows/android-build.yml` to execute unit tests and publish `smart-home-debug-apk` alongside a non-debuggable `smart-home-release-apk` (`v1/v2/v3` signed) and `smart-home-release-aab`. Configure `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` in GitHub Secrets for consistent update signing across builds.

---

## How to Deploy

### 1. Deploy Firestore Security Rules

Test rules locally against the Firebase Emulator, then deploy to your Firebase project:

```bash
# Run security rules tests (requires Node.js & Firebase CLI)
firebase emulators:exec --only firestore "node --test firestore.test.js"

# Deploy rules to production
firebase deploy --only firestore:rules
```

### 2. Configure Release Signing

Set your upload keystore environment variables before building release binaries:

```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your_store_password"
export KEY_PASSWORD="your_key_password"
```

### 3. Build Release APK / App Bundle (AAB)

```bash
# Signed Android App Bundle for Google Play Console
./gradlew :app:bundleRelease

# Signed Release APK for direct distribution
./gradlew :app:assembleRelease
```

Release artifacts are written to:
- `app/build/outputs/bundle/release/app-release.aab`
- `app/build/outputs/apk/release/app-release.apk`

### 4. In-App Tuya Cloud Pairing (No OAuth Setup Required)

1. Sign in using **Google Auth** on the Welcome screen.
2. Open the **Tuya** tab in the bottom floating pill.
3. Select your **Tuya Data Center Region** (`Singapore`, `US West`, `US East`, `Central Europe`, `China`, or `India`).
4. Enter your **Tuya IoT Access ID** and **Access Secret** (plus optional App UID), then tap **Connect & Sync Tuya**.
