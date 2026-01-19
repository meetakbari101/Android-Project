package com.example.medimate.receivers;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.example.medimate.data.entities.MedicineEntity;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AlarmScheduler {

    private final Context context;
    private final AlarmManager alarmManager;

    public AlarmScheduler(Context context) {
        this.context = context;
        this.alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    public void scheduleMedicineAlarms(MedicineEntity medicine) {
        List<String> timeSlots = medicine.getTimeSlotsAsList();

        for (int i = 0; i < timeSlots.size(); i++) {
            String time = timeSlots.get(i);
            scheduleAlarmForTime(medicine.getId(), time, i);
        }
    }

    private void scheduleAlarmForTime(int medicineId, String time, int slotIndex) {
        try {
            String[] parts = time.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);

            // If time has passed today, schedule for tomorrow
            if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_MONTH, 1);
            }

            Intent intent = new Intent(context, AlarmReceiver.class);
            intent.putExtra(AlarmReceiver.EXTRA_MEDICINE_ID, medicineId);
            intent.putExtra(AlarmReceiver.EXTRA_SCHEDULED_TIME, calendar.getTimeInMillis());

            int requestCode = medicineId * 100 + slotIndex;
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // Schedule exact alarm
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            } else {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            }

            // Schedule repeating alarm for next day
            scheduleRepeatingAlarm(medicineId, hour, minute, slotIndex);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void scheduleRepeatingAlarm(int medicineId, int hour, int minute, int slotIndex) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.add(Calendar.DAY_OF_MONTH, 1);

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra(AlarmReceiver.EXTRA_MEDICINE_ID, medicineId);
        intent.putExtra(AlarmReceiver.EXTRA_SCHEDULED_TIME, calendar.getTimeInMillis());

        int requestCode = medicineId * 100 + slotIndex + 50;
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                pendingIntent
        );
    }

    public void scheduleSnoozeAlarm(int medicineId, long originalScheduledTime) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MINUTE, 10);

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra(AlarmReceiver.EXTRA_MEDICINE_ID, medicineId);
        intent.putExtra(AlarmReceiver.EXTRA_SCHEDULED_TIME, originalScheduledTime);

        int requestCode = medicineId * 1000 + 999;
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    pendingIntent
            );
        } else {
            alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    pendingIntent
            );
        }
    }

    public void cancelMedicineAlarms(int medicineId, int slotsCount) {
        for (int i = 0; i < slotsCount; i++) {
            Intent intent = new Intent(context, AlarmReceiver.class);
            int requestCode = medicineId * 100 + i;
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            alarmManager.cancel(pendingIntent);

            // Cancel repeating alarm too
            int repeatingRequestCode = medicineId * 100 + i + 50;
            PendingIntent repeatingPendingIntent = PendingIntent.getBroadcast(
                    context,
                    repeatingRequestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            alarmManager.cancel(repeatingPendingIntent);
        }
    }
}