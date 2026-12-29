
package com.offheap.prototype;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

public class OffHeapDemo {

    public static void main(String[] args) {

        MemorySegment segment;

        System.out.println("OFF-HEAP MEMORY PROTOTYPE");

        try (Arena arena = Arena.ofConfined()) {

            // 1. Allocate off-heap memory
            segment = arena.allocate(5L * Integer.BYTES);

            System.out.println("Memory allocated successfully!");

            // 2. Write data
            for (int i = 0; i < 5; i++) {
                segment.set(
                    ValueLayout.JAVA_INT,
                    (long) i * Integer.BYTES,
                    (i + 1) * 10
                );
            }

            System.out.println("Data written successfully!");

            // 3. Read data
            System.out.println("\nReading stored data:");

            for (int i = 0; i < 5; i++) {
                int value = segment.get(
                    ValueLayout.JAVA_INT,
                    (long) i * Integer.BYTES
                );

                System.out.println("Value " + (i + 1) + ": " + value);
            }
        }

        // 4. Verify cleanup
        System.out.println("\nMemory cleanup completed!");

        try {
            segment.get(ValueLayout.JAVA_INT, 0);

        } catch (IllegalStateException e) {
            System.out.println("Access after cleanup prevented!");
        }
    }
}
