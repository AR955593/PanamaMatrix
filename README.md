# PanamaMatrix – Off-Heap Quantitative Pricing Engine & Android FinTech App

**PanamaMatrix** is a hybrid quantitative finance platform combining:
1. **`pricing-core/`** — Pure Java 11+ quantitative option pricing library (Black-Scholes-Merton, Analytical Greeks, Geometric Brownian Motion Monte Carlo) shared identically between Android and the Spring Boot backend.
2. **`backend/`** — Spring Boot 3.4 REST API server with desktop off-heap direct memory (`ByteBuffer.allocateDirect`) Monte Carlo simulation and runtime capability inspection.
3. **`android-app/`** — Native Android application (Java, XML, Material Design 3, MVVM, Room Database, Retrofit, OkHttp) that performs essential financial calculations **100% offline** and optionally connects to the Spring Boot backend.

---

## Architecture Overview

```text
PanamaMatrix/
├── pricing-core/               # Shared pure Java pricing & validation library
│   └── src/main/java/com/panamamatrix/pricing/
│       ├── engine/             # BlackScholesEngine, GreeksEngine, MonteCarloEngine
│       ├── math/               # NormalDistribution (Cody rational erfc ~1e-15 accuracy)
│       ├── model/              # OptionInput, BlackScholesResult, GreeksResult, MonteCarloResult
│       └── validation/         # PricingValidator
├── backend/                    # Spring Boot 3.4 REST API (Java 17)
│   └── src/main/java/com/panamamatrix/backend/
│       ├── controller/         # PricingController (/api/v1/...)
│       ├── service/            # OffHeapMonteCarloService (ByteBuffer.allocateDirect)
│       └── dto/                # Request/Response DTOs
├── android-app/                # Native Android App (Min SDK 26, Target SDK 35, Compile SDK 36)
│   └── app/src/main/java/com/panamamatrix/app/
│       ├── database/           # Room Database (CalculationEntity, CalculationDao, PanamaDatabase)
│       ├── network/            # Retrofit + OkHttp (ApiClient, PanamaApiService)
│       ├── repository/         # PricingRepository
│       ├── viewmodel/          # MainViewModel
│       ├── ui/                 # SplashActivity, MainActivity, Dashboard, BlackScholes, Greeks,
│       │                       # MonteCarlo, Performance, History, Settings, About
│       └── util/               # RuntimeInspector, SimpleChartView, CsvExporter, SettingsManager
└── .github/workflows/
    └── android-build.yml       # Automated CI build & APK artifact upload
```

### Android ART vs Desktop JVM (Why Fallback Is Used)
- **Java Vector API (`jdk.incubator.vector`)** and **Project Panama FFM (`java.lang.foreign.Arena`)** are desktop HotSpot JVM features and are **not present in Android ART**.
- On Android, `RuntimeInspector` honestly detects and reports this as **Unsupported**, and all local pricing runs safely on the verified scalar `pricing-core` Java engine.
- On the Spring Boot backend, off-heap memory is executed using `java.nio.ByteBuffer.allocateDirect(...)` and runtime capability inspection reports JVM support.

---

## REST API Documentation (`backend`)

Start the backend:
```bash
cd backend
./gradlew bootRun
```
Default port: `8080`.

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/v1/system/health` | Server health status |
| `GET` | `/api/v1/system/capabilities` | JVM version, cores, off-heap/Vector/FFM support |
| `POST` | `/api/v1/pricing/black-scholes` | Black-Scholes Call/Put pricing & parity |
| `POST` | `/api/v1/pricing/greeks` | Analytical Delta, Gamma, Theta, Vega, Rho |
| `POST` | `/api/v1/pricing/monte-carlo` | Monte Carlo simulation (`useOffHeapBuffer: true`) |

### Android Networking Guide
- **Android Emulator:** Use `http://10.0.2.2:8080/` (maps to host machine `localhost:8080`).
- **Physical Android Phone:** Connect phone and PC to the same Wi-Fi, find PC IP (`ipconfig` / `ifconfig`), and configure `http://<PC_IP>:8080/` in **Settings**. For production, always use **HTTPS**.

---

## Build, Test & APK Instructions

### 1. Run Pricing Core & Backend Tests
```bash
cd backend
./gradlew :pricing-core:test test
```

### 2. Build Android Debug APK & Run Tests/Lint
**Windows:**
```powershell
cd android-app
.\gradlew.bat :pricing-core:test testDebugUnitTest lintDebug assembleDebug
```
**Linux/macOS:**
```bash
cd android-app
./gradlew :pricing-core:test testDebugUnitTest lintDebug assembleDebug
```
Generated Debug APK path:
`android-app/app/build/outputs/apk/debug/app-debug.apk`

### 3. Install on Android Device via ADB
```bash
adb install -r android-app/app/build/outputs/apk/debug/app-debug.apk
```

---

## Signed Release APK & Google Play AAB Instructions

1. **Generate a private keystore (keep it secret, NEVER commit to Git):**
   ```bash
   keytool -genkey -v -keystore panamamatrix-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias panamamatrix
   ```
2. **Create `android-app/keystore.properties` (gitignored):**
   ```properties
   storeFile=C:/path/to/panamamatrix-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=panamamatrix
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. **Build Signed Release APK or Play Store AAB:**
   ```bash
   cd android-app
   ./gradlew assembleRelease
   ./gradlew bundleRelease
   ```
   Or in Android Studio: **Build > Generate Signed Bundle / APK**.

---

## Downloading APK from GitHub Actions
1. Open the repository on GitHub and go to the **Actions** tab.
2. Click the latest **PanamaMatrix CI & Android APK Build** workflow run.
3. Scroll down to **Artifacts** and download **`panamamatrix-debug-apk`**.
4. Extract the `.zip` file and install `app-debug.apk` on your Android phone.

---

## Disclaimer
PanamaMatrix is intended strictly for quantitative finance analysis, benchmarking, and educational purposes. It does not provide financial advice or guaranteed market predictions.
