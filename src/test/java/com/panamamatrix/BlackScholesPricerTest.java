package com.panamamatrix;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BlackScholesPricerTest {

    @Test
    void shouldCalculateCorrectCallPrice() {

        double result = BlackScholesPricer.calculateCallPrice(
                100, 100, 1.0, 0.20, 0.05
        );

        assertEquals(10.4506, result, 0.001);
    }

    @Test
    void shouldCalculateCorrectPutPrice() {

        double result = BlackScholesPricer.calculatePutPrice(
                100, 100, 1.0, 0.20, 0.05
        );

        assertEquals(5.5735, result, 0.001);
    }

    @Test
    void shouldRejectInvalidStockPrice() {

        assertThrows(
                IllegalArgumentException.class,
                () -> BlackScholesPricer.calculateD1(
                        -100, 100, 1.0, 0.20, 0.05
                )
        );
    }

    @Test
    void shouldRejectNaNStockPrice() {

        assertThrows(
                IllegalArgumentException.class,
                () -> BlackScholesPricer.calculateD1(
                        Double.NaN, 100, 1.0, 0.20, 0.05
                )
        );
    }

    @Test
    void shouldRejectInfiniteVolatility() {

        assertThrows(
                IllegalArgumentException.class,
                () -> BlackScholesPricer.calculateD1(
                        100, 100, 1.0,
                        Double.POSITIVE_INFINITY, 0.05
                )
        );
    }

    @Test
    void shouldAcceptNegativeRiskFreeRate() {

        double result = BlackScholesPricer.calculateCallPrice(
                100, 100, 1.0, 0.20, -0.01
        );

        assertTrue(Double.isFinite(result));
        assertTrue(result > 0);
    }

    @Test
    void shouldRejectZeroVolatility() {

        assertThrows(
                IllegalArgumentException.class,
                () -> BlackScholesPricer.calculateD1(
                        100, 100, 1.0, 0.0, 0.05
                )
        );
    }

    @Test
    void shouldRejectZeroStrikePrice() {

        assertThrows(
                IllegalArgumentException.class,
                () -> BlackScholesPricer.calculateD1(
                        100, 0, 1.0, 0.20, 0.05
                )
        );
    }

    @Test
    void shouldRejectNegativeTimeToExpiry() {

        assertThrows(
                IllegalArgumentException.class,
                () -> BlackScholesPricer.calculateD1(
                        100, 100, -1.0, 0.20, 0.05
                )
        );
    }

    @Test
    void shouldCalculateCorrectCallDelta() {

        double result = BlackScholesPricer.calculateCallDelta(
                100, 100, 1.0, 0.20, 0.05
        );

        assertEquals(0.6368, result, 0.001);
    }

    @Test
    void shouldCalculateCorrectPutDelta() {

        double result = BlackScholesPricer.calculatePutDelta(
                100, 100, 1.0, 0.20, 0.05
        );

        assertEquals(-0.3632, result, 0.001);
    }

    @Test
    void shouldCalculateCorrectGamma() {

        double result = BlackScholesPricer.calculateGamma(
                100, 100, 1.0, 0.20, 0.05
        );

        assertEquals(0.01876, result, 0.0001);
    }

    @Test
    void shouldCalculateCorrectVega() {

        double result = BlackScholesPricer.calculateVega(
                100, 100, 1.0, 0.20, 0.05
        );

        assertEquals(37.524, result, 0.01);
    }

    @Test
    void shouldCalculateCorrectCallTheta() {

        double result = BlackScholesPricer.calculateCallTheta(
                100, 100, 1.0, 0.20, 0.05
        );

        assertEquals(-6.41, result, 0.02);
    }

    @Test
    void shouldCalculateCorrectPutTheta() {

        double result = BlackScholesPricer.calculatePutTheta(
                100, 100, 1.0, 0.20, 0.05
        );

        assertEquals(-1.65, result, 0.02);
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

    @Test
    void shouldRejectNaND1() {
        assertThrows(IllegalArgumentException.class, () ->
                BlackScholesPricer.calculateD2(
                        Double.NaN, 0.20, 1.0
                )
        );
    }

    @Test
    void shouldRejectInfiniteVolatilityInD2() {
        assertThrows(IllegalArgumentException.class, () ->
                BlackScholesPricer.calculateD2(
                        0.5, Double.POSITIVE_INFINITY, 1.0
                )
        );
    }

    @Test
    void shouldRejectInfiniteInputInNormalCdf() {
        assertThrows(IllegalArgumentException.class, () ->
                BlackScholesPricer.normalCdf(Double.POSITIVE_INFINITY)
        );
    }
}