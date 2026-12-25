# PanamaMatrix V3.0 — Off-Heap Memory Lifecycle Audit

## Audit Methodology
Verified via `MemoryLifecycleTest` and `MemoryStatistics` on JDK 25 (`25.0.5.1+2-LTS`) using `java.lang.foreign.Arena` and `MemorySegment`.

## Verified Observations
1. **Before Allocation:** `activeOffHeapBytes = 0` (baseline).
2. **After Allocation & Initialization (16 MB Confined Arena):** `activeOffHeapBytes` increases by `16,777,216` bytes; raw `float` writes/reads at offset `0` and `1024` verified exact (`123.45f`, `999.5f`).
3. **Bounds Checking:** Reading index `-1` or `size / Float.BYTES` throws `IndexOutOfBoundsException`.
4. **Deterministic Release (`Arena.close()`):** `isAlive()` transitions to `false` and `activeOffHeapBytes` returns to baseline without calling `System.gc()`.
5. **Use-After-Close Protection:** Accessing a `MemorySegment` after `Arena.close()` throws `IllegalStateException`.
6. **Repeated Cycles (10 x 16 MB):** Zero tracked off-heap leak (`activeOffHeapBytes` returns to baseline after try-with-resources).
7. **2 GiB (`2147483648L`) Opt-In Support:** Implemented with 64-bit `long` offsets (`-Dpanama.run2gTest=true`). Virtual address reservation succeeds; physical OS RSS commits lazily as pages are touched.
8. **Scope:** Off-heap `MemorySegment`s avoid JVM heap GC scanning for large financial matrices, while standard Java control objects remain on the JVM heap.
