# Assessment Milestone Report — Mid-Project Review: JMH Benchmarks & Memory Audit

## Experimental Results (100,000 Derivatives, JDK 25.0.5.1, i5-12450HX)
- `scalarHeapBlackScholes`: **7.444 ms/op**
- `vectorHeapBlackScholes256`: **1.111 ms/op** (**6.70x speedup**)
- `vectorOffHeapBlackScholes256`: **1.837 ms/op** (**4.05x speedup** vs scalarHeap; **5.30x** vs scalarOffHeap)
- `scalarHeapGreeks`: **9.492 ms/op**
- `vectorHeapGreeks256`: **1.378 ms/op** (**6.89x speedup**)
- `scalarMonteCarlo`: **1.559 ms/op** vs `vectorMonteCarlo256`: **0.108 ms/op** (**14.44x speedup**)

Full raw exports: `reports/benchmark-results.json`, `reports/benchmark-results.csv`, `reports/performance-report.md`, and `reports/memory-audit.md`.
