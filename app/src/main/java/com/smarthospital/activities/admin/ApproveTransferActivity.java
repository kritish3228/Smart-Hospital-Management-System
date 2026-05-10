package com.smarthospital.activities.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.databinding.ActivityApproveTransferBinding;
import com.smarthospital.utils.FirebaseHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApproveTransferActivity extends AppCompatActivity {

    private ActivityApproveTransferBinding binding;
    private FirebaseHelper firebaseHelper;
    private final List<Map<String, Object>> transfers = new ArrayList<>();
    private TransferAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityApproveTransferBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        firebaseHelper = FirebaseHelper.getInstance();
        setupToolbar();
        setupRecycler();
        loadTransfers();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Transfer Requests");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupRecycler() {
        adapter = new TransferAdapter(transfers,
                req -> approveTransfer(req),
                req -> rejectTransfer(req));
        binding.rvTransfers.setLayoutManager(new LinearLayoutManager(this));
        binding.rvTransfers.setAdapter(adapter);
    }

    private void loadTransfers() {
        binding.progressBar.setVisibility(View.VISIBLE);
        firebaseHelper.getTransferRequestsRef()
                .orderByChild("status").equalTo("pending")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        transfers.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Map<String, Object> m = new HashMap<>();
                            for (DataSnapshot c : snap.getChildren()) m.put(c.getKey(), c.getValue());
                            m.put("nodeId", snap.getKey());
                            transfers.add(m);
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(transfers.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void approveTransfer(Map<String, Object> req) {
        String nodeId = (String) req.get("nodeId");
        if (nodeId == null) return;
        firebaseHelper.getTransferRequestsRef().child(nodeId)
                .child("status").setValue("approved")
                .addOnCompleteListener(t ->
                        Toast.makeText(this, "Transfer approved ✓", Toast.LENGTH_SHORT).show());
    }

    private void rejectTransfer(Map<String, Object> req) {
        String nodeId = (String) req.get("nodeId");
        if (nodeId == null) return;
        firebaseHelper.getTransferRequestsRef().child(nodeId)
                .child("status").setValue("rejected")
                .addOnCompleteListener(t ->
                        Toast.makeText(this, "Transfer rejected", Toast.LENGTH_SHORT).show());
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    static class TransferAdapter
            extends androidx.recyclerview.widget.RecyclerView.Adapter<TransferAdapter.VH> {

        interface Action { void act(Map<String, Object> req); }
        private final List<Map<String, Object>> items;
        private final Action onApprove, onReject;

        TransferAdapter(List<Map<String, Object>> items, Action onApprove, Action onReject) {
            this.items = items; this.onApprove = onApprove; this.onReject = onReject;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup p, int vt) {
            View v = android.view.LayoutInflater.from(p.getContext())
                    .inflate(com.smarthospital.R.layout.item_transfer_request, p, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Map<String, Object> req = items.get(pos);
            h.tvPatient.setText("Patient: " + req.getOrDefault("patientName", "N/A"));
            h.tvFrom.setText("From: " + req.getOrDefault("fromRoom", "N/A"));
            h.tvTo.setText("To: " + req.getOrDefault("toRoom", "N/A"));
            h.tvReason.setText("Reason: " + req.getOrDefault("reason", "N/A"));
            h.btnApprove.setOnClickListener(v -> onApprove.act(req));
            h.btnReject.setOnClickListener(v -> onReject.act(req));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            android.widget.TextView tvPatient, tvFrom, tvTo, tvReason;
            android.widget.Button btnApprove, btnReject;
            VH(View v) {
                super(v);
                tvPatient = v.findViewById(com.smarthospital.R.id.tvPatientName);
                tvFrom = v.findViewById(com.smarthospital.R.id.tvFromRoom);
                tvTo = v.findViewById(com.smarthospital.R.id.tvToRoom);
                tvReason = v.findViewById(com.smarthospital.R.id.tvReason);
                btnApprove = v.findViewById(com.smarthospital.R.id.btnApprove);
                btnReject = v.findViewById(com.smarthospital.R.id.btnReject);
            }
        }
    }
}
