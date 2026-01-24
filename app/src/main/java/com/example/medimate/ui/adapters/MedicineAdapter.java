package com.example.medimate.ui.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.example.medimate.R;
import com.example.medimate.data.entities.MedicineEntity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.ViewHolder> {

    private List<MedicineEntity> medicines = new ArrayList<>();
    private final Context context;
    private final OnMedicineActionListener actionListener;

    // Track selected date to disable future actions
    private long selectedDate;

    public interface OnMedicineActionListener {
        void onTaken(int medicineId);
        void onSkipped(int medicineId);
        void onDelete(MedicineEntity medicine);
        void onEdit(MedicineEntity medicine);
    }

    public MedicineAdapter(Context context, OnMedicineActionListener actionListener) {
        this.context = context;
        this.actionListener = actionListener;
        this.selectedDate = System.currentTimeMillis(); // Default to today
    }

    // Helper to update the date from MainActivity
    public void updateSelectedDate(long date) {
        this.selectedDate = date;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_medicine, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MedicineEntity medicine = medicines.get(position);

        holder.tvMedicineName.setText(medicine.getName());
        holder.tvDosage.setText(medicine.getDosage() + " " + medicine.getUnit());
        holder.ivMedicineIcon.setImageResource(getIconForCategory(medicine.getCategory()));

        List<String> timeSlots = medicine.getTimeSlotsAsList();
        if (!timeSlots.isEmpty()) holder.tvTime.setText(formatTime(timeSlots.get(0)));

        if (medicine.getNotes() != null && !medicine.getNotes().isEmpty()) {
            holder.tvNotes.setVisibility(View.VISIBLE);
            holder.tvNotes.setText(medicine.getNotes());
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }

        if (medicine.getCurrentStock() <= medicine.getLowStockThreshold()) {
            holder.llStockWarning.setVisibility(View.VISIBLE);
            holder.tvStockWarning.setText("Low stock: " + medicine.getCurrentStock() + " left");
        } else {
            holder.llStockWarning.setVisibility(View.GONE);
        }

        // --- BUTTON LOGIC ---

        // Check if the selected date is in the future
        if (isFutureDate(selectedDate)) {
            // Future: Hide Taken/Skip buttons entirely
            holder.btnTaken.setVisibility(View.GONE);
            holder.btnSkip.setVisibility(View.GONE);
        } else {
            // Today or Past: Show buttons and handle logic
            holder.btnTaken.setVisibility(View.VISIBLE);

            if (medicine.isTaken()) {
                // Determine color/text based on specific status not just "isTaken" boolean
                // Since we only have isTaken flag here, we rely on MainActivity logic passing it as true
                // for both Taken and Skipped. We can style "Done" generally.
                holder.btnTaken.setEnabled(false);
                holder.btnSkip.setVisibility(View.GONE);

                holder.btnTaken.setText("Done");
                holder.btnTaken.setBackgroundColor(Color.parseColor("#4CAF50")); // Green
            } else {
                holder.btnTaken.setText("Taken");
                holder.btnTaken.setBackgroundColor(Color.parseColor("#2196F3")); // Blue
                holder.btnTaken.setEnabled(true);
                holder.btnSkip.setVisibility(View.VISIBLE);
                holder.btnSkip.setEnabled(true);
            }
        }

        // Edit/Delete are ALWAYS visible (Future or Past)
        holder.btnEdit.setVisibility(View.VISIBLE);
        holder.btnDelete.setVisibility(View.VISIBLE);

        // CLICK LISTENERS
        holder.btnEdit.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onEdit(medicine);
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onDelete(medicine);
        });

        holder.btnTaken.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onTaken(medicine.getId());
        });

        holder.btnSkip.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onSkipped(medicine.getId());
        });
    }

    @Override
    public int getItemCount() { return medicines.size(); }

    public void setMedicines(List<MedicineEntity> medicines) {
        this.medicines = medicines;
        notifyDataSetChanged();
    }

    // Helper to check if date is strictly in the future (Tomorrow onwards)
    private boolean isFutureDate(long dateInMillis) {
        Calendar selected = Calendar.getInstance();
        selected.setTimeInMillis(dateInMillis);

        Calendar today = Calendar.getInstance();
        // Set today to end of day to ensure "Future" is strictly tomorrow onwards
        today.set(Calendar.HOUR_OF_DAY, 23);
        today.set(Calendar.MINUTE, 59);
        today.set(Calendar.SECOND, 59);

        return selected.after(today);
    }

    private int getIconForCategory(String category) {
        if (category == null) return R.drawable.ic_pill;
        switch (category.toLowerCase()) {
            case "tablet": case "capsule": return R.drawable.ic_pill;
            case "syrup": case "liquid": return R.drawable.ic_bottle;
            case "injection": return R.drawable.ic_syringe;
            default: return R.drawable.ic_pill;
        }
    }

    private String formatTime(String time24) {
        try {
            SimpleDateFormat sdf24 = new SimpleDateFormat("HH:mm", Locale.getDefault());
            SimpleDateFormat sdf12 = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            Date date = sdf24.parse(time24);
            return sdf12.format(date);
        } catch (Exception e) { return time24; }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivMedicineIcon;
        TextView tvMedicineName, tvDosage, tvTime, tvNotes, tvStockWarning;
        LinearLayout llStockWarning;
        MaterialButton btnTaken, btnSkip;
        ImageButton btnDelete, btnEdit;

        ViewHolder(View itemView) {
            super(itemView);
            ivMedicineIcon = itemView.findViewById(R.id.ivMedicineIcon);
            tvMedicineName = itemView.findViewById(R.id.tvMedicineName);
            tvDosage = itemView.findViewById(R.id.tvDosage);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            tvStockWarning = itemView.findViewById(R.id.tvStockWarning);
            llStockWarning = itemView.findViewById(R.id.llStockWarning);
            btnTaken = itemView.findViewById(R.id.btnTaken);
            btnSkip = itemView.findViewById(R.id.btnSkip);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnEdit = itemView.findViewById(R.id.btnEdit);
        }
    }
}