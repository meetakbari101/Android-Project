package com.example.medimate.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.ViewHolder> {

    private List<MedicineEntity> medicines = new ArrayList<>();
    private final Context context;
    private final OnMedicineTakenListener takenListener;
    private final OnMedicineSkippedListener skippedListener;

    public interface OnMedicineTakenListener {
        void onTaken(int medicineId);
    }

    public interface OnMedicineSkippedListener {
        void onSkipped(int medicineId);
    }

    public MedicineAdapter(Context context, OnMedicineTakenListener takenListener,
                           OnMedicineSkippedListener skippedListener) {
        this.context = context;
        this.takenListener = takenListener;
        this.skippedListener = skippedListener;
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

        // Set icon based on category
        int iconRes = getIconForCategory(medicine.getCategory());
        holder.ivMedicineIcon.setImageResource(iconRes);

        // Show first time slot
        List<String> timeSlots = medicine.getTimeSlotsAsList();
        if (!timeSlots.isEmpty()) {
            holder.tvTime.setText(formatTime(timeSlots.get(0)));
        }

        // Show notes
        if (medicine.getNotes() != null && !medicine.getNotes().isEmpty()) {
            holder.tvNotes.setVisibility(View.VISIBLE);
            holder.tvNotes.setText(medicine.getNotes());
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }

        // Show stock warning
        if (medicine.getCurrentStock() <= medicine.getLowStockThreshold()) {
            holder.llStockWarning.setVisibility(View.VISIBLE);
            holder.tvStockWarning.setText("Low stock: " + medicine.getCurrentStock() + " left");
        } else {
            holder.llStockWarning.setVisibility(View.GONE);
        }

        // Button listeners
        holder.btnTaken.setOnClickListener(v -> {
            if (takenListener != null) {
                takenListener.onTaken(medicine.getId());
            }
        });

        holder.btnSkip.setOnClickListener(v -> {
            if (skippedListener != null) {
                skippedListener.onSkipped(medicine.getId());
            }
        });
    }

    @Override
    public int getItemCount() {
        return medicines.size();
    }

    public void setMedicines(List<MedicineEntity> medicines) {
        this.medicines = medicines;
        notifyDataSetChanged();
    }

    private int getIconForCategory(String category) {
        if (category == null) return R.drawable.ic_pill;

        switch (category.toLowerCase()) {
            case "tablet":
            case "capsule":
                return R.drawable.ic_pill;
            case "syrup":
            case "liquid":
                return R.drawable.ic_bottle;
            case "injection":
                return R.drawable.ic_syringe;
            default:
                return R.drawable.ic_pill;
        }
    }

    private String formatTime(String time24) {
        try {
            SimpleDateFormat sdf24 = new SimpleDateFormat("HH:mm", Locale.getDefault());
            SimpleDateFormat sdf12 = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            Date date = sdf24.parse(time24);
            return sdf12.format(date);
        } catch (Exception e) {
            return time24;
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivMedicineIcon;
        TextView tvMedicineName, tvDosage, tvTime, tvNotes, tvStockWarning;
        LinearLayout llStockWarning;
        MaterialButton btnTaken, btnSkip;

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
        }
    }
}