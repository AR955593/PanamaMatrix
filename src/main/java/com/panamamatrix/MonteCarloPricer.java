package com.panamamatrix;

import java.util.Random;

public class MonteCarloPricer {

    private final Random random;

    public MonteCarloPricer(long seed) {
        this.random = new Random(seed);
    }

    public MonteCarloPricer() {
        this.random = new Random();
    }

    // Monte Carlo Call Option Pricing
    public double calculateCallPrice(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate,
            int numberOfSimulations) {

        validateInputs(stockPrice, strikePrice, timeToExpiry,
                volatility, riskFreeRate, numberOfSimulations);

        double totalPayoff = 0;

        for (int i = 0; i < numberOfSimulations; i++) {

            double randomValue = random.nextGaussian();

            double futureStockPrice = stockPrice * Math.exp(
                    (riskFreeRate - 0.5 * volatility * volatility)
                            * timeToExpiry
                            + volatility * Math.sqrt(timeToExpiry)
                            * randomValue
            );

            double payoff = Math.max(
                    futureStockPrice - strikePrice, 0
            );

            totalPayoff += payoff;
        }

        double averagePayoff = totalPayoff / numberOfSimulations;

        return Math.exp(-riskFreeRate * timeToExpiry)
                * averagePayoff;
    }

    // Monte Carlo Put Option Pricing
    public double calculatePutPrice(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate,
            int numberOfSimulations) {

        validateInputs(stockPrice, strikePrice, timeToExpiry,
                volatility, riskFreeRate, numberOfSimulations);

        double totalPayoff = 0;

        for (int i = 0; i < numberOfSimulations; i++) {

            double randomValue = random.nextGaussian();

            double futureStockPrice = stockPrice * Math.exp(
                    (riskFreeRate - 0.5 * volatility * volatility)
                            * timeToExpiry
                            + volatility * Math.sqrt(timeToExpiry)
                            * randomValue
            );

            double payoff = Math.max(
                    strikePrice - futureStockPrice, 0
            );

            totalPayoff += payoff;
        }

        double averagePayoff = totalPayoff / numberOfSimulations;

        return Math.exp(-riskFreeRate * timeToExpiry)
                * averagePayoff;
    }

    // Input Validation
    private static void validateInputs(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate,
            int numberOfSimulations) {

        if (!Double.isFinite(stockPrice)
                || !Double.isFinite(strikePrice)
                || !Double.isFinite(timeToExpiry)
                || !Double.isFinite(volatility)
                || !Double.isFinite(riskFreeRate)) {

            throw new IllegalArgumentException(
                    "All numeric inputs must be finite."
            );
        }

        if (stockPrice <= 0
                || strikePrice <= 0
                || timeToExpiry <= 0
                || volatility <= 0
                || numberOfSimulations <= 0) {

            throw new IllegalArgumentException(
                    "Stock price, strike price, time, volatility "
                            + "and simulations must be positive."
            );
        }
    }
}