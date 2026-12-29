package com.panamamatrix.hpc;

import com.panamamatrix.hpc.memory.OffHeapPortfolio;
import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.PortfolioGenerator;
import com.panamamatrix.hpc.scalar.PortfolioRiskSummary;
import com.panamamatrix.hpc.scalar.ScalarPortfolioEngine;
import com.panamamatrix.hpc.simd.VectorBlackScholesEngine;
import com.panamamatrix.hpc.simd.VectorCapabilities;
import com.panamamatrix.hpc.simd.VectorGreeksEngine;
import com.panamamatrix.hpc.simd.VectorMonteCarloEngine;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;
import org.junit.jupiter.api.Test;

import java.lang.foreign.ValueLayout;

import static org.junit.jupiter.api.Assertions.*;

class SimdAndPortfolioTest {

    @Test
    void vectorCapabilitiesReportSpecies256() {
        var cap = VectorCapabilities.inspect();
        assertEquals(8, cap.float256Lanes());
        assertEquals(256, cap.float256BitSize());
    }

    @Test
    void scalarVsVectorHeapAndOffHeapWithNonMultipleTail() {
        int n = 1003; // non-multiple of 8 to test tail handling
        PortfolioDataset ds = PortfolioGenerator.generate(n, 123L);
        float[] scalarPrices = new float[n];
        float[] vectorPrices = new float[n];
        double[] doublePrices = new double[n];

        ScalarPortfolioEngine.priceHeapFloat(ds, scalarPrices);
        VectorBlackScholesEngine.priceHeapFloat256(ds, vectorPrices);
        ScalarPortfolioEngine.priceHeapDouble(ds, doublePrices);

        for (int i = 0; i < n; i++) {
            assertEquals(scalarPrices[i], vectorPrices[i], 1e-4f, "Mismatch at index " + i);
            double tol = Math.max(1e-2, Math.abs(doublePrices[i]) * 5e-4);
            assertEquals(doublePrices[i], vectorPrices[i], tol, "Double vs Float256 mismatch at " + i);
        }

        try (OffHeapPortfolio offHeap = new OffHeapPortfolio(n, false)) {
            offHeap.loadFromArrays(ds.spotsF, ds.strikesF, ds.ratesF, ds.volsF, ds.timesF,
                    ds.dividendsF, ds.isPut, ds.quantitiesF, ds.multipliersF);
            VectorBlackScholesEngine.priceOffHeapFloat256(offHeap);

            for (int i = 0; i < n; i++) {
                float offPrice = offHeap.pricesF.get(ValueLayout.JAVA_FLOAT, (long) i * Float.BYTES);
                assertEquals(vectorPrices[i], offPrice, 1e-4f);
            }
        }
    }

    @Test
    void hundredThousandDerivativePortfolioGreeksMatchScalar() {
        int n = 100_000;
        PortfolioDataset ds = PortfolioGenerator.generate(n, 42L);
        float[] pS = new float[n], dS = new float[n], gS = new float[n], vS = new float[n], tS = new float[n], rS = new float[n];
        float[] pV = new float[n], dV = new float[n], gV = new float[n], vV = new float[n], tV = new float[n], rV = new float[n];

        PortfolioRiskSummary scalarSum = ScalarPortfolioEngine.calculateGreeksHeapFloat(ds, pS, dS, gS, vS, tS, rS);
        PortfolioRiskSummary vectorSum = VectorGreeksEngine.calculateGreeksHeap256(ds, pV, dV, gV, vV, tV, rV);

        assertEquals(scalarSum.totalMarketValue(), vectorSum.totalMarketValue(), Math.abs(scalarSum.totalMarketValue()) * 1e-3);
        assertEquals(scalarSum.totalDelta(), vectorSum.totalDelta(), Math.abs(scalarSum.totalDelta()) * 1e-3 + 1.0);
        assertEquals(scalarSum.totalGamma(), vectorSum.totalGamma(), Math.abs(scalarSum.totalGamma()) * 1e-3 + 1.0);
        assertEquals(scalarSum.totalVegaPerPercent(), vectorSum.totalVegaPerPercent(), Math.abs(scalarSum.totalVegaPerPercent()) * 1e-3 + 1.0);
    }

    @Test
    void vectorMonteCarloConvergesToBlackScholes() {
        float[] normals = VectorMonteCarloEngine.generateNormals(100_000, 42L);
        double mcCall = VectorMonteCarloEngine.simulateWithNormals(
                100f, 100f, 0.05f, 0.20f, 1.0f, 0.0f, OptionType.CALL, normals);
        double bsCall = new BlackScholesEngine().price(new OptionInput(100, 100, 0.05, 0.20, 1.0, 0.0)).getCallPrice();
        assertEquals(bsCall, mcCall, 0.20);
    }

    @Test
    void edgeCasesDoNotSilentlyReturnZeroForInvalidInputs() {
        assertTrue(Float.isNaN(ScalarPortfolioEngine.priceSingleFloat(-10f, 100f, 0.05f, 0.2f, 1f, 0f, 0)));
        assertTrue(Float.isNaN(ScalarPortfolioEngine.priceSingleFloat(Float.NaN, 100f, 0.05f, 0.2f, 1f, 0f, 0)));
        // Expired ITM call -> intrinsic value
        assertEquals(15.0f, ScalarPortfolioEngine.priceSingleFloat(115f, 100f, 0.05f, 0.2f, 0f, 0f, 0), 1e-5f);
        // Zero volatility ITM call
        float zeroVol = ScalarPortfolioEngine.priceSingleFloat(110f, 100f, 0.05f, 0.0f, 1f, 0f, 0);
        assertTrue(zeroVol > 10.0f);
        // Expired ITM put -> intrinsic value, expired OTM call/put -> 0
        assertEquals(12.0f, ScalarPortfolioEngine.priceSingleFloat(88f, 100f, 0.05f, 0.2f, 0f, 0f, 1), 1e-5f);
        assertEquals(0.0f, ScalarPortfolioEngine.priceSingleFloat(88f, 100f, 0.05f, 0.2f, 0f, 0f, 0), 1e-5f);
        assertEquals(0.0f, ScalarPortfolioEngine.priceSingleFloat(115f, 100f, 0.05f, 0.2f, 0f, 0f, 1), 1e-5f);
    }

    @Test
    void vectorMonteCarloPutConvergesToBlackScholes() {
        float[] normals = VectorMonteCarloEngine.generateNormals(100_000, 77L);
        double mcPut = VectorMonteCarloEngine.simulateWithNormals(
                100f, 100f, 0.05f, 0.20f, 1.0f, 0.0f, OptionType.PUT, normals);
        double bsPut = new BlackScholesEngine().price(new OptionInput(100, 100, 0.05, 0.20, 1.0, 0.0)).getPutPrice();
        assertEquals(bsPut, mcPut, 0.20);
    }
}
