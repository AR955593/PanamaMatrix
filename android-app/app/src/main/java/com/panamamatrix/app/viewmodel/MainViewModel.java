package com.panamamatrix.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.panamamatrix.app.database.CalculationEntity;
import com.panamamatrix.app.network.PanamaApiService;
import com.panamamatrix.app.repository.PricingRepository;
import com.panamamatrix.app.util.SettingsManager;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainViewModel extends AndroidViewModel {

    public static final class PerformanceMetrics {
        public long lastLocalBsNanos = -1;
        public long lastLocalGreeksNanos = -1;
        public long lastLocalMcNanos = -1;
        public long lastServerMcNanos = -1;
        public long lastServerRoundTripNanos = -1;
        public long lastServerOffHeapBytes = 0;
        public String lastServerEngine = "Not executed";
    }

    private final PricingRepository repository;
    private final SettingsManager settingsManager;

    private final MutableLiveData<BlackScholesResult> bsResult = new MutableLiveData<>();
    private final MutableLiveData<String> bsError = new MutableLiveData<>();

    private final MutableLiveData<GreeksResult> greeksResult = new MutableLiveData<>();
    private final MutableLiveData<String> greeksError = new MutableLiveData<>();

    private final MutableLiveData<MonteCarloResult> mcResult = new MutableLiveData<>();
    private final MutableLiveData<String> mcError = new MutableLiveData<>();
    private final MutableLiveData<Integer> mcProgress = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> mcRunning = new MutableLiveData<>(false);
    private final MutableLiveData<PricingRepository.ServerMonteCarloOutcome> serverMcResult = new MutableLiveData<>();

    private final MutableLiveData<Boolean> backendConnected = new MutableLiveData<>(false);
    private final MutableLiveData<String> backendStatusText = new MutableLiveData<>("Offline / Not checked");
    private final MutableLiveData<PanamaApiService.CapabilitiesResponse> backendCapabilities = new MutableLiveData<>();

    private final MutableLiveData<CalculationEntity> reuseCalculation = new MutableLiveData<>();
    private final PerformanceMetrics perfMetrics = new PerformanceMetrics();
    private AtomicBoolean mcCancelFlag = new AtomicBoolean(false);

    public MainViewModel(@NonNull Application application) {
        super(application);
        this.repository = new PricingRepository(application);
        this.settingsManager = new SettingsManager(application);
    }

    public SettingsManager getSettingsManager() { return settingsManager; }
    public PerformanceMetrics getPerfMetrics() { return perfMetrics; }

    public LiveData<List<CalculationEntity>> getAllHistory() { return repository.getAllHistory(); }
    public LiveData<List<CalculationEntity>> getRecentHistory(int limit) { return repository.getRecentHistory(limit); }

    public LiveData<BlackScholesResult> getBsResult() { return bsResult; }
    public LiveData<String> getBsError() { return bsError; }
    public LiveData<GreeksResult> getGreeksResult() { return greeksResult; }
    public LiveData<String> getGreeksError() { return greeksError; }
    public LiveData<MonteCarloResult> getMcResult() { return mcResult; }
    public LiveData<String> getMcError() { return mcError; }
    public LiveData<Integer> getMcProgress() { return mcProgress; }
    public LiveData<Boolean> getMcRunning() { return mcRunning; }
    public LiveData<PricingRepository.ServerMonteCarloOutcome> getServerMcResult() { return serverMcResult; }
    public LiveData<Boolean> getBackendConnected() { return backendConnected; }
    public LiveData<String> getBackendStatusText() { return backendStatusText; }
    public LiveData<PanamaApiService.CapabilitiesResponse> getBackendCapabilities() { return backendCapabilities; }
    public LiveData<CalculationEntity> getReuseCalculation() { return reuseCalculation; }

    public void calculateBlackScholes(OptionInput input) {
        bsError.postValue(null);
        repository.calculateBlackScholesLocal(input, new PricingRepository.Callback<>() {
            @Override
            public void onSuccess(BlackScholesResult result) {
                perfMetrics.lastLocalBsNanos = result.getExecutionTimeNanos();
                bsResult.postValue(result);
            }

            @Override
            public void onError(String message) {
                bsError.postValue(message);
            }
        });
    }

    public void calculateGreeks(OptionInput input, OptionType type) {
        greeksError.postValue(null);
        repository.calculateGreeksLocal(input, type, new PricingRepository.Callback<>() {
            @Override
            public void onSuccess(GreeksResult result) {
                perfMetrics.lastLocalGreeksNanos = result.getExecutionTimeNanos();
                greeksResult.postValue(result);
            }

            @Override
            public void onError(String message) {
                greeksError.postValue(message);
            }
        });
    }

    public void runMonteCarloLocal(OptionInput input, OptionType type, int paths, long seed) {
        mcError.postValue(null);
        mcRunning.postValue(true);
        mcProgress.postValue(0);
        mcCancelFlag = new AtomicBoolean(false);

        repository.runMonteCarloLocal(
                input,
                type,
                paths,
                seed,
                mcCancelFlag,
                (completed, total, estimate) -> {
                    int pct = (int) ((completed * 100L) / Math.max(1, total));
                    mcProgress.postValue(pct);
                },
                new PricingRepository.Callback<>() {
                    @Override
                    public void onSuccess(MonteCarloResult result) {
                        perfMetrics.lastLocalMcNanos = result.getExecutionTimeNanos();
                        mcRunning.postValue(false);
                        mcProgress.postValue(100);
                        mcResult.postValue(result);
                    }

                    @Override
                    public void onError(String message) {
                        mcRunning.postValue(false);
                        mcError.postValue(message);
                    }
                }
        );
    }

    public void runMonteCarloServer(OptionInput input, OptionType type, int paths, long seed) {
        mcError.postValue(null);
        mcRunning.postValue(true);
        repository.runMonteCarloServer(input, type, paths, seed, new PricingRepository.Callback<>() {
            @Override
            public void onSuccess(PricingRepository.ServerMonteCarloOutcome outcome) {
                perfMetrics.lastServerMcNanos = outcome.response.executionTimeNanos;
                perfMetrics.lastServerRoundTripNanos = outcome.totalRoundTripNanos;
                perfMetrics.lastServerOffHeapBytes = outcome.response.offHeapBytesAllocated;
                perfMetrics.lastServerEngine = outcome.response.executionEngine;
                mcRunning.postValue(false);
                serverMcResult.postValue(outcome);
            }

            @Override
            public void onError(String message) {
                mcRunning.postValue(false);
                mcError.postValue("Server error: " + message);
            }
        });
    }

    public void cancelMonteCarlo() {
        mcCancelFlag.set(true);
    }

    public void checkBackendStatus() {
        backendStatusText.postValue("Checking connection...");
        repository.checkBackendHealth(new PricingRepository.Callback<>() {
            @Override
            public void onSuccess(PanamaApiService.HealthResponse result) {
                backendConnected.postValue(true);
                backendStatusText.postValue("Connected (" + result.status + ")");
                fetchBackendCapabilities();
            }

            @Override
            public void onError(String message) {
                backendConnected.postValue(false);
                backendStatusText.postValue("Offline (" + message + ")");
            }
        });
    }

    public void fetchBackendCapabilities() {
        repository.fetchBackendCapabilities(new PricingRepository.Callback<>() {
            @Override
            public void onSuccess(PanamaApiService.CapabilitiesResponse result) {
                backendCapabilities.postValue(result);
            }

            @Override
            public void onError(String message) {
                // Ignore if offline
            }
        });
    }

    public void saveCalculation(
            String type,
            Object inputs,
            Object outputs,
            String summary,
            long execNanos,
            String mode) {
        CalculationEntity entity = new CalculationEntity(
                type,
                repository.toJson(inputs),
                repository.toJson(outputs),
                summary,
                execNanos,
                System.currentTimeMillis(),
                mode
        );
        repository.saveCalculation(entity);
    }

    public void deleteHistoryItem(long id) {
        repository.deleteCalculation(id);
    }

    public void clearHistory() {
        repository.clearHistory();
    }

    public void requestReuse(CalculationEntity entity) {
        reuseCalculation.setValue(entity);
    }

    public void clearReuse() {
        reuseCalculation.setValue(null);
    }
}
