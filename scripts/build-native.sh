#!/usr/bin/env bash
set -euo pipefail
OS=$(uname -s)
if [[ "$OS" == "Darwin" ]]; then
  clang -O3 -fPIC -shared -o native/libpanamamatrix_math.dylib native/panamamatrix_math.c -lm
else
  gcc -O3 -mavx2 -mfma -fPIC -shared -o native/libpanamamatrix_math.so native/panamamatrix_math.c -lm
fi
echo "Native library built successfully."
