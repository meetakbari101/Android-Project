package com.example.medimate.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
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
import com.example.medimate.data.entities.ProfileEntity;
import com.example.medimate.databinding.ActivityProfileBinding;
import com.example.medimate.viewmodel.MedicineViewModel;

public class ProfileActivity extends AppCompatActivity {

    private static final int CALL_PERMISSION_CODE = 123;
    private ActivityProfileBinding binding;
    private MedicineViewModel viewModel;
    private ProfileEntity currentProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // --- FIXED TOOLBAR SETUP ---
        // Changed binding.toolbar to binding.toolbarLayout.customToolbar
        setSupportActionBar(binding.toolbarLayout.customToolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false); // Hide default title
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);  // Hide back button
        }

        // Set Custom Title
        binding.toolbarLayout.tvPageTitle.setText("Profile");
        // ---------------------------

        viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);

        setupBloodGroupSpinner();
        setupSaveButton();
        setupSOSButton();
        setupBottomNavigation();
        loadProfile();
    }

    private void setupBloodGroupSpinner() {
        String[] bloodGroups = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, bloodGroups);
        binding.spinnerBloodGroup.setAdapter(adapter);
    }

    private void setupSaveButton() {
        binding.btnSaveProfile.setOnClickListener(v -> saveProfile());
    }

    private void setupSOSButton() {
        binding.fabSOS.setOnClickListener(v -> {
            if (currentProfile == null || currentProfile.getEmergencyContact() == null || currentProfile.getEmergencyContact().isEmpty()) {
                Toast.makeText(this, "Save emergency contact first", Toast.LENGTH_SHORT).show();
            } else {
                makeCall(currentProfile.getEmergencyContact());
            }
        });

        // ENABLE DRAGGING WITH SNAP
        makeViewDraggableWithSnap(binding.fabSOS);
    }

    private void makeCall(String number) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, CALL_PERMISSION_CODE);
        } else {
            Intent intent = new Intent(Intent.ACTION_CALL);
            intent.setData(Uri.parse("tel:" + number));
            startActivity(intent);
        }
    }

    // --- SMOOTH NAVIGATION ---
    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_profile);

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_profile) return true;

            Intent intent = null;
            if (itemId == R.id.nav_home) intent = new Intent(this, MainActivity.class);
            else if (itemId == R.id.nav_pharmacy) intent = new Intent(this, PharmacyMapActivity.class);
            else if (itemId == R.id.nav_add_medicine) intent = new Intent(this, AddMedicineActivity.class);
            else if (itemId == R.id.nav_prescriptions) intent = new Intent(this, PrescriptionVaultActivity.class);

            if (intent != null) {
                startActivity(intent);
                overridePendingTransition(0, 0);
                finish();
                return true;
            }
            return false;
        });
    }

    private void loadProfile() {
        viewModel.getProfile().observe(this, profile -> {
            if (profile != null) {
                currentProfile = profile;
                binding.etUserName.setText(profile.getUserName());
                binding.spinnerBloodGroup.setText(profile.getBloodGroup(), false);
                binding.etAllergies.setText(profile.getAllergies());
                binding.etEmergencyContact.setText(profile.getEmergencyContact());
                binding.etEmergencyContactName.setText(profile.getEmergencyContactName());
                binding.etAge.setText(String.valueOf(profile.getAge()));
                binding.etEmail.setText(profile.getEmail());
            }
        });
    }

    private void saveProfile() {
        String userName = binding.etUserName.getText().toString().trim();
        String bloodGroup = binding.spinnerBloodGroup.getText().toString();
        String allergies = binding.etAllergies.getText().toString().trim();
        String emergencyContact = binding.etEmergencyContact.getText().toString().trim();
        String emergencyContactName = binding.etEmergencyContactName.getText().toString().trim();
        String ageStr = binding.etAge.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();

        if (userName.isEmpty()) {
            binding.etUserName.setError("Required");
            return;
        }

        int age = 0;
        if (!ageStr.isEmpty()) {
            try {
                age = Integer.parseInt(ageStr);
            } catch (NumberFormatException e) {
                binding.etAge.setError("Invalid age");
                return;
            }
        }

        if (currentProfile == null) {
            currentProfile = new ProfileEntity();
        }

        currentProfile.setUserName(userName);
        currentProfile.setBloodGroup(bloodGroup);
        currentProfile.setAllergies(allergies);
        currentProfile.setEmergencyContact(emergencyContact);
        currentProfile.setEmergencyContactName(emergencyContactName);
        currentProfile.setAge(age);
        currentProfile.setEmail(email);

        if (currentProfile.getId() == 0) {
            viewModel.insertProfile(currentProfile);
        } else {
            viewModel.updateProfile(currentProfile);
        }

        Toast.makeText(this, "Profile saved", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CALL_PERMISSION_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (currentProfile != null) makeCall(currentProfile.getEmergencyContact());
        }
    }

    // --- SMART SNAP DRAGGABLE LOGIC ---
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
                        float targetX = (centerX < parentWidth / 2f) ? MARGIN : parentWidth - v.getWidth() - MARGIN;
                        float oneThird = usableHeight / 3f;
                        float targetY;

                        if (centerY < oneThird) {
                            targetY = MARGIN + 150;
                        } else if (centerY > (oneThird * 2)) {
                            targetY = usableHeight - v.getHeight() - MARGIN;
                        } else {
                            targetY = (usableHeight / 2f) - (v.getHeight() / 2f);
                        }

                        v.animate().x(targetX).y(targetY).setDuration(300).start();
                        return true;

                    default: return false;
                }
            }
        });
    }
}