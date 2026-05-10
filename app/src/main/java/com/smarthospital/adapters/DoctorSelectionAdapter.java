package com.smarthospital.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import com.smarthospital.R;
import com.smarthospital.models.Doctor;
import java.util.List;

public class DoctorSelectionAdapter extends RecyclerView.Adapter<DoctorSelectionAdapter.ViewHolder> {

    public interface OnDoctorSelectedListener {
        void onDoctorSelected(Doctor doctor);
    }

    private final List<Doctor> doctors;
    private final OnDoctorSelectedListener listener;
    private int selectedPosition = -1;

    public DoctorSelectionAdapter(List<Doctor> doctors, OnDoctorSelectedListener listener) {
        this.doctors = doctors;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_doctor_selection, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Doctor doctor = doctors.get(position);
        holder.bind(doctor, position == selectedPosition);
        holder.itemView.setOnClickListener(v -> {
            int prev = selectedPosition;
            selectedPosition = position;
            notifyItemChanged(prev);
            notifyItemChanged(position);
            listener.onDoctorSelected(doctor);
        });
    }

    @Override
    public int getItemCount() { return doctors.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final CardView card;
        private final TextView tvInitials;
        private final TextView tvName;
        private final TextView tvSpecialization;
        private final TextView tvDepartment;
        private final TextView tvExperience;
        private final TextView tvFee;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.doctorCard);
            tvInitials = itemView.findViewById(R.id.tvInitials);
            tvName = itemView.findViewById(R.id.tvDoctorName);
            tvSpecialization = itemView.findViewById(R.id.tvSpecialization);
            tvDepartment = itemView.findViewById(R.id.tvDepartment);
            tvExperience = itemView.findViewById(R.id.tvExperience);
            tvFee = itemView.findViewById(R.id.tvFee);
        }

        void bind(Doctor doctor, boolean isSelected) {
            tvName.setText("Dr. " + doctor.getName());
            tvSpecialization.setText(doctor.getSpecialization());
            tvDepartment.setText(doctor.getDepartment());
            tvExperience.setText(doctor.getYearsOfExperience() + " yrs exp.");
            tvFee.setText("₹" + (int) doctor.getConsultationFee());

            String name = doctor.getName();
            if (name != null && !name.isEmpty()) {
                String[] parts = name.split(" ");
                String initials = parts.length >= 2
                        ? String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)
                        : String.valueOf(parts[0].charAt(0));
                tvInitials.setText(initials.toUpperCase());
            }

            // Highlight selected card without stroke methods
            card.setCardBackgroundColor(isSelected
                    ? itemView.getContext().getColor(R.color.primary_surface)
                    : itemView.getContext().getColor(R.color.white));
            card.setCardElevation(isSelected ? 6f : 2f);
        }
    }
}