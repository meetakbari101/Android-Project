package com.example.medimate.receivers;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import com.example.medimate.data.entities.MedicineEntity;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AlarmScheduler {

    private final Context context;

    public AlarmScheduler(Context context) {
        this.context = context;
    }

    public void scheduleMedicineAlarms(MedicineEntity medicine) {
        // Cancel existing alarms for this medicine
        cancelMedicineAlarms(medicine);

        List<String> times = medicine.getTimeSlotsAsList();
        if (times == null || times.isEmpty()) return;

        for (int i = 0; i < times.size(); i++) {
            String timeStr = times.get(i);

            try {
                // Schedule alarm at exact time (for Full Screen Alarm)
                scheduleAlarmForTime(medicine, timeStr, false, i);

                // Schedule alarm 5 minutes before (for Notification)
                scheduleAlarmForTime(medicine, timeStr, true, i);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void scheduleAlarmForTime(MedicineEntity medicine, String timeStr, boolean isEarlyAlarm, int timeSlotIndex) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        Date time = sdf.parse(timeStr);

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(time);

        Calendar now = Calendar.getInstance();
        Calendar scheduledTime = Calendar.getInstance();

        // Set to today with the parsed time
        scheduledTime.set(Calendar.HOUR_OF_DAY, calendar.get(Calendar.HOUR_OF_DAY));
        scheduledTime.set(Calendar.MINUTE, calendar.get(Calendar.MINUTE));
        scheduledTime.set(Calendar.SECOND, 0);
        scheduledTime.set(Calendar.MILLISECOND, 0);

        // For 5-minute early alarm, subtract 5 minutes
        if (isEarlyAlarm) {
            scheduledTime.add(Calendar.MINUTE, -5);
        }

        // If time has already passed today, schedule for tomorrow
        if (scheduledTime.getTimeInMillis() <= now.getTimeInMillis()) {
            scheduledTime.add(Calendar.DAY_OF_YEAR, 1);
        }

        // Create unique request code
        int requestCode = medicine.getId() * 1000 + timeSlotIndex;
        if (isEarlyAlarm) {
            requestCode += 500000; // Use larger offset for notification alarms
        }

        // We use MedicineAlarmReceiver for BOTH, but 'is_early_alarm' distinguishes the behavior
        Intent intent = new Intent(context, MedicineAlarmReceiver.class);
        intent.putExtra("medicine_id", medicine.getId());
        intent.putExtra("medicine_name", medicine.getName());
        intent.putExtra("medicine_dosage", medicine.getDosage());
        intent.putExtra("medicine_unit", medicine.getUnit());
        intent.putExtra("medicine_time", timeStr);
        intent.putExtra("medicine_category", medicine.getCategory());
        intent.putExtra("medicine_notes", medicine.getNotes());
        intent.putExtra("is_early_alarm", isEarlyAlarm);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        scheduleAlarm(scheduledTime, pendingIntent);
    }

    private void scheduleAlarm(Calendar scheduledTime, PendingIntent pendingIntent) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        scheduledTime.getTimeInMillis(),
                        pendingIntent
                );
            } else {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        scheduledTime.getTimeInMillis(),
                        pendingIntent
                );
            }
        }
    }

    public void cancelMedicineAlarms(MedicineEntity medicine) {
        List<String> times = medicine.getTimeSlotsAsList();
        if (times == null) return;

        for (int i = 0; i < times.size(); i++) {
            // Cancel exact time alarm
            cancelAlarm(medicine.getId() * 1000 + i);
            // Cancel 5-minute early alarm
            cancelAlarm(medicine.getId() * 1000 + i + 500000);
        }
    }

    private void cancelAlarm(int requestCode) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, MedicineAlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
        pendingIntent.cancel();
    }
}