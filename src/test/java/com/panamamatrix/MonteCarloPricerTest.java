package com.panamamatrix;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MonteCarloPricerTest {

    @Test
    void shouldCalculatePositiveCallPrice() {

        MonteCarloPricer pricer = new MonteCarloPricer(12345);

        double result = pricer.calculateCallPrice(
                100, 100, 1.0, 0.20, 0.05, 100000
        );

        assertTrue(result > 0);
    }

    @Test
    void shouldCalculatePositivePutPrice() {

        MonteCarloPricer pricer = new MonteCarloPricer(12345);

        double result = pricer.calculatePutPrice(
                100, 100, 1.0, 0.20, 0.05, 100000
        );

        assertTrue(result > 0);
    }

    @Test
    void shouldRejectZeroSimulations() {

        MonteCarloPricer pricer = new MonteCarloPricer(12345);

        assertThrows(IllegalArgumentException.class, () ->
                pricer.calculateCallPrice(
                        100, 100, 1.0, 0.20, 0.05, 0
                )
        );
    }

    @Test
    void shouldRejectNegativeStockPrice() {

        MonteCarloPricer pricer = new MonteCarloPricer(12345);

        assertThrows(IllegalArgumentException.class, () ->
                pricer.calculateCallPrice(
                        -100, 100, 1.0, 0.20, 0.05, 1000
                )
        );
    }

    @Test
    void shouldRejectZeroVolatility() {

        MonteCarloPricer pricer = new MonteCarloPricer(12345);

        assertThrows(IllegalArgumentException.class, () ->
                pricer.calculateCallPrice(
                        100, 100, 1.0, 0, 0.05, 1000
                )
        );
    }

    @Test
    void shouldProduceCallPriceCloseToBlackScholes() {

        MonteCarloPricer pricer = new MonteCarloPricer(12345);

        double monteCarloPrice = pricer.calculateCallPrice(
                100, 100, 1.0, 0.20, 0.05, 500000
        );

        double blackScholesPrice =
                BlackScholesPricer.calculateCallPrice(
                        100, 100, 1.0, 0.20, 0.05
                );

        assertEquals(blackScholesPrice, monteCarloPrice, 0.20);
    }

    @Test
    void shouldProducePutPriceCloseToBlackScholes() {

        MonteCarloPricer pricer = new MonteCarloPricer(12345);

        double monteCarloPrice = pricer.calculatePutPrice(
                100, 100, 1.0, 0.20, 0.05, 500000
        );

        double blackScholesPrice =
                BlackScholesPricer.calculatePutPrice(
                        100, 100, 1.0, 0.20, 0.05
                );

        assertEquals(blackScholesPrice, monteCarloPrice, 0.20);
    }

    @Test
    void shouldProduceSameResultWithSameSeed() {

        MonteCarloPricer pricer1 = new MonteCarloPricer(12345);
        MonteCarloPricer pricer2 = new MonteCarloPricer(12345);

        double result1 = pricer1.calculateCallPrice(
                100, 100, 1.0, 0.20, 0.05, 100000
        );

        double result2 = pricer2.calculateCallPrice(
                100, 100, 1.0, 0.20, 0.05, 100000
        );

        assertEquals(result1, result2, 0.0000001);
    }
}