# Assessment Demo Guide

1. **System & Capabilities Check:**
   `.\scripts\panamamatrix.ps1 info`
2. **Scalar vs SIMD Vector API Benchmark (100,000 derivatives):**
   `.\scripts\panamamatrix.ps1 benchmark --size 100000`
3. **Portfolio Risk (100,000 derivatives):**
   `.\scripts\panamamatrix.ps1 portfolio --size 100000`
4. **Panama Off-Heap Allocation (64 MB / 2 GB opt-in):**
   `.\scripts\panamamatrix.ps1 memory-test --size 64M`
   `.\scripts\panamamatrix.ps1 memory-test --size 2G`
5. **LMAX Disruptor Market Data Stream (1,000,000 simulated ticks):**
   `.\scripts\panamamatrix.ps1 market-stream --events 1000000`
6. **Generational ZGC Comparison:**
   `.\scripts\run-zgc-comparison.ps1`
7. **Spring Boot + Android V3.0 HPC Control Center:**
   Start `.\gradlew.bat :backend:bootRun`, open the Android app, and explore the **HPC Control Center** tabs.
