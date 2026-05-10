package com.smarthospital.activities.patient;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.smarthospital.databinding.ActivityEmergencySosBinding;

public class EmergencySOSActivity extends AppCompatActivity {

    private ActivityEmergencySosBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEmergencySosBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Emergency SOS");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
