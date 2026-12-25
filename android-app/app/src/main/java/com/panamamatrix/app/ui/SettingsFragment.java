package com.panamamatrix.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.panamamatrix.app.databinding.FragmentSettingsBinding;
import com.panamamatrix.app.util.SettingsManager;
import com.panamamatrix.app.util.ThemeManager;
import com.panamamatrix.app.viewmodel.MainViewModel;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private MainViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        SettingsManager sm = viewModel.getSettingsManager();

        int theme = sm.getThemeMode();
        if (theme == SettingsManager.THEME_LIGHT) binding.rbThemeLight.setChecked(true);
        else if (theme == SettingsManager.THEME_DARK) binding.rbThemeDark.setChecked(true);
        else binding.rbThemeSystem.setChecked(true);

        binding.etBackendUrl.setText(sm.getBackendUrl());
        binding.etDefaultPaths.setText(String.valueOf(sm.getDefaultMcPaths()));
        binding.etPrecision.setText(String.valueOf(sm.getPrecisionDecimals()));
        binding.switchIndianGrouping.setChecked(sm.isIndianGrouping());

        viewModel.getPreferredCurrency().observe(getViewLifecycleOwner(), code -> {
            var item = com.panamamatrix.app.util.CurrencyManager.getItem(code);
            binding.btnSettingsCurrency.setText("Preferred Currency: " + item.code + " (" + item.symbol + ")");
        });

        binding.btnSettingsCurrency.setOnClickListener(v ->
                CurrencyPickerDialog.show(requireContext(), sm.getPreferredCurrency(),
                        item -> viewModel.setPreferredCurrency(item.code)));

        binding.switchIndianGrouping.setOnCheckedChangeListener((btn, checked) ->
                sm.setIndianGrouping(checked));

        viewModel.getBackendStatusText().observe(getViewLifecycleOwner(), s ->
                binding.tvConnectionResult.setText("Status: " + s));

        binding.btnTestConnection.setOnClickListener(v -> {
            String url = binding.etBackendUrl.getText() == null ? "" : binding.etBackendUrl.getText().toString().trim();
            sm.setBackendUrl(url);
            viewModel.checkBackendStatus();
        });

        binding.btnSaveSettings.setOnClickListener(v -> {
            int newTheme = SettingsManager.THEME_DARK;
            if (binding.rbThemeLight.isChecked()) newTheme = SettingsManager.THEME_LIGHT;
            else if (binding.rbThemeSystem.isChecked()) newTheme = SettingsManager.THEME_SYSTEM;
            sm.setThemeMode(newTheme);
            ThemeManager.applyTheme(newTheme);

            String url = binding.etBackendUrl.getText() == null ? "" : binding.etBackendUrl.getText().toString().trim();
            sm.setBackendUrl(url);

            try {
                int paths = Integer.parseInt(binding.etDefaultPaths.getText().toString().trim());
                if (paths > 0 && paths <= 2_000_000) sm.setDefaultMcPaths(paths);
                int prec = Integer.parseInt(binding.etPrecision.getText().toString().trim());
                sm.setPrecisionDecimals(prec);
                Toast.makeText(requireContext(), "Settings saved", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Invalid numeric setting", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnReplayOnboarding.setOnClickListener(v -> {
            sm.setOnboardingCompleted(false);
            startActivity(new Intent(requireContext(), OnboardingActivity.class));
        });

        binding.btnOpenAbout.setOnClickListener(v ->
                ((MainActivity) requireActivity()).openSecondaryFragment(new AboutFragment()));

        binding.btnSettingsClearHistory.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle("Clear History")
                .setMessage("Delete all saved calculations for the current account?")
                .setPositiveButton("Clear", (d, w) -> {
                    viewModel.clearHistory();
                    Toast.makeText(requireContext(), "History cleared", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
