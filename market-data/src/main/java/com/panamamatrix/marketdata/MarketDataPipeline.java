package com.panamamatrix.marketdata;

import com.lmax.disruptor.YieldingWaitStrategy;
import com.lmax.disruptor.dsl.Disruptor;
import com.lmax.disruptor.dsl.ProducerType;
import com.lmax.disruptor.util.DaemonThreadFactory;
import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.PortfolioGenerator;
import com.panamamatrix.hpc.simd.VectorBlackScholesEngine;

/**
 * Coordinates the LMAX Disruptor ring buffer, off-heap tick MemorySegment buffer,
 * and deterministic shutdown before releasing off-heap memory.
 */
public final class MarketDataPipeline implements AutoCloseable {

    private final int ringBufferSize;
    private final OffHeapTickBuffer tickBuffer;
    private final MarketDataEventHandler handler;
    private final Disruptor<MarketTick> disruptor;
    private final MarketDataProducer producer;
    private volatile boolean closed = false;

    public MarketDataPipeline(int ringBufferSize, int instrumentCount, boolean triggerRepricing) {
        if (Integer.bitCount(ringBufferSize) != 1 || ringBufferSize < 16) {
            throw new IllegalArgumentException("Ring buffer size must be power of two >= 16");
        }
        this.ringBufferSize = ringBufferSize;
        this.tickBuffer = new OffHeapTickBuffer(Math.max(1024, Integer.highestOneBit(Math.max(16, instrumentCount) * 2)));

        Runnable repricingTask = null;
        if (triggerRepricing) {
            PortfolioDataset ds = PortfolioGenerator.generate(256, 7L);
            float[] prices = new float[256];
            repricingTask = () -> VectorBlackScholesEngine.priceHeapFloat256(ds, prices);
        }

        this.handler = new MarketDataEventHandler(tickBuffer, 1024, repricingTask);
        this.disruptor = new Disruptor<>(
                MarketTick::new,
                ringBufferSize,
                DaemonThreadFactory.INSTANCE,
                ProducerType.SINGLE,
                new YieldingWaitStrategy()
        );
        this.disruptor.handleEventsWith(handler);
        this.disruptor.start();
        this.producer = new MarketDataProducer(disruptor.getRingBuffer(), instrumentCount, 42L);
    }

    public MarketDataStatistics runSimulation(int eventCount, boolean blockOnBackpressure) {
        long t0 = System.nanoTime();
        producer.publishBatch(eventCount, blockOnBackpressure);
        long target = producer.producedCount();

        long deadline = System.nanoTime() + 15_000_000_000L;
        while (handler.consumedCount() < target && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        long elapsed = System.nanoTime() - t0;
        double throughput = elapsed > 0 ? (handler.consumedCount() * 1_000_000_000.0) / elapsed : 0.0;

        return new MarketDataStatistics(
                producer.producedCount(),
                handler.consumedCount(),
                producer.droppedCount(),
                handler.repricingCount(),
                elapsed,
                throughput,
                handler.avgLatencyMicros(),
                handler.p99LatencyMicros(),
                handler.maxLatencyMicros(),
                ringBufferSize,
                true
        );
    }

    public boolean hasOrderingViolation() { return handler.hasOrderingViolation(); }
    public OffHeapTickBuffer tickBuffer() { return tickBuffer; }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            // Critical: stop all Disruptor consumers BEFORE closing off-heap Arena
            disruptor.shutdown();
            tickBuffer.close();
        }
    }
}
