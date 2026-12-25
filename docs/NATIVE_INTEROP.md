# Native C Interoperability (Project Panama Linker)

## Zero-JNI Architecture
`NativeMathLibrary` uses `Linker.nativeLinker()`, `SymbolLookup.libraryLookup(...)`, `FunctionDescriptor`, and `MethodHandle` to invoke C functions directly on off-heap `MemorySegment` pointers.

## Exported C Functions (`native/panamamatrix_math.c`)
- `pm_vec_mul(const float* a, const float* b, float* out, int32_t len)`
- `pm_vec_sum(const float* a, int32_t len)`
- `pm_dot_product(const float* a, const float* b, int32_t len)`
- `pm_portfolio_payoff(...)`
- `pm_black_scholes_batch(...)`

## Windows Build Note
On the audit machine, `C:\MinGW\bin\gcc.exe` is `MinGW.org GCC 6.3.0 (mingw32)` which targets **32-bit `i686`**. A 64-bit JVM cannot load a 32-bit DLL. To build `native\panamamatrix_math.dll` on Windows, use **64-bit MinGW-w64 (`x86_64-w64-mingw32-gcc`)**, **LLVM Clang x64**, or **MSVC x64** (`scripts/build-native.ps1`). On Linux/macOS, run `scripts/build-native.sh`.
