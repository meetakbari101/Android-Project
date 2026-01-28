package com.example.medimate.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // This receiver handles EXACT TIME alarms by starting AlarmActivity

        int medicineId = intent.getIntExtra("medicine_id", -1);
        String medicineName = intent.getStringExtra("medicine_name");
        boolean isEarlyAlarm = intent.getBooleanExtra("is_early_alarm", false);

        if (medicineId == -1 || medicineName == null) return;

        // Only handle if it's NOT an early alarm (early alarms go to MedicineAlarmReceiver)
        if (isEarlyAlarm) {
            return;
        }

        // Check if medicine already taken/skipped
        new Thread(() -> {
            try {
                com.example.medimate.data.database.AppDatabase db =
                        com.example.medimate.data.database.AppDatabase.getInstance(context);
                com.example.medimate.data.entities.MedicineEntity medicine =
                        db.medicineDao().getMedicineByIdSync(medicineId);

                if (medicine == null || medicine.getTakenToday() == 1 || medicine.getSkipped() == 1) {
                    // Already handled, don't show alarm
                    return;
                }

                // Start AlarmActivity for exact time alarm
                Intent alarmIntent = new Intent(context, com.example.medimate.ui.activities.AlarmActivity.class);
                alarmIntent.putExtra("medicine_id", medicineId);
                alarmIntent.putExtra("medicine_name", intent.getStringExtra("medicine_name"));
                alarmIntent.putExtra("medicine_dosage", intent.getStringExtra("medicine_dosage"));
                alarmIntent.putExtra("medicine_unit", intent.getStringExtra("medicine_unit"));
                alarmIntent.putExtra("medicine_time", intent.getStringExtra("medicine_time"));
                alarmIntent.putExtra("medicine_category", intent.getStringExtra("medicine_category"));
                alarmIntent.putExtra("medicine_notes", intent.getStringExtra("medicine_notes"));
                alarmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                context.startActivity(alarmIntent);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}