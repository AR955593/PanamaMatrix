
package com.offheap.prototype;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

public class MemoryPerformanceBenchmark {

    private static final int SIZE = 100_000;
    private static final int WARMUP = 5;
    private static final int ROUNDS = 10;

    // Prevent the results from being ignored.
    private static volatile long result;

    public static void main(String[] args) {

        long heapTotal = 0;
        long offHeapTotal = 0;

        System.out.println("HEAP vs OFF-HEAP BENCHMARK");
        System.out.println("Number of integers: " + SIZE);

        // Warm-up both implementations
        for (int i = 0; i < WARMUP; i++) {
            testHeap();
            testOffHeap();
        }

        // Perform measured tests
        for (int i = 0; i < ROUNDS; i++) {

            heapTotal += testHeap();
            offHeapTotal += testOffHeap();
        }

        double heapAverage =
                heapTotal / (double) ROUNDS / 1_000_000;

        double offHeapAverage =
                offHeapTotal / (double) ROUNDS / 1_000_000;

        System.out.println("\nAVERAGE RESULTS");
        System.out.printf("Heap time: %.3f ms%n", heapAverage);
        System.out.printf("Off-Heap time: %.3f ms%n", offHeapAverage);

        System.out.println("\nFinal checksum: " + result);
        System.out.println("Benchmark completed!");
    }

    // Heap memory test
    private static long testHeap() {

        long start = System.nanoTime();

        int[] data = new int[SIZE];

        for (int i = 0; i < SIZE; i++) {
            data[i] = i;
        }

        long sum = 0;

        for (int i = 0; i < SIZE; i++) {
            sum += data[i];
        }

        long end = System.nanoTime();

        result = sum;

        return end - start;
    }

    // Off-Heap memory test
    private static long testOffHeap() {

        long start = System.nanoTime();

        long sum = 0;

        try (Arena arena = Arena.ofConfined()) {

            MemorySegment segment =
                    arena.allocate((long) SIZE * Integer.BYTES);

            for (int i = 0; i < SIZE; i++) {
                segment.setAtIndex(
                        ValueLayout.JAVA_INT, i, i);
            }

            for (int i = 0; i < SIZE; i++) {
                sum += segment.getAtIndex(
                        ValueLayout.JAVA_INT, i);
            }
        }

        long end = System.nanoTime();

        result = sum;

        return end - start;
    }
}
