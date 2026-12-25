package com.panamamatrix.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.gson.Gson;
import com.panamamatrix.app.R;
import com.panamamatrix.app.databinding.FragmentMonteCarloBinding;
import com.panamamatrix.app.network.PanamaApiService;
import com.panamamatrix.app.viewmodel.MainViewModel;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MonteCarloFragment extends Fragment {

    private FragmentMonteCarloBinding binding;
    private MainViewModel viewModel;
    private OptionInput lastInput;
    private MonteCarloResult lastLocalResult;
    private PanamaApiService.ServerMonteCarloResponse lastServerResult;
    private String lastMode = "LOCAL";
    private boolean serverOnline = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMonteCarloBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        binding.etMcPaths.setText(String.valueOf(viewModel.getSettingsManager().getDefaultMcPaths()));
        binding.btnExampleMc.setOnClickListener(v -> loadExample());
        binding.btnRunMcLocal.setOnClickListener(v -> runSimulation(false));
        binding.btnRunMcServer.setOnClickListener(v -> runSimulation(true));
        binding.btnCancelMc.setOnClickListener(v -> viewModel.cancelMonteCarlo());
        binding.btnSaveMc.setOnClickListener(v -> saveLast());

        viewModel.getBackendConnected().observe(getViewLifecycleOwner(), connected -> {
            serverOnline = Boolean.TRUE.equals(connected);
            binding.btnRunMcServer.setEnabled(serverOnline && !Boolean.TRUE.equals(viewModel.getMcRunning().getValue()));
            binding.tvMcServerBanner.setText(serverOnline
                    ? "Local Engine Ready • Off-Heap Server Connected"
                    : "Local Engine Ready (Server offline — configure URL in Settings to enable off-heap)");
        });

        viewModel.getMcRunning().observe(getViewLifecycleOwner(), running -> {
            boolean isRunning = Boolean.TRUE.equals(running);
            binding.pbMonteCarlo.setVisibility(isRunning ? View.VISIBLE : View.GONE);
            binding.btnCancelMc.setVisibility(isRunning ? View.VISIBLE : View.GONE);
            binding.btnRunMcLocal.setEnabled(!isRunning);
            binding.btnRunMcServer.setEnabled(!isRunning && serverOnline);
        });

        viewModel.getMcProgress().observe(getViewLifecycleOwner(), pct -> {
            if (pct != null) binding.pbMonteCarlo.setProgress(pct);
        });

        viewModel.getMcResult().observe(getViewLifecycleOwner(), res -> {
            if (res == null) return;
            lastLocalResult = res;
            lastServerResult = null;
            lastMode = "LOCAL";
            binding.cardMcResult.setVisibility(View.VISIBLE);
            int p = viewModel.getSettingsManager().getPrecisionDecimals();
            String code = viewModel.getSettingsManager().getPreferredCurrency();
            boolean indian = viewModel.getSettingsManager().isIndianGrouping();
            String f = "%." + p + "f";
            String status = res.isCancelled() ? "CANCELLED EARLY" : "COMPLETED";
            binding.tvMcResult.setText(String.format(Locale.US,
                    "Status: %s (Local Android ART • %s)\n" +
                    "Option Type: %s\n" +
                    "Estimated Price: %s\n" +
                    "Standard Error: \u00B1" + f + "\n" +
                    "95%% Confidence Interval: [%s, %s]\n" +
                    "Paths Completed: %,d  |  Seed: %d\n" +
                    "Execution Time: %.2f ms",
                    status, code, res.getOptionType().name(),
                    com.panamamatrix.app.util.CurrencyManager.formatAnalytical(res.getEstimatedPrice(), code, p, indian),
                    res.getStandardError(),
                    com.panamamatrix.app.util.CurrencyManager.formatAnalytical(res.getConfidenceIntervalLow(), code, p, indian),
                    com.panamamatrix.app.util.CurrencyManager.formatAnalytical(res.getConfidenceIntervalHigh(), code, p, indian),
                    res.getCompletedPaths(), res.getSeed(),
                    res.getExecutionTimeNanos() / 1_000_000.0));

            List<Double> pts = new ArrayList<>();
            for (MonteCarloResult.ConvergencePoint cp : res.getConvergenceHistory()) {
                pts.add(cp.getRunningMeanPrice());
            }
            Double refBs = null;
            if (lastInput != null) {
                BlackScholesResult bs = new BlackScholesEngine().price(lastInput);
                refBs = (res.getOptionType() == OptionType.CALL) ? bs.getCallPrice() : bs.getPutPrice();
            }
            binding.chartMcConvergence.setLineData(pts, refBs);
        });

        viewModel.getServerMcResult().observe(getViewLifecycleOwner(), outcome -> {
            if (outcome == null) return;
            PanamaApiService.ServerMonteCarloResponse r = outcome.response;
            lastServerResult = r;
            lastLocalResult = null;
            lastMode = "SERVER";
            binding.cardMcResult.setVisibility(View.VISIBLE);
            int p = viewModel.getSettingsManager().getPrecisionDecimals();
            String f = "%." + p + "f";
            binding.tvMcResult.setText(String.format(Locale.US,
                    "Engine: %s\n" +
                    "Option Type: %s\n" +
                    "Estimated Price: $" + f + "\n" +
                    "Standard Error: \u00B1" + f + "\n" +
                    "95%% CI: [$" + f + ", $" + f + "]\n" +
                    "Paths: %,d  |  Off-Heap Allocated: %,d KB\n" +
                    "Server Compute: %.2f ms  |  Total Network RTT: %.2f ms",
                    r.executionEngine, r.optionType.name(),
                    r.estimatedPrice, r.standardError,
                    r.confidenceIntervalLow, r.confidenceIntervalHigh,
                    r.completedPaths, r.offHeapBytesAllocated / 1024L,
                    r.executionTimeNanos / 1_000_000.0,
                    outcome.totalRoundTripNanos / 1_000_000.0));
        });

        viewModel.getMcError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
        });

        viewModel.getReuseCalculation().observe(getViewLifecycleOwner(), entity -> {
            if (entity != null && "MONTE_CARLO".equals(entity.calculationType)) {
                OptionInput reused = new Gson().fromJson(entity.inputsJson, OptionInput.class);
                if (reused != null) {
                    binding.etMcStock.setText(String.valueOf(reused.getStockPrice()));
                    binding.etMcStrike.setText(String.valueOf(reused.getStrikePrice()));
                    binding.etMcRate.setText(String.valueOf(reused.getRiskFreeRate() * 100.0));
                    binding.etMcVol.setText(String.valueOf(reused.getVolatility() * 100.0));
                    binding.etMcTime.setText(String.valueOf(reused.getTimeToExpiration()));
                }
                viewModel.clearReuse();
            }
        });
    }

    private void loadExample() {
        binding.etMcStock.setText("100");
        binding.etMcStrike.setText("100");
        binding.etMcRate.setText("5.0");
        binding.etMcVol.setText("20.0");
        binding.etMcTime.setText("1.0");
        binding.etMcPaths.setText("50000");
        binding.etMcSeed.setText("42");
    }

    private void runSimulation(boolean onServer) {
        try {
            double s = parsePositive(binding.etMcStock.getText(), "Stock Price");
            double k = parsePositive(binding.etMcStrike.getText(), "Strike Price");
            double r = parseFinite(binding.etMcRate.getText(), "Rate") / 100.0;
            double sigma = parsePositive(binding.etMcVol.getText(), "Volatility") / 100.0;
            double t = parsePositive(binding.etMcTime.getText(), "Time");
            int paths = Integer.parseInt(requireText(binding.etMcPaths.getText(), "Paths"));
            String seedStr = binding.etMcSeed.getText() == null ? "" : binding.etMcSeed.getText().toString().trim();
            long seed = seedStr.isEmpty() ? System.currentTimeMillis() : Long.parseLong(seedStr);

            OptionType type = binding.toggleMcType.getCheckedButtonId() == R.id.btnMcPut
                    ? OptionType.PUT : OptionType.CALL;
            lastInput = new OptionInput(s, k, r, sigma, t, 0.0);

            if (onServer) viewModel.runMonteCarloServer(lastInput, type, paths, seed);
            else viewModel.runMonteCarloLocal(lastInput, type, paths, seed);
        } catch (Exception e) {
            Toast.makeText(requireContext(), e.getMessage() != null ? e.getMessage() : "Invalid input", Toast.LENGTH_SHORT).show();
        }
    }

    private double parsePositive(CharSequence cs, String field) {
        double v = parseFinite(cs, field);
        if (v <= 0.0) throw new IllegalArgumentException(field + " must be > 0");
        return v;
    }

    private double parseFinite(CharSequence cs, String field) {
        double v = Double.parseDouble(requireText(cs, field));
        if (!Double.isFinite(v)) throw new IllegalArgumentException(field + " must be finite");
        return v;
    }

    private String requireText(CharSequence cs, String field) {
        if (cs == null || cs.toString().trim().isEmpty()) throw new IllegalArgumentException(field + " is required");
        return cs.toString().trim();
    }

    private void saveLast() {
        if (lastInput == null) return;
        if ("LOCAL".equals(lastMode) && lastLocalResult != null) {
            String summary = String.format(Locale.US, "MC %s (%,d paths) -> $%.4f",
                    lastLocalResult.getOptionType().name(), lastLocalResult.getCompletedPaths(), lastLocalResult.getEstimatedPrice());
            viewModel.saveCalculation("MONTE_CARLO", lastInput, lastLocalResult, summary,
                    lastLocalResult.getExecutionTimeNanos(), "LOCAL");
            Toast.makeText(requireContext(), "Saved Local Simulation", Toast.LENGTH_SHORT).show();
        } else if ("SERVER".equals(lastMode) && lastServerResult != null) {
            String summary = String.format(Locale.US, "MC Server %s (%,d paths) -> $%.4f",
                    lastServerResult.optionType.name(), lastServerResult.completedPaths, lastServerResult.estimatedPrice);
            viewModel.saveCalculation("MONTE_CARLO", lastInput, lastServerResult, summary,
                    lastServerResult.executionTimeNanos, "SERVER");
            Toast.makeText(requireContext(), "Saved Server Simulation", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
