# Off-Heap Memory Management (Project Panama)

## Overview
`OffHeapMemoryManager`, `FinancialMatrix`, and `OffHeapPortfolio` allocate contiguous native memory outside the Java heap using `java.lang.foreign.Arena` and `MemorySegment`.

## Key Properties
- **Deterministic Release:** `Arena.ofConfined()` (single-thread ownership) and `Arena.ofShared()` (multi-thread Disruptor/server ownership) release memory deterministically on `close()`. `System.gc()` is never used.
- **SIMD Alignment:** All allocations request `64`-byte alignment (`SIMD_ALIGNMENT_BYTES = 64L`) to align with CPU cache lines and AVX2/AVX-512 vector loads.
- **64-bit Addressing:** Byte offsets use `long` and `Math.multiplyExact` to support the `2 GiB` (`2147483648L`) demonstration without 32-bit `int` overflow.
- **Virtual vs Physical Memory:** Calling `Arena.allocate(2147483648L)` reserves virtual address space; OS physical RSS increases only when pages are touched (`touchPages()`).
- **Use-After-Close Safety:** Accessing a `MemorySegment` after `Arena.close()` throws `IllegalStateException`, verified in `MemoryLifecycleTest`.
