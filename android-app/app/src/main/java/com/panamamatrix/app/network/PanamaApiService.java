package com.panamamatrix.app.network;

import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.OptionType;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface PanamaApiService {

    class OptionRequestBody {
        public double stockPrice;
        public double strikePrice;
        public double riskFreeRate;
        public double volatility;
        public double timeToExpiration;
        public double dividendYield;
    }

    class GreeksRequestBody extends OptionRequestBody {
        public OptionType optionType;
    }

    class MonteCarloRequestBody extends OptionRequestBody {
        public OptionType optionType;
        public int numPaths;
        public long seed;
        public boolean useOffHeapBuffer = true;
    }

    class HealthResponse {
        public String status;
        public String service;
        public long timestampEpochMs;
    }

    class CapabilitiesResponse {
        public String javaVersion;
        public String jvmName;
        public String osArch;
        public int availableProcessors;
        public boolean directOffHeapBufferSupported;
        public boolean panamaFfmAvailable;
        public boolean vectorApiAvailable;
        public String notes;
    }

    class ServerMonteCarloResponse {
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

    @GET("api/v1/system/health")
    Call<HealthResponse> getHealth();

    @GET("api/v1/system/capabilities")
    Call<CapabilitiesResponse> getCapabilities();

    @POST("api/v1/pricing/black-scholes")
    Call<BlackScholesResult> calculateBlackScholes(@Body OptionRequestBody body);

    @POST("api/v1/pricing/greeks")
    Call<GreeksResult> calculateGreeks(@Body GreeksRequestBody body);

    @POST("api/v1/pricing/monte-carlo")
    Call<ServerMonteCarloResponse> calculateMonteCarlo(@Body MonteCarloRequestBody body);
}
