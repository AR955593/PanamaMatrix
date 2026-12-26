package com.panamamatrix.pricing;

import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;
import com.panamamatrix.pricing.validation.PricingValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive unit tests for {@link PricingValidator} and {@link OptionInput}
 * covering boundary values, non-finite IEEE-754 doubles, and Monte Carlo constraints.
 */
class PricingValidatorTest {

    @Test
    void validStandardAndZeroDividendOptionInputPasses() {
        OptionInput standard = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.02);
        assertDoesNotThrow(() -> PricingValidator.validateOptionInput(standard));

        OptionInput fiveArg = new OptionInput(100.0, 105.0, 0.03, 0.25, 0.5);
        assertEquals(0.0, fiveArg.getDividendYield(), 0.0);
        assertDoesNotThrow(() -> PricingValidator.validateOptionInput(fiveArg));
    }

    @Test
    void zeroAndNegativeRiskFreeRateAreAllowedWhenFinite() {
        OptionInput zeroRate = new OptionInput(100.0, 100.0, 0.0, 0.20, 1.0, 0.0);
        OptionInput negativeRate = new OptionInput(100.0, 100.0, -0.02, 0.20, 1.0, 0.0);

        assertDoesNotThrow(() -> PricingValidator.validateOptionInput(zeroRate));
        assertDoesNotThrow(() -> PricingValidator.validateOptionInput(negativeRate));
    }

    @Test
    void smallPositiveBoundaryValuesPass() {
        OptionInput small = new OptionInput(1e-6, 1e-6, 0.0, 1e-6, 1e-6, 0.0);
        assertDoesNotThrow(() -> PricingValidator.validateOptionInput(small));
    }

    @Test
    void nullOptionInputThrowsWithClearMessage() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> PricingValidator.validateOptionInput(null)
        );
        assertTrue(ex.getMessage().toLowerCase().contains("null"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0, -1.0, -100.5, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void invalidStockPriceIsRejected(double badSpot) {
        OptionInput input = new OptionInput(badSpot, 100.0, 0.05, 0.20, 1.0, 0.0);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> PricingValidator.validateOptionInput(input)
        );
        assertTrue(ex.getMessage().contains("Stock price"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0, -10.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void invalidStrikePriceIsRejected(double badStrike) {
        OptionInput input = new OptionInput(100.0, badStrike, 0.05, 0.20, 1.0, 0.0);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> PricingValidator.validateOptionInput(input)
        );
        assertTrue(ex.getMessage().contains("Strike price"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void nonFiniteRiskFreeRateIsRejected(double badRate) {
        OptionInput input = new OptionInput(100.0, 100.0, badRate, 0.20, 1.0, 0.0);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> PricingValidator.validateOptionInput(input)
        );
        assertTrue(ex.getMessage().contains("Risk-free rate"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0, -0.20, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void invalidVolatilityIsRejected(double badVol) {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, badVol, 1.0, 0.0);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> PricingValidator.validateOptionInput(input)
        );
        assertTrue(ex.getMessage().contains("Volatility"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0, -0.5, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void invalidTimeToExpirationIsRejected(double badTime) {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, 0.20, badTime, 0.0);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> PricingValidator.validateOptionInput(input)
        );
        assertTrue(ex.getMessage().contains("Time to expiration"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1e-9, -0.01, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void invalidDividendYieldIsRejected(double badDividend) {
        OptionInput input = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, badDividend);
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> PricingValidator.validateOptionInput(input)
        );
        assertTrue(ex.getMessage().contains("Dividend yield"));
    }

    @Test
    void monteCarloParameterValidationChecksNullTypeAndPathBounds() {
        OptionInput valid = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);

        assertDoesNotThrow(() -> PricingValidator.validateMonteCarloParams(valid, OptionType.CALL, 1));
        assertDoesNotThrow(() -> PricingValidator.validateMonteCarloParams(
                valid, OptionType.PUT, PricingValidator.MAX_MONTE_CARLO_PATHS));

        assertThrows(IllegalArgumentException.class, () ->
                PricingValidator.validateMonteCarloParams(null, OptionType.CALL, 10_000));
        assertThrows(IllegalArgumentException.class, () ->
                PricingValidator.validateMonteCarloParams(valid, null, 10_000));
        assertThrows(IllegalArgumentException.class, () ->
                PricingValidator.validateMonteCarloParams(valid, OptionType.CALL, 0));
        assertThrows(IllegalArgumentException.class, () ->
                PricingValidator.validateMonteCarloParams(valid, OptionType.PUT, -500));

        IllegalArgumentException tooMany = assertThrows(IllegalArgumentException.class, () ->
                PricingValidator.validateMonteCarloParams(
                        valid, OptionType.CALL, PricingValidator.MAX_MONTE_CARLO_PATHS + 1));
        assertTrue(tooMany.getMessage().contains(String.valueOf(PricingValidator.MAX_MONTE_CARLO_PATHS)));
    }
}
