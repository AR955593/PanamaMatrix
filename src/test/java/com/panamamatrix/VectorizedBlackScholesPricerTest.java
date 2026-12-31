package com.panamamatrix;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VectorizedBlackScholesPricerTest {

    @Test
    void shouldAddVectorsCorrectly() {

        double[] a = {10, 20, 30, 40};
        double[] b = {1, 2, 3, 4};

        double[] expected = {11, 22, 33, 44};

        double[] actual =
                VectorizedBlackScholesPricer.addVectors(a, b);

        assertArrayEquals(expected, actual);
    }

    @Test
    void shouldHandleArraysWithDifferentLengths() {

        double[] a = {10, 20};
        double[] b = {1};

        assertThrows(IllegalArgumentException.class, () ->
                VectorizedBlackScholesPricer.addVectors(a, b)
        );
    }

    @Test
    void shouldHandleArrayLengthNotDivisibleByFour() {

        double[] a = {10, 20, 30, 40, 50};
        double[] b = {1, 2, 3, 4, 5};

        double[] expected = {11, 22, 33, 44, 55};

        double[] actual =
                VectorizedBlackScholesPricer.addVectors(a, b);

        assertArrayEquals(expected, actual);
    }

    @Test
    void calculateD1BatchShouldMatchScalarCalculation() {

        double[] stockPrices = {100, 110, 120, 130};
        double[] strikePrices = {100, 100, 110, 120};
        double[] times = {1, 1, 2, 1.5};
        double[] volatilities = {0.2, 0.25, 0.3, 0.22};
        double riskFreeRate = 0.05;

        double[] actual = VectorizedBlackScholesPricer.calculateD1Batch(
                stockPrices, strikePrices, times, volatilities, riskFreeRate
        );

        for (int i = 0; i < stockPrices.length; i++) {
            double expected = BlackScholesPricer.calculateD1(
                    stockPrices[i],
                    strikePrices[i],
                    times[i],
                    volatilities[i],
                    riskFreeRate
            );

            assertEquals(expected, actual[i], 1e-10);
        }
    }

    @Test
    void calculateD1BatchShouldHandleRemainingElements() {

        double[] stockPrices = {100, 110, 120, 130, 140};
        double[] strikePrices = {100, 100, 110, 120, 130};
        double[] times = {1, 1, 2, 1.5, 2};
        double[] volatilities = {0.2, 0.25, 0.3, 0.22, 0.18};
        double riskFreeRate = 0.05;

        double[] actual = VectorizedBlackScholesPricer.calculateD1Batch(
                stockPrices, strikePrices, times, volatilities, 0.05
        );

        for (int i = 0; i < stockPrices.length; i++) {
            double expected = BlackScholesPricer.calculateD1(
                    stockPrices[i],
                    strikePrices[i],
                    times[i],
                    volatilities[i],
                    riskFreeRate
            );

            assertEquals(expected, actual[i], 1e-10);
        }
    }

    @Test
    void calculateD1BatchShouldRejectDifferentArrayLengths() {

        double[] stockPrices = {100, 110, 120, 130};
        double[] strikePrices = {100, 110};
        double[] times = {1, 1, 1, 1};
        double[] volatilities = {0.2, 0.2, 0.2, 0.2};

        assertThrows(IllegalArgumentException.class, () ->
                VectorizedBlackScholesPricer.calculateD1Batch(
                        stockPrices, strikePrices, times, volatilities, 0.05
                )
        );
    }
    @Test
    void calculateD1BatchShouldRejectInvalidStockPrice() {

        double[] stockPrices = {100, 110, 0, 130};
        double[] strikePrices = {100, 100, 100, 100};
        double[] times = {1, 1, 1, 1};
        double[] volatilities = {0.2, 0.2, 0.2, 0.2};

        assertThrows(IllegalArgumentException.class, () ->
                VectorizedBlackScholesPricer.calculateD1Batch(
                        stockPrices, strikePrices, times, volatilities, 0.05
                )
        );
    }

    @Test
    void calculateD1BatchShouldRejectInvalidRiskFreeRate() {

        double[] stockPrices = {100, 110, 120, 130};
        double[] strikePrices = {100, 100, 100, 100};
        double[] times = {1, 1, 1, 1};
        double[] volatilities = {0.2, 0.2, 0.2, 0.2};

        assertThrows(IllegalArgumentException.class, () ->
                VectorizedBlackScholesPricer.calculateD1Batch(
                        stockPrices, strikePrices, times, volatilities,
                        Double.NaN
                )
        );
    }
}