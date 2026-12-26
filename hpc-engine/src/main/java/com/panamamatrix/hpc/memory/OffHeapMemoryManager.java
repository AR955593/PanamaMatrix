package com.panamamatrix.hpc.memory;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * Project Panama Foreign Memory Manager using deterministic Arena lifetimes,
 * 64-byte SIMD alignment, 64-bit long byte offsets, and lifecycle tracking.
 */
public final class OffHeapMemoryManager implements AutoCloseable {

    public static final long SIZE_16_MB = 16L * 1024L * 1024L;
    public static final long SIZE_64_MB = 64L * 1024L * 1024L;
    public static final long SIZE_256_MB = 256L * 1024L * 1024L;
    public static final long SIZE_512_MB = 512L * 1024L * 1024L;
    public static final long SIZE_1_GB = 1024L * 1024L * 1024L;
    public static final long SIZE_2_GB = 2147483648L;
    public static final long SIMD_ALIGNMENT_BYTES = 64L;

    private final Arena arena;
    private final MemorySegment segment;
    private final long byteSize;
    private final boolean shared;
    private volatile boolean closed = false;

    private OffHeapMemoryManager(Arena arena, MemorySegment segment, long byteSize, boolean shared) {
        this.arena = arena;
        this.segment = segment;
        this.byteSize = byteSize;
        this.shared = shared;
        MemoryStatistics.recordAllocation(byteSize);
    }

    public static OffHeapMemoryManager allocateConfined(long byteSize) {
        return allocate(byteSize, false);
    }

    public static OffHeapMemoryManager allocateShared(long byteSize) {
        return allocate(byteSize, true);
    }

    private static OffHeapMemoryManager allocate(long byteSize, boolean shared) {
        if (byteSize <= 0L) {
            throw new IllegalArgumentException("Allocation byteSize must be > 0, got: " + byteSize);
        }
        Arena arena = shared ? Arena.ofShared() : Arena.ofConfined();
        try {
            MemorySegment seg = arena.allocate(byteSize, SIMD_ALIGNMENT_BYTES);
            return new OffHeapMemoryManager(arena, seg, byteSize, shared);
        } catch (OutOfMemoryError | IllegalArgumentException e) {
            arena.close();
            throw new IllegalStateException(
                    "Insufficient native memory to allocate " + byteSize + " bytes: " + e.getMessage(), e);
        }
    }

    public MemorySegment segment() {
        return segment;
    }

    public long byteSize() {
        return byteSize;
    }

    public boolean isShared() {
        return shared;
    }

    public boolean isAlive() {
        return !closed && segment.scope().isAlive();
    }

    public void setFloat(long index, float value) {
        long offset = Math.multiplyExact(index, (long) Float.BYTES);
        checkBounds(offset, Float.BYTES);
        segment.set(ValueLayout.JAVA_FLOAT, offset, value);
    }

    public float getFloat(long index) {
        long offset = Math.multiplyExact(index, (long) Float.BYTES);
        checkBounds(offset, Float.BYTES);
        return segment.get(ValueLayout.JAVA_FLOAT, offset);
    }

    public void setDouble(long index, double value) {
        long offset = Math.multiplyExact(index, (long) Double.BYTES);
        checkBounds(offset, Double.BYTES);
        segment.set(ValueLayout.JAVA_DOUBLE, offset, value);
    }

    public double getDouble(long index) {
        long offset = Math.multiplyExact(index, (long) Double.BYTES);
        checkBounds(offset, Double.BYTES);
        return segment.get(ValueLayout.JAVA_DOUBLE, offset);
    }

    /**
     * Touches pages across the segment (e.g. stride 4096 bytes) so OS commits physical pages.
     */
    public void touchPages(float fillValue) {
        long strideFloats = Math.max(1L, 4096L / Float.BYTES);
        long totalFloats = byteSize / Float.BYTES;
        for (long i = 0; i < totalFloats; i += strideFloats) {
            setFloat(i, fillValue);
        }
    }

    private void checkBounds(long offset, long elementBytes) {
        if (offset < 0L || offset + elementBytes > byteSize) {
            throw new IndexOutOfBoundsException(
                    "Offset " + offset + " + " + elementBytes + " exceeds allocated " + byteSize + " bytes.");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            arena.close();
            MemoryStatistics.recordRelease(byteSize);
        }
    }
}
