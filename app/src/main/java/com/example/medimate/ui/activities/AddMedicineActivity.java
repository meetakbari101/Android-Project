package com.example.medimate.ui.activities;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.example.medimate.R;
import com.example.medimate.data.entities.MedicineEntity;
import com.example.medimate.databinding.ActivityAddMedicineBinding;
import com.example.medimate.receivers.AlarmScheduler;
import com.example.medimate.viewmodel.MedicineViewModel;
import com.google.android.material.chip.Chip;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddMedicineActivity extends AppCompatActivity {

    private static final int CALL_PERMISSION_CODE = 123;
    private ActivityAddMedicineBinding binding;
    private MedicineViewModel viewModel;
    private final List<String> selectedTimes = new ArrayList<>();
    private String emergencyNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddMedicineBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Add Medicine");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);

        setupSpinners();
        setupTimeSelection();
        setupSaveButton();
        setupBottomNavigation();
        setupSOSButton();
        loadEmergencyContact();
    }

    private void setupSpinners() {
        // Updated unit list to include your specific unit types
        String[] units = {"tablet", "capsule", "ml", "drops", "mg", "mcg", "g", "unit"};
        ArrayAdapter<String> unitAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, units);
        binding.spinnerUnit.setAdapter(unitAdapter);

        // Category list
        String[] categories = {"Tablet", "Capsule", "Syrup", "Injection", "Drops"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories);
        binding.spinnerCategory.setAdapter(categoryAdapter);

        // Listener to trigger auto-selection when a category is picked
        binding.spinnerCategory.setOnItemClickListener((parent, view, position, id) -> {
            String selectedCategory = (String) parent.getItemAtPosition(position);
            autoSelectUnit(selectedCategory);
        });
    }

    /**
     * Logic to automatically select the unit based on the chosen category.
     */
    private void autoSelectUnit(String category) {
        if (category == null) return;

        String suggestedUnit = "";

        switch (category) {
            case "Tablet":
                suggestedUnit = "tablet";
                break;

            case "Capsule":
                suggestedUnit = "capsule";
                break;

            case "Syrup":
            case "Injection":
                suggestedUnit = "ml";
                break;

            case "Drops":
                suggestedUnit = "drops";
                break;
        }

        // Apply the suggested unit to the unit spinner
        // 'false' ensures the dropdown filter isn't triggered immediately
        binding.spinnerUnit.setText(suggestedUnit, false);
    }

    private void loadEmergencyContact() {
        viewModel.getProfile().observe(this, profile -> {
            if (profile != null) emergencyNumber = profile.getEmergencyContact();
        });
    }

    private void setupSOSButton() {
        binding.fabSOS.setOnClickListener(v -> {
            if (emergencyNumber == null || emergencyNumber.isEmpty()) {
                Toast.makeText(this, "Set emergency contact in Profile first", Toast.LENGTH_SHORT).show();
            } else {
                makeCall();
            }
        });
    }

    private void makeCall() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, CALL_PERMISSION_CODE);
        } else {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + emergencyNumber)));
        }
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_add_medicine);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
            } else if (itemId == R.id.nav_pharmacy) {
                startActivity(new Intent(this, PharmacyMapActivity.class));
                finish();
            } else if (itemId == R.id.nav_prescriptions) {
                startActivity(new Intent(this, PrescriptionVaultActivity.class));
                finish();
            } else if (itemId == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
            }
            return true;
        });
    }

    private void setupTimeSelection() {
        binding.btnAddTime.setOnClickListener(v -> showTimePicker());
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            Calendar timeCal = Calendar.getInstance();
            timeCal.set(Calendar.HOUR_OF_DAY, hourOfDay);
            timeCal.set(Calendar.MINUTE, minute);
            String formattedTime = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(timeCal.getTime());
            if (!selectedTimes.contains(formattedTime)) {
                selectedTimes.add(formattedTime);
                addTimeChip(formattedTime);
            }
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

    private void setupSaveButton() {
        binding.btnSave.setOnClickListener(v -> saveMedicine());
    }

    private void saveMedicine() {
        String name = binding.etMedicineName.getText().toString().trim();
        String dosage = binding.etDosage.getText().toString().trim();
        String unit = binding.spinnerUnit.getText().toString();
        String category = binding.spinnerCategory.getText().toString();
        String stockStr = binding.etStock.getText().toString().trim();

        if (name.isEmpty() || dosage.isEmpty() || unit.isEmpty() || category.isEmpty() || selectedTimes.isEmpty() || stockStr.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        MedicineEntity medicine = new MedicineEntity();
        medicine.setName(name);
        medicine.setDosage(dosage);
        medicine.setUnit(unit);
        medicine.setCategory(category);
        medicine.setTimeSlotsFromList(selectedTimes);
        medicine.setCurrentStock(Integer.parseInt(stockStr));
        medicine.setLowStockThreshold(binding.etThreshold.getText().toString().isEmpty() ? 5 : Integer.parseInt(binding.etThreshold.getText().toString()));
        medicine.setNotes(binding.etNotes.getText().toString().trim());
        medicine.setFrequency("Daily");

        viewModel.insert(medicine, medicineId -> runOnUiThread(() -> {
            medicine.setId(medicineId);
            new AlarmScheduler(this).scheduleMedicineAlarms(medicine);
            Toast.makeText(this, "Medicine added", Toast.LENGTH_SHORT).show();
            finish();
        }));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}