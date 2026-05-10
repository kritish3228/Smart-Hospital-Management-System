package com.smarthospital.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.smarthospital.R;
import com.smarthospital.models.Doctor;
import java.util.List;

public class StaffAdapter extends RecyclerView.Adapter<StaffAdapter.VH> {

    public interface DoctorAction { void act(Doctor d); }

    private final List<Doctor> items;
    private final DoctorAction onApprove;
    private int expandedPosition = -1;

    public StaffAdapter(List<Doctor> items, DoctorAction onApprove) {
        this.items = items;
        this.onApprove = onApprove;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_staff, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Doctor d = items.get(pos);
        boolean isExpanded = pos == expandedPosition;

        h.tvName.setText("Dr. " + d.getName());
        h.tvStatus.setText(d.isApproved() ? "Approved" : "Pending");
        h.tvStatus.setTextColor(h.itemView.getContext().getColor(
                d.isApproved() ? R.color.priority_low : R.color.priority_medium));

        h.tvSpec.setText("Specialization: " + d.getSpecialization());
        h.tvDept.setText("Department: " + d.getDepartment());
        h.tvEmail.setText("Email: " + d.getEmail());
        h.tvPhone.setText("Phone: " + d.getPhone());

        h.layoutExpanded.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
        h.ivExpand.setRotation(isExpanded ? 180f : 0f);

        // Approve button hidden if already approved OR if no action provided
        h.btnApprove.setVisibility(
                (!d.isApproved() && onApprove != null) ? View.VISIBLE : View.GONE
        );

        h.itemView.setOnClickListener(v -> {
            int previous = expandedPosition;
            expandedPosition = isExpanded ? -1 : pos;
            notifyItemChanged(previous);
            notifyItemChanged(pos);
        });

        if (onApprove != null) {
            h.btnApprove.setOnClickListener(v -> onApprove.act(d));
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvSpec, tvDept, tvStatus, tvEmail, tvPhone;
        ImageView ivExpand;
        LinearLayout layoutExpanded;
        Button btnApprove;

        VH(View v) {
            super(v);
            tvName   = v.findViewById(R.id.tvStaffName);
            tvSpec   = v.findViewById(R.id.tvSpecialization);
            tvDept   = v.findViewById(R.id.tvDepartment);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvEmail  = v.findViewById(R.id.tvEmail);
            tvPhone  = v.findViewById(R.id.tvPhone);
            ivExpand = v.findViewById(R.id.ivExpand);
            layoutExpanded = v.findViewById(R.id.layoutExpanded);
            btnApprove = v.findViewById(R.id.btnApprove);
        }
    }
}
