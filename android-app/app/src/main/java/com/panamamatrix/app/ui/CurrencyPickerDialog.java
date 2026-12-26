package com.panamamatrix.app.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.panamamatrix.app.R;
import com.panamamatrix.app.util.CurrencyManager;
import com.panamamatrix.app.util.SettingsManager;

import java.util.List;

/**
 * Searchable ISO 4217 Currency Picker dialog.
 */
public final class CurrencyPickerDialog {

    public interface OnCurrencySelectedListener {
        void onSelected(CurrencyManager.CurrencyItem item);
    }

    private CurrencyPickerDialog() {}

    public static void show(Context context, String currentCode, OnCurrencySelectedListener listener) {
        View root = LayoutInflater.from(context).inflate(R.layout.dialog_currency_picker, null);
        EditText etSearch = root.findViewById(R.id.etCurrencySearch);
        RecyclerView rv = root.findViewById(R.id.rvCurrencies);

        SettingsManager sm = new SettingsManager(context);
        List<String> recent = sm.getRecentCurrencies();

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(root)
                .setNegativeButton("Close", null)
                .create();

        CurrencyAdapter adapter = new CurrencyAdapter(
                CurrencyManager.buildPickerList(recent, ""),
                currentCode,
                item -> {
                    sm.setPreferredCurrency(item.code);
                    if (listener != null) listener.onSelected(item);
                    dialog.dismiss();
                });

        rv.setLayoutManager(new LinearLayoutManager(context));
        rv.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.update(CurrencyManager.buildPickerList(recent, s == null ? "" : s.toString()));
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        dialog.show();
    }

    private static final class CurrencyAdapter extends RecyclerView.Adapter<CurrencyAdapter.Holder> {
        private List<CurrencyManager.CurrencyItem> items;
        private final String currentCode;
        private final OnCurrencySelectedListener listener;

        CurrencyAdapter(List<CurrencyManager.CurrencyItem> items, String currentCode, OnCurrencySelectedListener listener) {
            this.items = items;
            this.currentCode = currentCode;
            this.listener = listener;
        }

        void update(List<CurrencyManager.CurrencyItem> updated) {
            this.items = updated;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_currency, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            CurrencyManager.CurrencyItem item = items.get(position);
            h.tvSymbol.setText(item.symbol);
            h.tvCode.setText(item.code);
            h.tvName.setText(item.displayName);
            h.tvSelected.setVisibility(item.code.equalsIgnoreCase(currentCode) ? View.VISIBLE : View.GONE);
            h.itemView.setOnClickListener(v -> listener.onSelected(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView tvSymbol, tvCode, tvName, tvSelected;
            Holder(View v) {
                super(v);
                tvSymbol = v.findViewById(R.id.tvCurrencySymbol);
                tvCode = v.findViewById(R.id.tvCurrencyCode);
                tvName = v.findViewById(R.id.tvCurrencyName);
                tvSelected = v.findViewById(R.id.tvCurrencySelected);
            }
        }
    }
}
