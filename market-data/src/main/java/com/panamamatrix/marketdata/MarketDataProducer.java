package com.panamamatrix.marketdata;

import com.lmax.disruptor.RingBuffer;

import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Simulated market data producer using non-blocking tryPublishEvent for backpressure accounting.
 */
public final class MarketDataProducer {

    private final RingBuffer<MarketTick> ringBuffer;
    private final int instrumentCount;
    private final Random rng;
    private final AtomicLong produced = new AtomicLong(0);
    private final AtomicLong dropped = new AtomicLong(0);

    public MarketDataProducer(RingBuffer<MarketTick> ringBuffer, int instrumentCount, long seed) {
        this.ringBuffer = ringBuffer;
        this.instrumentCount = Math.max(1, instrumentCount);
        this.rng = new Random(seed);
    }

    public void publishBatch(int eventCount, boolean blockOnBackpressure) {
        for (int i = 0; i < eventCount; i++) {
            final int id = i % instrumentCount;
            final long seqNum = i;
            final float price = 90.0f + rng.nextFloat() * 40.0f;
            final float vol = 0.15f + rng.nextFloat() * 0.25f;
            final float rate = 0.04f + rng.nextFloat() * 0.02f;

            if (blockOnBackpressure) {
                ringBuffer.publishEvent((event, sequence) ->
                        event.set(id, seqNum, System.nanoTime(), price, vol, rate));
                produced.incrementAndGet();
            } else {
                boolean ok = ringBuffer.tryPublishEvent((event, sequence) ->
                        event.set(id, seqNum, System.nanoTime(), price, vol, rate));
                if (ok) produced.incrementAndGet();
                else dropped.incrementAndGet();
            }
        }
    }

    public long producedCount() { return produced.get(); }
    public long droppedCount() { return dropped.get(); }
}
