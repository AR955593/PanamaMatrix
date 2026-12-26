package com.panamamatrix.app.ui;

import android.content.Intent;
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
import com.panamamatrix.app.util.CurrencyManager;
import com.panamamatrix.app.util.MotionHelper;
import com.panamamatrix.app.viewmodel.MainViewModel;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.OptionInput;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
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
        binding.btnShareBs.setOnClickListener(v -> shareLastResult());
        binding.btnBsCurrency.setOnClickListener(v ->
                CurrencyPickerDialog.show(requireContext(), viewModel.getSettingsManager().getPreferredCurrency(),
                        item -> viewModel.setPreferredCurrency(item.code)));

        viewModel.getPreferredCurrency().observe(getViewLifecycleOwner(), code -> {
            CurrencyManager.CurrencyItem item = CurrencyManager.getItem(code);
            binding.btnBsCurrency.setText(item.code + " (" + item.symbol + ")");
            if (lastResult != null) {
                renderResult(lastResult);
            }
        });

        viewModel.getBsResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            lastResult = result;
            renderResult(result);
        });

        viewModel.getBsError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
        });

        viewModel.getReuseCalculation().observe(getViewLifecycleOwner(), entity -> {
            if (entity != null && "BLACK_SCHOLES".equals(entity.calculationType)) {
                OptionInput reused = new Gson().fromJson(entity.inputsJson, OptionInput.class);
                if (reused != null) fillInputs(reused);
                viewModel.clearReuse();
            }
        });
    }

    private void renderResult(BlackScholesResult result) {
        String code = viewModel.getSettingsManager().getPreferredCurrency();
        int prec = viewModel.getSettingsManager().getPrecisionDecimals();
        boolean indian = viewModel.getSettingsManager().isIndianGrouping();

        binding.cardBsGuide.setVisibility(View.GONE);
        if (binding.cardBsResult.getVisibility() != View.VISIBLE) {
            MotionHelper.revealCard(binding.cardBsResult);
        }
        MotionHelper.animateMonetaryValue(binding.tvCallPrice, result.getCallPrice(), code, prec, indian);
        MotionHelper.animateMonetaryValue(binding.tvPutPrice, result.getPutPrice(), code, prec, indian);

        String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        double execMs = result.getExecutionTimeNanos() / 1_000_000.0;
        double intrinsicCall = lastInput != null ? Math.max(lastInput.getStockPrice() - lastInput.getStrikePrice(), 0.0) : 0.0;
        double timeValCall = Math.max(0.0, result.getCallPrice() - intrinsicCall);
        binding.tvBsDetails.setText(String.format(Locale.US,
                "Denomination: %s\nCall Intrinsic: %s  |  Time Value: %s\nd1: %.6f  |  d2: %.6f\nPut-Call Parity Residual: %.2e\nExecution: %.3f ms (Local Engine)  •  %s",
                code,
                CurrencyManager.formatAnalytical(intrinsicCall, code, prec, indian),
                CurrencyManager.formatAnalytical(timeValCall, code, prec, indian),
                result.getD1(), result.getD2(), result.getPutCallParityResidual(), execMs, ts));

        if (lastInput != null) {
            renderCharts(lastInput);
        }
    }

    private void renderCharts(OptionInput base) {
        BlackScholesEngine engine = new BlackScholesEngine();
        List<Double> callTheo = new ArrayList<>();
        List<Double> putTheo = new ArrayList<>();
        List<Double> callPayoff = new ArrayList<>();
        List<Double> putPayoff = new ArrayList<>();

        double k = base.getStrikePrice();
        int steps = 25;
        for (int i = 0; i <= steps; i++) {
            double spot = k * (0.6 + 0.8 * i / (double) steps);
            BlackScholesResult r = engine.price(new OptionInput(
                    spot, k, base.getRiskFreeRate(), base.getVolatility(),
                    base.getTimeToExpiration(), base.getDividendYield()));
            callTheo.add(r.getCallPrice());
            putTheo.add(r.getPutPrice());
            callPayoff.add(Math.max(spot - k, 0.0));
            putPayoff.add(Math.max(k - spot, 0.0));
        }

        binding.chartBsCurve.setMultiLineData(callTheo, putTheo, "Call Value", "Put Value");
        binding.chartBsPayoff.setMultiLineData(callPayoff, putPayoff, "Call Payoff", "Put Payoff");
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
        binding.cardBsGuide.setVisibility(View.VISIBLE);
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
            if (q < 0.0 || !Double.isFinite(q)) throw new IllegalArgumentException("Dividend yield must be >= 0");

            lastInput = new OptionInput(s, k, r, sigma, t, q);
            viewModel.calculateBlackScholes(lastInput);
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Enter valid numeric values.", Toast.LENGTH_SHORT).show();
        } catch (IllegalArgumentException e) {
            Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveLastResult() {
        if (lastInput == null || lastResult == null) return;
        String code = viewModel.getSettingsManager().getPreferredCurrency();
        int prec = viewModel.getSettingsManager().getPrecisionDecimals();
        boolean indian = viewModel.getSettingsManager().isIndianGrouping();
        String summary = String.format(Locale.US,
                "S=%.2f K=%.2f (%s) -> Call=%s, Put=%s",
                lastInput.getStockPrice(), lastInput.getStrikePrice(), code,
                CurrencyManager.formatAnalytical(lastResult.getCallPrice(), code, prec, indian),
                CurrencyManager.formatAnalytical(lastResult.getPutPrice(), code, prec, indian));
        viewModel.saveCalculation("BLACK_SCHOLES", lastInput, lastResult, summary,
                lastResult.getExecutionTimeNanos(), "LOCAL");
        Toast.makeText(requireContext(), "Saved to History (" + code + ")", Toast.LENGTH_SHORT).show();
    }

    private void shareLastResult() {
        if (lastInput == null || lastResult == null) return;
        String code = viewModel.getSettingsManager().getPreferredCurrency();
        int prec = viewModel.getSettingsManager().getPrecisionDecimals();
        boolean indian = viewModel.getSettingsManager().isIndianGrouping();
        String shareText = String.format(Locale.US,
                "PanamaMatrix Black-Scholes Result (%s)\nS=%.2f, K=%.2f, r=%.2f%%, \u03C3=%.2f%%, T=%.2fy\nCall: %s | Put: %s",
                code, lastInput.getStockPrice(), lastInput.getStrikePrice(),
                lastInput.getRiskFreeRate() * 100.0, lastInput.getVolatility() * 100.0,
                lastInput.getTimeToExpiration(),
                CurrencyManager.formatAnalytical(lastResult.getCallPrice(), code, prec, indian),
                CurrencyManager.formatAnalytical(lastResult.getPutPrice(), code, prec, indian));
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(intent, "Share Option Price"));
    }

    private double parsePositive(CharSequence cs, String field) {
        double v = parseFinite(cs, field);
        if (v <= 0.0) throw new IllegalArgumentException(field + " must be > 0");
        return v;
    }

    private double parseFinite(CharSequence cs, String field) {
        if (cs == null || cs.toString().trim().isEmpty()) throw new IllegalArgumentException(field + " is required");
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
