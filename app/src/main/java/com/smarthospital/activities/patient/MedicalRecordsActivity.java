package com.smarthospital.activities.patient;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.databinding.ActivityMedicalRecordsBinding;
import com.smarthospital.models.Appointment;
import com.smarthospital.models.Order;
import com.smarthospital.models.Prescription;
import com.smarthospital.utils.FirebaseHelper;
import java.util.ArrayList;
import java.util.List;

public class MedicalRecordsActivity extends AppCompatActivity {

    private ActivityMedicalRecordsBinding binding;
    private FirebaseHelper firebaseHelper;
    private String patientId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMedicalRecordsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        firebaseHelper = FirebaseHelper.getInstance();
        patientId = firebaseHelper.getCurrentUserId();

        setupToolbar();
        setupTabs();
        loadPrescriptions(); // Default tab
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Medical Records");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Prescriptions"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Appointments"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Orders"));

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0: loadPrescriptions(); break;
                    case 1: loadAppointments(); break;
                    case 2: loadOrders(); break;
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadPrescriptions() {
        binding.progressBar.setVisibility(View.VISIBLE);
        List<Prescription> list = new ArrayList<>();
        PrescriptionAdapter adapter = new PrescriptionAdapter(list);
        binding.rvRecords.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRecords.setAdapter(adapter);

        firebaseHelper.getPrescriptionsRef()
                .orderByChild("patientId").equalTo(patientId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        list.clear();
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Prescription p = s.getValue(Prescription.class);
                            if (p != null) list.add(p);
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void loadAppointments() {
        binding.progressBar.setVisibility(View.VISIBLE);
        List<Appointment> list = new ArrayList<>();
        com.smarthospital.adapters.AppointmentAdapter adapter =
                new com.smarthospital.adapters.AppointmentAdapter(list, null, false);
        binding.rvRecords.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRecords.setAdapter(adapter);

        firebaseHelper.getAppointmentsRef()
                .orderByChild("patientId").equalTo(patientId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        list.clear();
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Appointment a = s.getValue(Appointment.class);
                            if (a != null) list.add(a);
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void loadOrders() {
        binding.progressBar.setVisibility(View.VISIBLE);
        List<Order> list = new ArrayList<>();
        OrderHistoryAdapter adapter = new OrderHistoryAdapter(list);
        binding.rvRecords.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRecords.setAdapter(adapter);

        firebaseHelper.getOrdersRef()
                .orderByChild("patientId").equalTo(patientId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        list.clear();
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Order o = s.getValue(Order.class);
                            if (o != null) list.add(o);
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    // Prescription adapter
    static class PrescriptionAdapter
            extends androidx.recyclerview.widget.RecyclerView.Adapter<PrescriptionAdapter.VH> {
        private final List<Prescription> items;
        PrescriptionAdapter(List<Prescription> items) { this.items = items; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup p, int vt) {
            View v = android.view.LayoutInflater.from(p.getContext())
                    .inflate(com.smarthospital.R.layout.item_prescription, p, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Prescription pr = items.get(pos);
            h.tvDoctor.setText("Dr. " + pr.getDoctorName());
            h.tvDiagnosis.setText("Diagnosis: " + pr.getDiagnosis());
            int medCount = pr.getMedicines() != null ? pr.getMedicines().size() : 0;
            h.tvMedCount.setText(medCount + " medicine(s) prescribed");
            h.tvDate.setText(new java.text.SimpleDateFormat("dd MMM yyyy",
                    java.util.Locale.getDefault()).format(new java.util.Date(pr.getIssuedAt())));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            android.widget.TextView tvDoctor, tvDiagnosis, tvMedCount, tvDate;
            VH(View v) {
                super(v);
                tvDoctor = v.findViewById(com.smarthospital.R.id.tvDoctorName);
                tvDiagnosis = v.findViewById(com.smarthospital.R.id.tvDiagnosis);
                tvMedCount = v.findViewById(com.smarthospital.R.id.tvMedCount);
                tvDate = v.findViewById(com.smarthospital.R.id.tvDate);
            }
        }
    }

    // Order history adapter
    static class OrderHistoryAdapter
            extends androidx.recyclerview.widget.RecyclerView.Adapter<OrderHistoryAdapter.VH> {
        private final List<Order> items;
        OrderHistoryAdapter(List<Order> items) { this.items = items; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup p, int vt) {
            View v = android.view.LayoutInflater.from(p.getContext())
                    .inflate(com.smarthospital.R.layout.item_order_history, p, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Order o = items.get(pos);
            h.tvPharmacy.setText("Pharmacy: " + (o.getPharmacyName() != null ? o.getPharmacyName() : "N/A"));
            h.tvMeds.setText(o.getMedicineNames() != null ? String.join(", ", o.getMedicineNames()) : "");
            h.tvTotal.setText("₹" + String.format("%.2f", o.getTotalAmount()));
            h.tvStatus.setText(o.getStatus().replace("_", " ").toUpperCase());
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            android.widget.TextView tvPharmacy, tvMeds, tvTotal, tvStatus;
            VH(View v) {
                super(v);
                tvPharmacy = v.findViewById(com.smarthospital.R.id.tvPharmacyName);
                tvMeds = v.findViewById(com.smarthospital.R.id.tvMedicines);
                tvTotal = v.findViewById(com.smarthospital.R.id.tvTotal);
                tvStatus = v.findViewById(com.smarthospital.R.id.tvStatus);
            }
        }
    }
}
