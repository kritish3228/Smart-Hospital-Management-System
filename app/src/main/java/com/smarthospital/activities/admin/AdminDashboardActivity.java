package com.smarthospital.activities.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.activities.auth.LoginActivity;
import com.smarthospital.databinding.ActivityAdminDashboardBinding;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;

public class AdminDashboardActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityAdminDashboardBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());

            firebaseHelper = FirebaseHelper.getInstance();
            sessionManager = SessionManager.getInstance(this);

            setupToolbar();
            setupDrawer();
            loadStats();
            setupActions();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupToolbar() {
        try {
            setSupportActionBar(binding.toolbar);
            if (getSupportActionBar() != null) getSupportActionBar().setTitle("Admin Dashboard");
            binding.tvWelcome.setText("Welcome, " + sessionManager.getUserName());
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void setupDrawer() {
        try {
            ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                    this, binding.drawerLayout, binding.toolbar,
                    R.string.navigation_drawer_open, R.string.navigation_drawer_close);
            binding.drawerLayout.addDrawerListener(toggle);
            toggle.syncState();
            binding.navView.setNavigationItemSelectedListener(this);

            // Fix nav header name
            android.view.View header = binding.navView.getHeaderView(0);
            android.widget.TextView tvNavName = header.findViewById(R.id.tvNavName);
            android.widget.TextView tvNavRole = header.findViewById(R.id.tvNavRole);
            android.widget.TextView tvNavInitials = header.findViewById(R.id.tvNavInitials);
            String name = sessionManager.getUserName();
            if (tvNavName != null) tvNavName.setText(name);
            if (tvNavRole != null) tvNavRole.setText("Administrator");
            if (tvNavInitials != null && !name.isEmpty()) {
                String[] parts = name.split(" ");
                String initials = parts.length >= 2
                        ? String.valueOf(parts[0].charAt(0)) + parts[parts.length-1].charAt(0)
                        : String.valueOf(parts[0].charAt(0));
                tvNavInitials.setText(initials.toUpperCase());
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadStats() {
        try {
            firebaseHelper.getLeaveRequestsRef()
                    .orderByChild("status").equalTo("pending")
                    .addValueEventListener(new ValueEventListener() {
                        @Override public void onDataChange(@NonNull DataSnapshot s) {
                            try { binding.tvPendingLeave.setText(String.valueOf(s.getChildrenCount())); }
                            catch (Exception ignored) {}
                        }
                        @Override public void onCancelled(@NonNull DatabaseError e) {}
                    });

            firebaseHelper.getTransferRequestsRef()
                    .orderByChild("status").equalTo("pending")
                    .addValueEventListener(new ValueEventListener() {
                        @Override public void onDataChange(@NonNull DataSnapshot s) {
                            try { binding.tvPendingTransfer.setText(String.valueOf(s.getChildrenCount())); }
                            catch (Exception ignored) {}
                        }
                        @Override public void onCancelled(@NonNull DatabaseError e) {}
                    });

            firebaseHelper.getAppointmentsRef()
                    .orderByChild("isRescheduleRequested").equalTo(true)
                    .addValueEventListener(new ValueEventListener() {
                        @Override public void onDataChange(@NonNull DataSnapshot s) {
                            try { binding.tvPendingReschedule.setText(String.valueOf(s.getChildrenCount())); }
                            catch (Exception ignored) {}
                        }
                        @Override public void onCancelled(@NonNull DatabaseError e) {}
                    });

            firebaseHelper.getDoctorsRef()
                    .orderByChild("approved").equalTo(true)
                    .addValueEventListener(new ValueEventListener() {
                        @Override public void onDataChange(@NonNull DataSnapshot s) {
                            try { binding.tvTotalStaff.setText(String.valueOf(s.getChildrenCount())); }
                            catch (Exception ignored) {}
                        }
                        @Override public void onCancelled(@NonNull DatabaseError e) {}
                    });

            firebaseHelper.getEmergencyRef()
                    .orderByChild("status").equalTo("active")
                    .addValueEventListener(new ValueEventListener() {
                        @Override public void onDataChange(@NonNull DataSnapshot s) {
                            try {
                                long count = s.getChildrenCount();
                                binding.tvEmergencyAlerts.setText(String.valueOf(count));
                            } catch (Exception ignored) {}
                        }
                        @Override public void onCancelled(@NonNull DatabaseError e) {}
                    });
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void setupActions() {
        try {
            binding.cardTotalStaff.setOnClickListener(v ->
                startActivity(new Intent(this, ApprovedStaffActivity.class)));

            binding.cardManageStaff.setOnClickListener(v ->
                    startActivity(new Intent(this, ManageStaffActivity.class)));

            binding.cardApproveLeave.setOnClickListener(v ->
                    startActivity(new Intent(this, ApproveLeaveActivity.class)));
            binding.cardApproveTransfer.setOnClickListener(v ->
                    startActivity(new Intent(this, ApproveTransferActivity.class)));

            binding.cardApproveReschedule.setOnClickListener(v ->
                    startActivity(new Intent(this, ApproveLeaveActivity.class)));
            binding.cardEmergency.setOnClickListener(v ->
                    startActivity(new Intent(this, ApproveTransferActivity.class)
                            .putExtra("viewType", "emergency")));
            binding.cardAssignShift.setOnClickListener(v ->
                    startActivity(new Intent(this, AssignShiftActivity.class)));
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_approve_leave)
            startActivity(new Intent(this, ApproveLeaveActivity.class));
        else if (id == R.id.nav_approve_transfer)
            startActivity(new Intent(this, ApproveTransferActivity.class));
        else if (id == R.id.nav_manage_staff)
            startActivity(new Intent(this, ManageStaffActivity.class));
        else if (id == R.id.nav_logout) logout();
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    private void logout() {
        sessionManager.clearSession();
        firebaseHelper.signOut();
        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    @Override
    public void onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START))
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        else super.onBackPressed();
    }
}
