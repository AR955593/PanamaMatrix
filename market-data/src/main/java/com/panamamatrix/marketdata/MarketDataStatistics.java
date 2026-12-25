package com.panamamatrix.marketdata;

/**
 * Measured statistics from the LMAX Disruptor market data pipeline.
 */
public record MarketDataStatistics(
        long producedCount,
        long consumedCount,
        long droppedCount,
        long repricingTriggers,
        long elapsedNanos,
        double throughputEventsPerSec,
        double avgLatencyMicros,
        double p99LatencyMicros,
        double maxLatencyMicros,
        int ringBufferSize,
        boolean simulatedMarketData
) {}
