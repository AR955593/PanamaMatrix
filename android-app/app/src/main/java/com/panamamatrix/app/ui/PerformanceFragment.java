package com.panamamatrix.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.panamamatrix.app.R;
import com.panamamatrix.app.databinding.FragmentPerformanceBinding;
import com.panamamatrix.app.network.ApiClient;
import com.panamamatrix.app.network.PanamaApiService;
import com.panamamatrix.app.util.RuntimeInspector;
import com.panamamatrix.app.viewmodel.MainViewModel;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.GreeksEngine;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class PerformanceFragment extends Fragment {

    private FragmentPerformanceBinding binding;
    private MainViewModel viewModel;
    private int currentTab = 0; // 0=Overview, 1=Portfolio, 2=SIMD, 3=Memory, 4=Market, 5=GC
    private boolean remoteConnected = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPerformanceBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        viewModel.getBackendConnected().observe(getViewLifecycleOwner(), ok -> {
            remoteConnected = Boolean.TRUE.equals(ok);
            binding.tvHpcEngineBadge.setText(remoteConnected
                    ? "LOCAL ANDROID ENGINE + REMOTE HPC ENGINE CONNECTED"
                    : "LOCAL ANDROID ENGINE (Remote HPC Server Disconnected)");
        });

        binding.cgHpcTabs.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipHpcPortfolio)) currentTab = 1;
            else if (checkedIds.contains(R.id.chipHpcSimd)) currentTab = 2;
            else if (checkedIds.contains(R.id.chipHpcMemory)) currentTab = 3;
            else if (checkedIds.contains(R.id.chipHpcMarket)) currentTab = 4;
            else if (checkedIds.contains(R.id.chipHpcGc)) currentTab = 5;
            else currentTab = 0;
            renderTab();
        });

        binding.btnHpcAction.setOnClickListener(v -> executeTabAction());
        renderTab();
    }

    private void renderTab() {
        binding.panelPortfolioControls.setVisibility(currentTab == 1 ? View.VISIBLE : View.GONE);
        binding.cardHpcChart.setVisibility(View.GONE);
        RuntimeInspector.RuntimeSnapshot snap = RuntimeInspector.capture();

        switch (currentTab) {
            case 0 -> {
                binding.btnHpcAction.setText("Refresh Engine Overview");
                binding.tvHpcPrimaryCard.setText(String.format(Locale.US,
                        "LOCAL ANDROID ENGINE\nVM: %s (%s)\nAndroid %s (API %d) • %d cores • %s\nVector API: UNSUPPORTED on ART\nPanama FFM: UNSUPPORTED on ART",
                        snap.vmName, snap.vmVersion, snap.androidVersion, snap.sdkInt, snap.cpuCores, snap.supportedAbis));
                binding.tvHpcSecondaryCard.setText(remoteConnected
                        ? "REMOTE HPC ENGINE: Connected. Tap Refresh to fetch live JDK 25 / SIMD / Native / GC status."
                        : "REMOTE HPC ENGINE: Disconnected. Configure Spring Boot URL in Settings to inspect desktop JDK 25 HPC status.");
            }
            case 1 -> {
                binding.btnHpcAction.setText("Run Portfolio Risk Calculation");
                binding.tvHpcPrimaryCard.setText("Select 1,000 / 10,000 / 100,000 derivatives above and tap Run.");
                binding.tvHpcSecondaryCard.setText(remoteConnected
                        ? "Executes on REMOTE HPC ENGINE (VectorOffHeap SPECIES_256)."
                        : "Server offline: Runs bounded offline scalar fallback on LOCAL ANDROID ENGINE.");
            }
            case 2 -> {
                binding.btnHpcAction.setText("Fetch SIMD Benchmark & Run Local Test");
                binding.tvHpcPrimaryCard.setText("Tap button to compare Local Android Scalar timing and Remote HPC SIMD JMH results.");
                binding.tvHpcSecondaryCard.setText("Never fabricates speedups; reports actual measured timings.");
            }
            case 3 -> {
                binding.btnHpcAction.setText("Inspect Memory & Arena Stats");
                binding.tvHpcPrimaryCard.setText(String.format(Locale.US,
                        "LOCAL ANDROID ENGINE MEMORY\nART Heap Used: %.2f MB / %.2f MB\nNative Heap Allocated: %.2f MB",
                        snap.heapUsedBytes / 1048576.0, snap.heapMaxBytes / 1048576.0, snap.nativeHeapAllocatedBytes / 1048576.0));
                binding.tvHpcSecondaryCard.setText("Tap button to fetch Remote Panama Arena tracked off-heap allocations.");
            }
            case 4 -> {
                binding.btnHpcAction.setText("Run Simulated Disruptor Stream (50k ticks)");
                binding.tvHpcPrimaryCard.setText(remoteConnected
                        ? "REMOTE HPC ENGINE: Ready to run LMAX Disruptor simulated tick stream."
                        : "REMOTE HPC ENGINE DISCONNECTED: LMAX Disruptor pipeline runs on the Spring Boot HPC server.");
                binding.tvHpcSecondaryCard.setText("All market ticks are clearly labeled as simulated.");
            }
            case 5 -> {
                binding.btnHpcAction.setText("Inspect Garbage Collector Metrics");
                binding.tvHpcPrimaryCard.setText("Tap button to fetch live GarbageCollectorMXBean stats from the Remote HPC Engine.");
                binding.tvHpcSecondaryCard.setText("Generational ZGC (-XX:+UseZGC) runs on the desktop JDK 25 backend.");
            }
        }
    }

    private void executeTabAction() {
        binding.btnHpcAction.setEnabled(false);
        String baseUrl = viewModel.getSettingsManager().getBackendUrl();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                PanamaApiService api = ApiClient.getService(baseUrl, requireContext());
                switch (currentTab) {
                    case 0 -> {
                        Response<Map<String, Object>> r = api.getHpcStatus().execute();
                        String msg = r.isSuccessful() && r.body() != null
                                ? "REMOTE HPC ENGINE:\n" + r.body().toString()
                                : "REMOTE HPC ENGINE DISCONNECTED";
                        postUi(() -> binding.tvHpcSecondaryCard.setText(msg));
                    }
                    case 1 -> {
                        int size = getSelectedPortfolioSize();
                        if (remoteConnected) {
                            PanamaApiService.PortfolioGreeksBody body = new PanamaApiService.PortfolioGreeksBody();
                            body.size = size;
                            body.useOffHeap = true;
                            Response<PanamaApiService.PortfolioRiskResponse> r = api.runHpcPortfolioGreeks(body).execute();
                            if (r.isSuccessful() && r.body() != null) {
                                var res = r.body();
                                String txt = String.format(Locale.US,
                                        "REMOTE HPC ENGINE (%s)\nSize: %,d derivatives\nMarket Value: $%,.2f\nDelta: %,.2f | Gamma: %,.2f\nVega(1%%): %,.2f | Theta/d: %,.2f | Rho(1%%): %,.2f\nTime: %.2f ms",
                                        res.engineMode, res.portfolioSize, res.totalMarketValue,
                                        res.totalDelta, res.totalGamma, res.totalVegaPerPercent,
                                        res.totalThetaDaily, res.totalRhoPerPercent, res.executionTimeNanos / 1e6);
                                postUi(() -> binding.tvHpcPrimaryCard.setText(txt));
                                return;
                            }
                        }
                        // Local Android fallback
                        GreeksEngine ge = new GreeksEngine();
                        OptionInput sample = new OptionInput(100, 100, 0.05, 0.20, 1.0, 0.0);
                        long t0 = System.nanoTime();
                        double dSum = 0;
                        for (int i = 0; i < size; i++) dSum += ge.calculate(sample, OptionType.CALL).getDelta();
                        long ms = (System.nanoTime() - t0) / 1_000_000L;
                        String txt = String.format(Locale.US,
                                "LOCAL ANDROID ENGINE (Scalar Fallback)\nProcessed %,d calls in %d ms (%.0f deriv/sec)\nSample Delta sum: %.2f",
                                size, ms, ms > 0 ? (size * 1000.0 / ms) : 0.0, dSum);
                        postUi(() -> binding.tvHpcPrimaryCard.setText(txt));
                    }
                    case 2 -> {
                        BlackScholesEngine bs = new BlackScholesEngine();
                        OptionInput in = new OptionInput(100, 100, 0.05, 0.20, 1.0, 0.0);
                        long t0 = System.nanoTime();
                        for (int i = 0; i < 10_000; i++) bs.price(in);
                        double localMs = (System.nanoTime() - t0) / 1e6;
                        Response<Map<String, Object>> r = api.getHpcBenchmarkResults().execute();
                        String remoteTxt = (r.isSuccessful() && r.body() != null)
                                ? r.body().toString()
                                : "Remote JMH report unavailable (server disconnected).";
                        postUi(() -> {
                            binding.tvHpcPrimaryCard.setText(String.format(Locale.US,
                                    "LOCAL ANDROID ENGINE\n10,000 Scalar Black-Scholes calls: %.2f ms", localMs));
                            binding.tvHpcSecondaryCard.setText("REMOTE HPC BENCHMARKS:\n" + remoteTxt);
                            binding.cardHpcChart.setVisibility(View.VISIBLE);
                            binding.chartHpc.setBarData(Arrays.asList("Local10k"), Arrays.asList(localMs));
                        });
                    }
                    case 3 -> {
                        Response<Map<String, Object>> r = api.getHpcMemory().execute();
                        String txt = (r.isSuccessful() && r.body() != null)
                                ? "REMOTE PANAMA OFF-HEAP STATS:\n" + r.body().toString()
                                : "Remote server disconnected.";
                        postUi(() -> binding.tvHpcSecondaryCard.setText(txt));
                    }
                    case 4 -> {
                        Response<PanamaApiService.MarketStreamResponse> r = api.runHpcMarketStream(50_000).execute();
                        if (r.isSuccessful() && r.body() != null) {
                            var s = r.body();
                            String txt = String.format(Locale.US,
                                    "REMOTE DISRUPTOR (SIMULATED)\nProduced: %,d | Consumed: %,d | Dropped: %,d\nThroughput: %,.0f events/sec\nAvg Latency: %.2f us | P99: %.2f us",
                                    s.producedCount, s.consumedCount, s.droppedCount,
                                    s.throughputEventsPerSec, s.avgLatencyMicros, s.p99LatencyMicros);
                            postUi(() -> binding.tvHpcPrimaryCard.setText(txt));
                        } else {
                            postUi(() -> binding.tvHpcPrimaryCard.setText("Remote HPC server disconnected."));
                        }
                    }
                    case 5 -> {
                        Response<Map<String, Object>> r = api.getHpcGc().execute();
                        String txt = (r.isSuccessful() && r.body() != null)
                                ? "REMOTE JVM GC STATS:\n" + r.body().toString()
                                : "Remote HPC server disconnected.";
                        postUi(() -> binding.tvHpcPrimaryCard.setText(txt));
                    }
                }
            } catch (Exception e) {
                postUi(() -> binding.tvHpcSecondaryCard.setText("Server unreachable: " + e.getMessage()));
            } finally {
                postUi(() -> binding.btnHpcAction.setEnabled(true));
            }
        });
    }

    private int getSelectedPortfolioSize() {
        int id = binding.togglePortfolioSize.getCheckedButtonId();
        if (id == R.id.btnSize1k) return 1_000;
        if (id == R.id.btnSize100k) return 100_000;
        return 10_000;
    }

    private void postUi(Runnable r) {
        if (isAdded()) requireActivity().runOnUiThread(r);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
