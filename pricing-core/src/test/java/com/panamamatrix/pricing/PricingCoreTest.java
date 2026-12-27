package com.panamamatrix.pricing;

import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.GreeksEngine;
import com.panamamatrix.pricing.engine.MonteCarloEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class PricingCoreTest {

    private final BlackScholesEngine bsEngine = new BlackScholesEngine();
    private final GreeksEngine greeksEngine = new GreeksEngine();
    private final MonteCarloEngine mcEngine = new MonteCarloEngine();

    @Test
    void blackScholesReferenceValues() {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);
        BlackScholesResult result = bsEngine.price(input);

        assertEquals(10.45058357, result.getCallPrice(), 1e-5);
        assertEquals(5.57352602, result.getPutPrice(), 1e-5);
        assertTrue(result.getPutCallParityResidual() < 1e-12);
    }

    @Test
    void putCallParityWithDividendYield() {
        OptionInput input = new OptionInput(120.0, 110.0, 0.04, 0.25, 0.75, 0.02);
        BlackScholesResult result = bsEngine.price(input);

        double lhs = result.getCallPrice() - result.getPutPrice();
        double rhs = 120.0 * Math.exp(-0.02 * 0.75) - 110.0 * Math.exp(-0.04 * 0.75);
        assertEquals(rhs, lhs, 1e-10);
        assertTrue(result.getPutCallParityResidual() < 1e-10);
    }

    @Test
    void greeksAccuracyAndScalingConventions() {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);
        GreeksResult call = greeksEngine.calculate(input, OptionType.CALL);
        GreeksResult put = greeksEngine.calculate(input, OptionType.PUT);

        // Reference analytical values for S=100, K=100, r=0.05, sigma=0.20, T=1.0
        assertEquals(0.63683065, call.getDelta(), 1e-5);
        assertEquals(-0.36316935, put.getDelta(), 1e-5);
        assertEquals(0.01876202, call.getGamma(), 1e-5);
        assertEquals(call.getGamma(), put.getGamma(), 1e-12);

        assertEquals(-6.41402755, call.getThetaAnnual(), 1e-4);
        assertEquals(call.getThetaAnnual() / 365.0, call.getThetaDaily(), 1e-10);

        assertEquals(37.52403469, call.getVegaPerUnit(), 1e-4);
        assertEquals(0.37524035, call.getVegaPerPercent(), 1e-5);
        assertEquals(call.getVegaPerUnit(), put.getVegaPerUnit(), 1e-12);

        assertEquals(53.23248155, call.getRhoPerUnit(), 1e-4);
        assertEquals(0.53232482, call.getRhoPerPercent(), 1e-5);
        assertEquals(-41.89046090, put.getRhoPerUnit(), 1e-4);
    }

    @Test
    void monteCarloConvergenceAndSeedReproducibility() {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);
        double analyticalCall = bsEngine.price(input).getCallPrice();

        MonteCarloResult run1 = mcEngine.simulate(input, OptionType.CALL, 100_000, 42L);
        MonteCarloResult run2 = mcEngine.simulate(input, OptionType.CALL, 100_000, 42L);

        assertEquals(run1.getEstimatedPrice(), run2.getEstimatedPrice(), 1e-12);
        assertEquals(run1.getStandardError(), run2.getStandardError(), 1e-12);
        assertEquals(100_000, run1.getCompletedPaths());
        assertFalse(run1.isCancelled());
        assertFalse(run1.getConvergenceHistory().isEmpty());

        // Within 3.5 standard errors of analytical Black-Scholes price
        assertTrue(Math.abs(run1.getEstimatedPrice() - analyticalCall) < 3.5 * run1.getStandardError());
    }

    @Test
    void monteCarloCancellationStopsEarly() {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);
        AtomicBoolean cancelFlag = new AtomicBoolean(false);

        MonteCarloResult result = mcEngine.simulate(
                input,
                OptionType.PUT,
                200_000,
                99L,
                cancelFlag,
                (completed, total, estimate) -> {
                    if (completed >= 10_000) {
                        cancelFlag.set(true);
                    }
                }
        );

        assertTrue(result.isCancelled());
        assertTrue(result.getCompletedPaths() < 200_000);
        assertTrue(result.getCompletedPaths() >= 10_000);
    }

    @Test
    void invalidInputsThrowIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> bsEngine.price(null));
        assertThrows(IllegalArgumentException.class, () ->
                bsEngine.price(new OptionInput(0.0, 100.0, 0.05, 0.20, 1.0)));
        assertThrows(IllegalArgumentException.class, () ->
                bsEngine.price(new OptionInput(100.0, -50.0, 0.05, 0.20, 1.0)));
        assertThrows(IllegalArgumentException.class, () ->
                bsEngine.price(new OptionInput(100.0, 100.0, 0.05, 0.0, 1.0)));
        assertThrows(IllegalArgumentException.class, () ->
                bsEngine.price(new OptionInput(100.0, 100.0, 0.05, 0.20, Double.NaN)));
        assertThrows(IllegalArgumentException.class, () ->
                bsEngine.price(new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, -0.01)));
        assertThrows(IllegalArgumentException.class, () ->
                mcEngine.simulate(new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0), OptionType.CALL, 0, 1L));
    }

    @Test
    void blackScholesNoArbitrageBoundsAcrossMoneyness() {
        double[] spots = {60.0, 100.0, 150.0};
        for (double s : spots) {
            OptionInput input = new OptionInput(s, 100.0, 0.05, 0.25, 0.5, 0.01);
            BlackScholesResult result = bsEngine.price(input);

            double discountedSpot = s * Math.exp(-0.01 * 0.5);
            double discountedStrike = 100.0 * Math.exp(-0.05 * 0.5);
            double callLowerBound = Math.max(0.0, discountedSpot - discountedStrike);
            double putLowerBound = Math.max(0.0, discountedStrike - discountedSpot);

            assertTrue(result.getCallPrice() >= callLowerBound - 1e-12);
            assertTrue(result.getCallPrice() <= discountedSpot + 1e-12);
            assertTrue(result.getPutPrice() >= putLowerBound - 1e-12);
            assertTrue(result.getPutPrice() <= discountedStrike + 1e-12);
        }
    }

    @Test
    void monteCarloPutConvergenceMatchesAnalytical() {
        OptionInput input = new OptionInput(95.0, 105.0, 0.03, 0.22, 1.0, 0.01);
        double analyticalPut = bsEngine.price(input).getPutPrice();

        MonteCarloResult putMc = mcEngine.simulate(input, OptionType.PUT, 100_000, 123L);
        assertEquals(100_000, putMc.getCompletedPaths());
        assertFalse(putMc.isCancelled());
        assertTrue(Math.abs(putMc.getEstimatedPrice() - analyticalPut) < 3.5 * putMc.getStandardError());
    }
}
