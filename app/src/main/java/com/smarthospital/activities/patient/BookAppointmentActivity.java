package com.smarthospital.activities.patient;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.adapters.DoctorSelectionAdapter;
import com.smarthospital.databinding.ActivityBookAppointmentBinding;
import com.smarthospital.models.Appointment;
import com.smarthospital.models.Doctor;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BookAppointmentActivity extends AppCompatActivity {

    private ActivityBookAppointmentBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;
    private List<Doctor> doctorList = new ArrayList<>();
    private DoctorSelectionAdapter doctorAdapter;
    private Doctor selectedDoctor;
    private String selectedDate, selectedTime;

    private static final String[] TIME_SLOTS = {
            "09:00 AM", "09:30 AM", "10:00 AM", "10:30 AM",
            "11:00 AM", "11:30 AM", "12:00 PM", "12:30 PM",
            "02:00 PM", "02:30 PM", "03:00 PM", "03:30 PM",
            "04:00 PM", "04:30 PM", "05:00 PM"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookAppointmentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        setupDoctorList();
        setupDatePicker();
        setupTimeSlots();
        binding.btnConfirmAppointment.setOnClickListener(v -> bookAppointment());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Book Appointment");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupDoctorList() {
        doctorAdapter = new DoctorSelectionAdapter(doctorList, doctor -> {
            selectedDoctor = doctor;
            binding.tvSelectedDoctor.setText("Dr. " + doctor.getName()
                    + " — " + doctor.getSpecialization());
            binding.cardSelectedDoctor.setVisibility(View.VISIBLE);
        });
        binding.rvDoctors.setLayoutManager(new LinearLayoutManager(this));
        binding.rvDoctors.setAdapter(doctorAdapter);
        loadDoctors();
    }

    private void loadDoctors() {
        binding.progressBar.setVisibility(View.VISIBLE);
        firebaseHelper.getDoctorsRef()
                .orderByChild("isAvailable").equalTo(true)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        doctorList.clear();
                        for (DataSnapshot snap : snapshot.getChildren()) {
                            Doctor d = snap.getValue(Doctor.class);
                            if (d != null && d.isApproved()) {
                                doctorList.add(d);
                            }
                        }
                        doctorAdapter.notifyDataSetChanged();
                        if (doctorList.isEmpty()) {
                            binding.tvNoDoctors.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(BookAppointmentActivity.this,
                                "Error loading doctors", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setupDatePicker() {
        binding.calendarView.setMinDate(System.currentTimeMillis());
        binding.calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            Calendar cal = Calendar.getInstance();
            cal.set(year, month, dayOfMonth);
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
            selectedDate = sdf.format(cal.getTime());
            binding.tvSelectedDate.setText("Date: " + selectedDate);
        });

        // Default to today
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        selectedDate = sdf.format(Calendar.getInstance().getTime());
        binding.tvSelectedDate.setText("Date: " + selectedDate);
    }

    private void setupTimeSlots() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, TIME_SLOTS);
        binding.actvTimeSlot.setAdapter(adapter);
        binding.actvTimeSlot.setOnItemClickListener((parent, view, position, id) ->
                selectedTime = TIME_SLOTS[position]);
    }

    private void bookAppointment() {
        if (selectedDoctor == null) {
            Toast.makeText(this, "Please select a doctor", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedDate == null) {
            Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show();
            return;
        }
        selectedTime = binding.actvTimeSlot.getText().toString().trim();
        if (TextUtils.isEmpty(selectedTime)) {
            Toast.makeText(this, "Please select a time slot", Toast.LENGTH_SHORT).show();
            return;
        }
        String reason = binding.etReason.getText().toString().trim();
        if (TextUtils.isEmpty(reason)) {
            binding.tilReason.setError("Please describe your reason for visit");
            return;
        }

        setLoading(true);

        String patientId = firebaseHelper.getCurrentUserId();
        String appointmentId = firebaseHelper.getAppointmentsRef().push().getKey();

        Appointment appointment = new Appointment();
        appointment.setAppointmentId(appointmentId);
        appointment.setPatientId(patientId);
        appointment.setPatientName(sessionManager.getUserName());
        appointment.setDoctorId(selectedDoctor.getUid());
        appointment.setDoctorName(selectedDoctor.getName());
        appointment.setDoctorSpecialization(selectedDoctor.getSpecialization());
        appointment.setDate(selectedDate);
        appointment.setTimeSlot(selectedTime);
        appointment.setReason(reason);
        appointment.setStatus(Appointment.STATUS_PENDING);
        appointment.setCreatedAt(System.currentTimeMillis());

        firebaseHelper.getAppointmentsRef().child(appointmentId).setValue(appointment)
                .addOnCompleteListener(task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this,
                                "Appointment booked successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Booking failed. Try again.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnConfirmAppointment.setEnabled(!loading);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
