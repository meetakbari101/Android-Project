package com.example.medimate.workers;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.example.medimate.ui.activities.MainActivity;
import com.example.medimate.R;
import com.example.medimate.data.database.AppDatabase;
import com.example.medimate.data.entities.MedicineEntity;

public class NotificationWorker extends Worker {

    private static final String TAG = "NotificationWorker";
    private static final String CHANNEL_ID = "medicine_early_alarm_channel";
    private static final int NOTIFICATION_ID_OFFSET = 2000000;

    public NotificationWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        Log.d(TAG, "NotificationWorker created");
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "doWork() started at: " + System.currentTimeMillis());

        Data inputData = getInputData();
        int medicineId = inputData.getInt("medicine_id", -1);
        String medicineName = inputData.getString("medicine_name");
        String medicineDosage = inputData.getString("medicine_dosage");
        String medicineUnit = inputData.getString("medicine_unit");
        String medicineTime = inputData.getString("medicine_time");
        String medicineCategory = inputData.getString("medicine_category");
        String medicineNotes = inputData.getString("medicine_notes");

        Log.d(TAG, "Processing medicine: " + medicineName + " (ID: " + medicineId + ")");

        if (medicineId == -1 || medicineName == null) {
            Log.e(TAG, "Invalid input data");
            return Result.failure();
        }

        // Check if medicine is already taken/skipped
        boolean alreadyHandled = checkIfMedicineAlreadyHandled(medicineId);
        if (alreadyHandled) {
            Log.d(TAG, "Medicine already handled, skipping notification");
            return Result.success();
        }

        // Show notification
        boolean notificationShown = showEarlyNotification(medicineName, medicineDosage, medicineUnit,
                medicineTime, medicineCategory, medicineNotes, medicineId);

        if (notificationShown) {
            Log.d(TAG, "Notification shown successfully");
            return Result.success();
        } else {
            Log.e(TAG, "Failed to show notification");
            return Result.retry();
        }
    }

    private boolean checkIfMedicineAlreadyHandled(int medicineId) {
        try {
            Context context = getApplicationContext();
            AppDatabase db = AppDatabase.getInstance(context);
            MedicineEntity medicine = db.medicineDao().getMedicineByIdSync(medicineId);

            if (medicine == null) {
                Log.w(TAG, "Medicine not found for ID: " + medicineId);
                return true;
            }

            // Check if already taken or skipped today
            boolean isHandled = medicine.getTakenToday() == 1 || medicine.getSkipped() == 1;
            Log.d(TAG, "Medicine " + medicine.getName() + " handled status: " + isHandled);
            return isHandled;

        } catch (Exception e) {
            Log.e(TAG, "Error checking medicine status", e);
            // In case of error, show notification anyway to be safe
            return false;
        }
    }

    private boolean showEarlyNotification(String name, String dosage, String unit,
                                          String time, String category, String notes, int medicineId) {
        Context context = getApplicationContext();

        try {
            // Create notification channel
            createNotificationChannel(context);

            String title = "⏰ Medicine Reminder - 5 Minutes";
            StringBuilder message = new StringBuilder();
            message.append("Take **").append(name).append("** (")
                    .append(dosage).append(" ").append(unit)
                    .append(") at **").append(time).append("**");

            if (category != null && !category.isEmpty()) {
                message.append("\n\n📁 **Category:** ").append(category);
            }
            if (notes != null && !notes.isEmpty()) {
                message.append("\n📝 **Note:** ").append(notes);
            }
            message.append("\n\n⏰ Exact alarm will show in 5 minutes");

            // Intent for opening app
            Intent appIntent = new Intent(context, MainActivity.class);
            appIntent.putExtra("notification_medicine_id", medicineId);
            appIntent.putExtra("from_notification", true);
            appIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            PendingIntent pendingIntent = PendingIntent.getActivity(
                    context,
                    medicineId,
                    appIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // Use alarm sound for better attention
            Uri notificationSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (notificationSound == null) {
                notificationSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }

            // Build notification
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_medicine_icon)
                    .setContentTitle(title)
                    .setContentText("Take " + name + " in 5 minutes")
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(message.toString()))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setSound(notificationSound)
                    .setVibrate(new long[]{0, 500, 200, 500, 200, 500})
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setOngoing(false)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(true)
                    .setWhen(System.currentTimeMillis())
                    .setTimeoutAfter(5 * 60 * 1000); // Auto-cancel after 5 minutes

            // Add action to mark as taken (optional)
            Intent takenIntent = new Intent(context, com.example.medimate.receivers.MedicineTakenReceiver.class);
            takenIntent.putExtra("medicine_id", medicineId);
            takenIntent.putExtra("medicine_name", name);
            takenIntent.putExtra("from_notification", true);
            PendingIntent takenPendingIntent = PendingIntent.getBroadcast(
                    context,
                    medicineId + 30000,
                    takenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // Uncomment if you want action buttons:
            // builder.addAction(R.drawable.ic_check, "Mark as Taken", takenPendingIntent);
            // builder.addAction(R.drawable.ic_open, "Open App", pendingIntent);

            NotificationManager notificationManager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

            if (notificationManager != null) {
                try {
                    // Use unique notification ID
                    int notificationId = medicineId + NOTIFICATION_ID_OFFSET;
                    notificationManager.notify(notificationId, builder.build());
                    Log.d(TAG, "Notification shown with ID: " + notificationId);
                    return true;
                } catch (SecurityException e) {
                    Log.e(TAG, "Permission denied for notification", e);
                    // Try without sound/vibration
                    builder.setSound(null).setVibrate(null);
                    notificationManager.notify(medicineId + NOTIFICATION_ID_OFFSET, builder.build());
                    return true;
                } catch (Exception e) {
                    Log.e(TAG, "Error showing notification", e);
                    return false;
                }
            } else {
                Log.e(TAG, "NotificationManager is null");
                return false;
            }

        } catch (Exception e) {
            Log.e(TAG, "Exception in showEarlyNotification", e);
            return false;
        }
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager =
                    context.getSystemService(NotificationManager.class);

            if (notificationManager == null) {
                Log.e(TAG, "NotificationManager is null in createNotificationChannel");
                return;
            }

            // Check if channel already exists
            if (notificationManager.getNotificationChannel(CHANNEL_ID) != null) {
                Log.d(TAG, "Notification channel already exists: " + CHANNEL_ID);
                return;
            }

            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Medicine Early Alarms",
                    importance
            );
            channel.setDescription("Channel for 5-minute early medicine reminders");
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 500, 200, 500, 200, 500});
            channel.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
            channel.setShowBadge(true);
            channel.setBypassDnd(true); // Bypass Do Not Disturb

            // Set alarm sound with proper audio attributes
            Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (soundUri == null) {
                soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                android.media.AudioAttributes audioAttributes = new android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                channel.setSound(soundUri, audioAttributes);
            } else {
                // For Android O (API 26) to P (API 28)
                channel.setSound(soundUri, null); // Use null instead of AudioAttributes.EMPTY
            }

            try {
                notificationManager.createNotificationChannel(channel);
                Log.d(TAG, "Notification channel created: " + CHANNEL_ID);
            } catch (Exception e) {
                Log.e(TAG, "Failed to create notification channel", e);
            }
        }
    }

    // Helper method to create input data for the worker
    public static Data createInputData(int medicineId, String medicineName, String medicineDosage,
                                       String medicineUnit, String medicineTime, String medicineCategory,
                                       String medicineNotes) {
        return new Data.Builder()
                .putInt("medicine_id", medicineId)
                .putString("medicine_name", medicineName)
                .putString("medicine_dosage", medicineDosage)
                .putString("medicine_unit", medicineUnit)
                .putString("medicine_time", medicineTime)
                .putString("medicine_category", medicineCategory)
                .putString("medicine_notes", medicineNotes)
                .build();
    }
}