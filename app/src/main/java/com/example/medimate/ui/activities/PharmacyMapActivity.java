package com.example.medimate.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.model.PlaceLikelihood;
import com.google.android.libraries.places.api.net.FindCurrentPlaceRequest;
import com.google.android.libraries.places.api.net.PlacesClient;
import com.example.medimate.R;
import com.example.medimate.databinding.ActivityPharmacyMapBinding;
import com.example.medimate.viewmodel.MedicineViewModel;
import java.util.Arrays;
import java.util.List;

public class PharmacyMapActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int PERMISSION_LOCATION = 1002;
    private static final int CALL_PERMISSION_CODE = 123;
    private ActivityPharmacyMapBinding binding;
    private GoogleMap googleMap;
    private FusedLocationProviderClient fusedLocationClient;
    private PlacesClient placesClient;
    private LatLng currentLocation;
    private String emergencyNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPharmacyMapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Nearby Pharmacies");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Safe Initialization of Places
        initPlaces();

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        setupBottomNavigation();
        setupSOSButton();

        MedicineViewModel viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);
        viewModel.getProfile().observe(this, profile -> {
            if (profile != null) emergencyNumber = profile.getEmergencyContact();
        });
    }

    private void initPlaces() {
        if (!Places.isInitialized()) {
            String apiKey = getString(R.string.google_maps_key);
            if (apiKey.isEmpty() || apiKey.equals("YOUR_KEY_HERE")) {
                Toast.makeText(this, "API Key Missing or Invalid", Toast.LENGTH_LONG).show();
                return;
            }
            Places.initialize(getApplicationContext(), apiKey);
        }
        placesClient = Places.createClient(this);
    }

    private void setupSOSButton() {
        binding.fabSOS.setOnClickListener(v -> {
            if (emergencyNumber == null || emergencyNumber.isEmpty()) {
                Toast.makeText(this, "Set emergency contact first", Toast.LENGTH_SHORT).show();
            } else {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, CALL_PERMISSION_CODE);
                } else {
                    startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + emergencyNumber)));
                }
            }
        });
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_pharmacy);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) startActivity(new Intent(this, MainActivity.class));
            else if (itemId == R.id.nav_add_medicine) startActivity(new Intent(this, AddMedicineActivity.class));
            else if (itemId == R.id.nav_prescriptions) startActivity(new Intent(this, PrescriptionVaultActivity.class));
            else if (itemId == R.id.nav_profile) startActivity(new Intent(this, ProfileActivity.class));
            return true;
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableMyLocation();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, PERMISSION_LOCATION);
        }
    }

    private void enableMyLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            googleMap.setMyLocationEnabled(true);
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    currentLocation = new LatLng(location.getLatitude(), location.getLongitude());
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 15));
                    searchNearbyPharmacies();
                } else {
                    // Fallback: Request a fresh location update if last location is null
                    requestFreshLocation();
                }
            });
        }
    }

    private void requestFreshLocation() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                .setMaxUpdates(1)
                .build();

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult locationResult) {
                    Location location = locationResult.getLastLocation();
                    if (location != null) {
                        currentLocation = new LatLng(location.getLatitude(), location.getLongitude());
                        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 15));
                        searchNearbyPharmacies();
                    } else {
                        Toast.makeText(PharmacyMapActivity.this, "Location signal weak. Try moving near a window.", Toast.LENGTH_LONG).show();
                    }
                }
            }, Looper.getMainLooper());
        }
    }

    private void searchNearbyPharmacies() {
        if (currentLocation == null || placesClient == null) return;

        binding.tvSearching.setVisibility(View.VISIBLE);

        List<Place.Field> fields = Arrays.asList(Place.Field.NAME, Place.Field.LAT_LNG, Place.Field.ADDRESS, Place.Field.TYPES);
        FindCurrentPlaceRequest request = FindCurrentPlaceRequest.builder(fields).build();

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;

        placesClient.findCurrentPlace(request).addOnSuccessListener(response -> {
            if (isFinishing()) return;
            binding.tvSearching.setVisibility(View.GONE);
            googleMap.clear();

            for (PlaceLikelihood pl : response.getPlaceLikelihoods()) {
                Place place = pl.getPlace();
                if (place.getTypes() != null && (place.getTypes().contains(Place.Type.PHARMACY) || place.getTypes().contains(Place.Type.DRUGSTORE))) {
                    googleMap.addMarker(new MarkerOptions()
                            .position(place.getLatLng())
                            .title(place.getName())
                            .snippet(place.getAddress())
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));
                }
            }
        }).addOnFailureListener(e -> {
            binding.tvSearching.setVisibility(View.GONE);
            Toast.makeText(this, "API Error: Ensure Places API is enabled in Cloud Console.", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}