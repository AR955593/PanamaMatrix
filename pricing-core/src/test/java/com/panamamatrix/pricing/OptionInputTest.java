package com.panamamatrix.pricing;

import com.panamamatrix.pricing.model.OptionInput;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for value-object semantics on {@link OptionInput}:
 * constructor defaults, equals/hashCode contract, and readable toString output.
 */
class OptionInputTest {

    @Test
    void fiveArgConstructorMatchesSixArgWithZeroDividend() {
        OptionInput a = new OptionInput(100.0, 105.0, 0.05, 0.20, 1.0);
        OptionInput b = new OptionInput(100.0, 105.0, 0.05, 0.20, 1.0, 0.0);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(0.0, a.getDividendYield(), 0.0);
    }

    @Test
    void equalsAndHashCodeReflectAllFields() {
        OptionInput base = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.01);

        assertEquals(base, base);
        assertNotEquals(base, null);
        assertNotEquals(base, "not-an-option-input");

        assertNotEquals(base, new OptionInput(101.0, 100.0, 0.05, 0.20, 1.0, 0.01));
        assertNotEquals(base, new OptionInput(100.0, 101.0, 0.05, 0.20, 1.0, 0.01));
        assertNotEquals(base, new OptionInput(100.0, 100.0, 0.06, 0.20, 1.0, 0.01));
        assertNotEquals(base, new OptionInput(100.0, 100.0, 0.05, 0.25, 1.0, 0.01));
        assertNotEquals(base, new OptionInput(100.0, 100.0, 0.05, 0.20, 0.5, 0.01));
        assertNotEquals(base, new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.02));
    }

    @Test
    void equalsUsesDoubleCompareForNaNAndSignedZero() {
        OptionInput nan1 = new OptionInput(Double.NaN, 100.0, 0.05, 0.20, 1.0, 0.0);
        OptionInput nan2 = new OptionInput(Double.NaN, 100.0, 0.05, 0.20, 1.0, 0.0);
        assertEquals(nan1, nan2);
        assertEquals(nan1.hashCode(), nan2.hashCode());

        OptionInput posZero = new OptionInput(100.0, 100.0, 0.0, 0.20, 1.0, 0.0);
        OptionInput negZero = new OptionInput(100.0, 100.0, -0.0, 0.20, 1.0, 0.0);
        assertNotEquals(posZero, negZero);
    }

    @Test
    void toStringContainsAllParameters() {
        OptionInput input = new OptionInput(120.5, 110.0, 0.04, 0.25, 0.75, 0.02);
        String text = input.toString();

        assertTrue(text.contains("OptionInput{"));
        assertTrue(text.contains("stockPrice=120.5"));
        assertTrue(text.contains("strikePrice=110.0"));
        assertTrue(text.contains("riskFreeRate=0.04"));
        assertTrue(text.contains("volatility=0.25"));
        assertTrue(text.contains("timeToExpiration=0.75"));
        assertTrue(text.contains("dividendYield=0.02"));
    }
}
