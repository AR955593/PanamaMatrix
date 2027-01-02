package com.panamamatrix.pricing;

import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.OptionInput;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Scenario tests for {@link BlackScholesEngine} verifying monotonicity,
 * dividend effects, and no-arbitrage bounds across market regimes.
 */
class BlackScholesScenarioTest {

    private final BlackScholesEngine engine = new BlackScholesEngine();

    @Test
    void callAndPutRespectMonotonicityInSpotStrikeAndVolatility() {
        BlackScholesResult lowSpot = engine.price(new OptionInput(80.0, 100.0, 0.05, 0.20, 1.0, 0.0));
        BlackScholesResult midSpot = engine.price(new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0));
        BlackScholesResult highSpot = engine.price(new OptionInput(120.0, 100.0, 0.05, 0.20, 1.0, 0.0));

        assertTrue(lowSpot.getCallPrice() < midSpot.getCallPrice() && midSpot.getCallPrice() < highSpot.getCallPrice());
        assertTrue(lowSpot.getPutPrice() > midSpot.getPutPrice() && midSpot.getPutPrice() > highSpot.getPutPrice());

        BlackScholesResult lowVol = engine.price(new OptionInput(100.0, 100.0, 0.05, 0.10, 1.0, 0.0));
        BlackScholesResult highVol = engine.price(new OptionInput(100.0, 100.0, 0.05, 0.45, 1.0, 0.0));

        assertTrue(highVol.getCallPrice() > lowVol.getCallPrice());
        assertTrue(highVol.getPutPrice() > lowVol.getPutPrice());
    }

    @Test
    void higherDividendLowersCallAndRaisesPut() {
        BlackScholesResult noDiv = engine.price(new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0));
        BlackScholesResult withDiv = engine.price(new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.05));

        assertTrue(withDiv.getCallPrice() < noDiv.getCallPrice());
        assertTrue(withDiv.getPutPrice() > noDiv.getPutPrice());
    }

    @Test
    void optionPricesStayWithinNoArbitrageBounds() {
        OptionInput[] inputs = {
                new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0),
                new OptionInput(150.0, 100.0, 0.03, 0.35, 2.0, 0.02),
                new OptionInput(70.0, 120.0, -0.01, 0.25, 0.5, 0.01)
        };

        for (OptionInput in : inputs) {
            BlackScholesResult res = engine.price(in);
            double discS = in.getStockPrice() * Math.exp(-in.getDividendYield() * in.getTimeToExpiration());
            double discK = in.getStrikePrice() * Math.exp(-in.getRiskFreeRate() * in.getTimeToExpiration());

            assertTrue(res.getCallPrice() >= Math.max(0.0, discS - discK) - 1e-10);
            assertTrue(res.getCallPrice() <= discS + 1e-10);
            assertTrue(res.getPutPrice() >= Math.max(0.0, discK - discS) - 1e-10);
            assertTrue(res.getPutPrice() <= discK + 1e-10);
            assertTrue(res.getPutCallParityResidual() < 1e-10);
        }
    }
}
