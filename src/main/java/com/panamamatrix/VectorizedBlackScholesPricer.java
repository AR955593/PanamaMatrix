package com.panamamatrix;

import jdk.incubator.vector.DoubleVector;
import jdk.incubator.vector.VectorSpecies;
import jdk.incubator.vector.VectorOperators;

public class VectorizedBlackScholesPricer {
    private static final VectorSpecies<Double> SPECIES =
            DoubleVector.SPECIES_256;
    public static double[] addVectors(double[] a, double[] b) {

        if (a.length != b.length) {
            throw new IllegalArgumentException(
                    "Arrays must have the same length"
            );
        }

        double[] result = new double[a.length];

        int i = 0;

        for (; i < SPECIES.loopBound(a.length); i += SPECIES.length()) {

            DoubleVector va = DoubleVector.fromArray(SPECIES, a, i);
            DoubleVector vb = DoubleVector.fromArray(SPECIES, b, i);

            DoubleVector vc = va.add(vb);

            vc.intoArray(result, i);
        }

        for (; i < a.length; i++) {
            result[i] = a[i] + b[i];
        }

        return result;
    }

    public static double[] calculateD1Batch(
            double[] stockPrices,
            double[] strikePrices,
            double[] times,
            double[] volatilities,
            double riskFreeRate) {

        int length = stockPrices.length;

        if (strikePrices.length != length ||
                times.length != length ||
                volatilities.length != length) {
            throw new IllegalArgumentException(
                    "All input arrays must have the same length"
            );
        }

        if (!Double.isFinite(riskFreeRate)) {
            throw new IllegalArgumentException(
                    "Risk-free rate must be finite"
            );
        }

        double[] result = new double[length];

        int i = 0;

        for (; i < SPECIES.loopBound(length);
             i += SPECIES.length()) {

            DoubleVector stock = DoubleVector.fromArray(
                    SPECIES, stockPrices, i);

            DoubleVector strike = DoubleVector.fromArray(
                    SPECIES, strikePrices, i);

            DoubleVector time = DoubleVector.fromArray(
                    SPECIES, times, i);

            DoubleVector volatility = DoubleVector.fromArray(
                    SPECIES, volatilities, i);

            for (int j = i; j < i + SPECIES.length(); j++) {
                if (!Double.isFinite(stockPrices[j]) ||
                        !Double.isFinite(strikePrices[j]) ||
                        !Double.isFinite(times[j]) ||
                        !Double.isFinite(volatilities[j]) ||
                        stockPrices[j] <= 0 ||
                        strikePrices[j] <= 0 ||
                        times[j] <= 0 ||
                        volatilities[j] <= 0) {
                    throw new IllegalArgumentException(
                            "Invalid option input"
                    );
                }
            }

            DoubleVector logMoneyness = DoubleVector.fromArray(
                    SPECIES, calculateLogMoneyness(stockPrices,
                            strikePrices, i), 0);

            DoubleVector half = DoubleVector.broadcast(SPECIES, 0.5);

            DoubleVector numerator = logMoneyness.add(
                    volatility.mul(volatility).mul(half)
                            .add(riskFreeRate).mul(time)
            );

            DoubleVector denominator = volatility.mul(
                    time.lanewise(VectorOperators.SQRT)
            );

            numerator.div(denominator).intoArray(result, i);
        }

        for (; i < length; i++) {
            validateOptionInput(
                    stockPrices[i], strikePrices[i],
                    times[i], volatilities[i]
            );

            result[i] = BlackScholesPricer.calculateD1(
                    stockPrices[i], strikePrices[i],
                    times[i], volatilities[i], riskFreeRate
            );
        }

        return result;
    }

    private static double[] calculateLogMoneyness(
            double[] stockPrices,
            double[] strikePrices,
            int startIndex) {

        double[] values = new double[SPECIES.length()];

        for (int i = 0; i < SPECIES.length(); i++) {
            values[i] = Math.log(
                    stockPrices[startIndex + i] /
                            strikePrices[startIndex + i]
            );
        }

        return values;
    }

    private static void validateOptionInput(
            double stockPrice,
            double strikePrice,
            double time,
            double volatility) {

        if (!Double.isFinite(stockPrice) ||
                !Double.isFinite(strikePrice) ||
                !Double.isFinite(time) ||
                !Double.isFinite(volatility) ||
                stockPrice <= 0 ||
                strikePrice <= 0 ||
                time <= 0 ||
                volatility <= 0) {

            throw new IllegalArgumentException(
                    "Option inputs must be finite and positive"
            );
        }
    }
}