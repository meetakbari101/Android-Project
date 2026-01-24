package com.example.medimate.receivers;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.example.medimate.data.entities.MedicineEntity;
import java.util.Calendar;
import java.util.List;

public class AlarmScheduler {

    private final Context context;
    private final AlarmManager alarmManager;

    public AlarmScheduler(Context context) {
        this.context = context;
        this.alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    // Permission is checked in MainActivity before calling this
    @SuppressLint("ScheduleExactAlarm")
    public void scheduleMedicineAlarms(MedicineEntity medicine) {
        List<String> timeSlots = medicine.getTimeSlotsAsList();
        if (timeSlots == null) return;

        for (int i = 0; i < timeSlots.size(); i++) {
            String time = timeSlots.get(i);
            scheduleAlarmForTime(medicine.getId(), time, i);
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private void scheduleAlarmForTime(int medicineId, String time, int slotIndex) {
        try {
            // FIX: Handle "08:30 AM" format safely
            String[] parts = time.split(":"); // "08", "30 AM"
            int hour = Integer.parseInt(parts[0].trim());

            String[] minParts = parts[1].trim().split(" "); // "30", "AM"
            int minute = Integer.parseInt(minParts[0].trim());

            // Convert 12h to 24h if needed
            if (minParts.length > 1) {
                String amPm = minParts[1].toUpperCase();
                if (amPm.equals("PM") && hour < 12) hour += 12;
                if (amPm.equals("AM") && hour == 12) hour = 0;
            }

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            // If time has passed today, schedule for tomorrow
            if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_MONTH, 1);
            }

            Intent intent = new Intent(context, AlarmReceiver.class);
            // Using the constant keys from your AlarmReceiver
            intent.putExtra(AlarmReceiver.EXTRA_MEDICINE_ID, medicineId);
            intent.putExtra(AlarmReceiver.EXTRA_SCHEDULED_TIME, calendar.getTimeInMillis());

            // Unique ID per medicine per time slot
            int requestCode = medicineId * 100 + slotIndex;

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    public void scheduleSnoozeAlarm(int medicineId, long originalScheduledTime) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MINUTE, 10); // Snooze for 10 mins

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra(AlarmReceiver.EXTRA_MEDICINE_ID, medicineId);
        intent.putExtra(AlarmReceiver.EXTRA_SCHEDULED_TIME, originalScheduledTime);
        intent.setAction(AlarmReceiver.ACTION_SNOOZE); // Ensure Action is set if needed

        int requestCode = medicineId * 1000 + 999;
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        }
    }
}