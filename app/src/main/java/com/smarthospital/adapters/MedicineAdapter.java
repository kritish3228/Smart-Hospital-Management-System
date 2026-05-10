package com.smarthospital.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.smarthospital.R;
import com.smarthospital.models.Medicine;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.ViewHolder> {

    public interface OnCartChangeListener {
        void onCartChanged(Map<String, Integer> cart, double total);
    }

    private final List<Medicine> medicines;
    private final OnCartChangeListener listener;
    private final Map<String, Integer> cart = new HashMap<>();

    public MedicineAdapter(List<Medicine> medicines, OnCartChangeListener listener) {
        this.medicines = medicines;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_medicine, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Medicine med = medicines.get(position);
        holder.bind(med, cart.getOrDefault(med.getMedicineId(), 0));

        holder.btnAdd.setOnClickListener(v -> {
            int qty = cart.getOrDefault(med.getMedicineId(), 0) + 1;
            cart.put(med.getMedicineId(), qty);
            holder.tvQty.setText(String.valueOf(qty));
            holder.btnRemove.setVisibility(View.VISIBLE);
            notifyCartChange();
        });

        holder.btnRemove.setOnClickListener(v -> {
            int qty = cart.getOrDefault(med.getMedicineId(), 0);
            if (qty > 0) {
                qty--;
                if (qty == 0) {
                    cart.remove(med.getMedicineId());
                    holder.btnRemove.setVisibility(View.GONE);
                } else {
                    cart.put(med.getMedicineId(), qty);
                }
                holder.tvQty.setText(String.valueOf(qty));
                notifyCartChange();
            }
        });
    }

    private void notifyCartChange() {
        double total = 0;
        for (Map.Entry<String, Integer> entry : cart.entrySet()) {
            for (Medicine med : medicines) {
                if (med.getMedicineId().equals(entry.getKey())) {
                    total += med.getPrice() * entry.getValue();
                    break;
                }
            }
        }
        if (listener != null) listener.onCartChanged(new HashMap<>(cart), total);
    }

    public Map<String, Integer> getCart() { return cart; }

    @Override
    public int getItemCount() { return medicines.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName, tvCategory, tvDosage, tvPrice, tvStock, tvQty;
        final ImageButton btnAdd, btnRemove;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvMedicineName);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvDosage = itemView.findViewById(R.id.tvDosage);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvStock = itemView.findViewById(R.id.tvStock);
            tvQty = itemView.findViewById(R.id.tvQty);
            btnAdd = itemView.findViewById(R.id.btnAdd);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }

        void bind(Medicine med, int qty) {
            tvName.setText(med.getName());
            tvCategory.setText(med.getCategory());
            tvDosage.setText(med.getDosage());
            tvPrice.setText("₹" + String.format("%.2f", med.getPrice()));
            tvStock.setText("Stock: " + med.getStockQuantity());
            tvQty.setText(String.valueOf(qty));
            btnRemove.setVisibility(qty > 0 ? View.VISIBLE : View.GONE);
        }
    }
}
