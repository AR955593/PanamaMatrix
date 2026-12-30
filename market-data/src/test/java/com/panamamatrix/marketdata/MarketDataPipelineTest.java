package com.panamamatrix.marketdata;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MarketDataPipelineTest {

    @Test
    void disruptorMaintainsOrderingHandlesWraparoundAndShutsDownCleanly() {
        MarketDataPipeline pipeline = new MarketDataPipeline(1024, 64, true);
        MarketDataStatistics stats = pipeline.runSimulation(10_000, true);

        assertEquals(10_000, stats.producedCount());
        assertEquals(10_000, stats.consumedCount());
        assertEquals(0, stats.droppedCount());
        assertFalse(pipeline.hasOrderingViolation());
        assertTrue(stats.repricingTriggers() > 0);
        assertTrue(stats.simulatedMarketData());
        assertTrue(pipeline.tickBuffer().isAlive());

        pipeline.close();
        assertFalse(pipeline.tickBuffer().isAlive());
    }

    @Test
    void rejectsInvalidRingBufferSizes() {
        assertThrows(IllegalArgumentException.class, () -> new MarketDataPipeline(8, 16, false));
        assertThrows(IllegalArgumentException.class, () -> new MarketDataPipeline(100, 16, false));
    }

    @Test
    void smallRingStressWraparoundReportsLatencyAndThroughput() {
        try (MarketDataPipeline pipeline = new MarketDataPipeline(64, 32, false)) {
            MarketDataStatistics stats = pipeline.runSimulation(2_048, true);

            assertEquals(64, stats.ringBufferSize());
            assertEquals(2_048, stats.producedCount());
            assertEquals(2_048, stats.consumedCount());
            assertEquals(0, stats.droppedCount());
            assertEquals(0, stats.repricingTriggers());
            assertFalse(pipeline.hasOrderingViolation());
            assertTrue(stats.elapsedNanos() > 0);
            assertTrue(stats.throughputEventsPerSec() > 0.0);
            assertTrue(stats.avgLatencyMicros() >= 0.0);
            assertTrue(stats.p99LatencyMicros() >= 0.0);
            assertTrue(stats.maxLatencyMicros() >= stats.p99LatencyMicros());
        }
    }
}
