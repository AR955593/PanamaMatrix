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
import com.panamamatrix.app.databinding.FragmentBlackScholesBinding;
import com.panamamatrix.app.viewmodel.MainViewModel;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.OptionInput;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BlackScholesFragment extends Fragment {

    private FragmentBlackScholesBinding binding;
    private MainViewModel viewModel;
    private OptionInput lastInput;
    private BlackScholesResult lastResult;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentBlackScholesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        binding.btnExampleBs.setOnClickListener(v -> loadExample());
        binding.btnResetBs.setOnClickListener(v -> resetForm());
        binding.btnCalculateBs.setOnClickListener(v -> submitCalculation());
        binding.btnSaveBs.setOnClickListener(v -> saveLastResult());

        viewModel.getBsResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            lastResult = result;
            int prec = viewModel.getSettingsManager().getPrecisionDecimals();
            String fmt = "%." + prec + "f";
            binding.cardBsResult.setVisibility(View.VISIBLE);
            binding.tvCallPrice.setText("$" + String.format(Locale.US, fmt, result.getCallPrice()));
            binding.tvPutPrice.setText("$" + String.format(Locale.US, fmt, result.getPutPrice()));

            String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
            double execMs = result.getExecutionTimeNanos() / 1_000_000.0;
            binding.tvBsDetails.setText(String.format(Locale.US,
                    "d1: %.6f  |  d2: %.6f\nPut-Call Parity Residual: %.2e\nExecution Time: %.3f ms\nTimestamp: %s\nMethod: Local Java pricing-core (Offline)",
                    result.getD1(), result.getD2(), result.getPutCallParityResidual(), execMs, ts));
        });

        viewModel.getBsError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) {
                Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
            }
        });

        viewModel.getReuseCalculation().observe(getViewLifecycleOwner(), entity -> {
            if (entity != null && "BLACK_SCHOLES".equals(entity.calculationType)) {
                OptionInput reused = new Gson().fromJson(entity.inputsJson, OptionInput.class);
                if (reused != null) {
                    fillInputs(reused);
                }
                viewModel.clearReuse();
            }
        });
    }

    private void loadExample() {
        binding.etStock.setText("100");
        binding.etStrike.setText("100");
        binding.etRate.setText("5.0");
        binding.etVol.setText("20.0");
        binding.etTime.setText("1.0");
        binding.etDividend.setText("0.0");
    }

    private void fillInputs(OptionInput in) {
        binding.etStock.setText(String.valueOf(in.getStockPrice()));
        binding.etStrike.setText(String.valueOf(in.getStrikePrice()));
        binding.etRate.setText(String.valueOf(in.getRiskFreeRate() * 100.0));
        binding.etVol.setText(String.valueOf(in.getVolatility() * 100.0));
        binding.etTime.setText(String.valueOf(in.getTimeToExpiration()));
        binding.etDividend.setText(String.valueOf(in.getDividendYield() * 100.0));
    }

    private void resetForm() {
        binding.etStock.setText("");
        binding.etStrike.setText("");
        binding.etRate.setText("");
        binding.etVol.setText("");
        binding.etTime.setText("");
        binding.etDividend.setText("");
        binding.cardBsResult.setVisibility(View.GONE);
    }

    private void submitCalculation() {
        try {
            double s = parsePositive(binding.etStock.getText(), "Stock Price");
            double k = parsePositive(binding.etStrike.getText(), "Strike Price");
            double r = parseFinite(binding.etRate.getText(), "Risk-Free Rate") / 100.0;
            double sigma = parsePositive(binding.etVol.getText(), "Volatility") / 100.0;
            double t = parsePositive(binding.etTime.getText(), "Time to Expiry");
            String divStr = binding.etDividend.getText() == null ? "" : binding.etDividend.getText().toString().trim();
            double q = divStr.isEmpty() ? 0.0 : Double.parseDouble(divStr) / 100.0;
            if (q < 0.0 || !Double.isFinite(q)) {
                throw new IllegalArgumentException("Dividend yield must be >= 0");
            }

            lastInput = new OptionInput(s, k, r, sigma, t, q);
            viewModel.calculateBlackScholes(lastInput);
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Please enter valid numeric values.", Toast.LENGTH_SHORT).show();
        } catch (IllegalArgumentException e) {
            Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveLastResult() {
        if (lastInput == null || lastResult == null) return;
        String summary = String.format(Locale.US,
                "S=%.2f K=%.2f -> Call=$%.4f, Put=$%.4f",
                lastInput.getStockPrice(), lastInput.getStrikePrice(),
                lastResult.getCallPrice(), lastResult.getPutPrice());
        viewModel.saveCalculation("BLACK_SCHOLES", lastInput, lastResult, summary,
                lastResult.getExecutionTimeNanos(), "LOCAL");
        Toast.makeText(requireContext(), "Saved to History", Toast.LENGTH_SHORT).show();
    }

    private double parsePositive(CharSequence cs, String field) {
        double v = parseFinite(cs, field);
        if (v <= 0.0) throw new IllegalArgumentException(field + " must be > 0");
        return v;
    }

    private double parseFinite(CharSequence cs, String field) {
        if (cs == null || cs.toString().trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        double v = Double.parseDouble(cs.toString().trim());
        if (!Double.isFinite(v)) {
            throw new IllegalArgumentException(field + " must be finite");
        }
        return v;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
