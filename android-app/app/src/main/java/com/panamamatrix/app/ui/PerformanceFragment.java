package com.panamamatrix.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.panamamatrix.app.databinding.FragmentPerformanceBinding;
import com.panamamatrix.app.util.RuntimeInspector;
import com.panamamatrix.app.viewmodel.MainViewModel;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.MonteCarloEngine;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.util.Locale;
import java.util.concurrent.Executors;

public class PerformanceFragment extends Fragment {

    private FragmentPerformanceBinding binding;
    private MainViewModel viewModel;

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

        renderMetrics();
        binding.btnRefreshPerf.setOnClickListener(v -> {
            viewModel.checkBackendStatus();
            renderMetrics();
        });
        binding.btnRunBenchmark.setOnClickListener(v -> runRealBenchmark());
        viewModel.getBackendCapabilities().observe(getViewLifecycleOwner(), caps -> renderMetrics());
    }

    private void runRealBenchmark() {
        binding.btnRunBenchmark.setEnabled(false);
        binding.tvBenchmarkOutput.setText("Running real benchmark on background thread...");
        Executors.newSingleThreadExecutor().execute(() -> {
            BlackScholesEngine bs = new BlackScholesEngine();
            MonteCarloEngine mc = new MonteCarloEngine();
            OptionInput in = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);

            long t0 = System.nanoTime();
            double sum = 0.0;
            for (int i = 0; i < 10_000; i++) {
                sum += bs.price(in).getCallPrice();
            }
            long bsMs = (System.nanoTime() - t0) / 1_000_000L;

            long t1 = System.nanoTime();
            var mcRes = mc.simulate(in, OptionType.CALL, 25_000, 42L);
            long mcMs = (System.nanoTime() - t1) / 1_000_000L;

            String report = String.format(Locale.US,
                    "LIVE BENCHMARK RESULT (Android ART)\n" +
                    "• 10,000 Black-Scholes calls: %d ms (avg call=$%.4f)\n" +
                    "• 25,000 Monte Carlo paths: %d ms (price=$%.4f)",
                    bsMs, sum / 10_000.0, mcMs, mcRes.getEstimatedPrice());

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    binding.tvBenchmarkOutput.setText(report);
                    binding.btnRunBenchmark.setEnabled(true);
                    renderMetrics();
                });
            }
        });
    }

    private void renderMetrics() {
        RuntimeInspector.RuntimeSnapshot snap = RuntimeInspector.capture();
        double heapUsedMb = snap.heapUsedBytes / (1024.0 * 1024.0);
        double heapMaxMb = snap.heapMaxBytes / (1024.0 * 1024.0);
        double nativeMb = snap.nativeHeapAllocatedBytes / (1024.0 * 1024.0);

        binding.tvRuntimeInfo.setText(String.format(Locale.US,
                "ANDROID RUNTIME & MEMORY\n\n" +
                "VM: %s (%s)\n" +
                "Android OS: %s (API %d)\n" +
                "CPU Cores: %d  |  ABIs: %s\n" +
                "ART Heap Used: %.2f MB / %.2f MB\n" +
                "Native Heap Allocated: %.2f MB",
                snap.vmName, snap.vmVersion, snap.androidVersion, snap.sdkInt,
                snap.cpuCores, snap.supportedAbis, heapUsedMb, heapMaxMb, nativeMb));

        binding.tvOptimizationStatus.setText(String.format(Locale.US,
                "DESKTOP OPTIMIZATION STATUS\n\n" +
                "Java Vector API (SIMD): %s\n%s\n\n" +
                "Project Panama FFM (Arena/MemorySegment): %s\n%s",
                snap.vectorApiSupported ? "SUPPORTED" : "UNSUPPORTED", snap.vectorApiReason,
                snap.panamaFfmSupported ? "SUPPORTED" : "UNSUPPORTED", snap.panamaFfmReason));

        MainViewModel.PerformanceMetrics pm = viewModel.getPerfMetrics();
        StringBuilder timings = new StringBuilder("MEASURED SESSION TIMINGS\n\n");
        timings.append("Local Black-Scholes: ").append(formatNanos(pm.lastLocalBsNanos)).append("\n");
        timings.append("Local Greeks: ").append(formatNanos(pm.lastLocalGreeksNanos)).append("\n");
        timings.append("Local Monte Carlo: ").append(formatNanos(pm.lastLocalMcNanos)).append("\n");
        timings.append("Server Off-Heap MC: ").append(formatNanos(pm.lastServerMcNanos)).append("\n");
        timings.append("Server Network RTT: ").append(formatNanos(pm.lastServerRoundTripNanos)).append("\n");
        timings.append("Server Off-Heap Buffer: ").append(pm.lastServerOffHeapBytes / 1024L).append(" KB (").append(pm.lastServerEngine).append(")");

        if (viewModel.getBackendCapabilities().getValue() != null) {
            var caps = viewModel.getBackendCapabilities().getValue();
            timings.append("\n\nSPRING BOOT SERVER RUNTIME\n");
            timings.append("Java ").append(caps.javaVersion).append(" (").append(caps.osArch).append(", ").append(caps.availableProcessors).append(" cores)\n");
            timings.append("Direct Off-Heap Buffer: ").append(caps.directOffHeapBufferSupported ? "ACTIVE" : "NO");
        }
        binding.tvTimingsInfo.setText(timings.toString());
    }

    private String formatNanos(long nanos) {
        if (nanos < 0) return "Not executed yet";
        return String.format(Locale.US, "%.3f ms (%,d ns)", nanos / 1_000_000.0, nanos);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
