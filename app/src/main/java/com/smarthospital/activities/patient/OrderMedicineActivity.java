package com.smarthospital.activities.patient;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.smarthospital.databinding.ActivityOrderMedicineBinding;

public class OrderMedicineActivity extends AppCompatActivity {

    private ActivityOrderMedicineBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOrderMedicineBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Order Medicine");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
