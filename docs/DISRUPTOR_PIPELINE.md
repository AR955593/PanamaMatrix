# LMAX Disruptor Market Data Pipeline

## Architecture
`MarketDataPipeline` wires a single-producer `Disruptor<MarketTick>` with a power-of-two ring buffer (`YieldingWaitStrategy`) and preallocated `MarketTick` objects (zero per-tick heap allocation).

## Off-Heap Integration & Safe Shutdown
1. `MarketDataProducer` publishes simulated ticks using `tryPublishEvent` (non-blocking backpressure tracking `droppedCount`) or `publishEvent`.
2. `MarketDataEventHandler` writes `stockPrice`, `volatility`, `interestRate`, `timestampNanos`, and `sequenceNumber` into `OffHeapTickBuffer` (backed by `Arena.ofShared()`).
3. Every `repriceBatchInterval` ticks, it triggers vectorized `VectorBlackScholesEngine` repricing.
4. On `MarketDataPipeline.close()`, `disruptor.shutdown()` completes **before** `tickBuffer.close()` releases the shared `Arena`, preventing use-after-free races.
