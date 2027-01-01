package com.panamamatrix.hpc;

import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.PortfolioGenerator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PortfolioGenerator} verifying deterministic seeding,
 * parameter bounds, float/double synchronization, and validated generation.
 */
class PortfolioGeneratorTest {

    @Test
    void generateValidatedReturnsValidPortfolioWithExpectedRanges() {
        PortfolioDataset ds = PortfolioGenerator.generateValidated(500, 1234L);
        assertEquals(500, ds.size);
        assertEquals(1234L, ds.seed);

        for (int i = 0; i < ds.size; i++) {
            float s = ds.spotsF[i];
            float k = ds.strikesF[i];
            assertTrue(s >= 50.0f && s <= 200.0f);
            assertTrue(k >= s * 0.75f - 1e-4f && k <= s * 1.25f + 1e-4f);
            assertTrue(ds.ratesF[i] >= 0.01f && ds.ratesF[i] <= 0.08f);
            assertTrue(ds.volsF[i] >= 0.10f && ds.volsF[i] <= 0.55f);
            assertTrue(ds.timesF[i] >= 0.10f && ds.timesF[i] <= 3.0f);
            assertTrue(ds.dividendsF[i] >= 0.0f && ds.dividendsF[i] <= 0.03f);
            assertTrue(ds.isPut[i] == 0 || ds.isPut[i] == 1);
            assertEquals(100.0f, ds.multipliersF[i], 0.0f);
            assertTrue(ds.quantitiesF[i] != 0.0f && Math.abs(ds.quantitiesF[i]) <= 20.0f);

            // Float32 and Float64 columns stay identical
            assertEquals(ds.spotsF[i], ds.spotsD[i], 0.0);
            assertEquals(ds.strikesF[i], ds.strikesD[i], 0.0);
            assertEquals(ds.ratesF[i], ds.ratesD[i], 0.0);
            assertEquals(ds.volsF[i], ds.volsD[i], 0.0);
            assertEquals(ds.timesF[i], ds.timesD[i], 0.0);
            assertEquals(ds.dividendsF[i], ds.dividendsD[i], 0.0);
            assertEquals(ds.quantitiesF[i], ds.quantitiesD[i], 0.0);
            assertEquals(ds.multipliersF[i], ds.multipliersD[i], 0.0);
        }
    }

    @Test
    void sameSeedProducesIdenticalPortfoliosAndDifferentSeedDiffers() {
        PortfolioDataset a = PortfolioGenerator.generate(64, 77L);
        PortfolioDataset b = PortfolioGenerator.generate(64, 77L);
        PortfolioDataset c = PortfolioGenerator.generate(64, 78L);

        assertArrayEquals(a.spotsF, b.spotsF);
        assertArrayEquals(a.strikesF, b.strikesF);
        assertArrayEquals(a.isPut, b.isPut);
        assertNotEquals(a.spotsF[0], c.spotsF[0]);
    }

    @Test
    void generateValidatedRejectsNonPositiveSize() {
        assertThrows(IllegalArgumentException.class, () -> PortfolioGenerator.generateValidated(0, 1L));
        assertThrows(IllegalArgumentException.class, () -> PortfolioGenerator.generateValidated(-10, 1L));
    }
}
