package com.panamamatrix.pricing.validation;

import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

/**
 * Validates financial option inputs before pricing or simulation.
 */
public final class PricingValidator {
    public static final int MAX_MONTE_CARLO_PATHS = 2_000_000;

    private PricingValidator() {}

    public static void validateOptionInput(OptionInput input) {
        if (input == null) {
            throw new IllegalArgumentException("Option input must not be null.");
        }
        validatePositiveFinite(input.getStockPrice(), "Stock price (S)");
        validatePositiveFinite(input.getStrikePrice(), "Strike price (K)");
        validateFinite(input.getRiskFreeRate(), "Risk-free rate (r)");
        validatePositiveFinite(input.getVolatility(), "Volatility (sigma)");
        validatePositiveFinite(input.getTimeToExpiration(), "Time to expiration (T)");
        validateNonNegativeFinite(input.getDividendYield(), "Dividend yield (q)");
    }

    public static void validateMonteCarloParams(OptionInput input, OptionType optionType, int numPaths) {
        validateOptionInput(input);
        if (optionType == null) {
            throw new IllegalArgumentException("Option type must not be null.");
        }
        if (numPaths <= 0) {
            throw new IllegalArgumentException("Number of simulation paths must be positive.");
        }
        if (numPaths > MAX_MONTE_CARLO_PATHS) {
            throw new IllegalArgumentException(
                    "Number of simulation paths must not exceed " + MAX_MONTE_CARLO_PATHS + ".");
        }
    }

    private static void validatePositiveFinite(double value, String name) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " must be a finite positive number.");
        }
    }

    private static void validateNonNegativeFinite(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0) {
            throw new IllegalArgumentException(name + " must be a finite non-negative number.");
        }
    }

    private static void validateFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number.");
        }
    }
}
