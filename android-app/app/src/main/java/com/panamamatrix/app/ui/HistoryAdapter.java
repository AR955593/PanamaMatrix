package com.panamamatrix.app.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.panamamatrix.app.database.CalculationEntity;
import com.panamamatrix.app.databinding.ItemHistoryBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.Holder> {

    public interface Listener {
        void onReuse(CalculationEntity entity);
        void onDelete(CalculationEntity entity);
        void onViewDetails(CalculationEntity entity);
    }

    private final List<CalculationEntity> items = new ArrayList<>();
    private final Listener listener;
    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

    public HistoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<CalculationEntity> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHistoryBinding binding = ItemHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        CalculationEntity e = items.get(position);
        holder.binding.tvItemType.setText(e.calculationType);
        holder.binding.tvItemMode.setText(e.executionMode + " • " + e.currencyCode);
        holder.binding.tvItemSummary.setText(e.summaryText);
        holder.binding.tvItemMeta.setText(String.format(Locale.US, "%s  |  %.2f ms",
                sdf.format(new Date(e.timestampEpochMs)),
                e.executionTimeNanos / 1_000_000.0));
        holder.itemView.setOnClickListener(v -> listener.onViewDetails(e));
        holder.binding.btnReuseItem.setOnClickListener(v -> listener.onReuse(e));
        holder.binding.btnDeleteItem.setOnClickListener(v -> listener.onDelete(e));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemHistoryBinding binding;

        Holder(ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
