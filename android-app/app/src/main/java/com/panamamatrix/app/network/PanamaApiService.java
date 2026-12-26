package com.panamamatrix.app.network;

import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.OptionType;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;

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

    // --- Auth DTOs ---
    class RegisterBody {
        public String fullName;
        public String email;
        public String password;
        public String preferredCurrency;
    }

    class LoginBody {
        public String email;
        public String password;
    }

    class RefreshBody {
        public String refreshToken;
    }

    class UpdateProfileBody {
        public String fullName;
        public String preferredCurrency;
        public Boolean indianGrouping;
    }

    class ChangePasswordBody {
        public String currentPassword;
        public String newPassword;
    }

    class PasswordResetRequestBody {
        public String email;
    }

    class PasswordResetConfirmBody {
        public String resetToken;
        public String newPassword;
    }

    class UserProfile {
        public Long id;
        public String fullName;
        public String email;
        public String role;
        public String preferredCurrency;
        public boolean indianGrouping;
    }

    class AuthResponse {
        public String accessToken;
        public String refreshToken;
        public long expiresInMs;
        public UserProfile user;
    }

    class PasswordResetRequestResponse {
        public String message;
        public boolean emailDeliveryConfigured;
        public String devResetToken;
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

    @POST("api/v1/auth/register")
    Call<AuthResponse> register(@Body RegisterBody body);

    @POST("api/v1/auth/login")
    Call<AuthResponse> login(@Body LoginBody body);

    @POST("api/v1/auth/refresh")
    Call<AuthResponse> refresh(@Body RefreshBody body);

    @POST("api/v1/auth/logout")
    Call<Map<String, String>> logout(@Body RefreshBody body);

    @GET("api/v1/auth/me")
    Call<UserProfile> getProfile();

    @PUT("api/v1/auth/me")
    Call<UserProfile> updateProfile(@Body UpdateProfileBody body);

    @POST("api/v1/auth/change-password")
    Call<Map<String, String>> changePassword(@Body ChangePasswordBody body);

    @POST("api/v1/auth/password-reset/request")
    Call<PasswordResetRequestResponse> requestPasswordReset(@Body PasswordResetRequestBody body);

    @POST("api/v1/auth/password-reset/confirm")
    Call<Map<String, String>> confirmPasswordReset(@Body PasswordResetConfirmBody body);

    // --- V3.0 HPC Control Center Endpoints ---
    class PortfolioGreeksBody {
        public int size;
        public long seed = 42L;
        public boolean useOffHeap = true;
    }

    class PortfolioRiskResponse {
        public int portfolioSize;
        public String engineMode;
        public double totalMarketValue;
        public double totalDelta;
        public double totalGamma;
        public double totalVegaPerPercent;
        public double totalThetaDaily;
        public double totalRhoPerPercent;
        public long executionTimeNanos;
    }

    class MarketStreamResponse {
        public long producedCount;
        public long consumedCount;
        public long droppedCount;
        public long repricingTriggers;
        public double throughputEventsPerSec;
        public double avgLatencyMicros;
        public double p99LatencyMicros;
        public double maxLatencyMicros;
        public int ringBufferSize;
        public boolean simulatedMarketData;
    }

    @GET("api/v1/hpc/status")
    Call<Map<String, Object>> getHpcStatus();

    @GET("api/v1/hpc/capabilities")
    Call<Map<String, Object>> getHpcCapabilities();

    @GET("api/v1/hpc/memory")
    Call<Map<String, Object>> getHpcMemory();

    @GET("api/v1/hpc/gc")
    Call<Map<String, Object>> getHpcGc();

    @GET("api/v1/hpc/benchmark/results")
    Call<Map<String, Object>> getHpcBenchmarkResults();

    @POST("api/v1/hpc/portfolio/greeks")
    Call<PortfolioRiskResponse> runHpcPortfolioGreeks(@Body PortfolioGreeksBody body);

    @POST("api/v1/hpc/market-stream/run")
    Call<MarketStreamResponse> runHpcMarketStream(@retrofit2.http.Query("events") int events);
}
