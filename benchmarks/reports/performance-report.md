# PanamaMatrix JMH Performance Report

- **Timestamp:** 2026-12-25T06:01:08.847760800Z
- **JDK Version:** 25.0.5.1
- **OS / Arch:** Windows 11 / amd64
- **Portfolio Size:** 100000 derivatives (float32 vs float32 fair comparison)
- **JMH Config:** warmup=1, measurement=2, forks=1

| Benchmark | Avg Latency (ms) | Error (Â± ms) | Throughput (deriv/sec) |
| :--- | ---: | ---: | ---: |
| `scalarHeapBlackScholes` | 7.4443 | NaN | 13,433,043 |
| `scalarHeapGreeks` | 9.4920 | NaN | 10,535,138 |
| `scalarMonteCarlo` | 1.5589 | NaN | 64,147,151 |
| `scalarOffHeapBlackScholes` | 9.7280 | NaN | 10,279,616 |
| `vectorHeapBlackScholes256` | 1.1114 | NaN | 89,977,288 |
| `vectorHeapGreeks256` | 1.3782 | NaN | 72,559,507 |
| `vectorMonteCarlo256` | 0.1079 | NaN | 926,908,166 |
| `vectorOffHeapBlackScholes256` | 1.8375 | NaN | 54,422,104 |

## Measured Speedups (Scalar / Optimized)
- **Vector Heap BS:** 6.70x
- **Vector Off-Heap BS:** 4.05x
- **Vector Greeks:** 6.89x
