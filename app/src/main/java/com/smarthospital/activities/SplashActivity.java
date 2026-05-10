package com.smarthospital.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseUser;
import com.smarthospital.R;
import com.smarthospital.activities.auth.LoginActivity;
import com.smarthospital.activities.admin.AdminDashboardActivity;
import com.smarthospital.activities.doctor.DoctorDashboardActivity;
import com.smarthospital.activities.patient.PatientDashboardActivity;
import com.smarthospital.activities.pharmacy.PharmacyDashboardActivity;
import com.smarthospital.models.User;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import androidx.annotation.NonNull;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DELAY = 2000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        new Handler(Looper.getMainLooper())
                .postDelayed(this::checkAuthState, SPLASH_DELAY);
    }

    private void checkAuthState() {
        try {
            FirebaseUser currentUser = FirebaseHelper.getInstance().getCurrentUser();
            SessionManager session = SessionManager.getInstance(this);

            // ✅ PRIORITIZE SESSION (FACE LOGIN)
            if (session.isLoggedIn()) {
                routeByRole(session.getUserRole());
            }
            // ✅ fallback for email login
            else if (currentUser != null) {
                fetchUserRoleAndRoute(currentUser.getUid());
            }
            else {
                goToLogin();
            }

        } catch (Exception e) {
            goToLogin();
        }
    }

    private void fetchUserRoleAndRoute(String uid) {
        FirebaseHelper.getInstance().getUsersRef().child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            User user = snapshot.getValue(User.class);
                            if (user != null) {
                                SessionManager.getInstance(SplashActivity.this)
                                        .createSession(user.getUid(), user.getName(),
                                                user.getEmail(), user.getRole(),
                                                user.getProfileImageUrl() != null
                                                        ? user.getProfileImageUrl() : "");
                                routeByRole(user.getRole());
                            } else {
                                goToLogin();
                            }
                        } else {
                            goToLogin();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        goToLogin();
                    }
                });
    }

    private void routeByRole(String role) {
        if (role == null) { goToLogin(); return; }
        Intent intent;
        switch (role) {
            case User.ROLE_PATIENT:
                intent = new Intent(this, PatientDashboardActivity.class); break;
            case User.ROLE_DOCTOR:
            case User.ROLE_NURSE:
                intent = new Intent(this, DoctorDashboardActivity.class); break;
            case User.ROLE_ADMIN:
                intent = new Intent(this, AdminDashboardActivity.class); break;
            case User.ROLE_PHARMACY:
                intent = new Intent(this, PharmacyDashboardActivity.class); break;
            default:
                intent = new Intent(this, LoginActivity.class); break;
        }
        startActivity(intent);
        finish();
    }

    private void goToLogin() {
        try { FirebaseHelper.getInstance().signOut(); } catch (Exception ignored) {}
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}