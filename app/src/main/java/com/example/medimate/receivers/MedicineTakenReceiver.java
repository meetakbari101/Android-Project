package com.example.medimate.receivers;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import com.example.medimate.ui.activities.MainActivity;
import com.example.medimate.ui.adapters.MedicineAdapter;
import com.example.medimate.viewmodel.MedicineViewModel;
import android.app.Application;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

public class MedicineTakenReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int medicineId = intent.getIntExtra("medicine_id", -1);
        boolean fromAlarm = intent.getBooleanExtra("from_alarm", false);

        if (medicineId == -1) return;

        // Cancel notification if it exists
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            // Cancel both notification types
            notificationManager.cancel(medicineId + 10000); // Exact time notification
            notificationManager.cancel(medicineId + 20000); // Early notification
        }

        if (fromAlarm) {
            // This is called from AlarmActivity, so just show toast
            Toast.makeText(context, "Medicine marked as taken", Toast.LENGTH_SHORT).show();
        } else {
            // This is from notification action button (which we're removing)
            // So we shouldn't reach here anymore
            Toast.makeText(context, "Please use the full-screen alarm to mark medicine as taken",
                    Toast.LENGTH_LONG).show();
        }
    }
}