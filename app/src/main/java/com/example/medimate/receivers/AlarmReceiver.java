package com.example.medimate.receivers;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.example.medimate.R;
import com.example.medimate.data.database.AppDatabase;
import com.example.medimate.data.entities.MedicineEntity;
import com.example.medimate.ui.activities.MainActivity;
import java.util.concurrent.Executors;
import com.example.medimate.data.entities.HistoryEntity;

public class AlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "medicine_reminders";
    private static final String CHANNEL_NAME = "Medicine Reminders";
    private static final String LOW_STOCK_CHANNEL_ID = "low_stock_alerts";
    private static final String LOW_STOCK_CHANNEL_NAME = "Low Stock Alerts";

    public static final String ACTION_TAKEN = "com.medimate.app.ACTION_TAKEN";
    public static final String ACTION_SNOOZE = "com.medimate.app.ACTION_SNOOZE";
    public static final String EXTRA_MEDICINE_ID = "medicine_id";
    public static final String EXTRA_SCHEDULED_TIME = "scheduled_time";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();
        int medicineId = intent.getIntExtra(EXTRA_MEDICINE_ID, -1);
        long scheduledTime = intent.getLongExtra(EXTRA_SCHEDULED_TIME, System.currentTimeMillis());

        if (ACTION_TAKEN.equals(action)) {
            handleMedicineTaken(context, medicineId, scheduledTime);
        } else if (ACTION_SNOOZE.equals(action)) {
            handleSnooze(context, medicineId, scheduledTime);
        } else {
            showMedicineReminder(context, medicineId, scheduledTime);
        }
    }

    private void showMedicineReminder(Context context, int medicineId, long scheduledTime) {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(context);
            MedicineEntity medicine = db.medicineDao().getMedicineByIdSync(medicineId);

            if (medicine != null && medicine.isActive()) {
                createNotificationChannel(context);

                // Create notification
                NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_pill)
                        .setContentTitle("Time to take " + medicine.getName())
                        .setContentText(medicine.getDosage() + " " + medicine.getUnit() +
                                (medicine.getNotes() != null ? " - " + medicine.getNotes() : ""))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                        .setVibrate(new long[]{0, 500, 200, 500})
                        .setLights(Color.parseColor("#00BFA5"), 1000, 1000);

                // Main tap intent
                Intent mainIntent = new Intent(context, MainActivity.class);
                PendingIntent mainPendingIntent = PendingIntent.getActivity(
                        context,
                        medicineId,
                        mainIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                builder.setContentIntent(mainPendingIntent);

                // Done action
                Intent doneIntent = new Intent(context, AlarmReceiver.class);
                doneIntent.setAction(ACTION_TAKEN);
                doneIntent.putExtra(EXTRA_MEDICINE_ID, medicineId);
                doneIntent.putExtra(EXTRA_SCHEDULED_TIME, scheduledTime);
                PendingIntent donePendingIntent = PendingIntent.getBroadcast(
                        context,
                        medicineId * 1000,
                        doneIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                builder.addAction(R.drawable.ic_check, "Done", donePendingIntent);

                // Snooze action
                Intent snoozeIntent = new Intent(context, AlarmReceiver.class);
                snoozeIntent.setAction(ACTION_SNOOZE);
                snoozeIntent.putExtra(EXTRA_MEDICINE_ID, medicineId);
                snoozeIntent.putExtra(EXTRA_SCHEDULED_TIME, scheduledTime);
                PendingIntent snoozePendingIntent = PendingIntent.getBroadcast(
                        context,
                        medicineId * 1000 + 1,
                        snoozeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                builder.addAction(R.drawable.ic_snooze, "Snooze 10min", snoozePendingIntent);

                NotificationManager notificationManager =
                        (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                notificationManager.notify(medicineId, builder.build());
            }
        });
    }

    private void handleMedicineTaken(Context context, int medicineId, long scheduledTime) {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(context);

            // Decrement stock
            db.medicineDao().decrementStock(medicineId);

            // Add to history
            HistoryEntity history = new HistoryEntity();
            history.setMedId(medicineId);
            history.setTakenTime(System.currentTimeMillis());
            history.setScheduledTime(scheduledTime);
            history.setStatus("Taken");
            db.historyDao().insert(history);

            // Check if stock is low
            MedicineEntity medicine = db.medicineDao().getMedicineByIdSync(medicineId);
            if (medicine != null && medicine.getCurrentStock() <= medicine.getLowStockThreshold()) {
                showLowStockNotification(context, medicine);
            }

            // Dismiss notification
            NotificationManager notificationManager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            notificationManager.cancel(medicineId);
        });
    }

    private void handleSnooze(Context context, int medicineId, long scheduledTime) {
        // Reschedule alarm for 10 minutes later
        AlarmScheduler scheduler = new AlarmScheduler(context);
        scheduler.scheduleSnoozeAlarm(medicineId, scheduledTime);

        // Dismiss notification
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.cancel(medicineId);
    }

    private void showLowStockNotification(Context context, MedicineEntity medicine) {
        createLowStockChannel(context);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, LOW_STOCK_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_warning)
                .setContentTitle("Low Stock Alert")
                .setContentText(medicine.getName() + " is running low (" +
                        medicine.getCurrentStock() + " remaining)")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setColor(Color.parseColor("#FF5252"));

        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                medicine.getId() + 10000,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        builder.setContentIntent(pendingIntent);

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(medicine.getId() + 10000, builder.build());
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Reminders for medicine intake");
            channel.enableLights(true);
            channel.setLightColor(Color.parseColor("#00BFA5"));
            channel.enableVibration(true);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private void createLowStockChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    LOW_STOCK_CHANNEL_ID,
                    LOW_STOCK_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Alerts when medicine stock is low");

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }
}