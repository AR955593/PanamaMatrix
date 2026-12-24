package com.panamamatrix.pricing.model;

import java.util.Collections;
import java.util.List;

/**
 * Output of Monte Carlo European option pricing simulation.
 */
public final class MonteCarloResult {
    public static final class ConvergencePoint {
        private final int paths;
        private final double runningMeanPrice;

        public ConvergencePoint(int paths, double runningMeanPrice) {
            this.paths = paths;
            this.runningMeanPrice = runningMeanPrice;
        }

        public int getPaths() { return paths; }
        public double getRunningMeanPrice() { return runningMeanPrice; }
    }

    private final OptionType optionType;
    private final double estimatedPrice;
    private final double standardError;
    private final double confidenceIntervalLow;
    private final double confidenceIntervalHigh;
    private final int completedPaths;
    private final long seed;
    private final boolean cancelled;
    private final long executionTimeNanos;
    private final List<ConvergencePoint> convergenceHistory;

    public MonteCarloResult(
            OptionType optionType,
            double estimatedPrice,
            double standardError,
            double confidenceIntervalLow,
            double confidenceIntervalHigh,
            int completedPaths,
            long seed,
            boolean cancelled,
            long executionTimeNanos,
            List<ConvergencePoint> convergenceHistory) {
        this.optionType = optionType;
        this.estimatedPrice = estimatedPrice;
        this.standardError = standardError;
        this.confidenceIntervalLow = confidenceIntervalLow;
        this.confidenceIntervalHigh = confidenceIntervalHigh;
        this.completedPaths = completedPaths;
        this.seed = seed;
        this.cancelled = cancelled;
        this.executionTimeNanos = executionTimeNanos;
        this.convergenceHistory = convergenceHistory == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(convergenceHistory);
    }

    public OptionType getOptionType() { return optionType; }
    public double getEstimatedPrice() { return estimatedPrice; }
    public double getStandardError() { return standardError; }
    public double getConfidenceIntervalLow() { return confidenceIntervalLow; }
    public double getConfidenceIntervalHigh() { return confidenceIntervalHigh; }
    public int getCompletedPaths() { return completedPaths; }
    public long getSeed() { return seed; }
    public boolean isCancelled() { return cancelled; }
    public long getExecutionTimeNanos() { return executionTimeNanos; }
    public List<ConvergencePoint> getConvergenceHistory() { return convergenceHistory; }
}
