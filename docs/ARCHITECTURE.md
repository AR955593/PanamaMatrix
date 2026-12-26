# PanamaMatrix V3.0 System Architecture

## Multi-Module Separation

```text
+-------------------------------------------------------------------+
|                        Android V3.0 App                           |
|  (Java, XML, Material 3, Room, Retrofit, WindowInsetsCompat)      |
|  - Uses :pricing-core offline (NO Panama / NO Vector API on ART)  |
|  - Connects to Spring Boot /api/v1/auth/* and /api/v1/hpc/*       |
+---------------------------------+---------------------------------+
                                  | HTTPS / REST JSON (JWT)
                                  v
+-------------------------------------------------------------------+
|                   Spring Boot Backend (JDK 25)                    |
|  AuthController (BCrypt, JWT, RateLimit) | HpcController (bounded)|
+----+--------------------+--------------------+--------------------+
     |                    |                    |
     v                    v                    v
+-----------+    +-----------------+    +-----------------+
|pricing-   |    |   hpc-engine    |    |  market-data    |
|core       |<---+ Panama Arena    |<---+ LMAX Disruptor  |
|(Java 11   |    | Vector API 256  |    | OffHeapTickBuf  |
| scalar)   |    +--------+--------+    +-----------------+
+-----------+             |
                          v
                 +-----------------+      +-----------------+
                 | native-interop  |----->| native/ C lib   |
                 | Panama Linker   |      | (panamamatrix_  |
                 | (Zero JNI)      |      |  math.c)        |
                 +-----------------+      +-----------------+
```

## Key Design Decisions
1. **`pricing-core` isolation:** Remains Java 11 bytecode so Android D8/ART compiles it cleanly without any desktop-only APIs.
2. **Desktop HPC Toolchain:** `hpc-engine`, `native-interop`, `market-data`, `benchmarks`, `cli`, and `backend` run on **JDK 25** with `--add-modules=jdk.incubator.vector` and `--enable-native-access=ALL-UNNAMED`.
3. **Structure-of-Arrays (SoA):** `PortfolioDataset` and `OffHeapPortfolio` store each financial attribute contiguously (`spots[]`, `strikes[]`, `vols[]`, ...) so 8 consecutive `float32` values load into a single 256-bit SIMD register.
