# PanamaMatrix — Off-Heap Quantitative Pricing Engine

**PanamaMatrix** is a high-performance quantitative finance platform combining a **JDK 25 Off-Heap Quantitative Pricing Engine** (Project Panama Foreign Function & Memory API, Java Vector API SIMD, Native C Interoperability, LMAX Disruptor, JMH Benchmarks, Generational ZGC), a **Spring Boot REST & Security Backend**, a **CLI Demonstration Suite**, and a **Native Android FinTech Application** (`versionName 1.0.0`, `versionCode 6`, Graphite & Copper + Porcelain & Copper Design System).

---

## 1. Project Overview & Assessment Objectives

PanamaMatrix is built to demonstrate low-latency, high-throughput quantitative option pricing on modern JVMs while providing an accessible mobile interface for pricing, sensitivity analysis, and HPC telemetry inspection:

- **Off-Heap Foreign Memory Management (Project Panama FFM):** Contiguous native memory allocation outside the Java heap using `java.lang.foreign.Arena`, `MemorySegment`, and `ValueLayout`, including an explicit **2 GiB (`2147483648L` bytes)** allocation lifecycle test.
- **SIMD Vectorized Pricing (`jdk.incubator.vector`):** 256-bit SIMD batch pricing and Greeks computation using `FloatVector.SPECIES_256` (8 `float` lanes per vector) with Structure-of-Arrays (SoA) memory layouts and scalar tail handling.
- **Native C Interoperability:** Direct C library bindings via `Linker.nativeLinker()`, `SymbolLookup`, `FunctionDescriptor`, and `MethodHandle` (zero JNI boilerplate).
- **Low-Latency Market Data Ingestion:** LMAX Disruptor ring-buffer pipeline for tick ingestion and pricing dispatch.
- **JMH Benchmarking & Generational ZGC Analysis:** Reproducible 100,000-derivative portfolio benchmarks and G1GC vs Generational ZGC pause comparisons.
- **Hybrid Mobile + Server Architecture:** Offline-capable Android calculators powered by `pricing-core`, paired with authenticated Spring Boot REST integration for remote HPC execution and user account management.

---

## 2. System Architecture

```text
PanamaMatrix/
├── pricing-core/       # Pure Java Black-Scholes, Greeks, Monte Carlo (Android-compatible)
├── hpc-engine/         # JDK 25 Panama FFM off-heap memory & FloatVector.SPECIES_256 SIMD engine
├── native-interop/     # Project Panama FFM bindings to native C math kernels
├── native/             # C source (panamamatrix_math.c / .h, CMakeLists.txt)
├── market-data/        # LMAX Disruptor market tick ring-buffer pipeline
├── benchmarks/         # OpenJDK JMH microbenchmark suite
├── cli/                # Command-line runner for HPC demos, 2 GiB audit, and benchmarks
├── backend/            # Spring Boot 3 REST API, Spring Security (JWT + BCrypt), JPA/H2, HPC endpoints
├── android-app/        # Native Android app (Java, XML, Material Components, MVVM, Room, Retrofit)
├── reports/            # Measured JMH benchmark results & GC analysis reports
├── docs/               # Architecture, API, and assessment gap analysis docs
├── scripts/            # Helper build/benchmark/GC scripts
└── .github/workflows/  # GitHub Actions CI for Android APK & Java builds
```

---

## 3. Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Core Quant Engine** | Java (Android-compatible pure Java in `pricing-core`), IEEE 754 `double` precision |
| **HPC & Native** | JDK 25, `java.lang.foreign` (Project Panama FFM), `jdk.incubator.vector` (`FloatVector.SPECIES_256`), Native C (`panamamatrix_math`), LMAX Disruptor, JMH, Generational ZGC (`-XX:+UseZGC`) |
| **Backend** | Spring Boot, Spring Security, Spring Data JPA, BCrypt password hashing, JWT Access & Refresh Tokens, H2 (local dev/test) / Persistent DB |
| **Android App** | Java, XML, Material Components, MVVM (`ViewModel` + `LiveData`), ViewBinding, Room Database (with migrations), Retrofit + OkHttp, Android Keystore-backed token storage, Inter & tabular numerals |

---

## 4. Application Features (Android App v1.0.0)

- **Design System:** Graphite & Copper (Dark default) and Porcelain & Copper (Light) themes, plus System theme mode, edge-to-edge `WindowInsetsCompat` support, and bundled Inter typography.
- **Authentication & Guest Mode:** Welcome, Sign In, Create Account (with password strength indicator & preferred currency), Forgot Password flow, persistent JWT session restoration, and full offline Guest Mode.
- **Black-Scholes Option Pricing:** Call & Put pricing, intrinsic/time value breakdown, dynamic currency symbols, theoretical price & expiration payoff charts, save & share support.
- **Risk Greeks Workspace:** Call/Put segmented selector for Delta, Gamma, Vega, Theta (annual & daily conventions), and Rho with sensitivity charts.
- **Monte Carlo Simulation:** Configurable simulation paths, optional reproducible random seed, background execution with cancellation, standard error, confidence interval, convergence chart, and Local vs Remote HPC Engine separation.
- **HPC Control Center:** Displays actual measured JMH benchmarks, 2 GiB off-heap memory lifecycle evidence, 100,000-derivative portfolio analytics, native C interop status, LMAX Disruptor metrics, and GC analysis.
- **Global Currency & Formatting:** Searchable ISO 4217 currency picker (`INR`, `USD`, `EUR`, `GBP`, `JPY`, `AED`, etc.), Indian lakh/crore number grouping option, configurable decimal precision, and immutable original currency metadata in Calculation History.
- **Calculation History & Export:** Room Database persistence isolated by user/guest session, search, filter chips, date grouping, reuse inputs, and CSV export.

