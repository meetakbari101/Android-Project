package com.example.medimate.workers;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.example.medimate.R;
import com.example.medimate.data.database.AppDatabase;
import com.example.medimate.data.entities.MedicineEntity;
import java.util.List;

public class StockCheckWorker extends Worker {

    private static final String CHANNEL_ID = "stock_check";

    public StockCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        List<MedicineEntity> lowStockMedicines = db.medicineDao().getLowStockMedicinesSync();

        if (!lowStockMedicines.isEmpty()) {
            createNotificationChannel();

            for (MedicineEntity medicine : lowStockMedicines) {
                showLowStockNotification(medicine);
            }
        }

        return Result.success();
    }

    private void showLowStockNotification(MedicineEntity medicine) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(
                getApplicationContext(), CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_warning)
                .setContentTitle("Low Stock: " + medicine.getName())
                .setContentText("Only " + medicine.getCurrentStock() + " remaining")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        NotificationManager manager = (NotificationManager)
                getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify(medicine.getId() + 20000, builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Stock Check",
                    NotificationManager.IMPORTANCE_DEFAULT
            );

            NotificationManager manager = getApplicationContext()
                    .getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }
}