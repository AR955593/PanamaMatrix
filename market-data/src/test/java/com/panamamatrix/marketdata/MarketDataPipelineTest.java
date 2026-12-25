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
}
