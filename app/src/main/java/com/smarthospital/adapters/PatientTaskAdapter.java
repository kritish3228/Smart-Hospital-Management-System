package com.smarthospital.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.smarthospital.R;
import com.smarthospital.models.Shift;
import java.util.List;

public class PatientTaskAdapter extends RecyclerView.Adapter<PatientTaskAdapter.TaskViewHolder> {

    private final List<Shift.PatientTask> tasks;

    public PatientTaskAdapter(List<Shift.PatientTask> tasks) {
        this.tasks = tasks;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_patient_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        holder.bind(tasks.get(position));
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        private final CardView taskCard;
        private final TextView tvPatientName;
        private final TextView tvPriority;
        private final TextView tvBedNumber;
        private final TextView tvTime;
        private final TextView tvTask;
        private final View divider;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            taskCard = itemView.findViewById(R.id.taskCard);
            tvPatientName = itemView.findViewById(R.id.tvPatientName);
            tvPriority = itemView.findViewById(R.id.tvPriority);
            tvBedNumber = itemView.findViewById(R.id.tvBedNumber);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvTask = itemView.findViewById(R.id.tvTask);
            divider = itemView.findViewById(R.id.divider);
        }

        void bind(Shift.PatientTask task) {
            tvPatientName.setText(task.getPatientName());
            tvBedNumber.setText("Bed: " + task.getBedNumber());
            tvTime.setText(task.getScheduledTime());
            tvTask.setText(task.getTask());
            tvPriority.setText(task.getPriorityLevel());

            int bgColorRes, bgCardRes;
            switch (task.getPriorityLevel()) {
                case "HIGH":
                    bgColorRes = R.color.priority_high;
                    bgCardRes = R.color.priority_high_bg;
                    break;
                case "MEDIUM":
                    bgColorRes = R.color.priority_medium;
                    bgCardRes = R.color.priority_medium_bg;
                    break;
                default:
                    bgColorRes = R.color.priority_low;
                    bgCardRes = R.color.priority_low_bg;
                    break;
            }

            int color = ContextCompat.getColor(itemView.getContext(), bgColorRes);
            int cardBg = ContextCompat.getColor(itemView.getContext(), bgCardRes);

            taskCard.setCardBackgroundColor(cardBg);
            tvPatientName.setTextColor(color);
            tvPriority.setTextColor(
                    ContextCompat.getColor(itemView.getContext(), R.color.text_primary));
            tvBedNumber.setTextColor(color);
            tvTime.setTextColor(color);
            tvTask.setTextColor(color);
            if (divider != null) divider.setBackgroundColor(color);
        }
    }
}