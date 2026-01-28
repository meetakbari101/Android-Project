package com.example.medimate.ui.activities;

import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.example.medimate.R;
import com.example.medimate.receivers.MedicineAlarmReceiver;
import com.example.medimate.viewmodel.MedicineViewModel;
import java.util.concurrent.Executors;

public class AlarmActivity extends AppCompatActivity {

    private MedicineViewModel viewModel;
    private int medicineId;
    private String medicineName;
    private String medicineDosage;
    private String medicineUnit;
    private String medicineCategory;
    private String medicineNotes;
    private String medicineTime;

    private Ringtone ringtone;
    private Vibrator vibrator;
    private boolean isAlarmActive = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        turnOnScreenAndKeyguard();
        setContentView(R.layout.activity_alarm);

        viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);

        Intent intent = getIntent();
        if (intent == null) {
            finish();
            return;
        }

        medicineId = intent.getIntExtra("medicine_id", -1);
        if (medicineId == -1) {
            medicineId = intent.getIntExtra("MEDICINE_ID", -1);
        }

        medicineName = intent.getStringExtra("medicine_name");
        medicineDosage = intent.getStringExtra("medicine_dosage");
        medicineUnit = intent.getStringExtra("medicine_unit");
        medicineCategory = intent.getStringExtra("medicine_category");
        medicineNotes = intent.getStringExtra("medicine_notes");
        medicineTime = intent.getStringExtra("medicine_time");

        if (medicineId == -1) {
            finish();
            return;
        }

        Executors.newSingleThreadExecutor().execute(() -> {
            boolean alreadyHandled = viewModel.isMedicineAlreadyTakenOrSkipped(medicineId);
            if (alreadyHandled) {
                runOnUiThread(this::finish);
                return;
            }

            runOnUiThread(() -> {
                setupUI();
                startAlarm();
            });
        });
    }

    private void turnOnScreenAndKeyguard() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (keyguardManager != null) {
                keyguardManager.requestDismissKeyguard(this, null);
            }
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                    | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON);
        }
    }

    private void setupUI() {
        TextView tvMedicineName = findViewById(R.id.tv_alarm_medicine_name);
        TextView tvMedicineDetails = findViewById(R.id.tv_alarm_medicine_details);
        TextView tvMedicineNotes = findViewById(R.id.tv_alarm_medicine_notes);
        ImageView ivMedicineIcon = findViewById(R.id.iv_alarm_medicine_icon);

        tvMedicineName.setText(medicineName != null ? medicineName : "Medicine Reminder");

        String details = (medicineDosage != null ? medicineDosage : "") + " " + (medicineUnit != null ? medicineUnit : "");
        if (medicineCategory != null && !medicineCategory.isEmpty()) {
            details += " • " + medicineCategory;
        }
        if (medicineTime != null && !medicineTime.isEmpty()) {
            details += " • " + medicineTime;
        }
        tvMedicineDetails.setText(details);

        if (medicineNotes != null && !medicineNotes.isEmpty()) {
            tvMedicineNotes.setText("Note: " + medicineNotes);
            tvMedicineNotes.setVisibility(android.view.View.VISIBLE);
        } else {
            tvMedicineNotes.setVisibility(android.view.View.GONE);
        }

        // Set Icon based on category
        ivMedicineIcon.setImageResource(getIconForCategory(medicineCategory));

        Button btnSnooze = findViewById(R.id.btn_alarm_snooze);
        Button btnSkip = findViewById(R.id.btn_alarm_skip);
        Button btnTaken = findViewById(R.id.btn_alarm_taken);

        btnSnooze.setOnClickListener(v -> onSnoozeClicked());
        btnSkip.setOnClickListener(v -> onSkipClicked());
        btnTaken.setOnClickListener(v -> onTakenClicked());
    }

    private int getIconForCategory(String category) {
        if (category == null) return R.drawable.ic_type_tablet;
        String type = category.trim().toLowerCase();
        switch (type) {
            case "tablet": case "pill": return R.drawable.ic_type_tablet;
            case "capsule": return R.drawable.ic_type_capsule;
            case "syrup": case "liquid": return R.drawable.ic_type_syrup;
            case "injection": case "syringe": return R.drawable.ic_type_injection;
            case "drops": case "drop": return R.drawable.ic_type_drops;
            default: return R.drawable.ic_type_tablet;
        }
    }

    private void startAlarm() {
        try {
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            }
            ringtone = RingtoneManager.getRingtone(this, alarmUri);
            if (ringtone != null) {
                ringtone.play();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            long[] pattern = {0, 1000, 1000};
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        }
    }

    private void stopAlarm() {
        if (!isAlarmActive) return;
        isAlarmActive = false;
        if (ringtone != null && ringtone.isPlaying()) ringtone.stop();
        if (vibrator != null) vibrator.cancel();
    }

    private void onSnoozeClicked() {
        stopAlarm();
        scheduleSnoozeAlarm();
        Toast.makeText(this, "Snoozed for 10 minutes", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void scheduleSnoozeAlarm() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, MedicineAlarmReceiver.class);
        intent.putExtra("medicine_id", medicineId);
        intent.putExtra("medicine_name", medicineName);
        intent.putExtra("medicine_dosage", medicineDosage);
        intent.putExtra("medicine_unit", medicineUnit);
        intent.putExtra("medicine_category", medicineCategory);
        intent.putExtra("medicine_notes", medicineNotes);
        intent.putExtra("medicine_time", medicineTime);
        intent.putExtra("is_early_alarm", false);

        int requestCode = (medicineId * 10000) + 9999;
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        long snoozeTime = System.currentTimeMillis() + (10 * 60 * 1000);

        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent);
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent);
            }
        }
    }

    private void onSkipClicked() {
        stopAlarm();
        viewModel.markAsSkipped(medicineId);
        Toast.makeText(this, "Medicine skipped", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void onTakenClicked() {
        stopAlarm();
        viewModel.markAsTaken(medicineId);
        Toast.makeText(this, "Medicine marked as taken", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    protected void onDestroy() {
        stopAlarm();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        Toast.makeText(this, "Please take action: Snooze, Skip, or Taken", Toast.LENGTH_SHORT).show();
    }
}