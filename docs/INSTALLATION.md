# Installation & Build Guide

## Prerequisites
- **Desktop HPC Modules:** Gradle 9.2.0 Wrapper (auto-provisions JDK 25 via Foojay Toolchain)
- **Android App:** Android Studio / Android SDK (`compileSdk 36`, `minSdk 26`), JDK 17+
- **Optional Native C:** 64-bit `mingw-w64` (`x86_64-w64-mingw32-gcc`), Clang x64, or MSVC x64 (Windows) / GCC (Linux/macOS)

## Commands
1. **Run All Desktop & Spring Boot Tests:**
   ```powershell
   .\gradlew.bat :pricing-core:test :hpc-engine:test :native-interop:test :market-data:test :backend:test
   ```
2. **Run 2 GiB Panama Allocation Test (Opt-in):**
   ```powershell
   .\gradlew.bat :hpc-engine:test -Dpanama.run2gTest=true
   ```
3. **Run CLI Demo:**
   ```powershell
   .\scripts\panamamatrix.ps1 demo
   ```
4. **Build Android V3.0 APK:**
   ```powershell
   cd android-app
   .\gradlew.bat :pricing-core:test testDebugUnitTest lintDebug assembleDebug
   ```
5. **Install APK on Phone:**
   ```powershell
   adb install -r PanamaMatrix-v3.0-debug.apk
   ```
