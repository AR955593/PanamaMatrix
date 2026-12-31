package com.panamamatrix.pricing.model;

import java.util.Objects;

/**
 * Immutable input parameters for European option pricing (Black-Scholes-Merton, Greeks, Monte Carlo).
 * Rates and volatility are expressed as decimals (e.g., 0.05 for 5%, 0.20 for 20%).
 */
public final class OptionInput {
    private final double stockPrice;
    private final double strikePrice;
    private final double riskFreeRate;
    private final double volatility;
    private final double timeToExpiration;
    private final double dividendYield;

    public OptionInput(
            double stockPrice,
            double strikePrice,
            double riskFreeRate,
            double volatility,
            double timeToExpiration,
            double dividendYield) {
        this.stockPrice = stockPrice;
        this.strikePrice = strikePrice;
        this.riskFreeRate = riskFreeRate;
        this.volatility = volatility;
        this.timeToExpiration = timeToExpiration;
        this.dividendYield = dividendYield;
    }

    public OptionInput(
            double stockPrice,
            double strikePrice,
            double riskFreeRate,
            double volatility,
            double timeToExpiration) {
        this(stockPrice, strikePrice, riskFreeRate, volatility, timeToExpiration, 0.0);
    }

    public double getStockPrice() { return stockPrice; }
    public double getStrikePrice() { return strikePrice; }
    public double getRiskFreeRate() { return riskFreeRate; }
    public double getVolatility() { return volatility; }
    public double getTimeToExpiration() { return timeToExpiration; }
    public double getDividendYield() { return dividendYield; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OptionInput)) return false;
        OptionInput that = (OptionInput) o;
        return Double.compare(that.stockPrice, stockPrice) == 0
                && Double.compare(that.strikePrice, strikePrice) == 0
                && Double.compare(that.riskFreeRate, riskFreeRate) == 0
                && Double.compare(that.volatility, volatility) == 0
                && Double.compare(that.timeToExpiration, timeToExpiration) == 0
                && Double.compare(that.dividendYield, dividendYield) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(stockPrice, strikePrice, riskFreeRate, volatility, timeToExpiration, dividendYield);
    }

    @Override
    public String toString() {
        return "OptionInput{"
                + "stockPrice=" + stockPrice
                + ", strikePrice=" + strikePrice
                + ", riskFreeRate=" + riskFreeRate
                + ", volatility=" + volatility
                + ", timeToExpiration=" + timeToExpiration
                + ", dividendYield=" + dividendYield
                + '}';
    }
}