---

## 5. Actual Measured Benchmark Results

Measured on the 100,000-derivative portfolio (documented in `reports/performance-report.md` and `reports/gc-analysis.md`):

### JMH Throughput / Latency (100,000 Derivatives)

| Benchmark | Measured Time | Speedup vs Scalar Heap |
| :--- | :--- | :--- |
| `scalarHeapBlackScholes` | `7.444 ms/op` | `1.00x` (baseline) |
| `vectorHeapBlackScholes256` (`FloatVector.SPECIES_256`) | `1.111 ms/op` | **`6.70x`** |
| `vectorOffHeapBlackScholes256` | `1.837 ms/op` | `4.05x` |
| `scalarHeapGreeks` | `9.492 ms/op` | `1.00x` (baseline) |
| `vectorHeapGreeks256` (`FloatVector.SPECIES_256`) | `1.378 ms/op` | **`6.89x`** |
| `vectorMonteCarlo256` | `0.108 ms/op` | — |

### GC & Off-Heap Verification

- **Generational ZGC vs G1GC:**
  - **G1GC:** `389 ms` total run, `2` pauses (`5 ms` total pause time).
  - **Generational ZGC:** `539 ms` total run, `10` major pauses (`0 ms` total pause time).
- **2 GiB Off-Heap Allocation (`2147483648L` bytes):** Verified via opt-in test flag `-Dpanama.run2gTest=true` using deterministic `Arena.close()` lifecycle management.

---

## 6. Build & Run Instructions

### Prerequisites

- **JDK 25** (for `hpc-engine`, `native-interop`, `market-data`, `benchmarks`, `cli`, `backend`)
- **JDK 17** & **Android SDK (API 35)** (for `android-app`)
- **Gradle Wrapper** (included in both root and `android-app/`)

### A. Build & Test Desktop / HPC / Backend Modules

```bash
./gradlew :pricing-core:test :hpc-engine:test :native-interop:test :market-data:test :backend:test
```

Run the opt-in 2 GiB Panama off-heap allocation test (requires sufficient physical RAM):

```bash
./gradlew :hpc-engine:test -Dpanama.run2gTest=true
```

### B. Start the Spring Boot Backend

Build the executable JAR or run directly with Gradle:

```bash
./gradlew :backend:bootRun
```

Or run the packaged JAR (with JDK 25):

```bash
java --enable-native-access=ALL-UNNAMED --add-modules=jdk.incubator.vector -jar panamamatrix-backend.jar
```

Default server port: `8080` (`http://0.0.0.0:8080`).

### C. Login, Registration & Physical Phone Connectivity

1. Ensure the Spring Boot backend is running on your PC or remote server.
2. In the Android app, open **Settings → Backend Connection**:
   - **Android Emulator:** `http://10.0.2.2:8080/`
   - **Physical Android Phone (same Wi-Fi):** `http://<YOUR_PC_LAN_IP>:8080/` (ensure Windows Firewall allows TCP port `8080`)
   - **Production:** Use a publicly reachable `https://` URL.
3. Tap **Test Connection**, then use **Create Account** or **Sign In** from the Welcome/Profile screen.
4. For offline usage without a backend, choose **Continue as Guest** — all `pricing-core` calculators (Black-Scholes, Greeks, local Monte Carlo) and Calculation History work completely offline.

### D. Build & Install the Android APK

```bash
cd android-app
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Output APK:
`android-app/app/build/outputs/apk/debug/app-debug.apk`

Install on a connected phone via ADB or transfer the APK from GitHub Releases directly to your Android smartphone (Android 8.0 / API 26+).

---

## 7. Known Limitations

- **Android ART Runtime:** Android's ART VM does not support desktop `java.lang.foreign` (Project Panama FFM) or `jdk.incubator.vector`. On-device Android calculations safely execute on `pricing-core` pure Java, while Project Panama / SIMD HPC workloads run on the JDK 25 backend / CLI.
- **Physical Device Testing:** Automated unit tests, lint checks, and live backend E2E API tests were executed; physical smartphone UI testing is performed manually by installing the generated debug APK.
- **Password Reset Email Delivery:** Backend reset tokens are generated securely, but outbound SMTP email delivery requires configuring valid SMTP credentials in environment variables.
- **Educational Disclaimer:** PanamaMatrix is intended for quantitative analysis, software engineering demonstration, and educational purposes only—not financial advice.
