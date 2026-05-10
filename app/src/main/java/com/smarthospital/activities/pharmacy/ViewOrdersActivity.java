package com.smarthospital.activities.pharmacy;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.smarthospital.databinding.ActivityViewOrdersBinding;
import com.smarthospital.models.Order;
import com.smarthospital.utils.FirebaseHelper;
import java.util.ArrayList;
import java.util.List;

public class ViewOrdersActivity extends AppCompatActivity {

    private ActivityViewOrdersBinding binding;
    private FirebaseHelper firebaseHelper;
    private final List<Order> allOrders = new ArrayList<>();
    private final List<Order> filtered = new ArrayList<>();
    private OrderAdapter adapter;
    private String currentFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityViewOrdersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        firebaseHelper = FirebaseHelper.getInstance();

        String filterExtra = getIntent().getStringExtra("filter");
        if (filterExtra != null) currentFilter = filterExtra;

        setupToolbar();
        setupTabs();
        setupRecycler();
        loadOrders();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Orders");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("All"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Pending"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Out for Delivery"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Delivered"));

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0: currentFilter = "all"; break;
                    case 1: currentFilter = Order.STATUS_PENDING; break;
                    case 2: currentFilter = Order.STATUS_OUT_FOR_DELIVERY; break;
                    case 3: currentFilter = Order.STATUS_DELIVERED; break;
                }
                filterOrders();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupRecycler() {
        adapter = new OrderAdapter(filtered, this::onOrderAction);
        binding.rvOrders.setLayoutManager(new LinearLayoutManager(this));
        binding.rvOrders.setAdapter(adapter);
    }

    private void loadOrders() {
        String uid = firebaseHelper.getCurrentUserId();
        binding.progressBar.setVisibility(View.VISIBLE);
        firebaseHelper.getOrdersRef()
                .orderByChild("pharmacyId").equalTo(uid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        binding.progressBar.setVisibility(View.GONE);
                        allOrders.clear();
                        for (DataSnapshot s : snapshot.getChildren()) {
                            Order o = s.getValue(Order.class);
                            if (o != null) allOrders.add(o);
                        }
                        filterOrders();
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void filterOrders() {
        filtered.clear();
        for (Order o : allOrders) {
            if ("all".equals(currentFilter) || currentFilter.equals(o.getStatus()))
                filtered.add(o);
        }
        adapter.notifyDataSetChanged();
        binding.tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void onOrderAction(Order order) {
        String[] nextStatuses = getNextStatuses(order.getStatus());
        new android.app.AlertDialog.Builder(this)
                .setTitle("Order: " + order.getPatientName())
                .setItems(nextStatuses, (d, w) ->
                        updateOrderStatus(order, nextStatuses[w]))
                .show();
    }

    private String[] getNextStatuses(String current) {
        switch (current) {
            case Order.STATUS_PENDING:
                return new String[]{"Mark Processing", "Cancel Order"};
            case Order.STATUS_PROCESSING:
                return new String[]{"Mark Out for Delivery"};
            case Order.STATUS_OUT_FOR_DELIVERY:
                return new String[]{"Mark Delivered"};
            default:
                return new String[]{"No actions available"};
        }
    }

    private void updateOrderStatus(Order order, String action) {
        String newStatus;
        if (action.contains("Processing")) newStatus = Order.STATUS_PROCESSING;
        else if (action.contains("Out for Delivery")) newStatus = Order.STATUS_OUT_FOR_DELIVERY;
        else if (action.contains("Delivered")) newStatus = Order.STATUS_DELIVERED;
        else if (action.contains("Cancel")) newStatus = Order.STATUS_CANCELLED;
        else return;

        firebaseHelper.getOrdersRef().child(order.getOrderId())
                .child("status").setValue(newStatus)
                .addOnCompleteListener(t ->
                        Toast.makeText(this, "Status updated ✓", Toast.LENGTH_SHORT).show());
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    // Inner adapter
    static class OrderAdapter
            extends androidx.recyclerview.widget.RecyclerView.Adapter<OrderAdapter.VH> {
        interface OnAction { void act(Order o); }
        private final List<Order> items;
        private final OnAction action;

        OrderAdapter(List<Order> items, OnAction action) {
            this.items = items; this.action = action;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup p, int vt) {
            View v = android.view.LayoutInflater.from(p.getContext())
                    .inflate(com.smarthospital.R.layout.item_order, p, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Order o = items.get(pos);
            h.tvPatient.setText(o.getPatientName());
            h.tvAddress.setText(o.getDeliveryAddress());
            h.tvTotal.setText("₹" + String.format("%.2f", o.getTotalAmount()));
            h.tvStatus.setText(o.getStatus().replace("_", " ").toUpperCase());
            int colorRes;
            switch (o.getStatus()) {
                case Order.STATUS_DELIVERED: colorRes = com.smarthospital.R.color.priority_low; break;
                case Order.STATUS_OUT_FOR_DELIVERY: colorRes = com.smarthospital.R.color.primary; break;
                case Order.STATUS_CANCELLED: colorRes = com.smarthospital.R.color.priority_high; break;
                default: colorRes = com.smarthospital.R.color.priority_medium; break;
            }
            h.tvStatus.setTextColor(h.itemView.getContext().getColor(colorRes));
            h.btnAction.setOnClickListener(v -> action.act(o));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            android.widget.TextView tvPatient, tvAddress, tvTotal, tvStatus;
            android.widget.Button btnAction;
            VH(View v) {
                super(v);
                tvPatient = v.findViewById(com.smarthospital.R.id.tvPatientName);
                tvAddress = v.findViewById(com.smarthospital.R.id.tvAddress);
                tvTotal = v.findViewById(com.smarthospital.R.id.tvTotal);
                tvStatus = v.findViewById(com.smarthospital.R.id.tvOrderStatus);
                btnAction = v.findViewById(com.smarthospital.R.id.btnUpdateStatus);
            }
        }
    }
}
