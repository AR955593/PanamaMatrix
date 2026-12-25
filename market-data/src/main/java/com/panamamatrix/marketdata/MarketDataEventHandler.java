package com.panamamatrix.marketdata;

import com.lmax.disruptor.EventHandler;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Disruptor consumer that writes ticks into off-heap Panama MemorySegments,
 * triggers periodic repricing callbacks, and records real per-tick ingestion latency.
 */
public final class MarketDataEventHandler implements EventHandler<MarketTick> {

    private final OffHeapTickBuffer tickBuffer;
    private final int repriceBatchInterval;
    private final Runnable repricingCallback;

    private final AtomicLong consumed = new AtomicLong(0);
    private final AtomicLong repricingCount = new AtomicLong(0);
    private long lastSequenceSeen = -1;
    private boolean orderingViolation = false;

    private final long[] latencySamples = new long[4096];
    private int sampleCount = 0;
    private long totalLatencyNanos = 0;
    private long maxLatencyNanos = 0;

    public MarketDataEventHandler(
            OffHeapTickBuffer tickBuffer,
            int repriceBatchInterval,
            Runnable repricingCallback) {
        this.tickBuffer = tickBuffer;
        this.repriceBatchInterval = Math.max(1, repriceBatchInterval);
        this.repricingCallback = repricingCallback;
    }

    @Override
    public void onEvent(MarketTick event, long sequence, boolean endOfBatch) {
        long now = System.nanoTime();
        long lat = Math.max(0L, now - event.timestampNanos);

        if (event.sequenceNumber <= lastSequenceSeen) {
            orderingViolation = true;
        }
        lastSequenceSeen = event.sequenceNumber;

        tickBuffer.writeTick(event);
        long count = consumed.incrementAndGet();

        totalLatencyNanos += lat;
        if (lat > maxLatencyNanos) maxLatencyNanos = lat;
        if (sampleCount < latencySamples.length) {
            latencySamples[sampleCount++] = lat;
        } else {
            latencySamples[(int) (count % latencySamples.length)] = lat;
        }

        if (repricingCallback != null && (count % repriceBatchInterval == 0 || endOfBatch)) {
            repricingCallback.run();
            repricingCount.incrementAndGet();
        }
    }

    public long consumedCount() { return consumed.get(); }
    public long repricingCount() { return repricingCount.get(); }
    public boolean hasOrderingViolation() { return orderingViolation; }

    public double avgLatencyMicros() {
        long c = consumed.get();
        return c == 0 ? 0.0 : (totalLatencyNanos / (double) c) / 1000.0;
    }

    public double maxLatencyMicros() {
        return maxLatencyNanos / 1000.0;
    }

    public double p99LatencyMicros() {
        if (sampleCount == 0) return 0.0;
        long[] copy = Arrays.copyOf(latencySamples, sampleCount);
        Arrays.sort(copy);
        int idx = Math.min(copy.length - 1, (int) Math.ceil(0.99 * copy.length) - 1);
        return copy[Math.max(0, idx)] / 1000.0;
    }
}
