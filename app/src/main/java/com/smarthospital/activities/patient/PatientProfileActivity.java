package com.smarthospital.activities.patient;

import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.activities.auth.LoginActivity;
import com.smarthospital.databinding.ActivityPatientProfileBinding;
import com.smarthospital.models.Patient;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;

public class PatientProfileActivity extends AppCompatActivity {

    private ActivityPatientProfileBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPatientProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        loadProfile();
        setupSettingsItems();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("HealthCare App");
        binding.tvWelcome.setText("Welcome, " + sessionManager.getUserName());
    }

    private void loadProfile() {
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) return;

        firebaseHelper.getPatientsRef().child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Patient p = snapshot.getValue(Patient.class);
                        if (p != null) bindPatient(p);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });
    }

    private void bindPatient(Patient p) {
        String name = p.getName();
        binding.tvName.setText(name);
        binding.tvRole.setText("Patient");
        binding.tvEmployeeId.setText("ID: " + p.getPatientId().substring(0, 8).toUpperCase());
        binding.tvDepartment.setText(p.getBloodGroup() != null
                ? "Blood Group: " + p.getBloodGroup() : "Blood Group: N/A");
        binding.tvEmail.setText(p.getEmail());
        binding.tvPhone.setText(p.getPhone());

        if (name != null && !name.isEmpty()) {
            String[] parts = name.split(" ");
            String initials = parts.length >= 2
                    ? String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)
                    : String.valueOf(parts[0].charAt(0));
            binding.tvAvatarInitials.setText(initials.toUpperCase());
        }
    }

    private void setupSettingsItems() {
        binding.itemNotifications.setOnClickListener(v ->
                android.widget.Toast.makeText(this, "Notification settings coming soon",
                        android.widget.Toast.LENGTH_SHORT).show());

        binding.itemPrivacy.setOnClickListener(v ->
                android.widget.Toast.makeText(this, "Privacy settings coming soon",
                        android.widget.Toast.LENGTH_SHORT).show());

        binding.itemChangePassword.setOnClickListener(v -> {
            String email = sessionManager.getUserEmail();
            if (!email.isEmpty()) {
                firebaseHelper.getAuth().sendPasswordResetEmail(email)
                        .addOnCompleteListener(task ->
                                android.widget.Toast.makeText(this,
                                        task.isSuccessful()
                                                ? "Password reset email sent"
                                                : "Failed",
                                        android.widget.Toast.LENGTH_SHORT).show());
            }
        });

        binding.itemSignOut.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Sign Out")
                    .setMessage("Are you sure?")
                    .setPositiveButton("Sign Out", (d, w) -> logout())
                    .setNegativeButton("Cancel", null).show();
        });
    }

    private void logout() {
        sessionManager.clearSession();
        firebaseHelper.signOut();
        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }
}
