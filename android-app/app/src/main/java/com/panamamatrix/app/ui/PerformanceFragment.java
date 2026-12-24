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

import java.util.Locale;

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
        viewModel.getBackendCapabilities().observe(getViewLifecycleOwner(), caps -> renderMetrics());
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
                snap.vmName, snap.vmVersion,
                snap.androidVersion, snap.sdkInt,
                snap.cpuCores, snap.supportedAbis,
                heapUsedMb, heapMaxMb, nativeMb
        ));

        binding.tvOptimizationStatus.setText(String.format(Locale.US,
                "DESKTOP OPTIMIZATION COMPATIBILITY\n\n" +
                "Java Vector API (SIMD): %s\n%s\n\n" +
                "Project Panama FFM (Arena/MemorySegment): %s\n%s",
                snap.vectorApiSupported ? "SUPPORTED" : "UNSUPPORTED",
                snap.vectorApiReason,
                snap.panamaFfmSupported ? "SUPPORTED" : "UNSUPPORTED",
                snap.panamaFfmReason
        ));

        MainViewModel.PerformanceMetrics pm = viewModel.getPerfMetrics();
        StringBuilder timings = new StringBuilder("MEASURED EXECUTION TIMINGS\n\n");
        timings.append("Local Black-Scholes: ").append(formatNanos(pm.lastLocalBsNanos)).append("\n");
        timings.append("Local Greeks: ").append(formatNanos(pm.lastLocalGreeksNanos)).append("\n");
        timings.append("Local Monte Carlo: ").append(formatNanos(pm.lastLocalMcNanos)).append("\n");
        timings.append("Server Off-Heap MC Compute: ").append(formatNanos(pm.lastServerMcNanos)).append("\n");
        timings.append("Server Total Network RTT: ").append(formatNanos(pm.lastServerRoundTripNanos)).append("\n");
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
