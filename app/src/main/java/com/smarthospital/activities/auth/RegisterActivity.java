package com.smarthospital.activities.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.smarthospital.R;
import com.smarthospital.activities.doctor.DoctorRegistrationActivity;
import com.smarthospital.activities.patient.PatientProfileSetupActivity;
import com.smarthospital.activities.pharmacy.PharmacyRegistrationActivity;
import com.smarthospital.databinding.ActivityRegisterBinding;
import com.smarthospital.models.User;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseHelper firebaseHelper;
    private String selectedRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        selectedRole = getIntent().getStringExtra("role");
        if (selectedRole == null) selectedRole = User.ROLE_PATIENT;

        setupRoleUI();
        binding.btnRegister.setOnClickListener(v -> attemptRegister());
        binding.tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void setupRoleUI() {
        String roleLabel = "";
        switch (selectedRole) {
            case User.ROLE_PATIENT: roleLabel = "Patient"; break;
            case User.ROLE_DOCTOR: roleLabel = "Doctor / Nurse"; break;
            case User.ROLE_ADMIN: roleLabel = "Administrator"; break;
            case User.ROLE_PHARMACY: roleLabel = "Pharmacy"; break;
        }
        binding.tvRoleLabel.setText("Register as " + roleLabel);
    }

    private void attemptRegister() {
        String name = binding.etName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String phone = binding.etPhone.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();
        String confirm = binding.etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(name)) { binding.tilName.setError("Name required"); return; }
        if (TextUtils.isEmpty(email)) { binding.tilEmail.setError("Email required"); return; }
        if (TextUtils.isEmpty(phone)) { binding.tilPhone.setError("Phone required"); return; }
        if (TextUtils.isEmpty(password)) { binding.tilPassword.setError("Password required"); return; }
        if (password.length() < 6) { binding.tilPassword.setError("Min 6 characters"); return; }
        if (!password.equals(confirm)) { binding.tilConfirm.setError("Passwords do not match"); return; }

        setLoading(true);

        firebaseHelper.getAuth().createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = firebaseHelper.getCurrentUserId();
                        User user = new User(uid, name, email, phone, selectedRole);
                        firebaseHelper.getUsersRef().child(uid).setValue(user)
                                .addOnCompleteListener(dbTask -> {
                                    setLoading(false);
                                    if (dbTask.isSuccessful()) {
                                        SessionManager.getInstance(this).createSession(
                                                uid, name, email, selectedRole, "");
                                        goToProfileSetup(uid, name, email, phone);
                                    } else {
                                        Toast.makeText(this, "DB error", Toast.LENGTH_SHORT).show();
                                    }
                                });
                    } else {
                        setLoading(false);
                        String msg = task.getException() != null
                                ? task.getException().getMessage() : "Registration failed";
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void goToProfileSetup(String uid, String name, String email, String phone) {
        Intent intent;
        switch (selectedRole) {
            case User.ROLE_PATIENT:
                intent = new Intent(this, PatientProfileSetupActivity.class);
                break;
            case User.ROLE_DOCTOR:
                intent = new Intent(this, DoctorRegistrationActivity.class);
                break;
            case User.ROLE_PHARMACY:
                intent = new Intent(this, PharmacyRegistrationActivity.class);
                break;
            default:
                // Admin goes straight to dashboard after creation
                intent = new Intent(this, LoginActivity.class);
                break;
        }
        intent.putExtra("uid", uid);
        intent.putExtra("name", name);
        intent.putExtra("email", email);
        intent.putExtra("phone", phone);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!loading);
    }
}
