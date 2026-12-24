package com.panamamatrix.pricing.model;

/**
 * Analytical Black-Scholes-Merton Greeks with explicit annual/daily and per-unit/per-percent scaling.
 */
public final class GreeksResult {
    private final OptionType optionType;
    private final double optionPrice;
    private final double delta;
    private final double gamma;
    private final double thetaAnnual;
    private final double thetaDaily;
    private final double vegaPerUnit;
    private final double vegaPerPercent;
    private final double rhoPerUnit;
    private final double rhoPerPercent;
    private final long executionTimeNanos;

    public GreeksResult(
            OptionType optionType,
            double optionPrice,
            double delta,
            double gamma,
            double thetaAnnual,
            double thetaDaily,
            double vegaPerUnit,
            double vegaPerPercent,
            double rhoPerUnit,
            double rhoPerPercent,
            long executionTimeNanos) {
        this.optionType = optionType;
        this.optionPrice = optionPrice;
        this.delta = delta;
        this.gamma = gamma;
        this.thetaAnnual = thetaAnnual;
        this.thetaDaily = thetaDaily;
        this.vegaPerUnit = vegaPerUnit;
        this.vegaPerPercent = vegaPerPercent;
        this.rhoPerUnit = rhoPerUnit;
        this.rhoPerPercent = rhoPerPercent;
        this.executionTimeNanos = executionTimeNanos;
    }

    public OptionType getOptionType() { return optionType; }
    public double getOptionPrice() { return optionPrice; }
    public double getDelta() { return delta; }
    public double getGamma() { return gamma; }
    public double getThetaAnnual() { return thetaAnnual; }
    public double getThetaDaily() { return thetaDaily; }
    public double getVegaPerUnit() { return vegaPerUnit; }
    public double getVegaPerPercent() { return vegaPerPercent; }
    public double getRhoPerUnit() { return rhoPerUnit; }
    public double getRhoPerPercent() { return rhoPerPercent; }
    public long getExecutionTimeNanos() { return executionTimeNanos; }
}
