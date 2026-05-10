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
import com.smarthospital.databinding.ActivityApproveLeaveBinding;
import com.smarthospital.utils.FirebaseHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApproveLeaveActivity extends AppCompatActivity {

    private ActivityApproveLeaveBinding binding;
    private FirebaseHelper firebaseHelper;
    private final List<Map<String, Object>> requests = new ArrayList<>();
    private LeaveRequestAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityApproveLeaveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        setupToolbar();
        setupRecycler();
        loadRequests();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Leave & Reschedule Requests");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupRecycler() {
        adapter = new LeaveRequestAdapter(requests,
                req -> handleRequest(req, "approved"),
                req -> handleRequest(req, "rejected"));
        binding.rvRequests.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRequests.setAdapter(adapter);
    }

    private void loadRequests() {
        binding.progressBar.setVisibility(View.VISIBLE);

        // Load leave requests
        firebaseHelper.getLeaveRequestsRef()
                .orderByChild("status").equalTo("pending")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        requests.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Map<String, Object> req = new HashMap<>();
                            for (DataSnapshot child : snap.getChildren()) {
                                req.put(child.getKey(), child.getValue());
                            }
                            req.put("nodeType", "leave");
                            req.put("nodeId", snap.getKey());
                            requests.add(req);
                        }
                        loadRescheduleRequests();
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void loadRescheduleRequests() {
        firebaseHelper.getAppointmentsRef()
                .orderByChild("isRescheduleRequested").equalTo(true)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Map<String, Object> req = new HashMap<>();
                            req.put("nodeType", "reschedule");
                            req.put("nodeId", snap.getKey());
                            Object patientName = snap.child("patientName").getValue();
                            Object doctorName = snap.child("doctorName").getValue();
                            Object date = snap.child("date").getValue();
                            req.put("staffName", patientName != null ? patientName.toString() : "");
                            req.put("doctorName", doctorName != null ? doctorName.toString() : "");
                            req.put("date", date != null ? date.toString() : "");
                            req.put("type", "reschedule");
                            requests.add(req);
                        }
                        binding.progressBar.setVisibility(View.GONE);
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(requests.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void handleRequest(Map<String, Object> req, String newStatus) {
        String nodeType = (String) req.get("nodeType");
        String nodeId = (String) req.get("nodeId");
        if (nodeId == null) return;

        if ("approved".equals(newStatus)) {
            // Approve directly, no reason needed
            applyDecision(nodeType, nodeId, newStatus, null);
        } else {
            // Rejected — ask for reason first
            android.widget.EditText etReason = new android.widget.EditText(this);
            etReason.setHint("Enter reason for rejection");
            etReason.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            etReason.setMinLines(2);
            int pad = (int) (16 * getResources().getDisplayMetrics().density);
            etReason.setPadding(pad, pad, pad, pad);

            android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                    .setTitle("Reason for Rejection")
                    .setView(etReason)
                    .setPositiveButton("Confirm Reject", null)
                    .setNegativeButton("Cancel", null)
                    .create();

            dialog.show();

            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String reason = etReason.getText().toString().trim();
                if (android.text.TextUtils.isEmpty(reason)) {
                    Toast.makeText(this, "Please enter a reason", Toast.LENGTH_SHORT).show();
                    return;
                }
                applyDecision(nodeType, nodeId, newStatus, reason);
                dialog.dismiss();
            });
        }
    }

    private void applyDecision(String nodeType, String nodeId, String newStatus, String reason) {
        if ("leave".equals(nodeType)) {
            java.util.Map<String, Object> updates = new java.util.HashMap<>();
            updates.put("status", newStatus);
            if (reason != null) updates.put("rejectionReason", reason);

            firebaseHelper.getLeaveRequestsRef().child(nodeId)
                    .updateChildren(updates)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this,
                                    "approved".equals(newStatus)
                                            ? "Leave approved ✓"
                                            : "Leave rejected",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });

        } else if ("reschedule".equals(nodeType)) {
            java.util.Map<String, Object> updates = new java.util.HashMap<>();
            updates.put("isRescheduleRequested", false);
            updates.put("isApprovedByAdmin", "approved".equals(newStatus));
            if ("approved".equals(newStatus))
                updates.put("status", "rescheduled");
            if (reason != null)
                updates.put("rejectionReason", reason);

            firebaseHelper.getAppointmentsRef().child(nodeId)
                    .updateChildren(updates)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this,
                                    "approved".equals(newStatus)
                                            ? "Reschedule approved ✓"
                                            : "Reschedule rejected",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    // Inner adapter for requests list
    static class LeaveRequestAdapter
            extends androidx.recyclerview.widget.RecyclerView.Adapter<LeaveRequestAdapter.VH> {

        interface OnAction { void onAction(Map<String, Object> req); }

        private final List<Map<String, Object>> items;
        private final OnAction onApprove, onReject;
        private int expandedPosition = -1;

        LeaveRequestAdapter(List<Map<String, Object>> items, OnAction onApprove, OnAction onReject) {
            this.items = items; this.onApprove = onApprove; this.onReject = onReject;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
            View v = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(com.smarthospital.R.layout.item_leave_request, parent, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Map<String, Object> req = items.get(pos);
            boolean isExpanded = pos == expandedPosition;

            String type = String.valueOf(req.getOrDefault("type",
                    req.getOrDefault("nodeType", "leave")));
            String staffName = String.valueOf(req.getOrDefault("staffName", "Unknown"));
            String reqType = "leave".equals(type) ? "Leave Request" : "Reschedule Request";

            // Always visible
            h.tvTitle.setText(reqType + " — " + staffName);

            // Expanded details
            h.tvSubtitle.setText("Type: " + reqType);
            h.tvDate.setText("Date: " + req.getOrDefault("date", "N/A"));
            h.tvDuration.setText("Duration: " + req.getOrDefault("duration", "N/A") + " day(s)");
            h.tvReason.setText("Reason: " + req.getOrDefault("reason", "N/A"));

            // Show/hide expanded section
            h.layoutExpanded.setVisibility(isExpanded ? View.VISIBLE : View.GONE);

            // Rotate chevron
            h.ivExpand.setRotation(isExpanded ? 180f : 0f);

            // Click to expand/collapse
            h.itemView.setOnClickListener(v -> {
                int previous = expandedPosition;
                expandedPosition = isExpanded ? -1 : pos;
                notifyItemChanged(previous);
                notifyItemChanged(pos);
            });

            h.btnApprove.setOnClickListener(v -> onApprove.onAction(req));
            h.btnReject.setOnClickListener(v -> onReject.onAction(req));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            android.widget.TextView tvTitle, tvSubtitle, tvDate, tvDuration, tvReason;
            android.widget.ImageView ivExpand;
            android.widget.LinearLayout layoutExpanded;
            android.widget.Button btnApprove, btnReject;

            VH(View v) {
                super(v);
                tvTitle = v.findViewById(com.smarthospital.R.id.tvRequestTitle);
                tvSubtitle = v.findViewById(com.smarthospital.R.id.tvRequestSubtitle);
                tvDate = v.findViewById(com.smarthospital.R.id.tvDate);
                tvDuration = v.findViewById(com.smarthospital.R.id.tvDuration);
                tvReason = v.findViewById(com.smarthospital.R.id.tvReason);
                ivExpand = v.findViewById(com.smarthospital.R.id.ivExpand);
                layoutExpanded = v.findViewById(com.smarthospital.R.id.layoutExpanded);
                btnApprove = v.findViewById(com.smarthospital.R.id.btnApprove);
                btnReject = v.findViewById(com.smarthospital.R.id.btnReject);
            }
        }
    }
}
