package com.panamamatrix.nativeinterop;

import com.panamamatrix.hpc.memory.OffHeapPortfolio;
import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.PortfolioGenerator;
import com.panamamatrix.hpc.scalar.ScalarPortfolioEngine;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import static org.junit.jupiter.api.Assertions.*;

class NativeInteropTest {

    @Test
    void nativeStatusIsReportedWithoutCrash() {
        var status = NativeMathLibrary.status();
        assertNotNull(status);
        assertNotNull(status.reason());
    }

    @Test
    void nativeMathMatchesJavaReferenceWhenLibraryPresent() {
        Assumptions.assumeTrue(NativeMathLibrary.isAvailable(),
                "Skipping native execution test: " + NativeMathLibrary.status().reason());

        try (Arena arena = Arena.ofConfined()) {
            int n = 1024;
            MemorySegment a = arena.allocate((long) n * Float.BYTES, 64);
            MemorySegment b = arena.allocate((long) n * Float.BYTES, 64);
            MemorySegment out = arena.allocate((long) n * Float.BYTES, 64);

            double expectedSum = 0.0;
            double expectedDot = 0.0;
            for (int i = 0; i < n; i++) {
                float av = i * 0.5f;
                float bv = 2.0f;
                a.setAtIndex(ValueLayout.JAVA_FLOAT, i, av);
                b.setAtIndex(ValueLayout.JAVA_FLOAT, i, bv);
                expectedSum += av;
                expectedDot += av * bv;
            }

            NativeMathLibrary.vecMul(a, b, out, n);
            assertEquals(expectedSum, NativeMathLibrary.vecSum(a, n), 1e-3);
            assertEquals(expectedDot, NativeMathLibrary.dotProduct(a, b, n), 1e-3);
            assertEquals(expectedDot, NativeMathLibrary.vecSum(out, n), 1e-3);
        }

        // Native Black-Scholes vs Scalar Java
        int size = 500;
        PortfolioDataset ds = PortfolioGenerator.generate(size, 99L);
        float[] javaPrices = new float[size];
        ScalarPortfolioEngine.priceHeapFloat(ds, javaPrices);

        try (OffHeapPortfolio p = new OffHeapPortfolio(size, false)) {
            p.loadFromArrays(ds.spotsF, ds.strikesF, ds.ratesF, ds.volsF, ds.timesF,
                    ds.dividendsF, ds.isPut, ds.quantitiesF, ds.multipliersF);
            NativeMathLibrary.blackScholesBatch(
                    p.spotsF, p.strikesF, p.ratesF, p.volsF, p.timesF, p.dividendsF,
                    p.isPutMask, p.pricesF, size);

            for (int i = 0; i < size; i++) {
                assertEquals(javaPrices[i], p.pricesF.getAtIndex(ValueLayout.JAVA_FLOAT, i), 1e-3f);
            }
        }
    }
}
