package com.smarthospital.activities.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.adapters.StaffAdapter;
import com.smarthospital.databinding.ActivityManageStaffBinding;
import com.smarthospital.models.Doctor;
import com.smarthospital.utils.FirebaseHelper;
import java.util.ArrayList;
import java.util.List;

public class ManageStaffActivity extends AppCompatActivity {

    private ActivityManageStaffBinding binding;
    private FirebaseHelper firebaseHelper;
    private final List<Doctor> staffList = new ArrayList<>();
    private StaffAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageStaffBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        firebaseHelper = FirebaseHelper.getInstance();
        setupToolbar();
        setupRecycler();
        loadStaff();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Manage Staff");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupRecycler() {
        adapter = new StaffAdapter(staffList,doctor -> approveStaff(doctor));
        binding.rvStaff.setLayoutManager(new LinearLayoutManager(this));
        binding.rvStaff.setAdapter(adapter);
    }

    private void loadStaff() {
        if(getSupportActionBar() != null){
            getSupportActionBar().setTitle("Pending Approvals");
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        firebaseHelper.getDoctorsRef()
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        staffList.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Doctor d = snap.getValue(Doctor.class);
                            if (d != null && !d.isApproved()){
                                staffList.add(d);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(staffList.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void approveStaff(Doctor doctor) {
        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        updates.put("doctors/" + doctor.getUid() + "/approved", true);
        updates.put("users/" + doctor.getUid() + "/approved", true);

        firebaseHelper.getDatabase().updateChildren(updates)
                .addOnCompleteListener(t -> {
                    if (t.isSuccessful()) {
                        Toast.makeText(this, "Staff approved ✓", Toast.LENGTH_SHORT).show();
                        int index = staffList.indexOf(doctor);
                        if(index != -1){
                            staffList.remove(index);
                            adapter.notifyItemRemoved(index);
                        }
                        binding.tvEmpty.setVisibility(
                                staffList.isEmpty() ? View.VISIBLE : View.GONE);
                    } else {
                        Toast.makeText(this, "Failed to approve", Toast.LENGTH_SHORT).show();
                    }
                });
    }


    @Override public boolean onSupportNavigateUp() { finish(); return true; }


}
