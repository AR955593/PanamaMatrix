package com.panamamatrix.pricing;

import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.MonteCarloEngine;
import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Scenario and edge-case tests for {@link MonteCarloEngine}.
 */
class MonteCarloScenarioTest {

    private final BlackScholesEngine bsEngine = new BlackScholesEngine();
    private final MonteCarloEngine mcEngine = new MonteCarloEngine();

    @Test
    void confidenceIntervalMatchesStandardErrorFormula() {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);
        MonteCarloResult res = mcEngine.simulate(input, OptionType.PUT, 40_000, 123L);

        double expectedMargin = 1.959963984540054 * res.getStandardError();
        assertEquals(res.getEstimatedPrice() - expectedMargin, res.getConfidenceIntervalLow(), 1e-12);
        assertEquals(res.getEstimatedPrice() + expectedMargin, res.getConfidenceIntervalHigh(), 1e-12);
        assertTrue(res.getStandardError() > 0.0);
        assertEquals(40_000, res.getCompletedPaths());
        assertFalse(res.isCancelled());
    }

    @Test
    void singlePathProducesZeroStandardErrorAndOneCheckpoint() {
        OptionInput input = new OptionInput(105.0, 100.0, 0.04, 0.25, 0.5, 0.0);
        MonteCarloResult res = mcEngine.simulate(input, OptionType.CALL, 1, 9L);

        assertEquals(1, res.getCompletedPaths());
        assertEquals(0.0, res.getStandardError(), 0.0);
        assertEquals(res.getEstimatedPrice(), res.getConfidenceIntervalLow(), 0.0);
        assertEquals(res.getEstimatedPrice(), res.getConfidenceIntervalHigh(), 0.0);
        assertEquals(1, res.getConvergenceHistory().size());
    }

    @Test
    void preCancelledFlagStopsImmediatelyWithZeroPaths() {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);
        AtomicBoolean cancelled = new AtomicBoolean(true);

        MonteCarloResult res = mcEngine.simulate(input, OptionType.CALL, 50_000, 42L, cancelled, null);

        assertTrue(res.isCancelled());
        assertEquals(0, res.getCompletedPaths());
        assertEquals(0.0, res.getEstimatedPrice(), 0.0);
        assertEquals(0.0, res.getStandardError(), 0.0);
        assertTrue(res.getConvergenceHistory().isEmpty());
    }

    @Test
    void dividendAdjustedPutConvergesNearBlackScholes() {
        OptionInput input = new OptionInput(115.0, 110.0, 0.04, 0.25, 0.75, 0.02);
        double analyticalPut = bsEngine.price(input).getPutPrice();

        MonteCarloResult res = mcEngine.simulate(input, OptionType.PUT, 100_000, 2027L);
        assertTrue(Math.abs(res.getEstimatedPrice() - analyticalPut) < 3.5 * res.getStandardError());
        assertEquals(2027L, res.getSeed());
    }
}
