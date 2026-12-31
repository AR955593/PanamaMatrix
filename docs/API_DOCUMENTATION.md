# PanamaMatrix V3.0 REST API Documentation

## Authentication (`/api/v1/auth`)
- `POST /api/v1/auth/register` — Register user (BCrypt hash, returns JWT access + refresh tokens)
- `POST /api/v1/auth/login` — Login with email & password
- `POST /api/v1/auth/refresh` — Rotate refresh token
- `POST /api/v1/auth/logout` — Revoke refresh token
- `GET /api/v1/auth/me` — Authenticated user profile
- `PUT /api/v1/auth/me` — Update profile name
- `POST /api/v1/auth/change-password` — Change password
- `POST /api/v1/auth/password-reset/request` — Generate single-use expiring reset token
- `POST /api/v1/auth/password-reset/confirm` — Confirm reset with token

## Pricing (`/api/v1/pricing`)
- `POST /api/v1/pricing/black-scholes`
- `POST /api/v1/pricing/greeks`
- `POST /api/v1/pricing/monte-carlo`

## HPC Engine (`/api/v1/hpc`)
- `GET /api/v1/hpc/status` — JDK, CPU, Vector species, native lib status
- `GET /api/v1/hpc/capabilities` — Vector, native, and GC capabilities
- `GET /api/v1/hpc/memory` — Panama off-heap & JVM heap stats
- `GET /api/v1/hpc/vector` — `FloatVector.SPECIES_256` report
- `GET /api/v1/hpc/native` — Native C library status
- `GET /api/v1/hpc/gc` — Live `GarbageCollectorMXBean` metrics
- `GET /api/v1/hpc/benchmark/results` — Recorded JMH report + live bounded benchmark result
- `POST /api/v1/hpc/portfolio/price` — Bounded (1–100k) vectorized portfolio pricing
- `POST /api/v1/hpc/portfolio/greeks` — Bounded (1–100k) vectorized portfolio Greeks
- `POST /api/v1/hpc/monte-carlo` — Bounded vectorized Monte Carlo
- `POST /api/v1/hpc/market-stream/run` — Bounded simulated Disruptor stream
- `POST /api/v1/hpc/benchmark/run` — Authenticated bounded background benchmark .
- 
