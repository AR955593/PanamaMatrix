package com.panamamatrix.pricing.model;

import java.util.Objects;

/**
 * Output of Black-Scholes-Merton European option pricing.
 */
public final class BlackScholesResult {
    private final double callPrice;
    private final double putPrice;
    private final double d1;
    private final double d2;
    private final double putCallParityResidual;
    private final long executionTimeNanos;

    public BlackScholesResult(
            double callPrice,
            double putPrice,
            double d1,
            double d2,
            double putCallParityResidual,
            long executionTimeNanos) {
        this.callPrice = callPrice;
        this.putPrice = putPrice;
        this.d1 = d1;
        this.d2 = d2;
        this.putCallParityResidual = putCallParityResidual;
        this.executionTimeNanos = executionTimeNanos;
    }

    public double getCallPrice() { return callPrice; }
    public double getPutPrice() { return putPrice; }
    public double getD1() { return d1; }
    public double getD2() { return d2; }
    public double getPutCallParityResidual() { return putCallParityResidual; }
    public long getExecutionTimeNanos() { return executionTimeNanos; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BlackScholesResult)) return false;
        BlackScholesResult that = (BlackScholesResult) o;
        return Double.compare(that.callPrice, callPrice) == 0
                && Double.compare(that.putPrice, putPrice) == 0
                && Double.compare(that.d1, d1) == 0
                && Double.compare(that.d2, d2) == 0
                && Double.compare(that.putCallParityResidual, putCallParityResidual) == 0
                && executionTimeNanos == that.executionTimeNanos;
    }

    @Override
    public int hashCode() {
        return Objects.hash(callPrice, putPrice, d1, d2, putCallParityResidual, executionTimeNanos);
    }

    @Override
    public String toString() {
        return "BlackScholesResult{"
                + "callPrice=" + callPrice
                + ", putPrice=" + putPrice
                + ", d1=" + d1
                + ", d2=" + d2
                + ", putCallParityResidual=" + putCallParityResidual
                + ", executionTimeNanos=" + executionTimeNanos
                + '}';
    }
}
