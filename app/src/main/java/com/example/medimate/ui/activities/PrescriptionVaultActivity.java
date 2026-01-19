package com.example.medimate.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import com.example.medimate.R;
import com.example.medimate.databinding.ActivityPrescriptionVaultBinding;
import com.example.medimate.ui.adapters.PrescriptionAdapter;
import com.example.medimate.viewmodel.MedicineViewModel;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PrescriptionVaultActivity extends AppCompatActivity {

    private static final int PERMISSION_CAMERA = 1003;
    private static final int CALL_PERMISSION_CODE = 123;
    private ActivityPrescriptionVaultBinding binding;
    private PrescriptionAdapter adapter;
    private List<File> prescriptionFiles = new ArrayList<>();
    private File currentPhotoFile;
    private String emergencyNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPrescriptionVaultBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Prescription Vault");
        }

        setupRecyclerView();
        setupFAB();
        setupBottomNavigation();
        setupSOSButton();
        loadPrescriptions();

        MedicineViewModel viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);
        viewModel.getProfile().observe(this, profile -> {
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
    }

    private void makeCall() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, CALL_PERMISSION_CODE);
        } else {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + emergencyNumber)));
        }
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_prescriptions);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) startActivity(new Intent(this, MainActivity.class));
            else if (itemId == R.id.nav_pharmacy) startActivity(new Intent(this, PharmacyMapActivity.class));
            else if (itemId == R.id.nav_add_medicine) startActivity(new Intent(this, AddMedicineActivity.class));
            else if (itemId == R.id.nav_profile) startActivity(new Intent(this, ProfileActivity.class));
            return true;
        });
    }

    private void setupRecyclerView() {
        adapter = new PrescriptionAdapter(prescriptionFiles, this);
        binding.rvPrescriptions.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvPrescriptions.setAdapter(adapter);
    }

    private void setupFAB() {
        binding.fabAddPrescription.setOnClickListener(v -> showImageSourceDialog());
    }

    private void showImageSourceDialog() {
        String[] options = {"Take Photo", "Choose from Gallery"};
        new AlertDialog.Builder(this)
                .setTitle("Add Prescription")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) checkCameraPermissionAndTakePhoto();
                    else openGallery();
                }).show();
    }

    private void checkCameraPermissionAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, PERMISSION_CAMERA);
        } else {
            openCamera();
        }
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        currentPhotoFile = createImageFile();

        if (currentPhotoFile != null) {
            Uri photoURI = FileProvider.getUriForFile(this,
                    getApplicationContext().getPackageName() + ".fileprovider",
                    currentPhotoFile);

            // FIX: Explicitly grant write permission to the Camera app
            takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
            cameraLauncher.launch(takePictureIntent);
        }
    }

    private File createImageFile() {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File storageDir = new File(getFilesDir(), "prescriptions");
        if (!storageDir.exists()) storageDir.mkdirs();
        return new File(storageDir, "PRESCRIPTION_" + timeStamp + ".jpg");
    }

    private void loadPrescriptions() {
        prescriptionFiles.clear();
        File storageDir = new File(getFilesDir(), "prescriptions");
        if (storageDir.exists()) {
            File[] files = storageDir.listFiles();
            if (files != null) {
                for (File f : files) if (f.isFile()) prescriptionFiles.add(f);
            }
        }
        adapter.notifyDataSetChanged();
        binding.emptyState.setVisibility(prescriptionFiles.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) loadPrescriptions();
            });

    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    copyImageToInternalStorage(result.getData().getData());
                }
            });

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void copyImageToInternalStorage(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(createImageFile())) {
            byte[] buf = new byte[1024];
            int len;
            while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
            loadPrescriptions();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to save image", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}