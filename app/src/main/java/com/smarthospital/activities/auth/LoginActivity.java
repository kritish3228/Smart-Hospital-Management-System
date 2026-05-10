package com.smarthospital.activities.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.smarthospital.R;
import com.smarthospital.activities.admin.AdminDashboardActivity;
import com.smarthospital.activities.doctor.DoctorDashboardActivity;
import com.smarthospital.activities.patient.PatientDashboardActivity;
import com.smarthospital.activities.pharmacy.PharmacyDashboardActivity;
import com.smarthospital.databinding.ActivityLoginBinding;
import com.smarthospital.models.User;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.activities.face.FaceLoginActivity;
import androidx.annotation.NonNull;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupClickListeners();
    }

    private void setupClickListeners() {
        binding.btnLogin.setOnClickListener(v -> attemptLogin());

        binding.btnFaceLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, FaceLoginActivity.class));
        });

        binding.tvRegister.setOnClickListener(v -> {
            startActivity(new Intent(this, RoleSelectionActivity.class));
        });

        binding.tvForgotPassword.setOnClickListener(v -> {
            String email = binding.etEmail.getText().toString().trim();
            if (TextUtils.isEmpty(email)) {
                binding.etEmail.setError("Enter your email first");
                return;
            }
            firebaseHelper.getAuth().sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this,
                                    "Password reset email sent", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this,
                                    "Failed to send reset email", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    private void attemptLogin() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            binding.tilEmail.setError("Email is required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            binding.tilPassword.setError("Password is required");
            return;
        }

        setLoading(true);

        firebaseHelper.getAuth().signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = firebaseHelper.getCurrentUserId();
                        loadUserAndRoute(uid);
                    } else {
                        setLoading(false);
                        String msg = task.getException() != null
                                ? task.getException().getMessage() : "Login failed";
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void loadUserAndRoute(String uid) {
        firebaseHelper.getUsersRef().child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        setLoading(false);
                        if (snapshot.exists()) {
                            User user = snapshot.getValue(User.class);
                            if (user != null) {
                                sessionManager.createSession(
                                        user.getUid(), user.getName(), user.getEmail(),
                                        user.getRole(),
                                        user.getProfileImageUrl() != null
                                                ? user.getProfileImageUrl() : "");
                                routeByRole(user.getRole());
                            }
                        } else {
                            Toast.makeText(LoginActivity.this,
                                    "User record not found", Toast.LENGTH_SHORT).show();
                            firebaseHelper.signOut();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        setLoading(false);
                        Toast.makeText(LoginActivity.this,
                                "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void routeByRole(String role) {
        Intent intent;
        switch (role) {
            case User.ROLE_PATIENT:
                intent = new Intent(this, PatientDashboardActivity.class);
                break;
            case User.ROLE_DOCTOR:
            case User.ROLE_NURSE:
                intent = new Intent(this, DoctorDashboardActivity.class);
                break;
            case User.ROLE_ADMIN:
                intent = new Intent(this, AdminDashboardActivity.class);
                break;
            case User.ROLE_PHARMACY:
                intent = new Intent(this, PharmacyDashboardActivity.class);
                break;
            default:
                Toast.makeText(this, "Unknown role", Toast.LENGTH_SHORT).show();
                return;
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!loading);
    }
}
