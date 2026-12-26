package com.panamamatrix.app.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.panamamatrix.app.database.CalculationDao;
import com.panamamatrix.app.database.CalculationEntity;
import com.panamamatrix.app.database.PanamaDatabase;
import com.panamamatrix.app.network.ApiClient;
import com.panamamatrix.app.network.PanamaApiService;
import com.panamamatrix.app.util.SettingsManager;
import com.panamamatrix.app.util.TokenStorage;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.GreeksEngine;
import com.panamamatrix.pricing.engine.MonteCarloEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import retrofit2.Response;

public class PricingRepository {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final Context appContext;
    private final CalculationDao dao;
    private final SettingsManager settingsManager;
    private final TokenStorage tokenStorage;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final Gson gson = new Gson();

    private final BlackScholesEngine bsEngine = new BlackScholesEngine();
    private final GreeksEngine greeksEngine = new GreeksEngine();
    private final MonteCarloEngine mcEngine = new MonteCarloEngine();

    public PricingRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.dao = PanamaDatabase.getInstance(appContext).calculationDao();
        this.settingsManager = new SettingsManager(appContext);
        this.tokenStorage = new TokenStorage(appContext);
    }

    public LiveData<List<CalculationEntity>> getAllHistory() {
        return dao.getAllLive(tokenStorage.getHistoryOwnerId());
    }

    public LiveData<List<CalculationEntity>> getRecentHistory(int limit) {
        return dao.getRecentLive(tokenStorage.getHistoryOwnerId(), limit);
    }

    public void saveCalculation(CalculationEntity entity) {
        executor.execute(() -> dao.insert(entity));
    }

    public void deleteCalculation(long id) {
        executor.execute(() -> dao.deleteById(id));
    }

    public void clearHistory() {
        String owner = tokenStorage.getHistoryOwnerId();
        executor.execute(() -> dao.clearAll(owner));
    }

    public void calculateBlackScholesLocal(OptionInput input, Callback<BlackScholesResult> cb) {
        executor.execute(() -> {
            try {
                cb.onSuccess(bsEngine.price(input));
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Calculation failed");
            }
        });
    }

    public void calculateGreeksLocal(OptionInput input, OptionType type, Callback<GreeksResult> cb) {
        executor.execute(() -> {
            try {
                cb.onSuccess(greeksEngine.calculate(input, type));
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Calculation failed");
            }
        });
    }

    public void runMonteCarloLocal(
            OptionInput input,
            OptionType type,
            int numPaths,
            long seed,
            AtomicBoolean cancelFlag,
            MonteCarloEngine.ProgressListener progressListener,
            Callback<MonteCarloResult> cb) {
        executor.execute(() -> {
            try {
                cb.onSuccess(mcEngine.simulate(input, type, numPaths, seed, cancelFlag, progressListener));
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Simulation failed");
            }
        });
    }

    public void checkBackendHealth(Callback<PanamaApiService.HealthResponse> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                Response<PanamaApiService.HealthResponse> response = api.getHealth().execute();
                if (response.isSuccessful() && response.body() != null) {
                    cb.onSuccess(response.body());
                } else {
                    cb.onError("HTTP " + response.code() + ": " + response.message());
                }
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Server unreachable");
            }
        });
    }

    public void fetchBackendCapabilities(Callback<PanamaApiService.CapabilitiesResponse> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                Response<PanamaApiService.CapabilitiesResponse> response = api.getCapabilities().execute();
                if (response.isSuccessful() && response.body() != null) {
                    cb.onSuccess(response.body());
                } else {
                    cb.onError("HTTP " + response.code());
                }
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Connection failed");
            }
        });
    }

    public void runMonteCarloServer(
            OptionInput input,
            OptionType type,
            int numPaths,
            long seed,
            Callback<ServerMonteCarloOutcome> cb) {
        executor.execute(() -> {
            long startWall = System.nanoTime();
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                PanamaApiService.MonteCarloRequestBody body = new PanamaApiService.MonteCarloRequestBody();
                body.stockPrice = input.getStockPrice();
                body.strikePrice = input.getStrikePrice();
                body.riskFreeRate = input.getRiskFreeRate();
                body.volatility = input.getVolatility();
                body.timeToExpiration = input.getTimeToExpiration();
                body.dividendYield = input.getDividendYield();
                body.optionType = type;
                body.numPaths = numPaths;
                body.seed = seed;
                body.useOffHeapBuffer = true;

                Response<PanamaApiService.ServerMonteCarloResponse> response =
                        api.calculateMonteCarlo(body).execute();
                long totalRoundTripNanos = System.nanoTime() - startWall;

                if (response.isSuccessful() && response.body() != null) {
                    cb.onSuccess(new ServerMonteCarloOutcome(response.body(), totalRoundTripNanos));
                } else {
                    cb.onError(extractError(response, "Server returned HTTP " + response.code()));
                }
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Server unreachable");
            }
        });
    }

    // --- Authentication Calls ---
    public void login(String email, String password, boolean remember, Callback<PanamaApiService.AuthResponse> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                PanamaApiService.LoginBody body = new PanamaApiService.LoginBody();
                body.email = email;
                body.password = password;
                Response<PanamaApiService.AuthResponse> res = api.login(body).execute();
                if (res.isSuccessful() && res.body() != null) {
                    PanamaApiService.AuthResponse auth = res.body();
                    tokenStorage.saveAuthenticatedSession(
                            auth.accessToken, auth.refreshToken,
                            auth.user.fullName, auth.user.email, remember);
                    if (auth.user.preferredCurrency != null) {
                        settingsManager.setPreferredCurrency(auth.user.preferredCurrency);
                        settingsManager.setIndianGrouping(auth.user.indianGrouping);
                    }
                    cb.onSuccess(auth);
                } else {
                    cb.onError(extractError(res, "Invalid email or password"));
                }
            } catch (Exception e) {
                cb.onError("Cannot reach server at " + settingsManager.getBackendUrl()
                        + " (" + (e.getMessage() != null ? e.getMessage() : "Network error")
                        + "). On a physical phone, configure http://<PC_LAN_IP>:8080/ or use Guest Mode.");
            }
        });
    }

    public void register(String fullName, String email, String password, String preferredCurrency, Callback<PanamaApiService.AuthResponse> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                PanamaApiService.RegisterBody body = new PanamaApiService.RegisterBody();
                body.fullName = fullName;
                body.email = email;
                body.password = password;
                body.preferredCurrency = preferredCurrency;
                Response<PanamaApiService.AuthResponse> res = api.register(body).execute();
                if (res.isSuccessful() && res.body() != null) {
                    PanamaApiService.AuthResponse auth = res.body();
                    tokenStorage.saveAuthenticatedSession(
                            auth.accessToken, auth.refreshToken,
                            auth.user.fullName, auth.user.email, true);
                    cb.onSuccess(auth);
                } else {
                    cb.onError(extractError(res, "Registration failed"));
                }
            } catch (Exception e) {
                cb.onError("Cannot reach server at " + settingsManager.getBackendUrl()
                        + " (" + (e.getMessage() != null ? e.getMessage() : "Network error")
                        + "). On a physical phone, configure http://<PC_LAN_IP>:8080/ or use Guest Mode.");
            }
        });
    }

    public void updateProfile(String fullName, Callback<PanamaApiService.UserProfile> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                PanamaApiService.UpdateProfileBody body = new PanamaApiService.UpdateProfileBody();
                body.fullName = fullName;
                Response<PanamaApiService.UserProfile> res = api.updateProfile(body).execute();
                if (res.isSuccessful() && res.body() != null) {
                    tokenStorage.updateUserName(res.body().fullName);
                    cb.onSuccess(res.body());
                } else {
                    cb.onError(extractError(res, "Profile update failed"));
                }
            } catch (Exception e) {
                cb.onError("Server unreachable: " + e.getMessage());
            }
        });
    }

    public void changePassword(String currentPwd, String newPwd, Callback<String> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                PanamaApiService.ChangePasswordBody body = new PanamaApiService.ChangePasswordBody();
                body.currentPassword = currentPwd;
                body.newPassword = newPwd;
                Response<Map<String, String>> res = api.changePassword(body).execute();
                if (res.isSuccessful()) {
                    cb.onSuccess("Password updated");
                } else {
                    cb.onError(extractError(res, "Password change failed"));
                }
            } catch (Exception e) {
                cb.onError("Server unreachable: " + e.getMessage());
            }
        });
    }

    public void requestPasswordReset(String email, Callback<PanamaApiService.PasswordResetRequestResponse> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                PanamaApiService.PasswordResetRequestBody body = new PanamaApiService.PasswordResetRequestBody();
                body.email = email;
                Response<PanamaApiService.PasswordResetRequestResponse> res = api.requestPasswordReset(body).execute();
                if (res.isSuccessful() && res.body() != null) {
                    cb.onSuccess(res.body());
                } else {
                    cb.onError(extractError(res, "Reset request failed"));
                }
            } catch (Exception e) {
                cb.onError("Server unreachable: " + e.getMessage());
            }
        });
    }

    public void confirmPasswordReset(String token, String newPwd, Callback<String> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                PanamaApiService.PasswordResetConfirmBody body = new PanamaApiService.PasswordResetConfirmBody();
                body.resetToken = token;
                body.newPassword = newPwd;
                Response<Map<String, String>> res = api.confirmPasswordReset(body).execute();
                if (res.isSuccessful()) {
                    cb.onSuccess("Password reset successful");
                } else {
                    cb.onError(extractError(res, "Reset confirmation failed"));
                }
            } catch (Exception e) {
                cb.onError("Server unreachable: " + e.getMessage());
            }
        });
    }

    public void logoutRemoteAndClear() {
        String refresh = tokenStorage.getRefreshToken();
        tokenStorage.clearSession();
        if (refresh != null && !refresh.isEmpty()) {
            executor.execute(() -> {
                try {
                    PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl(), appContext);
                    PanamaApiService.RefreshBody body = new PanamaApiService.RefreshBody();
                    body.refreshToken = refresh;
                    api.logout(body).execute();
                } catch (Exception ignored) {}
            });
        }
    }

    private String extractError(Response<?> res, String fallback) {
        try {
            if (res.errorBody() != null) {
                String raw = res.errorBody().string();
                JsonObject obj = gson.fromJson(raw, JsonObject.class);
                if (obj != null && obj.has("error")) {
                    return obj.get("error").getAsString();
                }
            }
        } catch (Exception ignored) {}
        return fallback;
    }

    public String toJson(Object obj) {
        return gson.toJson(obj);
    }

    public static final class ServerMonteCarloOutcome {
        public final PanamaApiService.ServerMonteCarloResponse response;
        public final long totalRoundTripNanos;

        public ServerMonteCarloOutcome(
                PanamaApiService.ServerMonteCarloResponse response,
                long totalRoundTripNanos) {
            this.response = response;
            this.totalRoundTripNanos = totalRoundTripNanos;
        }
    }
}
