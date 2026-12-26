package com.panamamatrix.hpc;

import com.panamamatrix.hpc.memory.FinancialMatrix;
import com.panamamatrix.hpc.memory.MemoryStatistics;
import com.panamamatrix.hpc.memory.OffHeapMemoryManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.junit.jupiter.api.Assertions.*;

class MemoryLifecycleTest {

    @Test
    void confinedArenaLifecycleBoundsAndUseAfterClose() {
        MemoryStatistics.Snapshot before = MemoryStatistics.capture();

        OffHeapMemoryManager mgr = OffHeapMemoryManager.allocateConfined(OffHeapMemoryManager.SIZE_16_MB);
        assertTrue(mgr.isAlive());
        assertEquals(OffHeapMemoryManager.SIZE_16_MB, mgr.byteSize());

        mgr.setFloat(0, 123.45f);
        mgr.setFloat(1024, 999.5f);
        assertEquals(123.45f, mgr.getFloat(0), 1e-6f);
        assertEquals(999.5f, mgr.getFloat(1024), 1e-6f);

        assertThrows(IndexOutOfBoundsException.class, () -> mgr.getFloat(-1));
        assertThrows(IndexOutOfBoundsException.class,
                () -> mgr.getFloat(OffHeapMemoryManager.SIZE_16_MB / Float.BYTES));

        MemoryStatistics.Snapshot during = MemoryStatistics.capture();
        assertTrue(during.activeOffHeapBytes() >= before.activeOffHeapBytes() + OffHeapMemoryManager.SIZE_16_MB);

        mgr.close();
        assertFalse(mgr.isAlive());
        assertThrows(IllegalStateException.class, () -> mgr.getFloat(0));
    }

    @Test
    void repeatedAllocationAndReleaseCyclesDoNotLeakTrackedMemory() {
        long baselineActive = MemoryStatistics.capture().activeOffHeapBytes();
        for (int i = 0; i < 10; i++) {
            try (OffHeapMemoryManager mgr = OffHeapMemoryManager.allocateConfined(OffHeapMemoryManager.SIZE_16_MB)) {
                mgr.setFloat(0, i * 1.5f);
                assertEquals(i * 1.5f, mgr.getFloat(0), 1e-6f);
            }
        }
        assertEquals(baselineActive, MemoryStatistics.capture().activeOffHeapBytes());
    }

    @Test
    void financialMatrixAndSharedArenaWork() {
        try (FinancialMatrix matrix = new FinancialMatrix(100, 10, true)) {
            matrix.set(42, 7, 3.14159);
            assertEquals(3.14159, matrix.get(42, 7), 1e-9);
            assertThrows(IndexOutOfBoundsException.class, () -> matrix.get(100, 0));
        }
    }

    @Test
    @EnabledIfSystemProperty(named = "panama.run2gTest", matches = "true")
    void twoGigabyteAllocationDemonstration() {
        try (OffHeapMemoryManager mgr = OffHeapMemoryManager.allocateConfined(OffHeapMemoryManager.SIZE_2_GB)) {
            assertEquals(2147483648L, mgr.byteSize());
            long lastFloatIdx = (OffHeapMemoryManager.SIZE_2_GB / Float.BYTES) - 1L;
            mgr.setFloat(0, 42.25f);
            mgr.setFloat(lastFloatIdx, 88.75f);
            assertEquals(42.25f, mgr.getFloat(0), 1e-6f);
            assertEquals(88.75f, mgr.getFloat(lastFloatIdx), 1e-6f);
        }
    }
}
