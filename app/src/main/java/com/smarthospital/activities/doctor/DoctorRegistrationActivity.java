package com.smarthospital.activities.doctor;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.smarthospital.R;
import com.smarthospital.databinding.ActivityDoctorRegistrationBinding;
import com.smarthospital.models.Doctor;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;

public class DoctorRegistrationActivity extends AppCompatActivity {

    private ActivityDoctorRegistrationBinding binding;
    private FirebaseHelper firebaseHelper;
    private String uid, name, email, phone;

    private static final String[] SPECIALIZATIONS = {
        "General Medicine", "Cardiology", "Neurology", "Orthopedics",
        "Pediatrics", "Gynecology", "Dermatology", "Ophthalmology",
        "ENT", "Psychiatry", "Oncology", "Radiology",
        "Anesthesiology", "Emergency Medicine", "Surgery", "Nursing"
    };

    private static final String[] DEPARTMENTS = {
        "General Ward", "ICU", "Emergency", "Cardiology Ward",
        "Neurology Ward", "Pediatric Ward", "Maternity Ward",
        "Orthopedic Ward", "Oncology Ward", "Outpatient"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDoctorRegistrationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        uid = getIntent().getStringExtra("uid");
        name = getIntent().getStringExtra("name");
        email = getIntent().getStringExtra("email");
        phone = getIntent().getStringExtra("phone");
        if (uid == null) uid = firebaseHelper.getCurrentUserId();

        setupToolbar();
        setupDropdowns();
        binding.btnSave.setOnClickListener(v -> saveRegistration());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Doctor Registration");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupDropdowns() {
        binding.actvSpecialization.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, SPECIALIZATIONS));
        binding.actvDepartment.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, DEPARTMENTS));
    }

    private void saveRegistration() {
        String specialization = binding.actvSpecialization.getText().toString().trim();
        String department = binding.actvDepartment.getText().toString().trim();
        String license = binding.etLicenseNumber.getText().toString().trim();
        String employeeId = binding.etEmployeeId.getText().toString().trim();
        String qualification = binding.etQualification.getText().toString().trim();
        String expStr = binding.etExperience.getText().toString().trim();

        if (TextUtils.isEmpty(specialization)) {
            Toast.makeText(this, "Select specialization", Toast.LENGTH_SHORT).show(); return;
        }
        if (TextUtils.isEmpty(license)) {
            binding.tilLicense.setError("License number required"); return;
        }

        setLoading(true);

        Doctor doctor = new Doctor();
        doctor.setDoctorId(uid);
        doctor.setUid(uid);
        doctor.setName(name);
        doctor.setEmail(email);
        doctor.setPhone(phone);
        doctor.setSpecialization(specialization);
        doctor.setDepartment(TextUtils.isEmpty(department) ? "General Ward" : department);
        doctor.setLicenseNumber(license);
        doctor.setEmployeeId(TextUtils.isEmpty(employeeId)
                ? "EMP-" + uid.substring(0, 6).toUpperCase() : employeeId);
        doctor.setQualification(qualification);
        doctor.setYearsOfExperience(TextUtils.isEmpty(expStr) ? 0 : Integer.parseInt(expStr));
        doctor.setAvailable(true);
        doctor.setApproved(false); // Requires admin approval
        doctor.setCreatedAt(System.currentTimeMillis());

        firebaseHelper.getDoctorsRef().child(uid).setValue(doctor)
                .addOnCompleteListener(task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this,
                                "Registration submitted! Awaiting admin approval.",
                                Toast.LENGTH_LONG).show();
                        Intent i = new Intent(this, DoctorDashboardActivity.class);
                        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    } else {
                        Toast.makeText(this, "Save failed. Try again.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSave.setEnabled(!loading);
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
