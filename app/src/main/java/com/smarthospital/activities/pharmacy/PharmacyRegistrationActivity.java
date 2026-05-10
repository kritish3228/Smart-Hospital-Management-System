package com.smarthospital.activities.pharmacy;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.smarthospital.databinding.ActivityPharmacyRegistrationBinding;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.util.HashMap;
import java.util.Map;

public class PharmacyRegistrationActivity extends AppCompatActivity {

    private ActivityPharmacyRegistrationBinding binding;
    private FirebaseHelper firebaseHelper;
    private String uid, name, email, phone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPharmacyRegistrationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseHelper = FirebaseHelper.getInstance();
        uid = getIntent().getStringExtra("uid");
        name = getIntent().getStringExtra("name");
        email = getIntent().getStringExtra("email");
        phone = getIntent().getStringExtra("phone");
        if (uid == null) uid = firebaseHelper.getCurrentUserId();

        setupToolbar();
        binding.btnSave.setOnClickListener(v -> saveRegistration());
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Pharmacy Registration");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void saveRegistration() {
        String pharmacyName = binding.etPharmacyName.getText().toString().trim();
        String address = binding.etAddress.getText().toString().trim();
        String license = binding.etLicenseNumber.getText().toString().trim();

        if (TextUtils.isEmpty(pharmacyName)) {
            binding.tilPharmacyName.setError("Pharmacy name required"); return;
        }
        if (TextUtils.isEmpty(address)) {
            binding.tilAddress.setError("Address required"); return;
        }
        if (TextUtils.isEmpty(license)) {
            binding.tilLicense.setError("License number required"); return;
        }

        setLoading(true);

        Map<String, Object> pharmacy = new HashMap<>();
        pharmacy.put("pharmacyId", uid);
        pharmacy.put("uid", uid);
        pharmacy.put("pharmacyName", pharmacyName);
        pharmacy.put("ownerName", name);
        pharmacy.put("email", email);
        pharmacy.put("phone", phone);
        pharmacy.put("address", address);
        pharmacy.put("licenseNumber", license);
        pharmacy.put("isApproved", false);
        pharmacy.put("createdAt", System.currentTimeMillis());

        firebaseHelper.getPharmaciesRef().child(uid).setValue(pharmacy)
                .addOnCompleteListener(task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this,
                                "Pharmacy registered! Awaiting approval.",
                                Toast.LENGTH_LONG).show();
                        Intent i = new Intent(this, PharmacyDashboardActivity.class);
                        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    } else {
                        Toast.makeText(this, "Save failed. Try again.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSave.setEnabled(!loading);
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
