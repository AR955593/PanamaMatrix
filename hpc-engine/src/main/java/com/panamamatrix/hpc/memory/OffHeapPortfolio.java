package com.panamamatrix.hpc.memory;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * Structure-of-Arrays (SoA) off-heap portfolio backed by 64-byte aligned Panama MemorySegments.
 * Supports both float32 (for FloatVector.SPECIES_256 SIMD) and float64 (for double-precision reference).
 */
public final class OffHeapPortfolio implements AutoCloseable {

    private final int size;
    private final Arena arena;
    private final long totalBytes;
    private volatile boolean closed = false;

    // Float32 SoA inputs (SIMD-aligned)
    public final MemorySegment spotsF;
    public final MemorySegment strikesF;
    public final MemorySegment ratesF;
    public final MemorySegment volsF;
    public final MemorySegment timesF;
    public final MemorySegment dividendsF;
    public final MemorySegment isPutMask; // 0 = CALL, 1 = PUT (int32)
    public final MemorySegment quantitiesF;
    public final MemorySegment multipliersF;

    // Float32 SoA outputs
    public final MemorySegment pricesF;
    public final MemorySegment deltasF;
    public final MemorySegment gammasF;
    public final MemorySegment vegasF;
    public final MemorySegment thetasF;
    public final MemorySegment rhosF;

    public OffHeapPortfolio(int size, boolean shared) {
        if (size <= 0) {
            throw new IllegalArgumentException("Portfolio size must be > 0");
        }
        this.size = size;
        this.arena = shared ? Arena.ofShared() : Arena.ofConfined();
        long floatBytes = Math.multiplyExact((long) size, (long) Float.BYTES);
        long intBytes = Math.multiplyExact((long) size, (long) Integer.BYTES);

        this.spotsF = arena.allocate(floatBytes, 64);
        this.strikesF = arena.allocate(floatBytes, 64);
        this.ratesF = arena.allocate(floatBytes, 64);
        this.volsF = arena.allocate(floatBytes, 64);
        this.timesF = arena.allocate(floatBytes, 64);
        this.dividendsF = arena.allocate(floatBytes, 64);
        this.isPutMask = arena.allocate(intBytes, 64);
        this.quantitiesF = arena.allocate(floatBytes, 64);
        this.multipliersF = arena.allocate(floatBytes, 64);

        this.pricesF = arena.allocate(floatBytes, 64);
        this.deltasF = arena.allocate(floatBytes, 64);
        this.gammasF = arena.allocate(floatBytes, 64);
        this.vegasF = arena.allocate(floatBytes, 64);
        this.thetasF = arena.allocate(floatBytes, 64);
        this.rhosF = arena.allocate(floatBytes, 64);

        this.totalBytes = 14L * floatBytes + intBytes;
        MemoryStatistics.recordAllocation(this.totalBytes);
    }

    public int size() { return size; }
    public long totalBytes() { return totalBytes; }

    public void loadFromArrays(
            float[] spots, float[] strikes, float[] rates,
            float[] vols, float[] times, float[] dividends,
            int[] isPut, float[] quantities, float[] multipliers) {
        MemorySegment.copy(spots, 0, spotsF, ValueLayout.JAVA_FLOAT, 0, size);
        MemorySegment.copy(strikes, 0, strikesF, ValueLayout.JAVA_FLOAT, 0, size);
        MemorySegment.copy(rates, 0, ratesF, ValueLayout.JAVA_FLOAT, 0, size);
        MemorySegment.copy(vols, 0, volsF, ValueLayout.JAVA_FLOAT, 0, size);
        MemorySegment.copy(times, 0, timesF, ValueLayout.JAVA_FLOAT, 0, size);
        MemorySegment.copy(dividends, 0, dividendsF, ValueLayout.JAVA_FLOAT, 0, size);
        MemorySegment.copy(isPut, 0, isPutMask, ValueLayout.JAVA_INT, 0, size);
        MemorySegment.copy(quantities, 0, quantitiesF, ValueLayout.JAVA_FLOAT, 0, size);
        MemorySegment.copy(multipliers, 0, multipliersF, ValueLayout.JAVA_FLOAT, 0, size);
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
