package com.smarthospital.activities.doctor;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.databinding.ActivityLeaveRequestBinding;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class LeaveRequestActivity extends AppCompatActivity {

    private ActivityLeaveRequestBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;
    private final List<Map<String, Object>> requestList = new ArrayList<>();
    private LeaveAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLeaveRequestBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        setupRecycler();
        loadMyRequests();

        binding.fabNewRequest.setOnClickListener(v -> showNewRequestDialog());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Leave Requests");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupRecycler() {
        adapter = new LeaveAdapter(requestList);
        binding.rvLeaveRequests.setLayoutManager(new LinearLayoutManager(this));
        binding.rvLeaveRequests.setAdapter(adapter);
    }

    private void loadMyRequests() {
        binding.progressBar.setVisibility(View.VISIBLE);
        String uid = firebaseHelper.getCurrentUserId();

        firebaseHelper.getLeaveRequestsRef()
                .orderByChild("staffId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        requestList.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Map<String, Object> req = new HashMap<>();
                            for (DataSnapshot child : snap.getChildren()) {
                                req.put(child.getKey(), child.getValue());
                            }
                            requestList.add(req);
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(
                                requestList.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void showNewRequestDialog() {
        // Build form layout
        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        // Date field
        android.widget.TextView tvDateLabel = new android.widget.TextView(this);
        tvDateLabel.setText("Leave Date");
        android.widget.EditText etDate = new android.widget.EditText(this);
        java.text.SimpleDateFormat sdf =
                new java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault());
        final String[] selectedDate = {sdf.format(new java.util.Date())};
        etDate.setText(selectedDate[0]);
        etDate.setFocusable(false);
        etDate.setClickable(true);
        etDate.setOnClickListener(v -> {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            new android.app.DatePickerDialog(this, (view, year, month, day) -> {
                cal.set(year, month, day);
                selectedDate[0] = sdf.format(cal.getTime());
                etDate.setText(selectedDate[0]);
            }, cal.get(java.util.Calendar.YEAR),
                    cal.get(java.util.Calendar.MONTH),
                    cal.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        // Duration field
        android.widget.TextView tvDurLabel = new android.widget.TextView(this);
        tvDurLabel.setText("Duration (days)");
        android.widget.EditText etDuration = new android.widget.EditText(this);
        etDuration.setHint("e.g. 2");
        etDuration.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);

        // Reason field
        android.widget.TextView tvReasonLabel = new android.widget.TextView(this);
        tvReasonLabel.setText("Reason");
        android.widget.EditText etReason = new android.widget.EditText(this);
        etReason.setHint("Enter reason for leave");
        etReason.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etReason.setMinLines(2);

        layout.addView(tvDateLabel);
        layout.addView(etDate);
        layout.addView(tvDurLabel);
        layout.addView(etDuration);
        layout.addView(tvReasonLabel);
        layout.addView(etReason);

        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("New Leave Request")
                .setView(layout)
                .setPositiveButton("Submit", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.show();

        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String date = etDate.getText().toString().trim();
            String duration = etDuration.getText().toString().trim();
            String reason = etReason.getText().toString().trim();

            if (android.text.TextUtils.isEmpty(duration)) {
                Toast.makeText(this, "Please enter duration", Toast.LENGTH_SHORT).show();
                return;
            }
            if (android.text.TextUtils.isEmpty(reason)) {
                Toast.makeText(this, "Please enter a reason", Toast.LENGTH_SHORT).show();
                return;
            }

            String uid = firebaseHelper.getCurrentUserId();
            String reqId = firebaseHelper.getLeaveRequestsRef().push().getKey();
            Map<String, Object> req = new HashMap<>();
            req.put("requestId", reqId);
            req.put("staffId", uid);
            req.put("staffName", sessionManager.getUserName());
            req.put("type", "leave");
            req.put("status", "pending");
            req.put("date", date);
            req.put("duration", duration);
            req.put("reason", reason);
            req.put("timestamp", System.currentTimeMillis());

            if (reqId != null) {
                firebaseHelper.getLeaveRequestsRef().child(reqId).setValue(req)
                        .addOnCompleteListener(task -> {
                            Toast.makeText(this,
                                    task.isSuccessful()
                                            ? "Leave request submitted!"
                                            : "Failed to submit",
                                    Toast.LENGTH_SHORT).show();
                            if (task.isSuccessful()) dialog.dismiss();
                        });
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }

    // Inner adapter
    static class LeaveAdapter extends RecyclerView.Adapter<LeaveAdapter.VH> {

        private final List<Map<String, Object>> items;

        LeaveAdapter(List<Map<String, Object>> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(com.smarthospital.R.layout.item_leave_request, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Map<String, Object> req = items.get(pos);

            String date = String.valueOf(req.getOrDefault("date", "N/A"));
            String duration = String.valueOf(req.getOrDefault("duration", "N/A"));
            String reason = String.valueOf(req.getOrDefault("reason", "N/A"));
            String status = String.valueOf(req.getOrDefault("status", "pending"));

            h.tvTitle.setText("Leave — " + date + " (" + duration + " day(s))");
            h.tvSubtitle.setText("Reason: " + reason);
            h.tvStatus.setText(status.toUpperCase());

            //Show reason on Rejection
            String rejectionReason = String.valueOf(req.getOrDefault("rejectionReason",""));
            if ("rejected".equals(status) && !rejectionReason.isEmpty()){
                h.tvRejectionReason.setVisibility(View.VISIBLE);
                h.tvRejectionReason.setText("Rejection  reason: "+rejectionReason);
            } else {
                h.tvRejectionReason.setVisibility(View.GONE);
            }

            // Color code the status
            int color;
            switch (status) {
                case "approved":
                    color = android.graphics.Color.parseColor("#4CAF50"); break; // green
                case "rejected":
                    color = android.graphics.Color.parseColor("#F44336"); break; // red
                default:
                    color = android.graphics.Color.parseColor("#FF9800"); break; // orange = pending
            }
            h.tvStatus.setTextColor(color);
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            android.widget.TextView tvTitle, tvSubtitle, tvStatus, tvRejectionReason;
            VH(View v) {
                super(v);
                tvTitle = v.findViewById(com.smarthospital.R.id.tvRequestTitle);
                tvSubtitle = v.findViewById(com.smarthospital.R.id.tvRequestSubtitle);
                tvStatus = v.findViewById(com.smarthospital.R.id.btnApprove); // reuse as status label
                tvRejectionReason = v.findViewById(com.smarthospital.R.id.tvRejectionReason);
            }
        }
    }
}
