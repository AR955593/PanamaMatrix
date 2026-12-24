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
import com.panamamatrix.app.databinding.FragmentGreeksBinding;
import com.panamamatrix.app.viewmodel.MainViewModel;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.util.Arrays;
import java.util.Locale;

public class GreeksFragment extends Fragment {

    private FragmentGreeksBinding binding;
    private MainViewModel viewModel;
    private OptionInput lastInput;
    private GreeksResult lastResult;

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

        viewModel.getGreeksResult().observe(getViewLifecycleOwner(), res -> {
            if (res == null) return;
            lastResult = res;
            binding.cardGreeksResult.setVisibility(View.VISIBLE);
            int p = viewModel.getSettingsManager().getPrecisionDecimals();
            String f = "%." + p + "f";
            String text = String.format(Locale.US,
                    "%s Option Price: $" + f + "\n\n" +
                    "Delta (\u0394): " + f + " (price change per $1 underlying move)\n" +
                    "Gamma (\u0393): " + f + " (Delta change per $1 underlying move)\n" +
                    "Theta (\u0398) Annual: " + f + " / yr  |  Daily: " + f + " / day\n" +
                    "Vega (\u03BD) Per 1%%: " + f + "  |  Per Unit: " + f + "\n" +
                    "Rho (\u03C1) Per 1%%: " + f + "  |  Per Unit: " + f + "\n\n" +
                    "Execution: %.3f ms (Local pricing-core)",
                    res.getOptionType().name(),
                    res.getOptionPrice(),
                    res.getDelta(),
                    res.getGamma(),
                    res.getThetaAnnual(),
                    res.getThetaDaily(),
                    res.getVegaPerPercent(),
                    res.getVegaPerUnit(),
                    res.getRhoPerPercent(),
                    res.getRhoPerUnit(),
                    res.getExecutionTimeNanos() / 1_000_000.0
            );
            binding.tvGreeksOutput.setText(text);
            binding.chartGreeks.setBarData(
                    Arrays.asList("Delta", "Gamma", "Theta/d", "Vega1%", "Rho1%"),
                    Arrays.asList(res.getDelta(), res.getGamma(), res.getThetaDaily(), res.getVegaPerPercent(), res.getRhoPerPercent())
            );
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

            OptionType type = binding.rbGreeksPut.isChecked() ? OptionType.PUT : OptionType.CALL;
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
