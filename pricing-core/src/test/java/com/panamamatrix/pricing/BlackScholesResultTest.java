package com.panamamatrix.pricing;

import com.panamamatrix.pricing.model.BlackScholesResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for value-object semantics on {@link BlackScholesResult}.
 */
class BlackScholesResultTest {

    @Test
    void equalsHashCodeAndGettersWorkAcrossAllFields() {
        BlackScholesResult a = new BlackScholesResult(10.45, 5.57, 0.35, 0.15, 1e-13, 1200L);
        BlackScholesResult b = new BlackScholesResult(10.45, 5.57, 0.35, 0.15, 1e-13, 1200L);
        BlackScholesResult diff = new BlackScholesResult(10.46, 5.57, 0.35, 0.15, 1e-13, 1200L);

        assertEquals(a, a);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, diff);
        assertNotEquals(a, null);
        assertNotEquals(a, "result");

        assertEquals(10.45, a.getCallPrice(), 0.0);
        assertEquals(5.57, a.getPutPrice(), 0.0);
        assertEquals(0.35, a.getD1(), 0.0);
        assertEquals(0.15, a.getD2(), 0.0);
        assertEquals(1e-13, a.getPutCallParityResidual(), 0.0);
        assertEquals(1200L, a.getExecutionTimeNanos());
    }

    @Test
    void toStringIncludesKeyPricingFields() {
        BlackScholesResult r = new BlackScholesResult(10.45, 5.57, 0.35, 0.15, 1e-13, 1200L);
        String text = r.toString();
        assertTrue(text.contains("BlackScholesResult{"));
        assertTrue(text.contains("callPrice=10.45"));
        assertTrue(text.contains("putPrice=5.57"));
        assertTrue(text.contains("d1=0.35"));
        assertTrue(text.contains("d2=0.15"));
    }
}
