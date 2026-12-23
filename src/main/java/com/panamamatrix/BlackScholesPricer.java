package com.panamamatrix;

public class BlackScholesPricer {

    public static double calculateD1(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        if (!Double.isFinite(stockPrice) ||
                !Double.isFinite(strikePrice) ||
                !Double.isFinite(timeToExpiry) ||
                !Double.isFinite(volatility) ||
                !Double.isFinite(riskFreeRate) ||
                stockPrice <= 0 ||
                strikePrice <= 0 ||
                timeToExpiry <= 0 ||
                volatility <= 0) {

            throw new IllegalArgumentException(
                    "Inputs must be finite. Stock price, strike price, time and volatility must be positive."
            );
        }

        double numerator =
                Math.log(stockPrice / strikePrice)
                        + (riskFreeRate + Math.pow(volatility, 2) / 2)
                        * timeToExpiry;

        double denominator =
                volatility * Math.sqrt(timeToExpiry);

        return numerator / denominator;
    }

    public static double calculateD2(
            double d1,
            double volatility,
            double timeToExpiry) {

        if (!Double.isFinite(d1) ||
                !Double.isFinite(volatility) ||
                !Double.isFinite(timeToExpiry) ||
                volatility <= 0 ||
                timeToExpiry <= 0) {

            throw new IllegalArgumentException(
                    "Inputs must be finite. Volatility and time must be positive."
            );
        }

        return d1 - (volatility * Math.sqrt(timeToExpiry));
    }

    public static double normalCdf(double x) {

        if (!Double.isFinite(x)) {
            throw new IllegalArgumentException(
                    "Input must be a finite number"
            );
        }

        double t = 1.0 / (1.0 + 0.2316419 * Math.abs(x));

        double density = 0.3989422804014327
                * Math.exp(-0.5 * x * x);

        double poly = t * (0.319381530
                + t * (-0.356563782
                + t * (1.781477937
                + t * (-1.821255978
                + t * 1.330274429))));

        double cdf = 1.0 - density * poly;

        return x >= 0 ? cdf : 1.0 - cdf;
    }

    public static double calculateCallPrice(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        double d1 = calculateD1(
                stockPrice, strikePrice,
                timeToExpiry, volatility, riskFreeRate);

        double d2 = calculateD2(
                d1, volatility, timeToExpiry);

        double nd1 = normalCdf(d1);
        double nd2 = normalCdf(d2);

        double discountedStrike = strikePrice
                * Math.exp(-riskFreeRate * timeToExpiry);

        return (stockPrice * nd1)
                - (discountedStrike * nd2);
    }

    public static double calculatePutPrice(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        double d1 = calculateD1(
                stockPrice, strikePrice,
                timeToExpiry, volatility, riskFreeRate);

        double d2 = calculateD2(
                d1, volatility, timeToExpiry);

        double nd1 = normalCdf(-d1);
        double nd2 = normalCdf(-d2);

        double discountedStrike = strikePrice
                * Math.exp(-riskFreeRate * timeToExpiry);

        return (discountedStrike * nd2)
                - (stockPrice * nd1);
    }

    public static double calculateCallDelta(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        double d1 = calculateD1(
                stockPrice,
                strikePrice,
                timeToExpiry,
                volatility,
                riskFreeRate
        );

        return normalCdf(d1);
    }

    public static double calculatePutDelta(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        double d1 = calculateD1(
                stockPrice,
                strikePrice,
                timeToExpiry,
                volatility,
                riskFreeRate
        );

        return normalCdf(d1) - 1;
    }

    public static double calculateGamma(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        double d1 = calculateD1(
                stockPrice,
                strikePrice,
                timeToExpiry,
                volatility,
                riskFreeRate
        );

        double density = 0.3989422804014327
                * Math.exp(-0.5 * d1 * d1);

        return density/(stockPrice * volatility * Math.sqrt(timeToExpiry));
    }

    public static double calculateVega(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        double d1 = calculateD1(
                stockPrice,
                strikePrice,
                timeToExpiry,
                volatility,
                riskFreeRate
        );

        double density = 0.3989422804014327
                * Math.exp(-0.5 * d1 * d1);

        return stockPrice * Math.sqrt(timeToExpiry) * density;
    }

    public static double calculateCallTheta(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        double d1 = calculateD1(
                stockPrice, strikePrice,
                timeToExpiry, volatility, riskFreeRate);

        double d2 = calculateD2(
                d1, volatility, timeToExpiry);

        double density = 0.3989422804014327
                * Math.exp(-0.5 * d1 * d1);

        double firstTerm =
                -(stockPrice * density * volatility)
                        / (2 * Math.sqrt(timeToExpiry));

        double secondTerm =
                -riskFreeRate * strikePrice
                        * Math.exp(-riskFreeRate * timeToExpiry)
                        * normalCdf(d2);

        return firstTerm + secondTerm;
    }

    public static double calculatePutTheta(
            double stockPrice,
            double strikePrice,
            double timeToExpiry,
            double volatility,
            double riskFreeRate) {

        double d1 = calculateD1(
                stockPrice, strikePrice,
                timeToExpiry, volatility, riskFreeRate);

        double d2 = calculateD2(
                d1, volatility, timeToExpiry);

        double density = 0.3989422804014327
                * Math.exp(-0.5 * d1 * d1);

        double firstTerm =
                -(stockPrice * density * volatility)
                        / (2 * Math.sqrt(timeToExpiry));

        double secondTerm =
                riskFreeRate * strikePrice
                        * Math.exp(-riskFreeRate * timeToExpiry)
                        * normalCdf(-d2);

        return firstTerm + secondTerm;
    }
}
