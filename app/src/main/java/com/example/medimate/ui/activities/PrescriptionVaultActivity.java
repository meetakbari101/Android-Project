package com.example.medimate.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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

        // --- UPDATED TOOLBAR SETUP ---
        setSupportActionBar(binding.toolbarLayout.customToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);
        }

        // Only setting the title now. No back button code.
        binding.toolbarLayout.tvPageTitle.setText("Prescription Vault");
        // -----------------------------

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

    private void setupRecyclerView() {
        adapter = new PrescriptionAdapter(prescriptionFiles, this, this::showDeleteDialog);
        binding.rvPrescriptions.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvPrescriptions.setAdapter(adapter);
    }

    private void showDeleteDialog(File file) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Prescription")
                .setMessage("Are you sure you want to delete this photo?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (file.exists() && file.delete()) {
                        Toast.makeText(this, "Deleted successfully", Toast.LENGTH_SHORT).show();
                        loadPrescriptions();
                    } else {
                        Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setupSOSButton() {
        binding.fabSOS.setOnClickListener(v -> {
            if (emergencyNumber == null || emergencyNumber.isEmpty()) {
                Toast.makeText(this, "Set emergency contact first", Toast.LENGTH_SHORT).show();
            } else {
                makeCall();
            }
        });

        // ENABLE DRAGGING WITH SNAP
        makeViewDraggableWithSnap(binding.fabSOS);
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
            if (itemId == R.id.nav_prescriptions) return true;

            Intent intent = null;
            if (itemId == R.id.nav_home) intent = new Intent(this, MainActivity.class);
            else if (itemId == R.id.nav_pharmacy) intent = new Intent(this, PharmacyMapActivity.class);
            else if (itemId == R.id.nav_add_medicine) intent = new Intent(this, AddMedicineActivity.class);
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
        binding.emptyState.setVisibility(prescriptionFiles.isEmpty() ? View.VISIBLE : View.GONE);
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

                    default:
                        return false;
                }
            }
        });
    }
}