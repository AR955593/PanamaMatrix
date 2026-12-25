# PanamaMatrix V3.0 — Official Assessment Traceability Matrix

| Milestone | Official Requirement | Implementation Class / Artifact | Test / Verification |
| :--- | :--- | :--- | :--- |
| **Week 1** | Panama `Arena` & `MemorySegment` off-heap allocation (16M–2G, `2147483648L`, 64-byte alignment, deterministic `close()`) | `OffHeapMemoryManager.java`, `FinancialMatrix.java`, `OffHeapPortfolio.java`, `MemoryStatistics.java` | `MemoryLifecycleTest.java` (including opt-in `panama.run2gTest=true`) |
| **Week 1** | Scalar financial baseline + deterministic SoA portfolio generator (1k, 10k, 100k+) | `PortfolioGenerator.java`, `PortfolioDataset.java`, `ScalarPortfolioEngine.java` | `SimdAndPortfolioTest.java`, `PricingCoreTest.java` |
| **Week 2** | `FloatVector.SPECIES_256` (8 lanes), `VectorOperators`, `VectorMask`, `MemorySegment` vector load/store, tail handling | `SimdMathEngine.java`, `VectorBlackScholesEngine.java`, `VectorMonteCarloEngine.java`, `VectorCapabilities.java` | `SimdAndPortfolioTest.java` (`N=1003` tail + 100k portfolio) |
| **Week 2** | Native C library & Panama `Linker` / `SymbolLookup` / `MethodHandle` (zero JNI) | `native/panamamatrix_math.c/.h`, `CMakeLists.txt`, `NativeMathLibrary.java` | `NativeInteropTest.java` (conditional on 64-bit `.dll`/`.so`) |
| **Mid-Review** | OpenJDK JMH benchmarking suite & CSV/JSON/MD export | `PricingBenchmarks.java`, `BenchmarkRunner.java` | `reports/benchmark-results.{json,csv}`, `reports/performance-report.md` |
| **Mid-Review** | Reproducible off-heap memory lifecycle & leak audit | `MemoryLifecycleTest.java`, `MemoryStatistics.java` | `reports/memory-audit.md` |
| **Week 3** | LMAX Disruptor low-latency market data pipeline + off-heap tick buffer | `MarketTick.java`, `OffHeapTickBuffer.java`, `MarketDataEventHandler.java`, `MarketDataProducer.java`, `MarketDataPipeline.java` | `MarketDataPipelineTest.java` |
| **Week 3** | Batch vectorized portfolio Greeks (100k derivatives, quantity/multiplier aggregation, edge cases) | `VectorGreeksEngine.java`, `PortfolioRiskSummary.java` | `SimdAndPortfolioTest.java` |
| **Week 4** | Generational ZGC (`-XX:+UseZGC`) vs Standard GC baseline & GC log analysis | `scripts/run-zgc-comparison.{ps1,sh}` | `reports/gc-baseline.log`, `reports/gc-zgc.log`, `reports/gc-analysis.md` |
| **Week 4** | Professional CLI application (`panamamatrix`) | `PanamaMatrixCli.java`, `scripts/panamamatrix.ps1` | `panamamatrix-cli.zip` |
| **Integration** | Spring Boot HPC REST endpoints + JWT Auth + bounded background jobs | `HpcController.java`, `HpcService.java`, `AuthController.java`, `SecurityConfig.java` | `HpcControllerTest.java`, `AuthControllerTest.java`, `panamamatrix-backend.jar` |
| **Integration** | Android V3.0 HPC Control Center preserving all V2.0 features | `PerformanceFragment.java`, `PanamaApiService.java`, `InsetsHelper.java` | `AndroidAppUnitTest.java`, `lintDebug`, `PanamaMatrix-v3.0-debug.apk` |
