package com.panamamatrix.marketdata;

import com.panamamatrix.hpc.memory.MemoryStatistics;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * Off-heap ring storage for market ticks backed by a shared Panama Arena.
 */
public final class OffHeapTickBuffer implements AutoCloseable {

    private final int capacity;
    private final Arena arena;
    private final MemorySegment spots;
    private final MemorySegment vols;
    private final MemorySegment rates;
    private final MemorySegment timestamps;
    private final MemorySegment sequences;
    private final long totalBytes;
    private volatile boolean closed = false;

    public OffHeapTickBuffer(int capacity) {
        if (Integer.bitCount(capacity) != 1 || capacity < 16) {
            throw new IllegalArgumentException("Capacity must be a power of two >= 16");
        }
        this.capacity = capacity;
        this.arena = Arena.ofShared();
        long floatBytes = (long) capacity * Float.BYTES;
        long longBytes = (long) capacity * Long.BYTES;

        this.spots = arena.allocate(floatBytes, 64);
        this.vols = arena.allocate(floatBytes, 64);
        this.rates = arena.allocate(floatBytes, 64);
        this.timestamps = arena.allocate(longBytes, 64);
        this.sequences = arena.allocate(longBytes, 64);

        this.totalBytes = 3L * floatBytes + 2L * longBytes;
        MemoryStatistics.recordAllocation(totalBytes);
    }

    public int capacity() { return capacity; }
    public boolean isAlive() { return !closed && arena.scope().isAlive(); }

    public void writeTick(MarketTick tick) {
        if (closed) return;
        int slot = tick.instrumentId & (capacity - 1);
        long offF = (long) slot * Float.BYTES;
        long offL = (long) slot * Long.BYTES;
        spots.set(ValueLayout.JAVA_FLOAT, offF, tick.stockPrice);
        vols.set(ValueLayout.JAVA_FLOAT, offF, tick.volatility);
        rates.set(ValueLayout.JAVA_FLOAT, offF, tick.interestRate);
        timestamps.set(ValueLayout.JAVA_LONG, offL, tick.timestampNanos);
        sequences.set(ValueLayout.JAVA_LONG, offL, tick.sequenceNumber);
    }

    public float readSpot(int instrumentId) {
        int slot = instrumentId & (capacity - 1);
        return spots.get(ValueLayout.JAVA_FLOAT, (long) slot * Float.BYTES);
    }

    public long readSequence(int instrumentId) {
        int slot = instrumentId & (capacity - 1);
        return sequences.get(ValueLayout.JAVA_LONG, (long) slot * Long.BYTES);
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            arena.close();
            MemoryStatistics.recordRelease(totalBytes);
        }
    }
}
