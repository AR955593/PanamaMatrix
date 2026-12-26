#!/usr/bin/env bash
set -euo pipefail
mkdir -p reports
./gradlew :cli:installDist --no-daemon
CLI_BIN="cli/build/install/panamamatrix/bin/panamamatrix"

echo "Running G1GC Baseline..."
PANAMAMATRIX_OPTS="-XX:+UseG1GC -Xms256m -Xmx512m -Xlog:gc*:file=reports/gc-baseline.log:time,uptime,level,tags" "$CLI_BIN" gc-test

echo "Running Generational ZGC (-XX:+UseZGC)..."
PANAMAMATRIX_OPTS="-XX:+UseZGC -Xms256m -Xmx512m -Xlog:gc*:file=reports/gc-zgc.log:time,uptime,level,tags" "$CLI_BIN" gc-test
