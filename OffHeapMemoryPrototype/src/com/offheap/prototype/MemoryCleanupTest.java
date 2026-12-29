
package com.offheap.prototype;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

public class MemoryCleanupTest {

    public static void main(String[] args) {

        System.out.println("MEMORY CLEANUP TESTING");

        // Test 1: Repeated allocation and cleanup
        for (int i = 1; i <= 5; i++) {

            try (Arena arena = Arena.ofConfined()) {

                MemorySegment segment =
                        arena.allocate(5L * Integer.BYTES);

                segment.setAtIndex(ValueLayout.JAVA_INT, 0, i * 100);

                int value = segment.getAtIndex(
                        ValueLayout.JAVA_INT, 0);

                System.out.println("Test " + i
                        + ": Value = " + value
                        + ", Memory alive = "
                        + segment.scope().isAlive());
            }
        }

        // Test 2: Verify cleanup
        MemorySegment segment;

        try (Arena arena = Arena.ofConfined()) {
            segment = arena.allocate(Integer.BYTES);

            System.out.println("\nBefore cleanup: "
                    + segment.scope().isAlive());
        }

        System.out.println("After cleanup: "
                + segment.scope().isAlive());

        // Test 3: Try accessing released memory
        try {
            segment.get(ValueLayout.JAVA_INT, 0);
            System.out.println("Unexpected memory access!");

        } catch (IllegalStateException e) {
            System.out.println("Test passed: Access prevented!");
        }

        System.out.println("\nAll cleanup tests completed.");
    }
}
