package com.panamamatrix.hpc.memory;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Tracks Panama off-heap MemorySegment allocations, releases, peak usage, and JVM heap/non-heap stats.
 * Distinguishes virtual memory reservation from OS physical resident set size (RSS).
 */
public final class MemoryStatistics {

    private static final AtomicLong ACTIVE_ALLOCATED_BYTES = new AtomicLong(0);
    private static final AtomicLong PEAK_ALLOCATED_BYTES = new AtomicLong(0);
    private static final AtomicLong TOTAL_ALLOCATED_BYTES = new AtomicLong(0);
    private static final AtomicLong TOTAL_RELEASED_BYTES = new AtomicLong(0);
    private static final AtomicInteger ACTIVE_ARENAS = new AtomicInteger(0);
    private static final AtomicLong ALLOCATION_COUNT = new AtomicLong(0);
    private static final AtomicLong RELEASE_COUNT = new AtomicLong(0);

    public record Snapshot(
            long activeOffHeapBytes,
            long peakOffHeapBytes,
            long totalAllocatedBytes,
            long totalReleasedBytes,
            int activeArenas,
            long allocationCount,
            long releaseCount,
            long jvmHeapUsedBytes,
            long jvmHeapMaxBytes,
            long jvmNonHeapUsedBytes,
            String note
    ) {}

    private MemoryStatistics() {}

    public static void recordAllocation(long bytes) {
        long active = ACTIVE_ALLOCATED_BYTES.addAndGet(bytes);
        TOTAL_ALLOCATED_BYTES.addAndGet(bytes);
        ACTIVE_ARENAS.incrementAndGet();
        ALLOCATION_COUNT.incrementAndGet();
        PEAK_ALLOCATED_BYTES.accumulateAndGet(active, Math::max);
    }

    public static void recordRelease(long bytes) {
        ACTIVE_ALLOCATED_BYTES.addAndGet(-bytes);
        TOTAL_RELEASED_BYTES.addAndGet(bytes);
        ACTIVE_ARENAS.decrementAndGet();
        RELEASE_COUNT.incrementAndGet();
    }

    public static Snapshot capture() {
        Runtime rt = Runtime.getRuntime();
        long heapUsed = rt.totalMemory() - rt.freeMemory();
        long heapMax = rt.maxMemory();
        MemoryUsage nonHeap = ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage();
        return new Snapshot(
                ACTIVE_ALLOCATED_BYTES.get(),
                PEAK_ALLOCATED_BYTES.get(),
                TOTAL_ALLOCATED_BYTES.get(),
                TOTAL_RELEASED_BYTES.get(),
                ACTIVE_ARENAS.get(),
                ALLOCATION_COUNT.get(),
                RELEASE_COUNT.get(),
                heapUsed,
                heapMax,
                nonHeap.getUsed(),
                "Arena.allocate() reserves virtual memory; OS physical RSS increases only as pages are touched/committed."
        );
    }

    public static void resetCountersForTest() {
        ACTIVE_ALLOCATED_BYTES.set(0);
        PEAK_ALLOCATED_BYTES.set(0);
        TOTAL_ALLOCATED_BYTES.set(0);
        TOTAL_RELEASED_BYTES.set(0);
        ACTIVE_ARENAS.set(0);
        ALLOCATION_COUNT.set(0);
        RELEASE_COUNT.set(0);
    }
}
