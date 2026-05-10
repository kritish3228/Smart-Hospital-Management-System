package com.smarthospital.activities.patient;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.smarthospital.R;
import com.smarthospital.databinding.ActivityPatientProfileSetupBinding;
import com.smarthospital.models.Patient;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class PatientProfileSetupActivity extends AppCompatActivity {

    private ActivityPatientProfileSetupBinding binding;
    private FirebaseHelper firebaseHelper;
    private String uid, name, email, phone;

    private static final String[] BLOOD_GROUPS = {
            "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
    };
    private static final String[] GENDERS = {
            "Male", "Female", "Other", "Prefer not to say"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPatientProfileSetupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        uid = getIntent().getStringExtra("uid");
        name = getIntent().getStringExtra("name");
        email = getIntent().getStringExtra("email");
        phone = getIntent().getStringExtra("phone");
        if (uid == null) uid = firebaseHelper.getCurrentUserId();

        setupDropdowns();
        setupDatePicker();
        binding.btnSaveProfile.setOnClickListener(v -> saveProfile());
    }

    private void setupDropdowns() {
        ArrayAdapter<String> bloodAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, BLOOD_GROUPS);
        binding.actvBloodGroup.setAdapter(bloodAdapter);

        ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, GENDERS);
        binding.actvGender.setAdapter(genderAdapter);
    }

    private void setupDatePicker() {
        DatePickerDialog.OnDateSetListener dateSetListener = (view, year, month, dayOfMonth) -> {
            Calendar cal = Calendar.getInstance();
            cal.set(year, month, dayOfMonth);
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            binding.etDob.setText(sdf.format(cal.getTime()));
        };

        View.OnClickListener showPicker = v -> {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.YEAR, -20);
            DatePickerDialog dialog = new DatePickerDialog(
                    this,
                    dateSetListener,
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            );
            dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
            dialog.show();
        };

        binding.etDob.setOnClickListener(showPicker);
        binding.tilDob.setEndIconOnClickListener(showPicker);
    }

    private void saveProfile() {
        String dob = binding.etDob.getText().toString().trim();
        String gender = binding.actvGender.getText().toString().trim();
        String bloodGroup = binding.actvBloodGroup.getText().toString().trim();
        String address = binding.etAddress.getText().toString().trim();
        String emergencyContactName = binding.etEmergencyName.getText().toString().trim();
        String emergencyContact = binding.etEmergencyPhone.getText().toString().trim();
        String allergies = binding.etAllergies.getText().toString().trim();
        String chronicConditions = binding.etChronicConditions.getText().toString().trim();
        String currentMedications = binding.etCurrentMedications.getText().toString().trim();

        if (TextUtils.isEmpty(dob)) {
            Toast.makeText(this, "Please select date of birth", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(gender)) {
            Toast.makeText(this, "Please select gender", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        Patient patient = new Patient();
        patient.setPatientId(uid);
        patient.setUid(uid);
        patient.setName(name);
        patient.setEmail(email);
        patient.setPhone(phone);
        patient.setDateOfBirth(dob);
        patient.setGender(gender);
        patient.setBloodGroup(bloodGroup);
        patient.setAddress(address);
        patient.setEmergencyContactName(emergencyContactName);
        patient.setEmergencyContact(emergencyContact);
        patient.setAllergies(TextUtils.isEmpty(allergies) ? "None" : allergies);
        patient.setChronicConditions(TextUtils.isEmpty(chronicConditions) ? "None" : chronicConditions);
        patient.setCurrentMedications(TextUtils.isEmpty(currentMedications) ? "None" : currentMedications);
        patient.setAdmitted(false);
        patient.setPriorityLevel("LOW");
        patient.setCreatedAt(System.currentTimeMillis());

        firebaseHelper.getPatientsRef().child(uid).setValue(patient)
                .addOnCompleteListener(task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Profile saved!", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(this, PatientDashboardActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(this, "Failed to save profile", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSaveProfile.setEnabled(!loading);
    }
}