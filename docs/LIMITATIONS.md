# Known Limitations & Honest Engineering Notes

1. **32-bit MinGW on Audit Machine:** `C:\MinGW\bin\gcc.exe` (`MinGW.org GCC 6.3.0`) targets 32-bit `mingw32`, so a 64-bit Windows `.dll` could not be compiled on this machine without installing 64-bit `mingw-w64`, Clang x64, or MSVC. `NativeMathLibrary` detects this cleanly and reports the exact blocker without simulating native execution.
2. **Android ART Limitations:** Android ART does not support `java.lang.foreign` (Project Panama) or `jdk.incubator.vector`. Mobile offline calculations run on verified scalar `pricing-core` Java 11 bytecode.
3. **2 GiB Physical Commit:** On systems with ~1.5 GiB free physical RAM, `Arena.allocate(2147483648L)` succeeds as a virtual reservation, while touching every 4 KB page may trigger OS paging or `OutOfMemoryError`.
4. **Android Device Testing:** No physical device or emulator was attached to `adb` during this build session, so `connectedDebugAndroidTest` was not executed.
