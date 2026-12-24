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
import com.panamamatrix.app.database.CalculationEntity;
import com.panamamatrix.app.databinding.FragmentDashboardBinding;
import com.panamamatrix.app.util.RuntimeInspector;
import com.panamamatrix.app.viewmodel.MainViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private MainViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        RuntimeInspector.RuntimeSnapshot snap = RuntimeInspector.capture();
        binding.tvDashVectorStatus.setText(snap.vectorApiSupported
                ? "Active on current runtime"
                : "ART: Unsupported (Scalar fallback)");
        binding.tvDashOffHeapStatus.setText(snap.panamaFfmSupported
                ? "FFM Active"
                : "Mobile: Fallback | Server: DirectBuffer");

        viewModel.getBackendStatusText().observe(getViewLifecycleOwner(), status ->
                binding.tvBackendStatus.setText("Backend: " + status));

        binding.btnRefreshBackend.setOnClickListener(v -> viewModel.checkBackendStatus());

        MainActivity act = (MainActivity) requireActivity();
        binding.cardBlackScholes.setOnClickListener(v -> act.navigateToTab(R.id.nav_black_scholes));
        binding.cardGreeks.setOnClickListener(v -> act.navigateToTab(R.id.nav_greeks));
        binding.cardMonteCarlo.setOnClickListener(v -> act.navigateToTab(R.id.nav_monte_carlo));
        binding.cardHistory.setOnClickListener(v -> act.navigateToTab(R.id.nav_history));
        binding.cardPerformance.setOnClickListener(v -> act.openSecondaryFragment(new PerformanceFragment()));
        binding.cardVectorInfo.setOnClickListener(v -> act.openSecondaryFragment(new PerformanceFragment()));
        binding.cardOffHeapInfo.setOnClickListener(v -> act.openSecondaryFragment(new PerformanceFragment()));
        binding.cardSettings.setOnClickListener(v -> act.openSecondaryFragment(new SettingsFragment()));

        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.US);
        viewModel.getRecentHistory(4).observe(getViewLifecycleOwner(), list -> {
            if (list == null || list.isEmpty()) {
                binding.tvRecentCalculations.setText("No saved calculations yet. Run a pricing model and tap Save.");
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                CalculationEntity e = list.get(i);
                sb.append("• [").append(e.calculationType).append(" | ").append(e.executionMode).append("] ")
                        .append(e.summaryText)
                        .append(" (").append(sdf.format(new Date(e.timestampEpochMs))).append(")");
                if (i < list.size() - 1) sb.append("\n\n");
            }
            binding.tvRecentCalculations.setText(sb.toString());
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
