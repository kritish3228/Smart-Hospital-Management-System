package com.smarthospital.activities.doctor;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.adapters.AppointmentAdapter;
import com.smarthospital.databinding.ActivityAppointmentsBinding;
import com.smarthospital.models.Appointment;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.util.ArrayList;
import java.util.List;

public class AppointmentsActivity extends AppCompatActivity {

    private ActivityAppointmentsBinding binding;
    private FirebaseHelper firebaseHelper;
    private AppointmentAdapter adapter;
    private List<Appointment> allAppointments = new ArrayList<>();
    private List<Appointment> filteredList = new ArrayList<>();
    private String currentFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAppointmentsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();

        setupToolbar();
        setupTabs();
        setupRecycler();
        loadAppointments();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Appointments");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("All"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Pending"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Confirmed"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Completed"));

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0: currentFilter = "all"; break;
                    case 1: currentFilter = Appointment.STATUS_PENDING; break;
                    case 2: currentFilter = Appointment.STATUS_CONFIRMED; break;
                    case 3: currentFilter = Appointment.STATUS_COMPLETED; break;
                }
                filterAppointments();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupRecycler() {
        adapter = new AppointmentAdapter(filteredList, this::onAppointmentClick, true);
        binding.rvAppointments.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAppointments.setAdapter(adapter);
    }

    private void loadAppointments() {
        String uid = firebaseHelper.getCurrentUserId();
        binding.progressBar.setVisibility(View.VISIBLE);

        firebaseHelper.getAppointmentsRef()
                .orderByChild("doctorId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        allAppointments.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Appointment a = snap.getValue(Appointment.class);
                            if (a != null) allAppointments.add(a);
                        }
                        filterAppointments();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void filterAppointments() {
        filteredList.clear();
        for (Appointment a : allAppointments) {
            if (currentFilter.equals("all") || currentFilter.equals(a.getStatus())) {
                filteredList.add(a);
            }
        }
        adapter.notifyDataSetChanged();
        binding.tvEmpty.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void onAppointmentClick(Appointment appointment) {
        // Show options dialog
        String[] options;
        if (Appointment.STATUS_PENDING.equals(appointment.getStatus())) {
            options = new String[]{"Confirm Appointment", "Cancel Appointment", "Prescribe Medicine", "View Patient"};
        } else if (Appointment.STATUS_CONFIRMED.equals(appointment.getStatus())) {
            options = new String[]{"Mark Completed", "Prescribe Medicine", "View Patient", "Request Reschedule"};
        } else {
            options = new String[]{"Prescribe Medicine", "View Patient"};
        }

        new android.app.AlertDialog.Builder(this)
                .setTitle(appointment.getPatientName() + " — " + appointment.getDate())
                .setItems(options, (dialog, which) -> {
                    String choice = options[which];
                    if (choice.equals("Confirm Appointment")) {
                        updateStatus(appointment, Appointment.STATUS_CONFIRMED);
                    } else if (choice.equals("Mark Completed")) {
                        updateStatus(appointment, Appointment.STATUS_COMPLETED);
                    } else if (choice.equals("Cancel Appointment")) {
                        updateStatus(appointment, Appointment.STATUS_CANCELLED);
                    } else if (choice.equals("Prescribe Medicine")) {
                        Intent i = new Intent(this, PrescribeMedicineActivity.class);
                        i.putExtra("appointmentId", appointment.getAppointmentId());
                        i.putExtra("patientId", appointment.getPatientId());
                        i.putExtra("patientName", appointment.getPatientName());
                        startActivity(i);
                    } else if (choice.equals("View Patient")) {
                        Intent i = new Intent(this, PatientDetailActivity.class);
                        i.putExtra("patientId", appointment.getPatientId());
                        startActivity(i);
                    } else if (choice.equals("Request Reschedule")) {
                        requestReschedule(appointment);
                    }
                }).show();
    }

    private void updateStatus(Appointment appointment, String newStatus) {
        firebaseHelper.getAppointmentsRef()
                .child(appointment.getAppointmentId())
                .child("status").setValue(newStatus)
                .addOnCompleteListener(task ->
                        Toast.makeText(this,
                                task.isSuccessful() ? "Updated!" : "Failed",
                                Toast.LENGTH_SHORT).show());
    }

    private void requestReschedule(Appointment appointment) {
        firebaseHelper.getAppointmentsRef()
                .child(appointment.getAppointmentId())
                .child("isRescheduleRequested").setValue(true)
                .addOnCompleteListener(task ->
                        Toast.makeText(this,
                                "Reschedule request submitted to admin",
                                Toast.LENGTH_SHORT).show());
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
