package com.panamamatrix.hpc.scalar;

/**
 * Aggregate portfolio risk summary across all derivatives (respecting quantity, direction, and multiplier).
 * Units:
 * - Theta: daily (annual / 365.0)
 * - Vega: per 1% volatility move (0.01)
 * - Rho: per 1% interest rate move (0.01)
 */
public record PortfolioRiskSummary(
        int portfolioSize,
        String engineMode,
        double totalMarketValue,
        double totalDelta,
        double totalGamma,
        double totalVegaPerPercent,
        double totalThetaDaily,
        double totalRhoPerPercent,
        long executionTimeNanos
) {
    public double derivativesPerSecond() {
        if (executionTimeNanos <= 0) return 0.0;
        return (portfolioSize * 1_000_000_000.0) / executionTimeNanos;
    }
}
