package com.smarthospital.activities.doctor;

import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.activities.auth.LoginActivity;
import com.smarthospital.databinding.ActivityDoctorProfileBinding;
import com.smarthospital.models.Doctor;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;

public class DoctorProfileActivity extends AppCompatActivity {

    private ActivityDoctorProfileBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDoctorProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        loadProfile();
        setupSettingsItems();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("HealthCare App");
        }
        binding.tvWelcome.setText("Welcome, " + sessionManager.getUserName());
    }

    private void loadProfile() {
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) return;

        firebaseHelper.getDoctorsRef().child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Doctor doctor = snapshot.getValue(Doctor.class);
                        if (doctor != null) {
                            bindDoctor(doctor);
                        } else {
                            // Fallback: use session data
                            bindFromSession();
                        }
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {
                        bindFromSession();
                    }
                });
    }

    private void bindDoctor(Doctor doctor) {
        String name = doctor.getName();
        binding.tvName.setText(name);
        binding.tvRole.setText(doctor.getSpecialization() != null
                ? doctor.getSpecialization() : "Medical Staff");
        binding.tvEmployeeId.setText("ID: " + (doctor.getEmployeeId() != null
                ? doctor.getEmployeeId() : doctor.getUid().substring(0, 8).toUpperCase()));
        binding.tvDepartment.setText(doctor.getDepartment());
        binding.tvEmail.setText(doctor.getEmail());
        binding.tvPhone.setText(doctor.getPhone());

        // Avatar initials
        if (name != null && !name.isEmpty()) {
            String[] parts = name.split(" ");
            String initials = parts.length >= 2
                    ? String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)
                    : String.valueOf(parts[0].charAt(0));
            binding.tvAvatarInitials.setText(initials.toUpperCase());
        }
    }

    private void bindFromSession() {
        String name = sessionManager.getUserName();
        binding.tvName.setText(name);
        binding.tvRole.setText("Medical Staff");
        binding.tvEmployeeId.setText("ID: " + sessionManager.getUserId().substring(0, 8).toUpperCase());
        binding.tvEmail.setText(sessionManager.getUserEmail());
        binding.tvDepartment.setText("General Ward");
        binding.tvPhone.setText("");

        if (name != null && !name.isEmpty()) {
            String[] parts = name.split(" ");
            String initials = parts.length >= 2
                    ? String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)
                    : String.valueOf(parts[0].charAt(0));
            binding.tvAvatarInitials.setText(initials.toUpperCase());
        }
    }

    private void setupSettingsItems() {
        // Notifications
        binding.itemNotifications.setOnClickListener(v ->
                showToast("Notification settings coming soon"));

        // Privacy
        binding.itemPrivacy.setOnClickListener(v ->
                showToast("Privacy settings coming soon"));

        // Change Password
        binding.itemChangePassword.setOnClickListener(v -> {
            String email = sessionManager.getUserEmail();
            if (!email.isEmpty()) {
                firebaseHelper.getAuth().sendPasswordResetEmail(email)
                        .addOnCompleteListener(task ->
                                showToast(task.isSuccessful()
                                        ? "Password reset email sent"
                                        : "Failed to send reset email"));
            }
        });

        // Sign Out
        binding.itemSignOut.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Sign Out")
                    .setMessage("Are you sure you want to sign out?")
                    .setPositiveButton("Sign Out", (d, w) -> logout())
                    .setNegativeButton("Cancel", null).show();
        });
    }

    private void logout() {
        sessionManager.clearSession();
        firebaseHelper.signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showToast(String msg) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show();
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
