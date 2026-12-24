package com.panamamatrix.pricing.engine;

import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.MonteCarloResult.ConvergencePoint;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;
import com.panamamatrix.pricing.validation.PricingValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pure Java Geometric Brownian Motion (GBM) Monte Carlo option pricing engine.
 * Supports seeded reproducibility, progress callbacks, cancellation, and convergence tracking.
 */
public final class MonteCarloEngine {

    public interface ProgressListener {
        void onProgress(int completedPaths, int totalPaths, double currentEstimate);
    }

    public MonteCarloResult simulate(
            OptionInput input,
            OptionType optionType,
            int numPaths,
            long seed) {
        return simulate(input, optionType, numPaths, seed, null, null);
    }

    public MonteCarloResult simulate(
            OptionInput input,
            OptionType optionType,
            int numPaths,
            long seed,
            AtomicBoolean cancelFlag,
            ProgressListener progressListener) {
        PricingValidator.validateMonteCarloParams(input, optionType, numPaths);
        long startNanos = System.nanoTime();

        double s = input.getStockPrice();
        double k = input.getStrikePrice();
        double r = input.getRiskFreeRate();
        double sigma = input.getVolatility();
        double t = input.getTimeToExpiration();
        double q = input.getDividendYield();

        double drift = (r - q - 0.5 * sigma * sigma) * t;
        double volSqrtT = sigma * Math.sqrt(t);
        double discount = Math.exp(-r * t);

        Random random = new Random(seed);

        // Welford's online algorithm for numerically stable mean and variance
        double mean = 0.0;
        double m2 = 0.0;
        int completed = 0;
        boolean cancelled = false;

        int checkpointInterval = Math.max(1, numPaths / 25);
        int progressInterval = Math.max(1, numPaths / 50);
        List<ConvergencePoint> convergence = new ArrayList<>();

        for (int i = 1; i <= numPaths; i++) {
            if (cancelFlag != null && cancelFlag.get()) {
                cancelled = true;
                break;
            }

            double z = random.nextGaussian();
            double st = s * Math.exp(drift + volSqrtT * z);
            double payoff = (optionType == OptionType.CALL)
                    ? Math.max(st - k, 0.0)
                    : Math.max(k - st, 0.0);
            double discountedPayoff = discount * payoff;

            completed = i;
            double delta = discountedPayoff - mean;
            mean += delta / completed;
            double delta2 = discountedPayoff - mean;
            m2 += delta * delta2;

            if (i % checkpointInterval == 0 || i == numPaths) {
                convergence.add(new ConvergencePoint(i, mean));
            }
            if (progressListener != null && (i % progressInterval == 0 || i == numPaths)) {
                progressListener.onProgress(i, numPaths, mean);
            }
        }

        double variance = (completed > 1) ? (m2 / (completed - 1)) : 0.0;
        double stdError = (completed > 0) ? Math.sqrt(variance / completed) : 0.0;
        double margin95 = 1.959963984540054 * stdError;
        long elapsedNanos = System.nanoTime() - startNanos;

        return new MonteCarloResult(
                optionType,
                mean,
                stdError,
                mean - margin95,
                mean + margin95,
                completed,
                seed,
                cancelled,
                elapsedNanos,
                convergence
        );
    }
}
