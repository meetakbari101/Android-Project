    package com.example.medimate.ui.activities;

    import android.Manifest;
    import android.app.TimePickerDialog;
    import android.content.Intent;
    import android.content.pm.PackageManager;
    import android.net.Uri;
    import android.os.Build;
    import android.os.Bundle;
    import android.util.Log;
    import android.view.MotionEvent;
    import android.view.View;
    import android.widget.ArrayAdapter;
    import android.widget.Toast;
    import androidx.annotation.NonNull;
    import androidx.appcompat.app.AppCompatActivity;
    import androidx.core.app.ActivityCompat;
    import androidx.core.content.ContextCompat;
    import androidx.lifecycle.ViewModelProvider;

    import com.example.medimate.R;
    import com.example.medimate.data.entities.MedicineEntity;
    import com.example.medimate.data.entities.ProfileEntity;
    import com.example.medimate.databinding.ActivityAddMedicineBinding;
    import com.example.medimate.receivers.AlarmScheduler;
    import com.example.medimate.viewmodel.MedicineViewModel;
    import com.google.android.material.chip.Chip;

    import java.text.SimpleDateFormat;
    import java.util.ArrayList;
    import java.util.Calendar;
    import java.util.List;
    import java.util.Locale;
    import java.util.concurrent.Executors;

    public class AddMedicineActivity extends AppCompatActivity {

        private static final int CALL_PERMISSION_CODE = 123;
        private static final int NOTIFICATION_PERMISSION_CODE = 101;
        private ActivityAddMedicineBinding binding;
        private MedicineViewModel viewModel;
        private final List<String> selectedTimes = new ArrayList<>();
        private String emergencyNumber = "";
        private int medicineIdToEdit = -1;
        private MedicineEntity existingMedicine = null;
        private boolean isSaving = false; // Add flag to prevent multiple saves

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            binding = ActivityAddMedicineBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());

            // --- TOOLBAR SETUP (NO BACK BUTTON) ---
            setSupportActionBar(binding.toolbarLayout.customToolbar);

            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayShowTitleEnabled(false); // Hide default android title
                getSupportActionBar().setDisplayHomeAsUpEnabled(false);  // REMOVED BACK BUTTON
                getSupportActionBar().setDisplayShowHomeEnabled(false);
            }

            // Set the initial title on our Custom TextView
            binding.toolbarLayout.tvPageTitle.setText("Add Medicine");
            // ---------------------------

            viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);

            // Request notification permission for Android 13+
            requestNotificationPermission();

            setupSpinners();
            setupTimeSelection();
            setupSaveButton();
            setupBottomNavigation();
            setupSOSButton();
            loadEmergencyContact();
            checkForEditIntent();
            // Don't setup observers here - we'll handle completion differently
        }

        private void requestNotificationPermission() {
            // Request notification permission for Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.POST_NOTIFICATIONS},
                            NOTIFICATION_PERMISSION_CODE);
                }
            }
        }

        @Override
        public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
            if (requestCode == NOTIFICATION_PERMISSION_CODE) {
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d("AddMedicineActivity", "Notification permission granted");
                } else {
                    Log.d("AddMedicineActivity", "Notification permission denied");
                    Toast.makeText(this, "Notifications may not work properly", Toast.LENGTH_SHORT).show();
                }
            } else if (requestCode == CALL_PERMISSION_CODE) {
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    makeCall();
                }
            }
        }

        private void setupSpinners() {
            String[] units = {"tablet", "capsule", "ml", "drops", "mg", "mcg", "g", "unit"};
            ArrayAdapter<String> unitAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, units);
            binding.spinnerUnit.setAdapter(unitAdapter);

            String[] categories = {"Tablet", "Capsule", "Syrup", "Injection", "Drops"};
            ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories);
            binding.spinnerCategory.setAdapter(categoryAdapter);

            binding.spinnerCategory.setOnItemClickListener((parent, view, position, id) -> {
                String selectedCategory = (String) parent.getItemAtPosition(position);
                autoSelectUnit(selectedCategory);
            });
        }

        private void autoSelectUnit(String category) {
            if (category == null) return;
            String suggestedUnit = "";
            String defaultThreshold = "5";
            switch (category) {
                case "Tablet": case "Capsule": suggestedUnit = category.toLowerCase(); defaultThreshold = "5"; break;
                case "Syrup": case "Injection": suggestedUnit = "ml"; defaultThreshold = "50"; break;
                case "Drops": suggestedUnit = "drops"; defaultThreshold = "10"; break;
            }
            binding.spinnerUnit.setText(suggestedUnit, false);
            if (binding.etThreshold.getText().toString().isEmpty() || binding.etThreshold.getText().toString().equals("5")) {
                binding.etThreshold.setText(defaultThreshold);
            }
        }

        private void checkForEditIntent() {
            if (getIntent().hasExtra("MEDICINE_ID")) {
                medicineIdToEdit = getIntent().getIntExtra("MEDICINE_ID", -1);
                if (medicineIdToEdit != -1) {
                    // Update the CUSTOM TextView title
                    binding.toolbarLayout.tvPageTitle.setText("Edit Medicine");

                    binding.btnSave.setText("Update Medicine");
                    viewModel.getAllMedicines().observe(this, medicines -> {
                        if (medicines != null) {
                            for (MedicineEntity med : medicines) {
                                if (med.getId() == medicineIdToEdit) {
                                    existingMedicine = med;
                                    populateFields(med);
                                    break;
                                }
                            }
                        }
                    });
                }
            }
        }

        private void populateFields(MedicineEntity medicine) {
            binding.etMedicineName.setText(medicine.getName());
            binding.etDosage.setText(medicine.getDosage());
            binding.spinnerCategory.setText(medicine.getCategory(), false);
            binding.spinnerUnit.setText(medicine.getUnit(), false);
            binding.etNotes.setText(medicine.getNotes());
            binding.etStock.setText(String.valueOf(medicine.getCurrentStock()));
            binding.etThreshold.setText(String.valueOf(medicine.getLowStockThreshold()));
            selectedTimes.clear();
            binding.chipGroupTimes.removeAllViews();
            List<String> times = medicine.getTimeSlotsAsList();
            if (times != null) {
                for (String time : times) {
                    selectedTimes.add(time);
                    addTimeChip(time);
                }
            }
        }

        private void setupSaveButton() {
            binding.btnSave.setOnClickListener(v -> {
                if (!isSaving) {
                    saveMedicine();
                }
            });
        }

        private void saveMedicine() {
            // Prevent multiple saves
            if (isSaving) {
                return;
            }

            isSaving = true;
            binding.btnSave.setEnabled(false);

            try {
                String name = binding.etMedicineName.getText().toString().trim();
                String dosage = binding.etDosage.getText().toString().trim();
                String unit = binding.spinnerUnit.getText().toString();
                String category = binding.spinnerCategory.getText().toString();
                String stockStr = binding.etStock.getText().toString().trim();
                String thresholdStr = binding.etThreshold.getText().toString().trim();

                if (name.isEmpty() || dosage.isEmpty() || unit.isEmpty() || category.isEmpty() || selectedTimes.isEmpty() || stockStr.isEmpty()) {
                    Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                    isSaving = false;
                    binding.btnSave.setEnabled(true);
                    return;
                }

                int stock;
                int threshold;
                try {
                    stock = Integer.parseInt(stockStr);
                    threshold = thresholdStr.isEmpty() ? 5 : Integer.parseInt(thresholdStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Invalid numbers", Toast.LENGTH_SHORT).show();
                    isSaving = false;
                    binding.btnSave.setEnabled(true);
                    return;
                }

                MedicineEntity medicine = (existingMedicine != null) ? existingMedicine : new MedicineEntity();
                medicine.setName(name);
                medicine.setDosage(dosage);
                medicine.setUnit(unit);
                medicine.setCategory(category);
                medicine.setTimeSlotsFromList(selectedTimes);
                medicine.setCurrentStock(stock);
                medicine.setLowStockThreshold(threshold);
                medicine.setNotes(binding.etNotes.getText().toString().trim());
                medicine.setFrequency("Daily");
                medicine.setCreatedAt(existingMedicine == null ? System.currentTimeMillis() : existingMedicine.getCreatedAt());

                Executors.newSingleThreadExecutor().execute(() -> {
                    try {
                        if (medicineIdToEdit != -1 && existingMedicine != null) {
                            // Update existing medicine
                            viewModel.update(medicine);
                            runOnUiThread(() -> {
                                try {
                                    Log.d("AddMedicineActivity", "Updating medicine: " + medicine.getName());
                                    Log.d("AddMedicineActivity", "Medicine ID: " + medicine.getId());
                                    Log.d("AddMedicineActivity", "Times: " + selectedTimes);

                                    // Cancel old alarms first
                                    AlarmScheduler scheduler = new AlarmScheduler(AddMedicineActivity.this);
                                    scheduler.cancelMedicineAlarms(medicine);

                                    // Schedule new alarms
                                    scheduler.scheduleMedicineAlarms(medicine);

                                    Log.d("AddMedicineActivity", "Alarms scheduled for medicine ID: " + medicine.getId());

                                    Toast.makeText(AddMedicineActivity.this, "Medicine Updated Successfully", Toast.LENGTH_SHORT).show();
                                } catch (Exception e) {
                                    e.printStackTrace();
                                    Log.e("AddMedicineActivity", "Error scheduling alarms: " + e.getMessage());
                                    Toast.makeText(AddMedicineActivity.this, "Medicine Updated - Alarm scheduling failed", Toast.LENGTH_SHORT).show();
                                }
                                // Navigate to MainActivity
                                navigateToMainActivity();
                            });
                        } else {
                            // Insert new medicine synchronously to get the ID
                            long newId = viewModel.insertAndGetId(medicine);
                            if (newId > 0) {
                                medicine.setId((int) newId);
                                runOnUiThread(() -> {
                                    try {
                                        Log.d("AddMedicineActivity", "Saving new medicine: " + medicine.getName());
                                        Log.d("AddMedicineActivity", "Medicine ID: " + medicine.getId());
                                        Log.d("AddMedicineActivity", "Times: " + selectedTimes);

                                        // Schedule alarms
                                        AlarmScheduler scheduler = new AlarmScheduler(AddMedicineActivity.this);
                                        scheduler.scheduleMedicineAlarms(medicine);

                                        Log.d("AddMedicineActivity", "Alarms scheduled for new medicine ID: " + medicine.getId());

                                        Toast.makeText(AddMedicineActivity.this, "Medicine Saved Successfully", Toast.LENGTH_SHORT).show();
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        Log.e("AddMedicineActivity", "Error scheduling alarms: " + e.getMessage());
                                        Toast.makeText(AddMedicineActivity.this, "Medicine Saved - Alarm scheduling failed", Toast.LENGTH_SHORT).show();
                                    }
                                    // Navigate to MainActivity
                                    navigateToMainActivity();
                                });
                            } else {
                                runOnUiThread(() -> {
                                    Toast.makeText(AddMedicineActivity.this, "Failed to save medicine", Toast.LENGTH_SHORT).show();
                                    isSaving = false;
                                    binding.btnSave.setEnabled(true);
                                });
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        runOnUiThread(() -> {
                            Toast.makeText(AddMedicineActivity.this, "Error saving medicine", Toast.LENGTH_SHORT).show();
                            isSaving = false;
                            binding.btnSave.setEnabled(true);
                        });
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                isSaving = false;
                binding.btnSave.setEnabled(true);
            }
        }

        private void navigateToMainActivity() {
            Intent intent = new Intent(AddMedicineActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            overridePendingTransition(0, 0);
            finish();
        }

        private void setupBottomNavigation() {
            binding.bottomNavigation.setSelectedItemId(R.id.nav_add_medicine);
            binding.bottomNavigation.setOnItemSelectedListener(item -> {
                int itemId = item.getItemId();
                if (itemId == R.id.nav_add_medicine) return true;
                Intent intent = null;
                if (itemId == R.id.nav_home) intent = new Intent(this, MainActivity.class);
                else if (itemId == R.id.nav_pharmacy) intent = new Intent(this, PharmacyMapActivity.class);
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

        private void setupTimeSelection() { binding.btnAddTime.setOnClickListener(v -> showTimePicker()); }

        private void showTimePicker() {
            Calendar calendar = Calendar.getInstance();
            new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                Calendar timeCal = Calendar.getInstance();
                timeCal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                timeCal.set(Calendar.MINUTE, minute);
                String formattedTime = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(timeCal.getTime());
                if (!selectedTimes.contains(formattedTime)) { selectedTimes.add(formattedTime); addTimeChip(formattedTime); }
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show();
        }

        private void addTimeChip(String time) {
            Chip chip = new Chip(this);
            chip.setText(time);
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                selectedTimes.remove(time);
                binding.chipGroupTimes.removeView(chip);
            });
            binding.chipGroupTimes.addView(chip);
        }

        private void loadEmergencyContact() {
            viewModel.getProfile().observe(this, (ProfileEntity profile) -> {
                if (profile != null) emergencyNumber = profile.getEmergencyContact();
            });
        }

        private void setupSOSButton() {
            binding.fabSOS.setOnClickListener(v -> {
                if (emergencyNumber == null || emergencyNumber.isEmpty()) {
                    Toast.makeText(this, "Set emergency contact first", Toast.LENGTH_SHORT).show();
                } else {
                    makeCall();
                }
            });

            makeViewDraggableWithSnap(binding.fabSOS);
        }

        private void makeCall() {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED)
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, CALL_PERMISSION_CODE);
            else startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + emergencyNumber)));
        }

        // Draggable Logic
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

                            View parent = (View) v.getParent();
                            int parentWidth = parent.getWidth();

                            int bottomNavTop = binding.bottomNavigation.getTop();
                            if (bottomNavTop == 0) bottomNavTop = parent.getHeight();
                            int usableHeight = bottomNavTop;

                            float centerX = v.getX() + (v.getWidth() / 2f);
                            float centerY = v.getY() + (v.getHeight() / 2f);

                            float targetX, targetY;

                            if (centerX < parentWidth / 2f) {
                                targetX = MARGIN;
                            } else {
                                targetX = parentWidth - v.getWidth() - MARGIN;
                            }

                            float oneThird = usableHeight / 3f;

                            if (centerY < oneThird) {
                                targetY = MARGIN + 150;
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
    }