package com.panamamatrix.pricing.model;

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
}
