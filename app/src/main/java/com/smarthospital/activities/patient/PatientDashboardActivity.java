package com.smarthospital.activities.patient;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.activities.auth.LoginActivity;
import com.smarthospital.activities.face.FaceRegisterActivity;
import com.smarthospital.adapters.AppointmentAdapter;
import com.smarthospital.databinding.ActivityPatientDashboardBinding;
import com.smarthospital.models.Appointment;
import com.smarthospital.models.Patient;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.util.ArrayList;
import java.util.List;

public class PatientDashboardActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityPatientDashboardBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;
    private Patient currentPatient;
    private final List<Appointment> upcomingAppointments = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPatientDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        setupDrawer();
        setupQuickActions();
        loadPatientData();
        loadUpcomingAppointments();

        binding.layoutAppointments.setOnClickListener(v -> showAppointmentsSheet());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("HealthCare App");
        }
        String name = sessionManager.getUserName();
        binding.tvWelcome.setText("Welcome, " + (name.isEmpty() ? "Patient" : name));
    }

    private void setupDrawer() {
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, binding.drawerLayout, binding.toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
        binding.navView.setNavigationItemSelectedListener(this);
    }

    private void setupQuickActions() {
        binding.cardBookAppointment.setOnClickListener(v ->
                startActivity(new Intent(this, BookAppointmentActivity.class)));
        binding.cardOrderMedicine.setOnClickListener(v ->
                startActivity(new Intent(this, OrderMedicineActivity.class)));
        binding.cardEmergencySos.setOnClickListener(v ->
                startActivity(new Intent(this, EmergencySOSActivity.class)));
        binding.cardMedicalRecords.setOnClickListener(v ->
                startActivity(new Intent(this, MedicalRecordsActivity.class)));
        binding.cardMyProfile.setOnClickListener(v ->
                startActivity(new Intent(this, PatientProfileActivity.class)));
        binding.cardRegisterFace.setOnClickListener(v ->
                startActivity(new Intent(this, FaceRegisterActivity.class)));
    }

    private void loadPatientData() {
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) return;

        firebaseHelper.getPatientsRef().child(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            currentPatient = snapshot.getValue(Patient.class);
                            if (currentPatient != null) updatePatientUI();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(PatientDashboardActivity.this,
                                "Error loading data", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updatePatientUI() {
        String name = currentPatient.getName();
        if (name != null && !name.isEmpty()) {
            binding.tvPatientName.setText(name);
            String[] parts = name.split(" ");
            String initials = parts.length >= 2
                    ? String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)
                    : String.valueOf(parts[0].charAt(0));
            binding.tvInitials.setText(initials.toUpperCase());
        }

        if (currentPatient.isAdmitted()) {
            binding.cardAdmissionStatus.setVisibility(View.VISIBLE);
            binding.tvRoomInfo.setText("Room: " + currentPatient.getRoomNumber()
                    + " | Bed: " + currentPatient.getBedNumber());
            binding.tvDiagnosis.setText("Diagnosis: " + currentPatient.getDiagnosis());
            binding.tvDischargeDate.setText("Est. Discharge: " + currentPatient.getDischargeDate());
        } else {
            binding.cardAdmissionStatus.setVisibility(View.GONE);
        }
    }

    private void loadUpcomingAppointments() {
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) return;

        firebaseHelper.getAppointmentsRef()
                .orderByChild("patientId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        upcomingAppointments.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Appointment appt = snap.getValue(Appointment.class);
                            if (appt != null &&
                                    (Appointment.STATUS_PENDING.equals(appt.getStatus()) ||
                                            Appointment.STATUS_CONFIRMED.equals(appt.getStatus()))) {
                                upcomingAppointments.add(appt);
                            }
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void showAppointmentsSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View sheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_appointments, null);
        sheet.setContentView(sheetView);

        TextView tvTitle = sheetView.findViewById(R.id.tvSheetTitle);
        TextView tvEmpty = sheetView.findViewById(R.id.tvSheetEmpty);
        RecyclerView rv = sheetView.findViewById(R.id.rvSheetAppointments);

        tvTitle.setText("Upcoming Appointments");

        if (upcomingAppointments.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rv.setVisibility(View.VISIBLE);
            rv.setLayoutManager(new LinearLayoutManager(this));
            rv.setAdapter(new AppointmentAdapter(upcomingAppointments, appt -> {
                sheet.dismiss();
                // tapping an appointment opens BookAppointment for reference,
                // or replace with a detail screen if you have one
            }, false));
        }

        sheet.show();
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_book_appointment) {
            startActivity(new Intent(this, BookAppointmentActivity.class));
        } else if (id == R.id.nav_order_medicine) {
            startActivity(new Intent(this, OrderMedicineActivity.class));
        } else if (id == R.id.nav_emergency) {
            startActivity(new Intent(this, EmergencySOSActivity.class));
        } else if (id == R.id.nav_records) {
            startActivity(new Intent(this, MedicalRecordsActivity.class));
        } else if (id == R.id.nav_profile) {
            startActivity(new Intent(this, PatientProfileActivity.class));
        } else if (id == R.id.nav_logout) {
            logout();
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    private void logout() {
        sessionManager.clearSession();
        firebaseHelper.signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}
