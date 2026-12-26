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
import com.panamamatrix.app.databinding.FragmentGreeksBinding;
import com.panamamatrix.app.viewmodel.MainViewModel;
import com.panamamatrix.pricing.engine.GreeksEngine;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GreeksFragment extends Fragment {

    private FragmentGreeksBinding binding;
    private MainViewModel viewModel;
    private OptionInput lastInput;
    private GreeksResult lastResult;
    private String selectedMetric = "DELTA";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGreeksBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        binding.btnExampleGreeks.setOnClickListener(v -> loadExample());
        binding.btnCalculateGreeks.setOnClickListener(v -> submit());
        binding.btnSaveGreeks.setOnClickListener(v -> saveLast());

        binding.cgGreekMetric.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipGreekGamma)) selectedMetric = "GAMMA";
            else if (checkedIds.contains(R.id.chipGreekVega)) selectedMetric = "VEGA";
            else if (checkedIds.contains(R.id.chipGreekTheta)) selectedMetric = "THETA";
            else selectedMetric = "DELTA";
            if (lastInput != null && lastResult != null) {
                renderSensitivityCurve(lastInput, lastResult.getOptionType());
            }
        });

        viewModel.getGreeksResult().observe(getViewLifecycleOwner(), res -> {
            if (res == null) return;
            lastResult = res;
            binding.cardGreeksResult.setVisibility(View.VISIBLE);
            int p = viewModel.getSettingsManager().getPrecisionDecimals();
            String code = viewModel.getSettingsManager().getPreferredCurrency();
            boolean indian = viewModel.getSettingsManager().isIndianGrouping();
            String f = "%." + p + "f";
            String fairVal = com.panamamatrix.app.util.CurrencyManager.formatAnalytical(res.getOptionPrice(), code, p, indian);
            String text = String.format(Locale.US,
                    "%s Option Fair Value (%s): %s\n\n" +
                    "Delta (\u0394): " + f + "  (dimensionless, price change per 1 unit underlying)\n" +
                    "Gamma (\u0393): " + f + "  (Delta change per 1 unit underlying)\n" +
                    "Theta (\u0398): " + f + "/yr  |  " + f + "/day (time decay)\n" +
                    "Vega (\u03BD): " + f + " per 1%% vol  |  " + f + " per unit\n" +
                    "Rho (\u03C1): " + f + " per 1%% rate  |  " + f + " per unit\n\n" +
                    "Execution: %.3f ms (Local pricing-core)",
                    res.getOptionType().name(), code, fairVal,
                    res.getDelta(), res.getGamma(),
                    res.getThetaAnnual(), res.getThetaDaily(),
                    res.getVegaPerPercent(), res.getVegaPerUnit(),
                    res.getRhoPerPercent(), res.getRhoPerUnit(),
                    res.getExecutionTimeNanos() / 1_000_000.0);
            binding.tvGreeksOutput.setText(text);
            if (lastInput != null) {
                renderSensitivityCurve(lastInput, res.getOptionType());
            }
        });

        viewModel.getGreeksError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
        });

        viewModel.getReuseCalculation().observe(getViewLifecycleOwner(), entity -> {
            if (entity != null && "GREEKS".equals(entity.calculationType)) {
                OptionInput reused = new Gson().fromJson(entity.inputsJson, OptionInput.class);
                if (reused != null) {
                    binding.etGreeksStock.setText(String.valueOf(reused.getStockPrice()));
                    binding.etGreeksStrike.setText(String.valueOf(reused.getStrikePrice()));
                    binding.etGreeksRate.setText(String.valueOf(reused.getRiskFreeRate() * 100.0));
                    binding.etGreeksVol.setText(String.valueOf(reused.getVolatility() * 100.0));
                    binding.etGreeksTime.setText(String.valueOf(reused.getTimeToExpiration()));
                    binding.etGreeksDividend.setText(String.valueOf(reused.getDividendYield() * 100.0));
                }
                viewModel.clearReuse();
            }
        });
    }

    private void renderSensitivityCurve(OptionInput base, OptionType type) {
        GreeksEngine engine = new GreeksEngine();
        List<Double> pts = new ArrayList<>();
        double k = base.getStrikePrice();
        for (int i = 0; i <= 24; i++) {
            double spot = k * (0.6 + 0.8 * i / 24.0);
            GreeksResult g = engine.calculate(new OptionInput(
                    spot, k, base.getRiskFreeRate(), base.getVolatility(),
                    base.getTimeToExpiration(), base.getDividendYield()), type);
            switch (selectedMetric) {
                case "GAMMA": pts.add(g.getGamma()); break;
                case "VEGA": pts.add(g.getVegaPerPercent()); break;
                case "THETA": pts.add(g.getThetaDaily()); break;
                default: pts.add(g.getDelta()); break;
            }
        }
        binding.chartGreeks.setLineData(pts, null);
    }

    private void loadExample() {
        binding.etGreeksStock.setText("100");
        binding.etGreeksStrike.setText("100");
        binding.etGreeksRate.setText("5.0");
        binding.etGreeksVol.setText("20.0");
        binding.etGreeksTime.setText("1.0");
        binding.etGreeksDividend.setText("0.0");
    }

    private void submit() {
        try {
            double s = parsePositive(binding.etGreeksStock.getText(), "Stock Price");
            double k = parsePositive(binding.etGreeksStrike.getText(), "Strike Price");
            double r = parseFinite(binding.etGreeksRate.getText(), "Rate") / 100.0;
            double sigma = parsePositive(binding.etGreeksVol.getText(), "Volatility") / 100.0;
            double t = parsePositive(binding.etGreeksTime.getText(), "Time");
            String div = binding.etGreeksDividend.getText() == null ? "" : binding.etGreeksDividend.getText().toString().trim();
            double q = div.isEmpty() ? 0.0 : Double.parseDouble(div) / 100.0;

            OptionType type = binding.toggleGreeksType.getCheckedButtonId() == R.id.btnGreeksPut
                    ? OptionType.PUT : OptionType.CALL;
            lastInput = new OptionInput(s, k, r, sigma, t, q);
            viewModel.calculateGreeks(lastInput, type);
        } catch (Exception e) {
            Toast.makeText(requireContext(), e.getMessage() != null ? e.getMessage() : "Invalid input", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveLast() {
        if (lastInput == null || lastResult == null) return;
        String summary = String.format(Locale.US, "%s S=%.2f Delta=%.4f Gamma=%.4f",
                lastResult.getOptionType().name(), lastInput.getStockPrice(),
                lastResult.getDelta(), lastResult.getGamma());
        viewModel.saveCalculation("GREEKS", lastInput, lastResult, summary,
                lastResult.getExecutionTimeNanos(), "LOCAL");
        Toast.makeText(requireContext(), "Saved to History", Toast.LENGTH_SHORT).show();
    }

    private double parsePositive(CharSequence cs, String field) {
        double v = parseFinite(cs, field);
        if (v <= 0.0) throw new IllegalArgumentException(field + " must be > 0");
        return v;
    }

    private double parseFinite(CharSequence cs, String field) {
        if (cs == null || cs.toString().trim().isEmpty()) throw new IllegalArgumentException(field + " required");
        double v = Double.parseDouble(cs.toString().trim());
        if (!Double.isFinite(v)) throw new IllegalArgumentException(field + " must be finite");
        return v;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
