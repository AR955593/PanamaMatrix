package com.panamamatrix.app.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.google.gson.Gson;
import com.panamamatrix.app.database.CalculationDao;
import com.panamamatrix.app.database.CalculationEntity;
import com.panamamatrix.app.database.PanamaDatabase;
import com.panamamatrix.app.network.ApiClient;
import com.panamamatrix.app.network.PanamaApiService;
import com.panamamatrix.app.util.SettingsManager;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.GreeksEngine;
import com.panamamatrix.pricing.engine.MonteCarloEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import retrofit2.Response;

public class PricingRepository {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final CalculationDao dao;
    private final SettingsManager settingsManager;
    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Gson gson = new Gson();

    private final BlackScholesEngine bsEngine = new BlackScholesEngine();
    private final GreeksEngine greeksEngine = new GreeksEngine();
    private final MonteCarloEngine mcEngine = new MonteCarloEngine();

    public PricingRepository(Context context) {
        this.dao = PanamaDatabase.getInstance(context).calculationDao();
        this.settingsManager = new SettingsManager(context);
    }

    public LiveData<List<CalculationEntity>> getAllHistory() {
        return dao.getAllLive();
    }

    public LiveData<List<CalculationEntity>> getRecentHistory(int limit) {
        return dao.getRecentLive(limit);
    }

    public void saveCalculation(CalculationEntity entity) {
        executor.execute(() -> dao.insert(entity));
    }

    public void deleteCalculation(long id) {
        executor.execute(() -> dao.deleteById(id));
    }

    public void clearHistory() {
        executor.execute(dao::clearAll);
    }

    public void calculateBlackScholesLocal(OptionInput input, Callback<BlackScholesResult> cb) {
        executor.execute(() -> {
            try {
                BlackScholesResult res = bsEngine.price(input);
                cb.onSuccess(res);
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Calculation failed");
            }
        });
    }

    public void calculateGreeksLocal(OptionInput input, OptionType type, Callback<GreeksResult> cb) {
        executor.execute(() -> {
            try {
                GreeksResult res = greeksEngine.calculate(input, type);
                cb.onSuccess(res);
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
                MonteCarloResult res = mcEngine.simulate(
                        input, type, numPaths, seed, cancelFlag, progressListener);
                cb.onSuccess(res);
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Simulation failed");
            }
        });
    }

    public void checkBackendHealth(Callback<PanamaApiService.HealthResponse> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl());
                Response<PanamaApiService.HealthResponse> response = api.getHealth().execute();
                if (response.isSuccessful() && response.body() != null) {
                    cb.onSuccess(response.body());
                } else {
                    cb.onError("HTTP " + response.code() + ": " + response.message());
                }
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Connection failed");
            }
        });
    }

    public void fetchBackendCapabilities(Callback<PanamaApiService.CapabilitiesResponse> cb) {
        executor.execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl());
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
                PanamaApiService api = ApiClient.getService(settingsManager.getBackendUrl());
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
                    cb.onError("Server returned HTTP " + response.code());
                }
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Server unreachable");
            }
        });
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
