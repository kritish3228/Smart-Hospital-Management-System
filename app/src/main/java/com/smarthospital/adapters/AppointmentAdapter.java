package com.smarthospital.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.smarthospital.R;
import com.smarthospital.models.Appointment;
import java.util.List;

public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.ViewHolder> {

    public interface OnAppointmentClickListener {
        void onAppointmentClick(Appointment appointment);
    }

    private final List<Appointment> appointments;
    private final OnAppointmentClickListener listener;
    private final boolean isDoctorView;

    public AppointmentAdapter(List<Appointment> appointments,
                               OnAppointmentClickListener listener,
                               boolean isDoctorView) {
        this.appointments = appointments;
        this.listener = listener;
        this.isDoctorView = isDoctorView;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_appointment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Appointment appt = appointments.get(position);
        holder.bind(appt, isDoctorView);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onAppointmentClick(appt);
        });
    }

    @Override
    public int getItemCount() { return appointments.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvPersonName;
        private final TextView tvSpecialization;
        private final TextView tvDate;
        private final TextView tvTime;
        private final TextView tvStatus;
        private final TextView tvReason;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPersonName = itemView.findViewById(R.id.tvPersonName);
            tvSpecialization = itemView.findViewById(R.id.tvSpecialization);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvReason = itemView.findViewById(R.id.tvReason);
        }

        void bind(Appointment appt, boolean isDoctorView) {
            if (isDoctorView) {
                tvPersonName.setText(appt.getPatientName());
                tvSpecialization.setText("Patient");
            } else {
                tvPersonName.setText("Dr. " + appt.getDoctorName());
                tvSpecialization.setText(appt.getDoctorSpecialization());
            }
            tvDate.setText(appt.getDate());
            tvTime.setText(appt.getTimeSlot());
            tvReason.setText(appt.getReason());
            tvStatus.setText(appt.getStatus().toUpperCase());

            Context ctx = itemView.getContext();
            int statusColor;
            int statusBg;
            switch (appt.getStatus()) {
                case Appointment.STATUS_CONFIRMED:
                    statusColor = ContextCompat.getColor(ctx, R.color.priority_low);
                    statusBg = ContextCompat.getColor(ctx, R.color.priority_low_bg);
                    break;
                case Appointment.STATUS_COMPLETED:
                    statusColor = ContextCompat.getColor(ctx, R.color.text_secondary);
                    statusBg = ContextCompat.getColor(ctx, R.color.background);
                    break;
                case Appointment.STATUS_CANCELLED:
                    statusColor = ContextCompat.getColor(ctx, R.color.priority_high);
                    statusBg = ContextCompat.getColor(ctx, R.color.priority_high_bg);
                    break;
                default: // pending
                    statusColor = ContextCompat.getColor(ctx, R.color.priority_medium);
                    statusBg = ContextCompat.getColor(ctx, R.color.priority_medium_bg);
                    break;
            }
            tvStatus.setTextColor(statusColor);
            tvStatus.setBackgroundColor(statusBg);
        }
    }
}
