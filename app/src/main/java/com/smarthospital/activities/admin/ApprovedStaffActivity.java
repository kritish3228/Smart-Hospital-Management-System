package com.smarthospital.activities.admin;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import android.view.View;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.adapters.StaffAdapter;
import com.smarthospital.databinding.ActivityApprovedStaffBinding;
import com.smarthospital.models.Doctor;
import com.smarthospital.utils.FirebaseHelper;
import java.util.ArrayList;
import java.util.List;

public class ApprovedStaffActivity extends AppCompatActivity {

    private ActivityApprovedStaffBinding binding;
    private FirebaseHelper firebaseHelper;
    private StaffAdapter adapter;
    private List<Doctor> approvedList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityApprovedStaffBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Approved Staff");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        setupRecyclerView();
        loadApprovedStaff();
    }

    private void setupRecyclerView() {
        adapter = new StaffAdapter(approvedList, null);
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setAdapter(adapter);
    }

    private void loadApprovedStaff() {
        binding.progressBar.setVisibility(View.VISIBLE); // add a progressBar to your layout
        firebaseHelper.getDoctorsRef()
                .orderByChild("approved").equalTo(true) // match your Firebase field name
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        approvedList.clear();
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Doctor doctor = s.getValue(Doctor.class);
                            if (doctor != null) {
                                doctor.setUid(s.getKey());
                                approvedList.add(doctor);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvCount.setText(approvedList.size() + " approved doctors");
                        binding.tvCount.setVisibility(View.VISIBLE);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(ApprovedStaffActivity.this,
                                "Failed to load staff", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }
}