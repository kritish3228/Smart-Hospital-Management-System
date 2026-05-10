package com.smarthospital.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.Chip;
import com.smarthospital.R;
import com.smarthospital.models.Shift;
import java.util.List;

public class ShiftAdapter extends RecyclerView.Adapter<ShiftAdapter.ShiftViewHolder> {

    public interface OnShiftClickListener {
        void onShiftClick(Shift shift);
    }

    private final List<Shift> shifts;
    private final OnShiftClickListener listener;
    private int expandedPosition = 0; // Morning shift expanded by default (matches design)

    public ShiftAdapter(List<Shift> shifts, OnShiftClickListener listener) {
        this.shifts = shifts;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ShiftViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shift, parent, false);
        return new ShiftViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ShiftViewHolder holder, int position) {
        Shift shift = shifts.get(position);
        boolean isExpanded = (position == expandedPosition);
        holder.bind(shift, isExpanded);

        holder.itemView.setOnClickListener(v -> {
            int prevExpanded = expandedPosition;
            expandedPosition = isExpanded ? -1 : position;
            notifyItemChanged(prevExpanded);
            notifyItemChanged(position);
            if (listener != null) listener.onShiftClick(shift);
        });
    }

    @Override
    public int getItemCount() {
        return shifts.size();
    }

    static class ShiftViewHolder extends RecyclerView.ViewHolder {
        private final View iconContainer;
        private final ImageView ivShiftIcon;
        private final TextView tvShiftName;
        private final TextView tvShiftTime;
        private final Chip chipPatientCount;
        private final ImageView ivExpand;
        private final View divider;
        private final RecyclerView rvPatientTasks;

        ShiftViewHolder(@NonNull View itemView) {
            super(itemView);
            iconContainer = itemView.findViewById(R.id.iconContainer);
            ivShiftIcon = itemView.findViewById(R.id.ivShiftIcon);
            tvShiftName = itemView.findViewById(R.id.tvShiftName);
            tvShiftTime = itemView.findViewById(R.id.tvShiftTime);
            chipPatientCount = itemView.findViewById(R.id.chipPatientCount);
            ivExpand = itemView.findViewById(R.id.ivExpand);
            divider = itemView.findViewById(R.id.divider);
            rvPatientTasks = itemView.findViewById(R.id.rvPatientTasks);
        }

        void bind(Shift shift, boolean isExpanded) {
            tvShiftName.setText(shift.getShiftType());
            tvShiftTime.setText(shift.getStartTime() + " - " + shift.getEndTime());

            int patientCount = shift.getPatientTasks() != null ? shift.getPatientTasks().size() : 0;
            chipPatientCount.setText(patientCount + " patient" + (patientCount != 1 ? "s" : ""));

            // Active shift styling
            if (isExpanded) {
                iconContainer.setBackgroundResource(R.drawable.bg_shift_icon_active);
                itemView.setBackgroundResource(R.drawable.bg_shift_card_active);
                ivExpand.setRotation(180f);
                chipPatientCount.setChipBackgroundColorResource(R.color.primary);
                chipPatientCount.setTextColor(itemView.getContext().getColor(R.color.white));
            } else {
                iconContainer.setBackgroundResource(R.drawable.bg_shift_icon_inactive);
                itemView.setBackgroundResource(android.R.color.white);
                ivExpand.setRotation(0f);
                chipPatientCount.setChipBackgroundColorResource(R.color.background);
                chipPatientCount.setTextColor(itemView.getContext().getColor(R.color.text_secondary));
            }

            // Patient Tasks
            divider.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            rvPatientTasks.setVisibility(isExpanded ? View.VISIBLE : View.GONE);

            if (isExpanded && shift.getPatientTasks() != null) {
                PatientTaskAdapter taskAdapter = new PatientTaskAdapter(shift.getPatientTasks());
                rvPatientTasks.setLayoutManager(new LinearLayoutManager(itemView.getContext()));
                rvPatientTasks.setAdapter(taskAdapter);
            }
        }
    }
}
