# Generational ZGC Configuration (`-XX:+UseZGC`)

## Overview
On JDK 25, Generational ZGC is the default mode of `-XX:+UseZGC` (no obsolete `-XX:+ZGenerational` flag is needed).

## Reproducible Comparison Profiles
1. **Standard GC Baseline:** `-XX:+UseG1GC -Xms256m -Xmx512m -Xlog:gc*:file=reports/gc-baseline.log:time,uptime,level,tags`
2. **Generational ZGC:** `-XX:+UseZGC -Xms256m -Xmx512m -Xlog:gc*:file=reports/gc-zgc.log:time,uptime,level,tags`

Run via `scripts/run-zgc-comparison.ps1` (Windows) or `scripts/run-zgc-comparison.sh` (Linux/macOS).
Actual measured pause durations and collection counts are recorded in `reports/gc-analysis.md`.
