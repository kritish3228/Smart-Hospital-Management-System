package com.smarthospital.activities.doctor;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.adapters.AppointmentAdapter;
import com.smarthospital.databinding.ActivityPatientDetailBinding;
import com.smarthospital.models.Appointment;
import com.smarthospital.models.Patient;
import com.smarthospital.utils.FirebaseHelper;
import java.util.ArrayList;
import java.util.List;

public class PatientDetailActivity extends AppCompatActivity {

    private ActivityPatientDetailBinding binding;
    private FirebaseHelper firebaseHelper;
    private String patientId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPatientDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        patientId = getIntent().getStringExtra("patientId");

        setupToolbar();
        loadPatientDetails();
        loadPatientAppointments();
        setupAdmissionActions();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Patient Details");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void loadPatientDetails() {
        if (patientId == null) return;
        firebaseHelper.getPatientsRef().child(patientId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Patient patient = snapshot.getValue(Patient.class);
                        if (patient != null) bindPatient(patient);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void bindPatient(Patient patient) {
        binding.tvPatientName.setText(patient.getName());
        binding.tvPatientId.setText("ID: " + patient.getPatientId());
        binding.tvDob.setText("DOB: " + patient.getDateOfBirth());
        binding.tvGender.setText("Gender: " + patient.getGender());
        binding.tvBloodGroup.setText("Blood: " + patient.getBloodGroup());
        binding.tvPhone.setText(patient.getPhone());
        binding.tvAllergies.setText(patient.getAllergies());
        binding.tvChronicConditions.setText(patient.getChronicConditions());
        binding.tvCurrentMedications.setText(patient.getCurrentMedications());

        // Priority badge
        String priority = patient.getPriorityLevel() != null ? patient.getPriorityLevel() : "LOW";
        binding.tvPriority.setText(priority);
        int colorRes;
        switch (priority) {
            case "HIGH": colorRes = R.color.priority_high_bg; break;
            case "MEDIUM": colorRes = R.color.priority_medium_bg; break;
            default: colorRes = R.color.priority_low_bg; break;
        }
        binding.tvPriority.setBackgroundResource(colorRes);

        // Admission status
        if (patient.isAdmitted()) {
            binding.admissionCard.setVisibility(View.VISIBLE);
            binding.tvRoom.setText("Room: " + patient.getRoomNumber());
            binding.tvBed.setText("Bed: " + patient.getBedNumber());
            binding.tvDiagnosis.setText("Diagnosis: " + patient.getDiagnosis());
            binding.tvTreatmentPlan.setText("Treatment: " + patient.getTreatmentPlan());
            binding.tvDischarge.setText("Est. Discharge: " + patient.getDischargeDate());
        } else {
            binding.admissionCard.setVisibility(View.GONE);
        }

        // Initials
        String name = patient.getName();
        if (name != null && !name.isEmpty()) {
            String[] parts = name.split(" ");
            String initials = parts.length >= 2
                    ? String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)
                    : String.valueOf(parts[0].charAt(0));
            binding.tvInitials.setText(initials.toUpperCase());
        }
    }

    private void loadPatientAppointments() {
        List<Appointment> apptList = new ArrayList<>();
        AppointmentAdapter adapter = new AppointmentAdapter(apptList, null, false);
        binding.rvAppointments.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAppointments.setAdapter(adapter);

        firebaseHelper.getAppointmentsRef()
                .orderByChild("patientId").equalTo(patientId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        apptList.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Appointment a = snap.getValue(Appointment.class);
                            if (a != null) apptList.add(a);
                        }
                        adapter.notifyDataSetChanged();
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void setupAdmissionActions() {
        binding.btnAdmitPatient.setOnClickListener(v -> showAdmitDialog());
        binding.btnDischarge.setOnClickListener(v -> dischargePatient());
        binding.btnUpdateDetails.setOnClickListener(v -> showUpdateDetailsDialog());
    }

    private void showAdmitDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_admit_patient, null);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Admit Patient")
                .setView(dialogView)
                .setPositiveButton("Admit", (d, w) -> {
                    android.widget.EditText etRoom = dialogView.findViewById(R.id.etRoom);
                    android.widget.EditText etBed = dialogView.findViewById(R.id.etBed);
                    android.widget.EditText etDiag = dialogView.findViewById(R.id.etDiagnosis);
                    android.widget.EditText etTreat = dialogView.findViewById(R.id.etTreatment);
                    android.widget.EditText etDischarge = dialogView.findViewById(R.id.etDischarge);

                    java.util.Map<String, Object> updates = new java.util.HashMap<>();
                    updates.put("isAdmitted", true);
                    updates.put("roomNumber", etRoom.getText().toString().trim());
                    updates.put("bedNumber", etBed.getText().toString().trim());
                    updates.put("diagnosis", etDiag.getText().toString().trim());
                    updates.put("treatmentPlan", etTreat.getText().toString().trim());
                    updates.put("dischargeDate", etDischarge.getText().toString().trim());
                    updates.put("admissionDate", new java.text.SimpleDateFormat(
                            "dd MMM yyyy", java.util.Locale.getDefault())
                            .format(new java.util.Date()));

                    firebaseHelper.getPatientsRef().child(patientId).updateChildren(updates)
                            .addOnCompleteListener(task ->
                                    Toast.makeText(this,
                                            task.isSuccessful() ? "Patient admitted!" : "Failed",
                                            Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void dischargePatient() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Discharge Patient")
                .setMessage("Confirm discharge for this patient?")
                .setPositiveButton("Discharge", (d, w) -> {
                    java.util.Map<String, Object> updates = new java.util.HashMap<>();
                    updates.put("isAdmitted", false);
                    updates.put("roomNumber", "");
                    updates.put("bedNumber", "");
                    firebaseHelper.getPatientsRef().child(patientId).updateChildren(updates)
                            .addOnCompleteListener(task ->
                                    Toast.makeText(this,
                                            task.isSuccessful() ? "Patient discharged" : "Failed",
                                            Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void showUpdateDetailsDialog() {
        // Quick mood/anxiety update dialog
        android.widget.EditText etMood = new android.widget.EditText(this);
        etMood.setHint("Mood level (1-10)");
        etMood.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Update Patient Mood")
                .setView(etMood)
                .setPositiveButton("Update", (d, w) -> {
                    String val = etMood.getText().toString().trim();
                    if (!val.isEmpty()) {
                        firebaseHelper.getPatientsRef().child(patientId)
                                .child("moodLevel").setValue(Integer.parseInt(val))
                                .addOnCompleteListener(task ->
                                        Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show());
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
