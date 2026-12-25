# Assessment Milestone Report — Week 4: Generational ZGC & CLI

## Objectives
- Configure Generational ZGC (`-XX:+UseZGC`) vs Standard G1GC baseline and collect real GC logs.
- Deliver the `panamamatrix` CLI application and scripts.

## Implementation
- `PanamaMatrixCli.java` (`cli/`) supporting `info`, `price`, `greeks`, `monte-carlo`, `portfolio`, `benchmark`, `memory-test`, `vector-test`, `native-test`, `market-stream`, `gc-test`, `report`, `demo`.
- `scripts/run-zgc-comparison.ps1` and `scripts/run-zgc-comparison.sh`.
