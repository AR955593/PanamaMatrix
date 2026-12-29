package com.panamamatrix.hpc;

import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.PortfolioGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying structural and financial validation invariants on
 * {@link PortfolioDataset} and {@link PortfolioGenerator}.
 */
class PortfolioValidationTest {

    @Test
    void generatedPortfoliosPassValidation() {
        assertDoesNotThrow(() -> PortfolioGenerator.generate(1, 1L).validate());
        assertDoesNotThrow(() -> PortfolioGenerator.generate(1003, 42L).validate());
        assertDoesNotThrow(() -> PortfolioGenerator.generate(10_000, 99L).validate());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -100})
    void nonPositivePortfolioSizeIsRejected(int badSize) {
        assertThrows(IllegalArgumentException.class, () -> new PortfolioDataset(badSize, 1L));
        assertThrows(IllegalArgumentException.class, () -> PortfolioGenerator.generate(badSize, 1L));
    }

    @ParameterizedTest
    @ValueSource(floats = {0.0f, -0.0f, -15.5f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY})
    void invalidSpotPriceInFloatArrayThrowsWithIndex(float badSpot) {
        PortfolioDataset ds = PortfolioGenerator.generate(5, 7L);
        ds.spotsF[3] = badSpot;

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, ds::validate);
        assertTrue(ex.getMessage().contains("spotsF[3]"));
    }

    @ParameterizedTest
    @ValueSource(floats = {0.0f, -0.1f, Float.NaN, Float.POSITIVE_INFINITY})
    void invalidVolatilityAndTimeAreRejected(float badValue) {
        PortfolioDataset dsVol = PortfolioGenerator.generate(4, 11L);
        dsVol.volsF[2] = badValue;
        assertTrue(assertThrows(IllegalArgumentException.class, dsVol::validate)
                .getMessage().contains("volsF[2]"));

        PortfolioDataset dsTime = PortfolioGenerator.generate(4, 11L);
        dsTime.timesF[1] = badValue;
        assertTrue(assertThrows(IllegalArgumentException.class, dsTime::validate)
                .getMessage().contains("timesF[1]"));
    }

    @Test
    void negativeRateAllowedButNonFiniteRateRejected() {
        PortfolioDataset ds = PortfolioGenerator.generate(4, 12L);
        ds.ratesF[0] = -0.02f;
        ds.ratesD[0] = -0.02;
        assertDoesNotThrow(ds::validate);

        ds.ratesD[2] = Double.NaN;
        assertTrue(assertThrows(IllegalArgumentException.class, ds::validate)
                .getMessage().contains("ratesD[2]"));
    }

    @Test
    void negativeDividendYieldIsRejected() {
        PortfolioDataset ds = PortfolioGenerator.generate(3, 5L);
        ds.dividendsF[1] = -0.001f;
        assertTrue(assertThrows(IllegalArgumentException.class, ds::validate)
                .getMessage().contains("dividendsF[1]"));

        PortfolioDataset dsD = PortfolioGenerator.generate(3, 5L);
        dsD.dividendsD[2] = -0.05;
        assertTrue(assertThrows(IllegalArgumentException.class, dsD::validate)
                .getMessage().contains("dividendsD[2]"));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 2, 99})
    void invalidIsPutFlagIsRejected(int badFlag) {
        PortfolioDataset ds = PortfolioGenerator.generate(3, 9L);
        ds.isPut[1] = badFlag;
        assertTrue(assertThrows(IllegalArgumentException.class, ds::validate)
                .getMessage().contains("isPut[1]"));
    }

    @Test
    void nonFiniteQuantitiesAndMultipliersAreRejected() {
        PortfolioDataset dsQty = PortfolioGenerator.generate(3, 21L);
        dsQty.quantitiesF[0] = Float.POSITIVE_INFINITY;
        assertTrue(assertThrows(IllegalArgumentException.class, dsQty::validate)
                .getMessage().contains("quantitiesF[0]"));

        PortfolioDataset dsMult = PortfolioGenerator.generate(3, 21L);
        dsMult.multipliersD[2] = Double.NEGATIVE_INFINITY;
        assertTrue(assertThrows(IllegalArgumentException.class, dsMult::validate)
                .getMessage().contains("multipliersD[2]"));
    }
}
