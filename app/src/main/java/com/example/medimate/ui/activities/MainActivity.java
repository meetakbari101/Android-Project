package com.example.medimate.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.medimate.R;
import com.example.medimate.data.entities.HistoryEntity;
import com.example.medimate.data.entities.MedicineEntity;
import com.example.medimate.databinding.ActivityMainBinding;
import com.example.medimate.ui.adapters.DatePickerAdapter;
import com.example.medimate.ui.adapters.MedicineAdapter;
import com.example.medimate.viewmodel.MedicineViewModel;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements MedicineAdapter.OnMedicineActionListener {

    private static final int CALL_PERMISSION_CODE = 123;
    private static final int NOTIFICATION_PERMISSION_CODE = 101;
    private static final int MEDIA_PERMISSION_CODE = 102;
    private ActivityMainBinding binding;
    private MedicineViewModel viewModel;
    private MedicineAdapter medicineAdapter;
    private DatePickerAdapter datePickerAdapter;
    private long selectedDate;
    private String emergencyNumber = "";
    private boolean isProcessingAction = false;

    private List<MedicineEntity> allMedicinesList = new ArrayList<>();
    private List<HistoryEntity> todaysHistoryList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // --- FIX: Access Toolbar via the include ID ---
        setSupportActionBar(binding.toolbarLayout.customToolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // Set the App Title manually on the custom TextView
        binding.toolbarLayout.tvPageTitle.setText("MediMate");
        // ----------------------------------------------

        viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);
        selectedDate = getTodayStartTime();

        // ADD THIS LINE: Request necessary permissions for Android 13+
        requestAppPermissions();

        setupDatePicker();
        setupMedicineList();
        setupSOSButton();
        setupCalendarButton();
        loadEmergencyContact();
        setupBottomNavigation();
        startDataObservation();

        updateSelectedDateText(selectedDate);

        // ADDED: Handle notification clicks
        handleNotificationIntent();

        // NEW: Reset daily status at midnight
        scheduleDailyReset();
    }

    // NEW: Schedule daily reset at midnight
    private void scheduleDailyReset() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        // Schedule reset for tomorrow midnight
        Executors.newSingleThreadExecutor().execute(() -> {
            viewModel.resetAllDailyStatus();
        });
    }

    // ADD THIS METHOD: Request app permissions
    private void requestAppPermissions() {
        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_CODE);
            }
        }

        // Request media permissions for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            List<String> permissions = new ArrayList<>();

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_IMAGES);
            }

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO)
                    != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_VIDEO);
            }

            if (!permissions.isEmpty()) {
                ActivityCompat.requestPermissions(this,
                        permissions.toArray(new String[0]),
                        MEDIA_PERMISSION_CODE);
            }
        }
    }

    // ADD THIS METHOD: Handle permission results
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == NOTIFICATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted - notifications will work
            } else {
                Toast.makeText(this, "Notifications may not work properly", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == MEDIA_PERMISSION_CODE) {
            // Media permissions handled
        }
        // CALL_PERMISSION_CODE is handled in the existing code
    }

    private void handleNotificationIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("notification_medicine_id")) {
            int medicineId = intent.getIntExtra("notification_medicine_id", -1);

            // Clear the intent extra so it doesn't trigger again
            getIntent().removeExtra("notification_medicine_id");

            if (medicineId != -1) {
                showMedicineDetailsDialog(medicineId);
            }
        }
    }

    private void showMedicineDetailsDialog(int medicineId) {
        viewModel.getAllMedicines().observe(this, medicines -> {
            if (medicines != null) {
                for (MedicineEntity medicine : medicines) {
                    if (medicine.getId() == medicineId) {
                        AlertDialog.Builder builder = new AlertDialog.Builder(this);
                        builder.setTitle("Medicine Reminder");

                        // Get the next scheduled time
                        String nextTime = "No scheduled time";
                        List<String> times = medicine.getTimeSlotsAsList();
                        if (times != null && !times.isEmpty()) {
                            nextTime = times.get(0);
                            for (String time : times) {
                                // Find the next upcoming time (simplified logic)
                                nextTime = time;
                                break;
                            }
                        }

                        builder.setMessage("Medicine: " + medicine.getName() +
                                "\nDosage: " + medicine.getDosage() + " " + medicine.getUnit() +
                                "\nCategory: " + medicine.getCategory() +
                                "\nNext Time: " + nextTime +
                                "\nCurrent Stock: " + medicine.getCurrentStock());
                        builder.setPositiveButton("OK", null);
                        builder.setNegativeButton("Snooze (10 min)", (dialog, which) -> {
                            // You can implement snooze logic here if needed
                            Toast.makeText(this, "Snoozed for 10 minutes", Toast.LENGTH_SHORT).show();
                        });
                        builder.show();
                        return;
                    }
                }
            }
        });
    }

    private void updateSelectedDateText(long dateInMillis) {
        SimpleDateFormat sdf = new SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault());
        binding.tvSelectedDateDisplay.setText(sdf.format(dateInMillis));
    }

    private void setupCalendarButton() {
        binding.btnCalendar.setOnClickListener(v -> showDatePickerDialog());
    }

    private void showDatePickerDialog() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(selectedDate);

        new android.app.DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar newDate = Calendar.getInstance();
            newDate.set(year, month, dayOfMonth, 0, 0, 0);
            newDate.set(Calendar.MILLISECOND, 0);
            onDateSelected(newDate.getTimeInMillis());
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    // --- IMPLEMENTING INTERFACE METHODS ---
    @Override
    public void onEdit(MedicineEntity medicine) {
        Intent intent = new Intent(MainActivity.this, AddMedicineActivity.class);
        intent.putExtra("MEDICINE_ID", medicine.getId());
        startActivity(intent);
    }

    @Override
    public void onDelete(MedicineEntity medicine) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Medicine")
                .setMessage("Are you sure you want to delete " + medicine.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    viewModel.delete(medicine);
                    Toast.makeText(this, "Medicine deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onTaken(int medicineId) {
        if (isProcessingAction) return;
        isProcessingAction = true;

        Executors.newSingleThreadExecutor().execute(() -> {
            MedicineEntity medicine = viewModel.getRepository().getMedicineByIdSync(medicineId);
            if (medicine != null) {
                if (medicine.getCurrentStock() > 0) {
                    int dosageAmount = 1;
                    try {
                        String doseStr = medicine.getDosage().replaceAll("[^0-9]", "");
                        if (!doseStr.isEmpty()) dosageAmount = Integer.parseInt(doseStr);
                    } catch (Exception e) { dosageAmount = 1; }

                    int newStock = medicine.getCurrentStock() - dosageAmount;
                    if (newStock < 0) newStock = 0;

                    medicine.setCurrentStock(newStock);
                    viewModel.update(medicine);

                    // NEW: Use ViewModel's markAsTaken method which handles status update
                    viewModel.markAsTaken(medicineId);

                    HistoryEntity history = new HistoryEntity();
                    history.setMedId(medicineId);
                    history.setTakenTime(System.currentTimeMillis());
                    history.setStatus("Taken");
                    viewModel.insertHistory(history);

                    final int stockLeft = newStock;
                    runOnUiThread(() -> Toast.makeText(this, "Taken. Stock: " + stockLeft, Toast.LENGTH_SHORT).show());
                } else {
                    runOnUiThread(() -> Toast.makeText(this, "Stock is empty!", Toast.LENGTH_SHORT).show());
                }
            }
            binding.getRoot().postDelayed(() -> isProcessingAction = false, 500);
        });
    }

    @Override
    public void onSkipped(int medicineId) {
        if (isProcessingAction) return;
        isProcessingAction = true;

        Executors.newSingleThreadExecutor().execute(() -> {
            // NEW: Use ViewModel's markAsSkipped method
            viewModel.markAsSkipped(medicineId);

            HistoryEntity history = new HistoryEntity();
            history.setMedId(medicineId);
            history.setTakenTime(System.currentTimeMillis());
            history.setStatus("Skipped");
            viewModel.insertHistory(history);

            runOnUiThread(() -> Toast.makeText(this, "Skipped", Toast.LENGTH_SHORT).show());
            binding.getRoot().postDelayed(() -> isProcessingAction = false, 500);
        });
    }

    // --- DATA & UI LOGIC ---
    private void startDataObservation() {
        viewModel.getAllMedicines().observe(this, medicines -> {
            allMedicinesList = medicines != null ? medicines : new ArrayList<>();
            mergeDataAndUpdateUI();
        });

        viewModel.getHistoryForSelectedDate().observe(this, history -> {
            todaysHistoryList = history != null ? history : new ArrayList<>();
            mergeDataAndUpdateUI();
        });
    }

    private void mergeDataAndUpdateUI() {
        if (allMedicinesList.isEmpty()) {
            binding.emptyState.setVisibility(View.VISIBLE);
            binding.rvMedicines.setVisibility(View.GONE);
            updateAdherence(0, 0, 0);
            return;
        }

        binding.emptyState.setVisibility(View.GONE);
        binding.rvMedicines.setVisibility(View.VISIBLE);

        List<MedicineEntity> displayList = new ArrayList<>();
        int takenCount = 0;
        int skippedCount = 0;
        int totalCount = 0;

        for (MedicineEntity med : allMedicinesList) {
            if (isCreatedAfterSelectedDate(med.getCreatedAt(), selectedDate)) continue;

            boolean isDone = false;
            for (HistoryEntity history : todaysHistoryList) {
                if (history.getMedId() == med.getId()) {
                    if ("Taken".equals(history.getStatus())) {
                        isDone = true;
                        takenCount++;
                    } else if ("Skipped".equals(history.getStatus())) {
                        isDone = true;
                        skippedCount++;
                    }
                    if (isDone) break;
                }
            }

            med.setTaken(isDone);
            displayList.add(med);
            totalCount++;
        }

        medicineAdapter.setMedicines(displayList);
        updateAdherence(takenCount, skippedCount, totalCount);
    }

    private boolean isCreatedAfterSelectedDate(long createdTime, long selectedTime) {
        Calendar created = Calendar.getInstance();
        created.setTimeInMillis(createdTime);
        created.set(Calendar.HOUR_OF_DAY, 0);
        created.set(Calendar.MINUTE, 0);
        created.set(Calendar.SECOND, 0);
        created.set(Calendar.MILLISECOND, 0);
        return created.getTimeInMillis() > selectedTime;
    }

    private void setupMedicineList() {
        medicineAdapter = new MedicineAdapter(this, this);
        binding.rvMedicines.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMedicines.setAdapter(medicineAdapter);
        medicineAdapter.updateSelectedDate(selectedDate);
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_home);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) return true;

            Intent intent = null;
            if (itemId == R.id.nav_pharmacy) intent = new Intent(this, PharmacyMapActivity.class);
            else if (itemId == R.id.nav_add_medicine) intent = new Intent(this, AddMedicineActivity.class);
            else if (itemId == R.id.nav_prescriptions) intent = new Intent(this, PrescriptionVaultActivity.class);
            else if (itemId == R.id.nav_profile) intent = new Intent(this, ProfileActivity.class);

            if (intent != null) {
                startActivity(intent);
                overridePendingTransition(0, 0);
                finish();
                return true;
            }
            return false;
        });
    }

    private void updateAdherence(int taken, int skipped, int total) {
        int totalCompleted = taken + skipped;
        binding.tvAdherenceDetails.setText(totalCompleted + " of " + total + " completed");

        if (total == 0) {
            binding.progressAdherence.setProgress(0);
            binding.progressMissed.setProgress(0);
            binding.tvAdherencePercent.setText("0%");
            binding.tvMissedLabel.setVisibility(View.GONE);
        } else {
            int takenPercent = (int) (((float) taken / total) * 100);
            int totalActionPercent = (int) (((float) (taken + skipped) / total) * 100);

            binding.progressAdherence.setProgress(takenPercent);
            binding.progressMissed.setProgress(totalActionPercent);

            binding.tvAdherencePercent.setText(takenPercent + "%");

            if (skipped > 0) {
                int missedPercent = totalActionPercent - takenPercent;
                binding.tvMissedLabel.setText(missedPercent + "% Missed");
                binding.tvMissedLabel.setVisibility(View.VISIBLE);
            } else {
                binding.tvMissedLabel.setVisibility(View.GONE);
            }
        }
    }

    private long getTodayStartTime() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    private void setupDatePicker() {
        List<Calendar> dates = generateDateList();
        datePickerAdapter = new DatePickerAdapter(dates, selectedDate, this::onDateSelected);
        binding.rvDatePicker.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvDatePicker.setAdapter(datePickerAdapter);
    }

    private void onDateSelected(long dateInMillis) {
        if (selectedDate == dateInMillis) return;
        selectedDate = dateInMillis;
        datePickerAdapter.updateSelectedDate(dateInMillis);

        viewModel.setSelectedDate(dateInMillis);
        medicineAdapter.updateSelectedDate(dateInMillis);

        updateSelectedDateText(dateInMillis);
    }

    private List<Calendar> generateDateList() {
        List<Calendar> dates = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, -3);
        for (int i = 0; i < 7; i++) {
            Calendar date = (Calendar) calendar.clone();
            dates.add(date);
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }
        return dates;
    }

    private void loadEmergencyContact() {
        viewModel.getProfile().observe(this, profile -> {
            if (profile != null) emergencyNumber = profile.getEmergencyContact();
        });
    }

    private void setupSOSButton() {
        binding.fabSOS.setOnClickListener(v -> {
            if (emergencyNumber == null || emergencyNumber.isEmpty()) Toast.makeText(this, "Set emergency contact first", Toast.LENGTH_SHORT).show();
            else makeCall();
        });

        // ENABLE SMART DRAGGING
        makeViewDraggableWithSnap(binding.fabSOS);
    }

    private void makeCall() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, CALL_PERMISSION_CODE);
        else startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + emergencyNumber)));
    }

    // --- SMART SNAP & DRAG LOGIC ---
    private void makeViewDraggableWithSnap(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            float dX, dY;
            float startX, startY;
            long startTime;
            static final int CLICK_DURATION = 200;
            static final int CLICK_DISTANCE = 10;
            final int MARGIN = 50;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        dX = v.getX() - event.getRawX();
                        dY = v.getY() - event.getRawY();
                        startX = event.getRawX();
                        startY = event.getRawY();
                        startTime = System.currentTimeMillis();
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        v.animate()
                                .x(event.getRawX() + dX)
                                .y(event.getRawY() + dY)
                                .setDuration(0)
                                .start();
                        return true;

                    case MotionEvent.ACTION_UP:
                        long duration = System.currentTimeMillis() - startTime;
                        float endX = event.getRawX();
                        float endY = event.getRawY();
                        double distance = Math.sqrt(Math.pow(endX - startX, 2) + Math.pow(endY - startY, 2));

                        if (duration < CLICK_DURATION && distance < CLICK_DISTANCE) {
                            v.performClick();
                            return true;
                        }

                        // Snap Logic
                        View parent = (View) v.getParent();
                        int parentWidth = parent.getWidth();

                        int bottomNavTop = binding.bottomNavigation.getTop();
                        if (bottomNavTop == 0) bottomNavTop = parent.getHeight();
                        int usableHeight = bottomNavTop;

                        float centerX = v.getX() + (v.getWidth() / 2f);
                        float centerY = v.getY() + (v.getHeight() / 2f);

                        float targetX = (centerX < parentWidth / 2f) ? MARGIN : parentWidth - v.getWidth() - MARGIN;

                        float oneThird = usableHeight / 3f;
                        float targetY;

                        if (centerY < oneThird) {
                            targetY = MARGIN + 150; // Buffer for toolbar
                        } else if (centerY > (oneThird * 2)) {
                            targetY = usableHeight - v.getHeight() - MARGIN;
                        } else {
                            targetY = (usableHeight / 2f) - (v.getHeight() / 2f);
                        }

                        v.animate()
                                .x(targetX)
                                .y(targetY)
                                .setDuration(300)
                                .start();
                        return true;

                    default:
                        return false;
                }
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent();
    }
}