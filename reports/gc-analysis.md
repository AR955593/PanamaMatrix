# PanamaMatrix V3.0 — Generational ZGC vs G1GC Analysis

## Experimental Configuration
- **JDK:** OpenJDK 25 (`25.0.5.1+2-LTS`)
- **Heap:** `-Xms256m -Xmx512m`
- **Workload:** `panamamatrix gc-test` (20 iterations x 25,000 derivatives = 500,000 options priced via `VectorBlackScholesEngine`)
- **Raw Logs:** `reports/gc-baseline.log` (G1GC) and `reports/gc-zgc.log` (ZGC)

## Observed Results

| Metric | Standard G1GC (`-XX:+UseG1GC`) | Generational ZGC (`-XX:+UseZGC`) |
| :--- | ---: | ---: |
| **Workload Duration** | 389 ms | 539 ms |
| **Young / Minor GC Count** | 2 | 0 |
| **Young / Minor Pause Total** | 5 ms | 0 ms |
| **Major / Old GC Cycles** | 0 | 2 (concurrent: 17 ms) |
| **Major STW Pauses** | 0 | 10 pauses, **0 ms total** (< 1 ms) |

## Engineering Conclusion
- Generational ZGC achieved **sub-millisecond STW pauses** (`0 ms` reported total across 10 major pauses) by performing marking and relocation concurrently.
- G1GC completed the short batch slightly faster (`389 ms` vs `539 ms`) due to lower concurrent barrier overhead on a 512 MB heap, illustrating the classic **latency vs throughput trade-off**.
