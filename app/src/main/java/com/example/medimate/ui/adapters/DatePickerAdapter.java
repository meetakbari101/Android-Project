package com.example.medimate.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import com.example.medimate.R;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DatePickerAdapter extends RecyclerView.Adapter<DatePickerAdapter.ViewHolder> {

    private final List<Calendar> dates;
    private long selectedDate;
    private final OnDateSelectedListener listener;

    public void updateSelectedDate(long dateInMillis) {
    }

    public interface OnDateSelectedListener {
        void onDateSelected(long dateInMillis);
    }

    public DatePickerAdapter(List<Calendar> dates, long selectedDate, OnDateSelectedListener listener) {
        this.dates = dates;
        this.selectedDate = selectedDate;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_date, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Calendar calendar = dates.get(position);

        SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", Locale.getDefault());
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd", Locale.getDefault());

        holder.tvDay.setText(dayFormat.format(calendar.getTime()));
        holder.tvDayName.setText(dateFormat.format(calendar.getTime()));

        // Check if selected
        long dateMillis = calendar.getTimeInMillis();
        boolean isSelected = isSameDay(dateMillis, selectedDate);

        if (isSelected) {
            holder.cardView.setCardBackgroundColor(
                    holder.itemView.getContext().getColor(R.color.primary));
            holder.tvDay.setTextColor(
                    holder.itemView.getContext().getColor(android.R.color.white));
            holder.tvDayName.setTextColor(
                    holder.itemView.getContext().getColor(android.R.color.white));
        } else {
            holder.cardView.setCardBackgroundColor(
                    holder.itemView.getContext().getColor(android.R.color.white));
            holder.tvDay.setTextColor(
                    holder.itemView.getContext().getColor(R.color.text_primary));
            holder.tvDayName.setTextColor(
                    holder.itemView.getContext().getColor(R.color.text_secondary));
        }

        holder.itemView.setOnClickListener(v -> {
            selectedDate = dateMillis;
            notifyDataSetChanged();
            if (listener != null) {
                listener.onDateSelected(dateMillis);
            }
        });
    }

    @Override
    public int getItemCount() {
        return dates.size();
    }

    private boolean isSameDay(long date1, long date2) {
        Calendar cal1 = Calendar.getInstance();
        Calendar cal2 = Calendar.getInstance();
        cal1.setTimeInMillis(date1);
        cal2.setTimeInMillis(date2);

        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView tvDay, tvDayName;

        ViewHolder(View itemView) {
            super(itemView);
            cardView = (CardView) itemView;
            tvDay = itemView.findViewById(R.id.tvDay);
            tvDayName = itemView.findViewById(R.id.tvDayName);
        }
    }
}