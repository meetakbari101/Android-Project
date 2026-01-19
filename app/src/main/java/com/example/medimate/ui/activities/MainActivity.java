package com.example.medimate.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.medimate.R;
import com.example.medimate.data.entities.HistoryEntity;
import com.example.medimate.databinding.ActivityMainBinding;
import com.example.medimate.ui.adapters.DatePickerAdapter;
import com.example.medimate.ui.adapters.MedicineAdapter;
import com.example.medimate.viewmodel.MedicineViewModel;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int CALL_PERMISSION_CODE = 123;
    private ActivityMainBinding binding;
    private MedicineViewModel viewModel;
    private MedicineAdapter medicineAdapter;
    private DatePickerAdapter datePickerAdapter;
    private long selectedDate;
    private String emergencyNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);

        selectedDate = getTodayStartTime();

        setupDatePicker();
        setupMedicineList();

        // SOS Permanent Setup
        setupSOSButton();
        loadEmergencyContact();

        setupBottomNavigation();
        loadData();
    }

    private void loadEmergencyContact() {
        viewModel.getProfile().observe(this, profile -> {
            if (profile != null && profile.getEmergencyContact() != null) {
                emergencyNumber = profile.getEmergencyContact();
            }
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
            Intent intent = new Intent(Intent.ACTION_CALL);
            intent.setData(Uri.parse("tel:" + emergencyNumber));
            startActivity(intent);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CALL_PERMISSION_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            makeCall();
        }
    }

    private void setupDatePicker() {
        List<Calendar> dates = generateDateList();
        datePickerAdapter = new DatePickerAdapter(dates, selectedDate, this::onDateSelected);
        binding.rvDatePicker.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvDatePicker.setAdapter(datePickerAdapter);
    }

    private void setupMedicineList() {
        medicineAdapter = new MedicineAdapter(this, this::onMedicineTaken, this::onMedicineSkipped);
        binding.rvMedicines.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMedicines.setAdapter(medicineAdapter);
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) return true;
            else if (itemId == R.id.nav_pharmacy) startActivity(new Intent(this, PharmacyMapActivity.class));
            else if (itemId == R.id.nav_add_medicine) startActivity(new Intent(this, AddMedicineActivity.class));
            else if (itemId == R.id.nav_prescriptions) startActivity(new Intent(this, PrescriptionVaultActivity.class));
            else if (itemId == R.id.nav_profile) startActivity(new Intent(this, ProfileActivity.class));
            return true;
        });
    }

    private void loadData() {
        viewModel.getAllMedicines().observe(this, medicines -> {
            if (medicines != null && !medicines.isEmpty()) {
                medicineAdapter.setMedicines(medicines);
                binding.emptyState.setVisibility(View.GONE);
                binding.rvMedicines.setVisibility(View.VISIBLE);
            } else {
                binding.emptyState.setVisibility(View.VISIBLE);
                binding.rvMedicines.setVisibility(View.GONE);
            }
        });
    }

    private long getTodayStartTime() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    private void onDateSelected(long dateInMillis) {
        selectedDate = dateInMillis;
    }

    private void onMedicineTaken(int medicineId) {
        viewModel.decrementStock(medicineId);
        HistoryEntity history = new HistoryEntity();
        history.setMedId(medicineId);
        history.setTakenTime(System.currentTimeMillis());
        history.setStatus("Taken");
        viewModel.insertHistory(history);
    }

    private void onMedicineSkipped(int medicineId) {
        HistoryEntity history = new HistoryEntity();
        history.setMedId(medicineId);
        history.setTakenTime(System.currentTimeMillis());
        history.setStatus("Skipped");
        viewModel.insertHistory(history);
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

    @Override
    protected void onResume() {
        super.onResume();
        binding.bottomNavigation.setSelectedItemId(R.id.nav_home);
    }
}