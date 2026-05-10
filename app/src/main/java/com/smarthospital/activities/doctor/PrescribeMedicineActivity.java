package com.smarthospital.activities.doctor;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.smarthospital.R;
import com.smarthospital.databinding.ActivityPrescribeMedicineBinding;
import com.smarthospital.models.Prescription;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.util.ArrayList;
import java.util.List;

public class PrescribeMedicineActivity extends AppCompatActivity {

    private ActivityPrescribeMedicineBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;
    private String appointmentId, patientId, patientName;
    private final List<View> medicineRows = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPrescribeMedicineBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        appointmentId = getIntent().getStringExtra("appointmentId");
        patientId = getIntent().getStringExtra("patientId");
        patientName = getIntent().getStringExtra("patientName");

        setupToolbar();
        binding.tvPatientName.setText("Patient: " + patientName);
        addMedicineRow();

        binding.btnAddMedicine.setOnClickListener(v -> addMedicineRow());
        binding.btnIssuePrescription.setOnClickListener(v -> issuePrescription());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Prescribe Medicine");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void addMedicineRow() {
        View row = LayoutInflater.from(this)
                .inflate(R.layout.item_prescription_row, binding.medicineContainer, false);
        binding.medicineContainer.addView(row);
        medicineRows.add(row);

        row.findViewById(R.id.btnRemoveRow).setOnClickListener(v -> {
            if (medicineRows.size() > 1) {
                binding.medicineContainer.removeView(row);
                medicineRows.remove(row);
            }
        });
    }

    private void issuePrescription() {
        String diagnosis = binding.etDiagnosis.getText().toString().trim();
        String instructions = binding.etInstructions.getText().toString().trim();
        String followUp = binding.etFollowUp.getText().toString().trim();

        if (TextUtils.isEmpty(diagnosis)) {
            binding.tilDiagnosis.setError("Diagnosis required");
            return;
        }

        List<Prescription.PrescriptionItem> items = new ArrayList<>();
        for (View row : medicineRows) {
            TextInputEditText etName = row.findViewById(R.id.etMedicineName);
            TextInputEditText etDosage = row.findViewById(R.id.etDosage);
            TextInputEditText etFreq = row.findViewById(R.id.etFrequency);
            TextInputEditText etDuration = row.findViewById(R.id.etDuration);
            TextInputEditText etNote = row.findViewById(R.id.etMedicineNote);

            String mName = etName.getText().toString().trim();
            if (TextUtils.isEmpty(mName)) continue;

            items.add(new Prescription.PrescriptionItem(
                    mName,
                    etDosage.getText().toString().trim(),
                    etFreq.getText().toString().trim(),
                    etDuration.getText().toString().trim(),
                    etNote.getText().toString().trim()
            ));
        }

        if (items.isEmpty()) {
            Toast.makeText(this, "Add at least one medicine", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.btnIssuePrescription.setEnabled(false);

        String prescriptionId = firebaseHelper.getPrescriptionsRef().push().getKey();
        Prescription prescription = new Prescription();
        prescription.setPrescriptionId(prescriptionId);
        prescription.setPatientId(patientId);
        prescription.setPatientName(patientName);
        prescription.setDoctorId(firebaseHelper.getCurrentUserId());
        prescription.setDoctorName(sessionManager.getUserName());
        prescription.setAppointmentId(appointmentId);
        prescription.setMedicines(items);
        prescription.setDiagnosis(diagnosis);
        prescription.setInstructions(instructions);
        prescription.setFollowUpDate(followUp);
        prescription.setIssuedAt(System.currentTimeMillis());
        prescription.setActive(true);

        firebaseHelper.getPrescriptionsRef().child(prescriptionId).setValue(prescription)
                .addOnCompleteListener(task -> {
                    binding.btnIssuePrescription.setEnabled(true);
                    if (task.isSuccessful()) {
                        // Mark appointment as completed
                        if (appointmentId != null) {
                            firebaseHelper.getAppointmentsRef()
                                    .child(appointmentId)
                                    .child("status")
                                    .setValue(Appointment.STATUS_COMPLETED);
                        }
                        Toast.makeText(this,
                                "Prescription issued successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Failed to issue prescription", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // Static reference to Appointment.STATUS_COMPLETED
    private static class Appointment {
        static final String STATUS_COMPLETED = "completed";
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
