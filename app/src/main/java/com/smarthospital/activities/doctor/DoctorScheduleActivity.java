package com.smarthospital.activities.doctor;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.adapters.PatientTaskAdapter;
import com.smarthospital.adapters.ShiftAdapter;
import com.smarthospital.databinding.ActivityDoctorScheduleBinding;
import com.smarthospital.models.Shift;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DoctorScheduleActivity extends AppCompatActivity {

    private ActivityDoctorScheduleBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;
    private ShiftAdapter shiftAdapter;
    private List<Shift> shiftList = new ArrayList<>();
    private String selectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDoctorScheduleBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        setupCalendar();
        setupShiftList();

        // Load today by default
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        selectedDate = sdf.format(new Date());
        binding.tvScheduleDate.setText("Schedule — " + selectedDate);
        loadShiftsForDate(selectedDate);

        binding.btnClose.setOnClickListener(v -> finish());
    }

    private void setupToolbar() {
        // This activity shows as a full-screen modal/dialog style per the design
        if (getSupportActionBar() != null) getSupportActionBar().hide();
    }

    private void setupCalendar() {
        binding.calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            Calendar cal = Calendar.getInstance();
            cal.set(year, month, dayOfMonth);
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
            selectedDate = sdf.format(cal.getTime());
            binding.tvScheduleDate.setText("Schedule — " + selectedDate);
            loadShiftsForDate(selectedDate);
        });
    }

    private void setupShiftList() {
        shiftAdapter = new ShiftAdapter(shiftList, shift -> {
            // Already expanded in schedule view; no additional action needed
        });
        binding.rvShifts.setLayoutManager(new LinearLayoutManager(this));
        binding.rvShifts.setAdapter(shiftAdapter);
    }

    private void loadShiftsForDate(String date) {
        String uid = firebaseHelper.getCurrentUserId();
        if (uid == null) return;

        binding.progressBar.setVisibility(View.VISIBLE);

        firebaseHelper.getShiftsRef()
                .orderByChild("staffId").equalTo(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        shiftList.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Shift shift = snap.getValue(Shift.class);
                            if (shift != null && date.equals(shift.getDate())) {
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
}
