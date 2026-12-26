package com.panamamatrix.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.panamamatrix.app.R;
import com.panamamatrix.app.database.CalculationEntity;
import com.panamamatrix.app.databinding.FragmentHistoryBinding;
import com.panamamatrix.app.util.CsvExporter;
import com.panamamatrix.app.viewmodel.MainViewModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryFragment extends Fragment {

    private FragmentHistoryBinding binding;
    private MainViewModel viewModel;
    private HistoryAdapter adapter;
    private List<CalculationEntity> allItems = new ArrayList<>();
    private String selectedType = "ALL";
    private String searchQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        adapter = new HistoryAdapter(new HistoryAdapter.Listener() {
            @Override
            public void onReuse(CalculationEntity entity) {
                viewModel.requestReuse(entity);
            }

            @Override
            public void onDelete(CalculationEntity entity) {
                viewModel.deleteHistoryItem(entity.id);
            }

            @Override
            public void onViewDetails(CalculationEntity entity) {
                showDetailsDialog(entity);
            }
        });

        binding.rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistory.setAdapter(adapter);

        viewModel.getAllHistory().observe(getViewLifecycleOwner(), list -> {
            allItems = list == null ? new ArrayList<>() : list;
            applyFilter();
        });

        binding.etSearchHistory.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.US);
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty() || checkedIds.contains(R.id.chipAll)) selectedType = "ALL";
            else if (checkedIds.contains(R.id.chipBs)) selectedType = "BLACK_SCHOLES";
            else if (checkedIds.contains(R.id.chipGreeks)) selectedType = "GREEKS";
            else if (checkedIds.contains(R.id.chipMc)) selectedType = "MONTE_CARLO";
            applyFilter();
        });

        binding.btnClearHistory.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle("Clear History")
                .setMessage("Delete all saved calculations permanently?")
                .setPositiveButton("Clear All", (d, w) -> viewModel.clearHistory())
                .setNegativeButton("Cancel", null)
                .show());

        binding.btnExportCsv.setOnClickListener(v -> {
            if (allItems.isEmpty()) {
                Toast.makeText(requireContext(), "No history to export", Toast.LENGTH_SHORT).show();
                return;
            }
            String csv = CsvExporter.toCsv(allItems);
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/csv");
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, "PanamaMatrix Calculation History");
            sendIntent.putExtra(Intent.EXTRA_TEXT, csv);
            startActivity(Intent.createChooser(sendIntent, "Export CSV"));
        });
    }

    private void showDetailsDialog(CalculationEntity e) {
        String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(e.timestampEpochMs));
        String msg = String.format(Locale.US,
                "Type: %s (%s)\nTime: %s\nExecution: %.3f ms\n\nSummary:\n%s\n\nInputs:\n%s\n\nOutputs:\n%s",
                e.calculationType, e.executionMode, ts, e.executionTimeNanos / 1_000_000.0,
                e.summaryText, e.inputsJson, e.outputsJson);

        new AlertDialog.Builder(requireContext())
                .setTitle("Calculation Details")
                .setMessage(msg)
                .setPositiveButton("Reuse Inputs", (d, w) -> viewModel.requestReuse(e))
                .setNeutralButton("Share", (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_TEXT, msg);
                    startActivity(Intent.createChooser(i, "Share Calculation"));
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void applyFilter() {
        List<CalculationEntity> filtered = new ArrayList<>();
        for (CalculationEntity e : allItems) {
            boolean typeMatch = "ALL".equals(selectedType) || selectedType.equals(e.calculationType);
            boolean textMatch = searchQuery.isEmpty()
                    || e.summaryText.toLowerCase(Locale.US).contains(searchQuery)
                    || e.calculationType.toLowerCase(Locale.US).contains(searchQuery)
                    || e.currencyCode.toLowerCase(Locale.US).contains(searchQuery);
            if (typeMatch && textMatch) filtered.add(e);
        }
        adapter.submitList(filtered);
        boolean hasAny = !allItems.isEmpty();
        binding.btnExportCsv.setEnabled(hasAny);
        binding.btnClearHistory.setEnabled(hasAny);
        if (filtered.isEmpty()) {
            binding.tvEmptyHistory.setVisibility(View.VISIBLE);
            binding.tvEmptyHistory.setText(hasAny
                    ? "No matching calculations.\nTry clearing your search or filter."
                    : "No calculations yet.\nRun a pricing or risk analysis to get started.");
        } else {
            binding.tvEmptyHistory.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
