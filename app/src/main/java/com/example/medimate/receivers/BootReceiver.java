package com.example.medimate.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.example.medimate.data.database.AppDatabase;
import com.example.medimate.data.entities.MedicineEntity;
import java.util.List;
import java.util.concurrent.Executors;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            // Reschedule all alarms
            Executors.newSingleThreadExecutor().execute(() -> {
                AppDatabase db = AppDatabase.getInstance(context);
                List<MedicineEntity> medicines = db.medicineDao().getAllActiveMedicinesSync();

                AlarmScheduler scheduler = new AlarmScheduler(context);
                for (MedicineEntity medicine : medicines) {
                    scheduler.scheduleMedicineAlarms(medicine);
                }
            });

            // Reset daily status for new day
            Executors.newSingleThreadExecutor().execute(() -> {
                AppDatabase db = AppDatabase.getInstance(context);
                db.medicineDao().resetAllDailyStatus();
            });
        }
    }
}