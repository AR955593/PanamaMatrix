package com.panamamatrix.pricing;

import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.GreeksEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Scenario and validation tests for {@link GreeksEngine} verifying analytical
 * identities across moneyness, volatility, dividend, and rate regimes.
 */
class GreeksScenarioTest {

    private final BlackScholesEngine bsEngine = new BlackScholesEngine();
    private final GreeksEngine greeksEngine = new GreeksEngine();

    @Test
    void greeksMatchBlackScholesPricesAndIdentitiesAcrossScenarios() {
        OptionInput[] scenarios = {
                new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0),    // ATM
                new OptionInput(130.0, 100.0, 0.04, 0.25, 0.5, 0.02),   // Deep ITM call
                new OptionInput(75.0, 100.0, 0.06, 0.40, 2.0, 0.01),    // Deep OTM call, high vol
                new OptionInput(100.0, 100.0, -0.01, 0.15, 0.25, 0.0),  // Negative risk-free rate
                new OptionInput(95.0, 105.0, 0.0, 0.30, 1.5, 0.03)      // Zero rate with dividend
        };

        for (OptionInput input : scenarios) {
            BlackScholesResult bs = bsEngine.price(input);
            GreeksResult call = greeksEngine.calculate(input, OptionType.CALL);
            GreeksResult put = greeksEngine.calculate(input, OptionType.PUT);

            assertEquals(bs.getCallPrice(), call.getOptionPrice(), 1e-10);
            assertEquals(bs.getPutPrice(), put.getOptionPrice(), 1e-10);

            double expectedDeltaDiff = Math.exp(-input.getDividendYield() * input.getTimeToExpiration());
            assertEquals(expectedDeltaDiff, call.getDelta() - put.getDelta(), 1e-10);
            assertTrue(call.getDelta() > 0.0 && call.getDelta() <= expectedDeltaDiff);
            assertTrue(put.getDelta() < 0.0 && put.getDelta() >= -expectedDeltaDiff);

            assertEquals(call.getGamma(), put.getGamma(), 1e-12);
            assertTrue(call.getGamma() > 0.0);

            assertEquals(call.getVegaPerUnit(), put.getVegaPerUnit(), 1e-12);
            assertTrue(call.getVegaPerUnit() > 0.0);
            assertEquals(call.getVegaPerUnit() * 0.01, call.getVegaPerPercent(), 1e-12);

            assertEquals(call.getThetaAnnual() / 365.0, call.getThetaDaily(), 1e-12);
            assertEquals(put.getRhoPerUnit() * 0.01, put.getRhoPerPercent(), 1e-12);
        }
    }

    @Test
    void greeksEngineRejectsNullAndInvalidInputs() {
        OptionInput valid = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);

        assertThrows(IllegalArgumentException.class, () -> greeksEngine.calculate(null, OptionType.CALL));
        assertThrows(IllegalArgumentException.class, () -> greeksEngine.calculate(valid, null));
        assertThrows(IllegalArgumentException.class, () ->
                greeksEngine.calculate(new OptionInput(0.0, 100.0, 0.05, 0.20, 1.0), OptionType.PUT));
        assertThrows(IllegalArgumentException.class, () ->
                greeksEngine.calculate(new OptionInput(100.0, 100.0, 0.05, -0.2, 1.0), OptionType.CALL));
        assertThrows(IllegalArgumentException.class, () ->
                greeksEngine.calculate(new OptionInput(100.0, 100.0, 0.05, 0.20, 0.0), OptionType.PUT));
    }
}
