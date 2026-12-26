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
import com.panamamatrix.app.util.TokenStorage;
import com.panamamatrix.app.viewmodel.MainViewModel;

import java.text.SimpleDateFormat;
import java.util.Arrays;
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

        TokenStorage ts = viewModel.getTokenStorage();
        binding.tvDashGreeting.setText(ts.isAuthenticated() ? "Hello, " + ts.getUserName() : "Quantitative Workspace");
        binding.tvDashAccountBadge.setText(ts.isAuthenticated()
                ? "Authenticated (" + ts.getUserEmail() + ")"
                : "Guest workspace • Local engine ready");

        viewModel.getBackendStatusText().observe(getViewLifecycleOwner(), status ->
                binding.tvBackendStatus.setText("Engine Status: " + status));

        viewModel.getPreferredCurrency().observe(getViewLifecycleOwner(), code -> {
            com.panamamatrix.app.util.CurrencyManager.CurrencyItem item =
                    com.panamamatrix.app.util.CurrencyManager.getItem(code);
            binding.btnDashCurrency.setText(item.code + " (" + item.symbol + ")");
        });

        binding.btnDashCurrency.setOnClickListener(v ->
                CurrencyPickerDialog.show(requireContext(), viewModel.getSettingsManager().getPreferredCurrency(),
                        item -> viewModel.setPreferredCurrency(item.code)));

        binding.btnRefreshBackend.setOnClickListener(v -> viewModel.checkBackendStatus());

        MainActivity act = (MainActivity) requireActivity();
        binding.btnDashProfile.setOnClickListener(v -> act.openSecondaryFragment(new ProfileFragment()));
        binding.cardBlackScholes.setOnClickListener(v -> act.navigateToTab(R.id.nav_black_scholes));
        binding.cardGreeks.setOnClickListener(v -> act.navigateToTab(R.id.nav_greeks));
        binding.cardMonteCarlo.setOnClickListener(v -> act.navigateToTab(R.id.nav_monte_carlo));
        binding.cardPerformance.setOnClickListener(v -> act.openSecondaryFragment(new PerformanceFragment()));
        binding.btnStartFirstCalc.setOnClickListener(v -> act.navigateToTab(R.id.nav_black_scholes));

        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.US);
        viewModel.getAllHistory().observe(getViewLifecycleOwner(), list -> {
            if (list == null || list.isEmpty()) {
                binding.tvTotalCalculations.setText("Saved Calculations: 0");
                binding.tvRecentCalculations.setText("No saved calculations yet. Run Black-Scholes, Greeks, or Monte Carlo to build your quantitative log.");
                binding.chartDashHistory.setVisibility(View.GONE);
                binding.btnStartFirstCalc.setVisibility(View.VISIBLE);
                return;
            }

            binding.tvTotalCalculations.setText("Saved Calculations: " + list.size());
            CalculationEntity latest = list.get(0);
            binding.tvRecentCalculations.setText(String.format(Locale.US,
                    "Last Run: [%s • %s] %s (%s)",
                    latest.calculationType, latest.executionMode,
                    latest.summaryText, sdf.format(new Date(latest.timestampEpochMs))));

            double bsCount = 0, greeksCount = 0, mcCount = 0;
            for (CalculationEntity e : list) {
                if ("BLACK_SCHOLES".equals(e.calculationType)) bsCount++;
                else if ("GREEKS".equals(e.calculationType)) greeksCount++;
                else if ("MONTE_CARLO".equals(e.calculationType)) mcCount++;
            }
            binding.chartDashHistory.setVisibility(View.VISIBLE);
            binding.chartDashHistory.setBarData(
                    Arrays.asList("Black-Scholes", "Greeks", "Monte Carlo"),
                    Arrays.asList(bsCount, greeksCount, mcCount)
            );
            binding.btnStartFirstCalc.setVisibility(View.GONE);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
