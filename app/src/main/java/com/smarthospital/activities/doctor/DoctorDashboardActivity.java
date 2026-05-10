package com.smarthospital.activities.doctor;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.activities.auth.LoginActivity;
import com.smarthospital.adapters.ShiftAdapter;
import com.smarthospital.databinding.ActivityDoctorDashboardBinding;
import com.smarthospital.models.Appointment;
import com.smarthospital.models.Shift;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DoctorDashboardActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityDoctorDashboardBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;
    private ShiftAdapter shiftAdapter;
    private List<Shift> shiftList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDoctorDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        setupDrawer();
        setupTodayDate();
        setupShiftRecycler();
        loadStats();
        loadTodayShifts();
        setupClickListeners();
        checkApprovalStatus();
    }

    private void checkApprovalStatus(){
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) return;

        firebaseHelper.getDoctorsRef().child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot){
                        com.smarthospital.models.Doctor doctor =
                                snapshot.getValue(com.smarthospital.models.Doctor.class);

                        if (doctor != null && !doctor.isApproved()){
                            //Show pending message
                            binding.scrollView.setVisibility(View.GONE);
                            binding.layoutPendingApproval.setVisibility(View.VISIBLE);
                            binding.btnLogoutPending.setOnClickListener(v->logout());
                            binding.drawerLayout.setDrawerLockMode(
                                    DrawerLayout.LOCK_MODE_LOCKED_CLOSED
                            );
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("HealthCare App");
        }
        String name = sessionManager.getUserName();
        binding.tvWelcome.setText("Welcome, " + name);
    }

    private void setupDrawer() {
        try {
            ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                    this, binding.drawerLayout, binding.toolbar,
                    R.string.navigation_drawer_open, R.string.navigation_drawer_close);
            binding.drawerLayout.addDrawerListener(toggle);
            toggle.syncState();
            binding.navView.setNavigationItemSelectedListener(this);

            // ← ADD THESE LINES to fix the name
            android.view.View header = binding.navView.getHeaderView(0);
            android.widget.TextView tvNavName = header.findViewById(R.id.tvNavName);
            android.widget.TextView tvNavRole = header.findViewById(R.id.tvNavRole);
            android.widget.TextView tvNavInitials = header.findViewById(R.id.tvNavInitials);
            String name = sessionManager.getUserName();
            if (tvNavName != null) tvNavName.setText(name);
            if (tvNavRole != null) tvNavRole.setText("Medical Staff");
            if (tvNavInitials != null && !name.isEmpty()) {
                String[] parts = name.split(" ");
                String initials = parts.length >= 2
                        ? String.valueOf(parts[0].charAt(0)) + parts[parts.length-1].charAt(0)
                        : String.valueOf(parts[0].charAt(0));
                tvNavInitials.setText(initials.toUpperCase());
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void setupTodayDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault());
        binding.tvTodayDate.setText(sdf.format(new Date()));
    }

    private void setupShiftRecycler() {
        shiftAdapter = new ShiftAdapter(shiftList, this::onShiftClicked);
        binding.rvShifts.setLayoutManager(new LinearLayoutManager(this));
        binding.rvShifts.setAdapter(shiftAdapter);
    }

    private void loadStats() {
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) return;

        String today = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                .format(new Date());

        firebaseHelper.getAppointmentsRef()
                .orderByChild("doctorId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        int total = 0, completed = 0, pending = 0;
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Appointment a = snap.getValue(Appointment.class);
                            if (a != null && today.equals(a.getDate())) {
                                total++;
                                if (Appointment.STATUS_COMPLETED.equals(a.getStatus())) completed++;
                                else pending++;
                            }
                        }
                        binding.tvTotalPatients.setText(String.valueOf(total));
                        binding.tvCompleted.setText(String.valueOf(completed));
                        binding.tvPending.setText(String.valueOf(pending));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void loadTodayShifts() {
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) return;

        String today = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                .format(new Date());

        binding.progressBar.setVisibility(View.VISIBLE);
        firebaseHelper.getShiftsRef()
                .orderByChild("staffId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        shiftList.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Shift shift = snap.getValue(Shift.class);
                            if (shift != null && today.equals(shift.getDate())) {
                                shiftList.add(shift);
                            }
                        }
                        shiftAdapter.notifyDataSetChanged();
                        binding.tvNoShifts.setVisibility(
                                shiftList.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void onShiftClicked(Shift shift) {
        Intent intent = new Intent(this, DoctorScheduleActivity.class);
        intent.putExtra("shiftId", shift.getShiftId());
        intent.putExtra("shiftType", shift.getShiftType());
        startActivity(intent);
    }

    private void setupClickListeners() {
        binding.btnOpenCalendar.setOnClickListener(v ->
                startActivity(new Intent(this, DoctorScheduleActivity.class)));
    }


    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_schedule) {
            startActivity(new Intent(this, DoctorScheduleActivity.class));
        } else if (id == R.id.nav_profile) {
            startActivity(new Intent(this, DoctorProfileActivity.class));
        } else if (id == R.id.nav_request_leave) {
            startActivity(new Intent(this, LeaveRequestActivity.class));
        } else if (id == R.id.nav_reschedule) {
            startActivity(new Intent(this, AppointmentsActivity.class));
        } else if (id == R.id.nav_logout) {
            logout();
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    private void logout() {
        sessionManager.clearSession();
        firebaseHelper.signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}
