package com.smarthospital.activities.pharmacy;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.R;
import com.smarthospital.activities.auth.LoginActivity;
import com.smarthospital.databinding.ActivityPharmacyDashboardBinding;
import com.smarthospital.models.Order;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;

public class PharmacyDashboardActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityPharmacyDashboardBinding binding;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPharmacyDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        firebaseHelper = FirebaseHelper.getInstance();
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        setupDrawer();
        loadStats();
        setupActions();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("Pharmacy Dashboard");
        binding.tvWelcome.setText("Welcome, " + sessionManager.getUserName());
    }

    private void setupDrawer() {
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, binding.drawerLayout, binding.toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
        binding.navView.setNavigationItemSelectedListener(this);
    }

    private void loadStats() {
        String uid = firebaseHelper.getCurrentUserId();
        firebaseHelper.getOrdersRef()
                .orderByChild("pharmacyId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        int total = 0, pending = 0, delivered = 0;
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Order o = s.getValue(Order.class);
                            if (o != null) {
                                total++;
                                if (Order.STATUS_PENDING.equals(o.getStatus()) ||
                                        Order.STATUS_PROCESSING.equals(o.getStatus())) pending++;
                                else if (Order.STATUS_DELIVERED.equals(o.getStatus())) delivered++;
                            }
                        }
                        binding.tvTotalOrders.setText(String.valueOf(total));
                        binding.tvPendingOrders.setText(String.valueOf(pending));
                        binding.tvDelivered.setText(String.valueOf(delivered));
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });

        // Low stock count
        firebaseHelper.getMedicinesRef()
                .orderByChild("pharmacyId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        int lowStock = 0;
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Long qty = s.child("stockQuantity").getValue(Long.class);
                            if (qty != null && qty < 10) lowStock++;
                        }
                        binding.tvLowStock.setText(String.valueOf(lowStock));
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });
    }

    private void setupActions() {
        binding.cardManageInventory.setOnClickListener(v ->
                startActivity(new Intent(this, ManageInventoryActivity.class)));
        binding.cardViewOrders.setOnClickListener(v ->
                startActivity(new Intent(this, ViewOrdersActivity.class)));
        binding.cardTrackDeliveries.setOnClickListener(v ->
                startActivity(new Intent(this, ViewOrdersActivity.class)
                        .putExtra("filter", Order.STATUS_OUT_FOR_DELIVERY)));
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_inventory)
            startActivity(new Intent(this, ManageInventoryActivity.class));
        else if (id == R.id.nav_orders)
            startActivity(new Intent(this, ViewOrdersActivity.class));
        else if (id == R.id.nav_logout) logout();
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    private void logout() {
        sessionManager.clearSession();
        firebaseHelper.signOut();
        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    @Override
    public void onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START))
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        else super.onBackPressed();
    }
}
