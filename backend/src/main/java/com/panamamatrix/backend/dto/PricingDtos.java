package com.panamamatrix.backend.dto;

import com.panamamatrix.pricing.model.OptionType;

public final class PricingDtos {

    public static class OptionRequest {
        public double stockPrice;
        public double strikePrice;
        public double riskFreeRate;
        public double volatility;
        public double timeToExpiration;
        public double dividendYield;
    }

    public static class GreeksRequest extends OptionRequest {
        public OptionType optionType = OptionType.CALL;
    }

    public static class MonteCarloRequest extends OptionRequest {
        public OptionType optionType = OptionType.CALL;
        public int numPaths = 50_000;
        public long seed = 42L;
        public boolean useOffHeapBuffer = true;
    }

    public static class HealthResponse {
        public String status;
        public String service;
        public long timestampEpochMs;

        public HealthResponse(String status, String service, long timestampEpochMs) {
            this.status = status;
            this.service = service;
            this.timestampEpochMs = timestampEpochMs;
        }
    }

    public static class CapabilitiesResponse {
        public String javaVersion;
        public String jvmName;
        public String osArch;
        public int availableProcessors;
        public boolean directOffHeapBufferSupported;
        public boolean panamaFfmAvailable;
        public boolean vectorApiAvailable;
        public String notes;
    }

    public static class ServerMonteCarloResponse {
        public OptionType optionType;
        public double estimatedPrice;
        public double standardError;
        public double confidenceIntervalLow;
        public double confidenceIntervalHigh;
        public int completedPaths;
        public long seed;
        public long executionTimeNanos;
        public String executionEngine;
        public long offHeapBytesAllocated;
    }
}
