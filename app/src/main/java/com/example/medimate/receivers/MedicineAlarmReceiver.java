package com.example.medimate.receivers;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import com.example.medimate.ui.activities.MainActivity;
import com.example.medimate.ui.activities.AlarmActivity;
import com.example.medimate.R;
import com.example.medimate.data.database.AppDatabase;
import com.example.medimate.data.entities.MedicineEntity;
import java.util.concurrent.Executors;

public class MedicineAlarmReceiver extends BroadcastReceiver {

    // Separate channels for the "Early Warning" vs the "Critical Alarm"
    private static final String CHANNEL_ID_ALARM = "medicine_alarm_channel_critical";
    private static final String CHANNEL_ID_EARLY = "medicine_early_channel";
    private static final String TAG = "MedicineAlarmReceiver";

    // Offset IDs to prevent collisions between notification types
    private static final int ID_OFFSET = 1000000;

    @Override
    public void onReceive(Context context, Intent intent) {
        // Acquire WakeLock immediately to keep CPU running
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = null;
        if (powerManager != null) {
            wakeLock = powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "MediMate:AlarmWakeLock"
            );
            wakeLock.acquire(30 * 1000L); // Hold for 30 seconds max
        }

        final PendingResult pendingResult = goAsync();
        final PowerManager.WakeLock finalWakeLock = wakeLock;

        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                handleAlarmLogic(context, intent);
            } finally {
                if (finalWakeLock != null && finalWakeLock.isHeld()) {
                    finalWakeLock.release();
                }
                pendingResult.finish();
            }
        });
    }

    private void handleAlarmLogic(Context context, Intent intent) {
        int medicineId = intent.getIntExtra("medicine_id", -1);
        boolean isEarlyAlarm = intent.getBooleanExtra("is_early_alarm", false);

        if (medicineId == -1) return;

        // Check DB if already taken
        if (checkIfMedicineAlreadyHandled(context, medicineId)) {
            Log.d(TAG, "Medicine " + medicineId + " already handled. Skipping.");
            return;
        }

        if (isEarlyAlarm) {
            // 5 Minutes Before: Standard Notification
            showEarlyNotification(context, intent);
        } else {
            // Exact Time: Full Screen Alarm (Wake Lock Screen)
            triggerFullScreenAlarm(context, intent);
        }
    }

    private void triggerFullScreenAlarm(Context context, Intent intent) {
        createAlarmChannel(context); // Create channel with HIGH importance

        int medicineId = intent.getIntExtra("medicine_id", -1);

        // 1. Prepare the Intent that launches the Activity
        Intent fullScreenIntent = new Intent(context, AlarmActivity.class);

        // CRITICAL: Copy all data (name, dosage, etc.) to the new intent
        if (intent.getExtras() != null) {
            fullScreenIntent.putExtras(intent.getExtras());
        }

        // Flags to ensure it launches correctly
        fullScreenIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_NO_USER_ACTION |
                Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                medicineId, // Unique Request Code
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 2. Build the Notification with setFullScreenIntent
        // This is the specific API that Android requires to wake the screen from background
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_ALARM)
                .setSmallIcon(R.drawable.ic_medicine_icon)
                .setContentTitle("Time to take medicine")
                .setContentText(intent.getStringExtra("medicine_name"))
                .setPriority(NotificationCompat.PRIORITY_MAX) // MAX Priority is required
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // Show on lock screen
                .setAutoCancel(true)
                .setOngoing(true)
                .setFullScreenIntent(fullScreenPendingIntent, true); // <--- TRUE launches activity

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            // ID must be unique per medicine so they don't overwrite each other
            manager.notify(medicineId + ID_OFFSET, builder.build());
        }
    }

    private void showEarlyNotification(Context context, Intent intent) {
        createEarlyChannel(context);

        int medicineId = intent.getIntExtra("medicine_id", -1);
        String name = intent.getStringExtra("medicine_name");
        String time = intent.getStringExtra("medicine_time");

        Intent appIntent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, medicineId, appIntent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_EARLY)
                .setSmallIcon(R.drawable.ic_medicine_icon)
                .setContentTitle("Upcoming Medicine: " + name)
                .setContentText("Take at " + time)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(medicineId + ID_OFFSET + 5, builder.build());
        }
    }

    private boolean checkIfMedicineAlreadyHandled(Context context, int medicineId) {
        try {
            AppDatabase db = AppDatabase.getInstance(context);
            MedicineEntity medicine = db.medicineDao().getMedicineByIdSync(medicineId);
            return medicine != null && (medicine.getTakenToday() == 1 || medicine.getSkipped() == 1);
        } catch (Exception e) {
            return false;
        }
    }

    // Channel for the LOUD, SCREEN-WAKING alarm
    private void createAlarmChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager.getNotificationChannel(CHANNEL_ID_ALARM) != null) return;

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID_ALARM,
                    "Medicine Critical Alarms",
                    NotificationManager.IMPORTANCE_HIGH // MUST BE HIGH to popup
            );

            channel.setDescription("Full screen alarm for medicines");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

            // Allow sound and vibration override
            Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            channel.setSound(soundUri, audioAttributes);
            channel.enableVibration(true);

            manager.createNotificationChannel(channel);
        }
    }

    // Channel for the SILENT/GENTLE early reminder
    private void createEarlyChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID_EARLY, "Medicine Reminders", NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(channel);
        }
    }
}