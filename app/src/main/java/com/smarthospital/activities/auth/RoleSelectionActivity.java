package com.smarthospital.activities.auth;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.smarthospital.R;
import com.smarthospital.databinding.ActivityRoleSelectionBinding;
import com.smarthospital.models.User;

public class RoleSelectionActivity extends AppCompatActivity {

    private ActivityRoleSelectionBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRoleSelectionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.cardPatient.setOnClickListener(v -> openRegister(User.ROLE_PATIENT));
        binding.cardDoctor.setOnClickListener(v -> openRegister(User.ROLE_DOCTOR));
        binding.cardAdmin.setOnClickListener(v -> openRegister(User.ROLE_ADMIN));
        binding.cardPharmacy.setOnClickListener(v -> openRegister(User.ROLE_PHARMACY));

        binding.tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void openRegister(String role) {
        Intent intent = new Intent(this, RegisterActivity.class);
        intent.putExtra("role", role);
        startActivity(intent);
    }
}
