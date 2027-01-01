package com.panamamatrix.pricing;

import com.panamamatrix.pricing.math.NormalDistribution;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link NormalDistribution} PDF, CDF, and erfc accuracy and edge cases.
 */
class NormalDistributionTest {

    @Test
    void pdfMatchesKnownValuesAndIsSymmetric() {
        assertEquals(1.0 / Math.sqrt(2.0 * Math.PI), NormalDistribution.pdf(0.0), 1e-15);
        assertEquals(0.24197072451914337, NormalDistribution.pdf(1.0), 1e-15);
        assertEquals(NormalDistribution.pdf(1.75), NormalDistribution.pdf(-1.75), 1e-15);
        assertEquals(0.0, NormalDistribution.pdf(40.0), 1e-300);
    }

    @Test
    void cdfMatchesReferenceValuesAndSymmetry() {
        assertEquals(0.5, NormalDistribution.cdf(0.0), 1e-15);
        assertEquals(0.8413447460685429, NormalDistribution.cdf(1.0), 1e-14);
        assertEquals(0.9772498680518208, NormalDistribution.cdf(2.0), 1e-14);
        assertEquals(0.9986501019683699, NormalDistribution.cdf(3.0), 1e-14);

        double[] xs = {0.1, 0.45, 1.2, 2.5, 5.0, 6.5};
        for (double x : xs) {
            assertEquals(1.0, NormalDistribution.cdf(x) + NormalDistribution.cdf(-x), 1e-14);
        }
    }

    @Test
    void cdfHandlesNaNAndExtremeTails() {
        assertTrue(Double.isNaN(NormalDistribution.cdf(Double.NaN)));
        assertEquals(0.0, NormalDistribution.cdf(-39.0), 0.0);
        assertEquals(1.0, NormalDistribution.cdf(39.0), 0.0);
        assertEquals(0.0, NormalDistribution.cdf(Double.NEGATIVE_INFINITY), 0.0);
        assertEquals(1.0, NormalDistribution.cdf(Double.POSITIVE_INFINITY), 0.0);
    }

    @Test
    void cdfIsMonotonicallyNonDecreasing() {
        double prev = NormalDistribution.cdf(-10.0);
        for (double x = -9.5; x <= 10.0; x += 0.5) {
            double curr = NormalDistribution.cdf(x);
            assertTrue(curr >= prev, "CDF decreased at x=" + x);
            prev = curr;
        }
    }

    @Test
    void erfcCoversAllApproximationBranches() {
        assertEquals(1.0, NormalDistribution.erfc(0.0), 1e-15);
        assertEquals(0.15729920705028513, NormalDistribution.erfc(1.0), 1e-14);
        assertEquals(2.0 - NormalDistribution.erfc(0.3), NormalDistribution.erfc(-0.3), 1e-14);
        assertEquals(2.0 - NormalDistribution.erfc(2.0), NormalDistribution.erfc(-2.0), 1e-14);
        assertTrue(NormalDistribution.erfc(4.5) > 0.0 && NormalDistribution.erfc(4.5) < 1e-9);
    }
}
