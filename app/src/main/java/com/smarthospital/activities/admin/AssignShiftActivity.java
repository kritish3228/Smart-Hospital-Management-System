package com.smarthospital.activities.admin;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.databinding.ActivityAssignShiftBinding;
import com.smarthospital.databinding.DialogAssignShiftBinding;
import com.smarthospital.models.Doctor;
import com.smarthospital.models.Patient;
import com.smarthospital.models.Shift;
import com.smarthospital.utils.FirebaseHelper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AssignShiftActivity extends AppCompatActivity {

    private ActivityAssignShiftBinding binding;
    private FirebaseHelper firebaseHelper;
    private final List<Shift> shiftList = new ArrayList<>();
    private ShiftManageAdapter adapter;

    private final List<Doctor> staffList = new ArrayList<>();
    private final List<Patient> patientList = new ArrayList<>();

    private static final String[] SHIFT_TYPES = {
        "Morning Shift", "Afternoon Shift", "Night Shift"
    };
    private static final String[][] SHIFT_TIMES = {
        {"6:00 AM", "2:00 PM"},
        {"2:00 PM", "10:00 PM"},
        {"10:00 PM", "6:00 AM"}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAssignShiftBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        setupToolbar();
        setupRecycler();
        loadShifts();
        loadStaffAndPatients();

        binding.fabAssignShift.setOnClickListener(v -> showAssignShiftDialog());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Assign Shifts");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupRecycler() {
        adapter = new ShiftManageAdapter(shiftList, this::deleteShift);
        binding.rvShifts.setLayoutManager(new LinearLayoutManager(this));
        binding.rvShifts.setAdapter(adapter);
    }

    private void loadShifts() {
        binding.progressBar.setVisibility(View.VISIBLE);
        firebaseHelper.getShiftsRef()
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        shiftList.clear();
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Shift shift = s.getValue(Shift.class);
                            if (shift != null) shiftList.add(shift);
                        }
                        adapter.notifyDataSetChanged();
                        binding.tvEmpty.setVisibility(
                                shiftList.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void loadStaffAndPatients() {
        firebaseHelper.getDoctorsRef().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                staffList.clear();
                for (DataSnapshot s : snapshot.getChildren()) {
                    Doctor d = s.getValue(Doctor.class);
                    if (d != null) staffList.add(d);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });

        firebaseHelper.getPatientsRef().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                patientList.clear();
                for (DataSnapshot s : snapshot.getChildren()) {
                    Patient p = s.getValue(Patient.class);
                    if (p != null) patientList.add(p);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void showAssignShiftDialog() {
        if (staffList.isEmpty()) {
            Toast.makeText(this, "No staff registered yet", Toast.LENGTH_SHORT).show();
            return;
        }

        DialogAssignShiftBinding d = DialogAssignShiftBinding.inflate(LayoutInflater.from(this));

        // Shift type dropdown
        ArrayAdapter<String> shiftAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, SHIFT_TYPES);
        d.actvShiftType.setAdapter(shiftAdapter);

        // Staff dropdown
        String[] staffNames = new String[staffList.size()];
        for (int i = 0; i < staffList.size(); i++)
            staffNames[i] = staffList.get(i).getName() + " (" + staffList.get(i).getSpecialization() + ")";
        ArrayAdapter<String> staffAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, staffNames);
        d.actvStaff.setAdapter(staffAdapter);

        // Date - default to today
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        d.etDate.setText(sdf.format(new Date()));

        // Priority dropdown for patient task
        String[] priorities = {"HIGH", "MEDIUM", "LOW"};
        ArrayAdapter<String> prioAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, priorities);
        d.actvPriority.setAdapter(prioAdapter);

        // Patient dropdown
        if (!patientList.isEmpty()) {
            String[] patientNames = new String[patientList.size()];
            for (int i = 0; i < patientList.size(); i++)
                patientNames[i] = patientList.get(i).getName();
            ArrayAdapter<String> patAdapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_dropdown_item_1line, patientNames);
            d.actvPatient.setAdapter(patAdapter);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Assign New Shift")
                .setView(d.getRoot())
                .setPositiveButton("Assign", (dialog, which) -> {
                    String shiftType = d.actvShiftType.getText().toString().trim();
                    String staffText = d.actvStaff.getText().toString().trim();
                    String date = d.etDate.getText().toString().trim();
                    String taskDesc = d.etTask.getText().toString().trim();
                    String priority = d.actvPriority.getText().toString().trim();
                    String patientText = d.actvPatient.getText().toString().trim();
                    String bedNumber = d.etBed.getText().toString().trim();
                    String scheduledTime = d.etTime.getText().toString().trim();

                    if (TextUtils.isEmpty(shiftType)) {
                        Toast.makeText(this, "Select shift type", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (TextUtils.isEmpty(staffText)) {
                        Toast.makeText(this, "Select staff member", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Find selected staff
                    Doctor selectedStaff = null;
                    for (Doctor doc : staffList) {
                        if (staffText.contains(doc.getName())) {
                            selectedStaff = doc;
                            break;
                        }
                    }
                    if (selectedStaff == null) {
                        Toast.makeText(this, "Staff not found", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Find shift times
                    String startTime = "", endTime = "";
                    for (int i = 0; i < SHIFT_TYPES.length; i++) {
                        if (SHIFT_TYPES[i].equals(shiftType)) {
                            startTime = SHIFT_TIMES[i][0];
                            endTime = SHIFT_TIMES[i][1];
                            break;
                        }
                    }

                    // Build patient task if provided
                    List<Shift.PatientTask> tasks = new ArrayList<>();
                    if (!TextUtils.isEmpty(taskDesc) && !TextUtils.isEmpty(patientText)) {
                        Patient selectedPatient = null;
                        for (Patient p : patientList) {
                            if (patientText.equals(p.getName())) {
                                selectedPatient = p;
                                break;
                            }
                        }
                        Shift.PatientTask task = new Shift.PatientTask();
                        task.setPatientName(patientText);
                        task.setPatientId(selectedPatient != null ? selectedPatient.getUid() : "");
                        task.setBedNumber(TextUtils.isEmpty(bedNumber) ? "N/A" : bedNumber);
                        task.setScheduledTime(TextUtils.isEmpty(scheduledTime) ? "TBD" : scheduledTime);
                        task.setTask(taskDesc);
                        task.setPriorityLevel(TextUtils.isEmpty(priority) ? "LOW" : priority);
                        task.setCompleted(false);
                        tasks.add(task);
                    }

                    saveShift(selectedStaff, shiftType, startTime, endTime, date, tasks);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveShift(Doctor staff, String shiftType, String startTime,
                            String endTime, String date, List<Shift.PatientTask> tasks) {
        String shiftId = firebaseHelper.getShiftsRef().push().getKey();
        if (shiftId == null) return;

        Shift shift = new Shift();
        shift.setShiftId(shiftId);
        shift.setShiftType(shiftType);
        shift.setStaffId(staff.getUid());
        shift.setStaffName(staff.getName());
        shift.setStartTime(startTime);
        shift.setEndTime(endTime);
        shift.setDate(date);
        shift.setActive(true);
        shift.setLeaveRequested(false);
        if (!tasks.isEmpty()) shift.setPatientTasks(tasks);

        firebaseHelper.getShiftsRef().child(shiftId).setValue(shift)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this,
                                "Shift assigned to " + staff.getName() + " ✓",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to assign shift", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void deleteShift(Shift shift) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Shift")
                .setMessage("Remove " + shift.getShiftType() + " for " + shift.getStaffName() + "?")
                .setPositiveButton("Delete", (d, w) ->
                        firebaseHelper.getShiftsRef().child(shift.getShiftId()).removeValue()
                                .addOnCompleteListener(t ->
                                        Toast.makeText(this,
                                                t.isSuccessful() ? "Shift removed" : "Failed",
                                                Toast.LENGTH_SHORT).show()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    // Inner adapter for shift list
    static class ShiftManageAdapter
            extends androidx.recyclerview.widget.RecyclerView.Adapter<ShiftManageAdapter.VH> {
        interface OnDelete { void delete(Shift s); }
        private final List<Shift> items;
        private final OnDelete onDelete;
        ShiftManageAdapter(List<Shift> items, OnDelete onDelete) {
            this.items = items; this.onDelete = onDelete;
        }
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup p, int vt) {
            View v = LayoutInflater.from(p.getContext())
                    .inflate(R.layout.item_shift_manage, p, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Shift s = items.get(pos);
            h.tvShiftType.setText(s.getShiftType());
            h.tvStaffName.setText(s.getStaffName());
            h.tvDate.setText(s.getDate());
            h.tvTime.setText(s.getStartTime() + " - " + s.getEndTime());
            int tasks = s.getPatientTasks() != null ? s.getPatientTasks().size() : 0;
            h.tvTasks.setText(tasks + " patient task(s)");
            h.btnDelete.setOnClickListener(v -> onDelete.delete(s));
        }
        @Override public int getItemCount() { return items.size(); }
        static class VH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            android.widget.TextView tvShiftType, tvStaffName, tvDate, tvTime, tvTasks;
            android.widget.ImageButton btnDelete;
            VH(View v) {
                super(v);
                tvShiftType = v.findViewById(R.id.tvShiftType);
                tvStaffName = v.findViewById(R.id.tvStaffName);
                tvDate = v.findViewById(R.id.tvDate);
                tvTime = v.findViewById(R.id.tvTime);
                tvTasks = v.findViewById(R.id.tvTasks);
                btnDelete = v.findViewById(R.id.btnDelete);
            }
        }
    }
}
