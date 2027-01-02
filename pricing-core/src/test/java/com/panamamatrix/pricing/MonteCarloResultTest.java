package com.panamamatrix.pricing;

import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.MonteCarloResult.ConvergencePoint;
import com.panamamatrix.pricing.model.OptionType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying defensive copying and value semantics on
 * {@link MonteCarloResult} and {@link ConvergencePoint}.
 */
class MonteCarloResultTest {

    @Test
    void convergenceHistoryIsDefensivelyCopiedAndUnmodifiable() {
        List<ConvergencePoint> source = new ArrayList<>();
        source.add(new ConvergencePoint(100, 10.2));
        source.add(new ConvergencePoint(200, 10.4));

        MonteCarloResult result = new MonteCarloResult(
                OptionType.CALL, 10.4, 0.05, 10.3, 10.5,
                200, 42L, false, 1500L, source);

        // Mutating caller list after construction must not affect stored history
        source.add(new ConvergencePoint(300, 99.9));
        assertEquals(2, result.getConvergenceHistory().size());

        // Returned list must remain unmodifiable
        assertThrows(UnsupportedOperationException.class, () ->
                result.getConvergenceHistory().add(new ConvergencePoint(400, 11.0)));
    }

    @Test
    void nullConvergenceHistoryBecomesEmptyUnmodifiableList() {
        MonteCarloResult result = new MonteCarloResult(
                OptionType.PUT, 5.5, 0.04, 5.4, 5.6,
                100, 7L, false, 500L, null);
        assertTrue(result.getConvergenceHistory().isEmpty());
        assertThrows(UnsupportedOperationException.class, () ->
                result.getConvergenceHistory().add(new ConvergencePoint(100, 5.5)));
    }

    @Test
    void convergencePointSupportsEqualsHashCodeAndToString() {
        ConvergencePoint p1 = new ConvergencePoint(1000, 10.45);
        ConvergencePoint p2 = new ConvergencePoint(1000, 10.45);
        ConvergencePoint p3 = new ConvergencePoint(2000, 10.45);

        assertEquals(p1, p2);
        assertEquals(p1.hashCode(), p2.hashCode());
        assertNotEquals(p1, p3);
        assertTrue(p1.toString().contains("paths=1000"));
        assertTrue(p1.toString().contains("runningMeanPrice=10.45"));
    }
}
