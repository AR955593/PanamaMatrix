package com.panamamatrix.pricing;

import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.OptionType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for value-object semantics on {@link GreeksResult}.
 */
class GreeksResultTest {

    @Test
    void equalsHashCodeAndGettersWorkAcrossAllFields() {
        GreeksResult a = new GreeksResult(
                OptionType.CALL, 10.45, 0.64, 0.019, -6.41, -0.0176,
                37.52, 0.3752, 53.23, 0.5323, 950L);
        GreeksResult b = new GreeksResult(
                OptionType.CALL, 10.45, 0.64, 0.019, -6.41, -0.0176,
                37.52, 0.3752, 53.23, 0.5323, 950L);
        GreeksResult put = new GreeksResult(
                OptionType.PUT, 10.45, 0.64, 0.019, -6.41, -0.0176,
                37.52, 0.3752, 53.23, 0.5323, 950L);

        assertEquals(a, a);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, put);
        assertNotEquals(a, null);
        assertNotEquals(a, "greeks");

        assertEquals(OptionType.CALL, a.getOptionType());
        assertEquals(0.64, a.getDelta(), 0.0);
        assertEquals(0.019, a.getGamma(), 0.0);
        assertEquals(950L, a.getExecutionTimeNanos());
    }

    @Test
    void toStringContainsTypeAndCoreSensitivities() {
        GreeksResult g = new GreeksResult(
                OptionType.PUT, 5.57, -0.36, 0.019, -1.65, -0.0045,
                37.52, 0.3752, -41.89, -0.4189, 800L);
        String text = g.toString();
        assertTrue(text.contains("GreeksResult{"));
        assertTrue(text.contains("optionType=PUT"));
        assertTrue(text.contains("delta=-0.36"));
        assertTrue(text.contains("gamma=0.019"));
        assertTrue(text.contains("vegaPerPercent=0.3752"));
    }
}
