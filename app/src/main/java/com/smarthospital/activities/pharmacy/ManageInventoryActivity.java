package com.smarthospital.activities.pharmacy;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.databinding.ActivityManageInventoryBinding;
import com.smarthospital.databinding.DialogAddMedicineBinding;
import com.smarthospital.models.Medicine;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.util.ArrayList;
import java.util.List;

public class ManageInventoryActivity extends AppCompatActivity {

    private ActivityManageInventoryBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;
    private final List<Medicine> medicines = new ArrayList<>();
    private InventoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageInventoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        setupRecycler();
        loadInventory();
        binding.fabAddMedicine.setOnClickListener(v -> showAddMedicineDialog(null));
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Manage Inventory");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupRecycler() {
        adapter = new InventoryAdapter(medicines,
                med -> showAddMedicineDialog(med),
                med -> deleteMedicine(med));
        binding.rvInventory.setLayoutManager(new LinearLayoutManager(this));
        binding.rvInventory.setAdapter(adapter);
    }

    private void loadInventory() {
        String uid = firebaseHelper.getCurrentUserId();
        binding.progressBar.setVisibility(View.VISIBLE);
        firebaseHelper.getMedicinesRef()
                .orderByChild("pharmacyId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        medicines.clear();
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Medicine m = s.getValue(Medicine.class);
                            if (m != null) medicines.add(m);
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(medicines.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void showAddMedicineDialog(Medicine existing) {
        DialogAddMedicineBinding dialogBinding =
                DialogAddMedicineBinding.inflate(LayoutInflater.from(this));

        if (existing != null) {
            dialogBinding.etMedicineName.setText(existing.getName());
            dialogBinding.etCategory.setText(existing.getCategory());
            dialogBinding.etDosage.setText(existing.getDosage());
            dialogBinding.etPrice.setText(String.valueOf(existing.getPrice()));
            dialogBinding.etStock.setText(String.valueOf(existing.getStockQuantity()));
            dialogBinding.etManufacturer.setText(existing.getManufacturer());
            dialogBinding.etExpiry.setText(existing.getExpiryDate());
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Add Medicine" : "Edit Medicine")
                .setView(dialogBinding.getRoot())
                .setPositiveButton("Save", (d, w) -> {
                    String name = dialogBinding.etMedicineName.getText().toString().trim();
                    String priceStr = dialogBinding.etPrice.getText().toString().trim();
                    String stockStr = dialogBinding.etStock.getText().toString().trim();

                    if (TextUtils.isEmpty(name)) {
                        Toast.makeText(this, "Name required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String medId = existing != null ? existing.getMedicineId()
                            : firebaseHelper.getMedicinesRef().push().getKey();

                    Medicine med = existing != null ? existing : new Medicine();
                    med.setMedicineId(medId);
                    med.setName(name);
                    med.setCategory(dialogBinding.etCategory.getText().toString().trim());
                    med.setDosage(dialogBinding.etDosage.getText().toString().trim());
                    med.setPrice(TextUtils.isEmpty(priceStr) ? 0 : Double.parseDouble(priceStr));
                    med.setStockQuantity(TextUtils.isEmpty(stockStr) ? 0 : Integer.parseInt(stockStr));
                    med.setManufacturer(dialogBinding.etManufacturer.getText().toString().trim());
                    med.setExpiryDate(dialogBinding.etExpiry.getText().toString().trim());
                    med.setPharmacyId(firebaseHelper.getCurrentUserId());
                    med.setAvailable(med.getStockQuantity() > 0);
                    med.setUpdatedAt(System.currentTimeMillis());

                    firebaseHelper.getMedicinesRef().child(medId).setValue(med)
                            .addOnCompleteListener(task ->
                                    Toast.makeText(this,
                                            task.isSuccessful() ? "Saved ✓" : "Failed",
                                            Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteMedicine(Medicine med) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Medicine")
                .setMessage("Remove " + med.getName() + " from inventory?")
                .setPositiveButton("Delete", (d, w) ->
                        firebaseHelper.getMedicinesRef().child(med.getMedicineId()).removeValue()
                                .addOnCompleteListener(t ->
                                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()))
                .setNegativeButton("Cancel", null).show();
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    // Inner adapter
    static class InventoryAdapter
            extends androidx.recyclerview.widget.RecyclerView.Adapter<InventoryAdapter.VH> {
        interface MedAction { void act(Medicine m); }
        private final List<Medicine> items;
        private final MedAction onEdit, onDelete;

        InventoryAdapter(List<Medicine> items, MedAction onEdit, MedAction onDelete) {
            this.items = items; this.onEdit = onEdit; this.onDelete = onDelete;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup p, int vt) {
            View v = android.view.LayoutInflater.from(p.getContext())
                    .inflate(com.smarthospital.R.layout.item_medicine_inventory, p, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Medicine m = items.get(pos);
            h.tvName.setText(m.getName());
            h.tvCategory.setText(m.getCategory());
            h.tvPrice.setText("₹" + String.format("%.2f", m.getPrice()));
            h.tvStock.setText("Stock: " + m.getStockQuantity());
            h.tvStock.setTextColor(h.itemView.getContext().getColor(
                    m.getStockQuantity() < 10
                            ? com.smarthospital.R.color.priority_high
                            : com.smarthospital.R.color.priority_low));
            h.btnEdit.setOnClickListener(v -> onEdit.act(m));
            h.btnDelete.setOnClickListener(v -> onDelete.act(m));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            android.widget.TextView tvName, tvCategory, tvPrice, tvStock;
            android.widget.ImageButton btnEdit, btnDelete;
            VH(View v) {
                super(v);
                tvName = v.findViewById(com.smarthospital.R.id.tvMedicineName);
                tvCategory = v.findViewById(com.smarthospital.R.id.tvCategory);
                tvPrice = v.findViewById(com.smarthospital.R.id.tvPrice);
                tvStock = v.findViewById(com.smarthospital.R.id.tvStock);
                btnEdit = v.findViewById(com.smarthospital.R.id.btnEdit);
                btnDelete = v.findViewById(com.smarthospital.R.id.btnDelete);
            }
        }
    }
}
