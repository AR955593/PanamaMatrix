# PanamaMatrix V3.0 — 30 Technical Viva Questions & Beginner-Friendly Answers

1. **What is Project Panama?** A Java initiative providing the Foreign Function & Memory (FFM) API (`Arena`, `MemorySegment`, `Linker`) to safely access off-heap memory and call C libraries without JNI.
2. **Why use off-heap memory instead of the Java heap?** Off-heap `MemorySegment`s are not scanned or moved by the JVM Garbage Collector, reducing GC pressure for large financial matrices.
3. **What is an `Arena` in Java?** A scope controller that manages the lifetime of `MemorySegment`s; `Arena.close()` deterministically frees native memory.
4. **Difference between `Arena.ofConfined()` and `Arena.ofShared()`?** Confined arenas allow access only from the owning thread (fastest); shared arenas allow safe multi-threaded access (used in Disruptor).
5. **What happens if you read a `MemorySegment` after `Arena.close()`?** Java throws `IllegalStateException`, preventing C-style use-after-free bugs.
6. **Why does 2 GiB allocation require `long` offsets?** `2 GiB = 2,147,483,648` bytes, which overflows a signed 32-bit `int` (`Integer.MAX_VALUE = 2,147,483,647`).
7. **Difference between virtual memory reservation and OS RSS?** `Arena.allocate()` reserves virtual address space; physical RAM (RSS) is committed lazily as pages are written.
8. **Why shouldn't we call `System.gc()` to free native memory?** `System.gc()` is only a non-deterministic hint; `Arena.close()` frees memory immediately and deterministically.
9. **What is Structure-of-Arrays (SoA) vs Array-of-Structures (AoS)?** SoA stores each field (`spots[]`, `strikes[]`) in contiguous arrays so SIMD registers can load 8 spots in one instruction.
10. **What is `FloatVector.SPECIES_256`?** A 256-bit SIMD vector shape holding 8 `float` (32-bit) values processed in parallel.
11. **Does choosing `SPECIES_256` guarantee AVX2 hardware execution?** No; it defines the software vector shape. The C2 JIT compiler lowers it to AVX2 instructions if supported by the CPU.
12. **How do you handle array sizes not divisible by 8 in SIMD?** Process full 8-element chunks up to `SPECIES_256.loopBound(n)`, then process the remaining `n % 8` elements in a scalar tail loop.
13. **What is a `VectorMask`?** A boolean mask across vector lanes used with `.blend()` to handle `if/else` (e.g., Call vs Put) without CPU branch mispredictions.
14. **Why is `fromMemorySegment` useful?** It loads 8 floats directly from off-heap native memory into a SIMD register without copying to a Java `float[]`.
15. **How does Panama `Linker` replace JNI?** `Linker.nativeLinker().downcallHandle(...)` binds C functions directly using `FunctionDescriptor` and `MethodHandle` in pure Java.
16. **Why did 32-bit MinGW fail to link a DLL for Java 25?** A 64-bit JVM process can only load 64-bit native libraries; 32-bit DLLs fail with `%1 is not a valid Win32 application`.
17. **What is LMAX Disruptor?** A lock-free, preallocated power-of-two ring buffer designed for ultra-low-latency inter-thread messaging.
18. **Why preallocate `MarketTick` objects in Disruptor?** Reusing ring buffer slots eliminates per-tick object allocation and avoids GC pauses.
19. **Why must `disruptor.shutdown()` run before `tickBuffer.close()`?** To guarantee the consumer thread has stopped writing before the off-heap `Arena` is freed.
20. **What is JMH?** Java Microbenchmark Harness — OpenJDK's tool for accurate JVM benchmarking with warmup, forks, and `Blackhole` dead-code elimination prevention.
21. **Why use `Blackhole.consume()` in JMH?** Without it, the JIT compiler might optimize away calculations whose results aren't used.
22. **Why shouldn't we compare `float32` SIMD directly against `double` scalar as if precision were equal?** `float32` has ~7 digits of precision vs ~15 for `double`; fair speedup comparisons must use matching precision (`float32` vs `float32`).
23. **What is Generational ZGC (`-XX:+UseZGC`)?** A low-latency concurrent garbage collector that separates young and old objects to keep GC pauses sub-millisecond.
24. **What is Black-Scholes-Merton?** A closed-form PDE solution for pricing European Call and Put options with continuous dividend yield.
25. **What is Put-Call Parity?** The no-arbitrage identity $C - P = S e^{-qT} - K e^{-rT}$.
26. **What do Delta, Gamma, Theta, Vega, and Rho measure?** Price sensitivity to spot ($\Delta$), Delta sensitivity to spot ($\Gamma$), time decay ($\Theta$), volatility sensitivity ($\nu$), and rate sensitivity ($\rho$).
27. **Why do we report both daily and annual Theta?** Mathematical formulas yield annual Theta; traders use daily Theta ($\Theta / 365$) to see daily decay.
28. **Why doesn't Android ART run Panama FFM or Vector API?** Android ART lacks desktop OpenJDK's `java.lang.foreign` and `jdk.incubator.vector` modules; `pricing-core` stays Java 11 scalar for 100% offline mobile compatibility.
29. **How does the Android app fix status bar overlap on Android 15?** Using `WindowCompat.setDecorFitsSystemWindows(false)` and `ViewCompat.setOnApplyWindowInsetsListener` for `statusBars()`, `displayCutout()`, and `navigationBars()`.
30. **How are JWT tokens secured on Android?** Stored in `EncryptedSharedPreferences` backed by the hardware-protected Android Keystore (`AES256_GCM`).
31.**How are JWT tokens secured on Android?** Stored in `EncryptedSharedPreferences` backed by the hardware-protected Android Keystore (`AES256_GCM`).
32. **How are JWT tokens secured on Android?** Stored in `EncryptedSharedPreferences` backed by the hardware-protected Android Keystore (`AES256_GCM`).
33. **How are JWT tokens secured on Android?** Stored in `EncryptedSharedPreferences` backed by the hardware-protected Android Keystore (`AES256_GCM`).
34. **How are JWT tokens secured on Android?** Stored in `EncryptedSharedPreferences` backed by the hardware-protected Android Keystore (`AES256_GCM`).
