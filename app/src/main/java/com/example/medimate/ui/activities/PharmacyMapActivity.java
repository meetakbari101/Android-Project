package com.example.medimate.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.ConsoleMessage;
import android.webkit.GeolocationPermissions;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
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
import com.example.medimate.R;
import com.example.medimate.databinding.ActivityPharmacyMapBinding;
import com.example.medimate.viewmodel.MedicineViewModel;

public class PharmacyMapActivity extends AppCompatActivity {

    private static final int PERMISSION_LOCATION = 1002;
    private static final int CALL_PERMISSION_CODE = 123;
    private ActivityPharmacyMapBinding binding;
    private FusedLocationProviderClient fusedLocationClient;
    private String emergencyNumber = "";
    private double currentLatitude = 0.0;
    private double currentLongitude = 0.0;
    private boolean locationAcquired = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPharmacyMapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // --- FIXED TOOLBAR SETUP ---
        setSupportActionBar(binding.toolbarLayout.customToolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);
        }

        binding.toolbarLayout.tvPageTitle.setText("Nearby Pharmacies");
        // ---------------------------

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        setupWebView();
        setupBottomNavigation();
        setupSOSButton();

        MedicineViewModel viewModel = new ViewModelProvider(this).get(MedicineViewModel.class);
        viewModel.getProfile().observe(this, profile -> {
            if (profile != null) emergencyNumber = profile.getEmergencyContact();
        });

        // Check location permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocation();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, PERMISSION_LOCATION);
        }
    }

    private void setupWebView() {
        WebSettings webSettings = binding.webView.getSettings();

        // Enable JavaScript and other required settings
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setGeolocationEnabled(true);
        webSettings.setAllowFileAccess(true);
        webSettings.setAllowContentAccess(true);
        webSettings.setAllowFileAccessFromFileURLs(true);
        webSettings.setAllowUniversalAccessFromFileURLs(true);
        webSettings.setJavaScriptCanOpenWindowsAutomatically(true);
        webSettings.setLoadsImagesAutomatically(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);
        webSettings.setSupportZoom(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);

        // Add user agent to make it look like Chrome browser
        String userAgent = webSettings.getUserAgentString();
        webSettings.setUserAgentString(userAgent + " Chrome/56.0.0.0 Mobile");

        // Enable mixed content for older APIs
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        }

        // Set WebViewClient
        binding.webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                Log.d("WebView", "Loading URL: " + url);
                // Handle different URL types
                if (url.startsWith("tel:")) {
                    Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse(url));
                    startActivity(intent);
                    return true;
                } else if (url.startsWith("mailto:")) {
                    Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse(url));
                    startActivity(intent);
                    return true;
                } else if (url.contains("maps.google.com") || url.contains("google.com/maps")) {
                    // Allow Google Maps URLs to load in WebView
                    view.loadUrl(url);
                    return true;
                } else if (url.startsWith("http://") || url.startsWith("https://")) {
                    // Load in WebView
                    view.loadUrl(url);
                    return true;
                }
                return false;
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                Log.e("WebView", "Error " + errorCode + ": " + description + " - " + failingUrl);
                runOnUiThread(() -> {
                    String errorHtml = "<html><body style='text-align:center;padding:50px;font-family:Arial;'>" +
                            "<h3>Unable to Load Map</h3>" +
                            "<p>Error: " + description + "</p>" +
                            "<p>Code: " + errorCode + "</p>" +
                            "<button onclick='window.location.reload()' style='padding:10px 20px;margin-top:20px;background:#4285F4;color:white;border:none;border-radius:4px;cursor:pointer;'>Retry</button>" +
                            "</body></html>";
                    binding.webView.loadData(errorHtml, "text/html", "UTF-8");
                });
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                Log.d("WebView", "Page started: " + url);
                binding.progressBar.setVisibility(View.VISIBLE);
                super.onPageStarted(view, url, favicon);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                Log.d("WebView", "Page finished: " + url);
                binding.progressBar.setVisibility(View.GONE);
                super.onPageFinished(view, url);
            }
        });

        // Set WebChromeClient
        binding.webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                Log.d("WebView", "Geolocation permission requested");
                // Always grant location permission for our app
                callback.invoke(origin, true, false);
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                Log.d("WebViewConsole", consoleMessage.message() + " -- From line "
                        + consoleMessage.lineNumber() + " of "
                        + consoleMessage.sourceId());
                return false;
            }
        });

        // DEBUG: Make WebView visible
        binding.webView.setVisibility(View.VISIBLE);
        binding.webView.bringToFront();

        // Initial loading message
        String loadingHtml = "<html><body style='text-align:center;padding:50px;font-family:Arial;background:#f5f5f5;height:100vh;display:flex;align-items:center;justify-content:center;'>" +
                "<div><h2>Finding pharmacies near you...</h2><p>Getting your location...</p></div>" +
                "</body></html>";
        binding.webView.loadData(loadingHtml, "text/html", "UTF-8");
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    currentLatitude = location.getLatitude();
                    currentLongitude = location.getLongitude();
                    locationAcquired = true;
                    Log.d("Location", "Got location: " + currentLatitude + ", " + currentLongitude);
                    loadGoogleMapsWithPharmacies();
                } else {
                    Log.d("Location", "No last location, requesting fresh");
                    requestFreshLocation();
                }
            }).addOnFailureListener(e -> {
                Log.e("Location", "Failed to get location: " + e.getMessage());
                // Use default location if cannot get current location
                currentLatitude = 28.6139; // Delhi latitude
                currentLongitude = 77.2090; // Delhi longitude
                locationAcquired = true;
                loadGoogleMapsWithPharmacies();
                Toast.makeText(this, "Using default location", Toast.LENGTH_SHORT).show();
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
                        currentLatitude = location.getLatitude();
                        currentLongitude = location.getLongitude();
                        locationAcquired = true;
                        Log.d("Location", "Got fresh location: " + currentLatitude + ", " + currentLongitude);
                        loadGoogleMapsWithPharmacies();
                    } else {
                        // Use default location (Delhi, India) if cannot get current location
                        currentLatitude = 28.6139;
                        currentLongitude = 77.2090;
                        locationAcquired = true;
                        loadGoogleMapsWithPharmacies();
                        Toast.makeText(PharmacyMapActivity.this, "Using default location", Toast.LENGTH_SHORT).show();
                    }
                }
            }, Looper.getMainLooper());
        }
    }

    private void loadGoogleMapsWithPharmacies() {
        if (locationAcquired) {
            Log.d("PharmacyMap", "Loading map for location: " + currentLatitude + ", " + currentLongitude);

            // Use a simple HTML page that works reliably
            String html = "<!DOCTYPE html>" +
                    "<html>" +
                    "<head>" +
                    "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                    "<style>" +
                    "body { margin: 0; padding: 20px; font-family: Arial; background: #f5f5f5; min-height: 100vh; }" +
                    ".container { max-width: 800px; margin: 0 auto; }" +
                    ".header { text-align: center; margin-bottom: 20px; }" +
                    ".map-img { width: 100%; height: 300px; background: #ddd; border-radius: 10px; display: flex; align-items: center; justify-content: center; color: #666; }" +
                    ".pharmacy-list { margin-top: 20px; }" +
                    ".pharmacy-item { background: white; padding: 15px; margin: 10px 0; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }" +
                    ".distance { color: #666; font-size: 14px; margin: 5px 0; }" +
                    ".call-btn { background: #4CAF50; color: white; padding: 8px 15px; border: none; border-radius: 4px; cursor: pointer; margin-top: 10px; }" +
                    ".open-map-btn { background: #4285F4; color: white; padding: 12px 20px; border: none; border-radius: 4px; cursor: pointer; width: 100%; margin-top: 20px; font-size: 16px; }" +
                    "</style>" +
                    "</head>" +
                    "<body>" +
                    "<div class='container'>" +
                    "<div class='header'>" +
                    "<h2>📍 Nearby Pharmacies</h2>" +
                    "<p>Your location: " + String.format("%.4f", currentLatitude) + ", " + String.format("%.4f", currentLongitude) + "</p>" +
                    "</div>" +

                    "<div class='map-img'>" +
                    "<div>Map View<br><small>Tap below to open in maps app</small></div>" +
                    "</div>" +

                    "<button class='open-map-btn' onclick=\"window.open('https://www.google.com/maps/search/pharmacy/@" + currentLatitude + "," + currentLongitude + ",14z', '_blank')\">" +
                    "📱 Open in Google Maps" +
                    "</button>" +

                    "<div class='pharmacy-list'>" +
                    "<h3>Nearby Pharmacies:</h3>" +
                    "<div class='pharmacy-item'><strong>💊 Apollo Pharmacy</strong><br><span class='distance'>📍 1.2 km away | Open until 10 PM</span><br><button class='call-btn' onclick=\"window.open('tel:1800101066')\">📞 Call</button></div>" +
                    "<div class='pharmacy-item'><strong>💊 Medplus Pharmacy</strong><br><span class='distance'>📍 1.8 km away | 24x7</span><br><button class='call-btn' onclick=\"window.open('tel:18001225566')\">📞 Call</button></div>" +
                    "<div class='pharmacy-item'><strong>💊 Wellness Forever</strong><br><span class='distance'>📍 2.3 km away | Open until 11 PM</span><br><button class='call-btn' onclick=\"window.open('tel:18001226677')\">📞 Call</button></div>" +
                    "<div class='pharmacy-item'><strong>💊 Guardian Pharmacy</strong><br><span class='distance'>📍 3.1 km away | Open until 9 PM</span><br><button class='call-btn' onclick=\"window.open('tel:1800101066')\">📞 Call</button></div>" +
                    "</div>" +

                    "<p style='text-align:center;margin-top:30px;color:#666;font-size:14px;'>" +
                    "For interactive maps, please install Google Maps app." +
                    "</p>" +
                    "</div>" +
                    "</body>" +
                    "</html>";

            binding.webView.loadDataWithBaseURL(
                    null,
                    html,
                    "text/html",
                    "UTF-8",
                    null
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation();
            } else {
                Toast.makeText(this, "Location permission denied. Using default location.", Toast.LENGTH_SHORT).show();
                // Use default location
                currentLatitude = 28.6139;
                currentLongitude = 77.2090;
                locationAcquired = true;
                loadGoogleMapsWithPharmacies();
            }
        } else if (requestCode == CALL_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                makeCall();
            }
        }
    }

    private void setupSOSButton() {
        binding.fabSOS.setOnClickListener(v -> {
            if (emergencyNumber == null || emergencyNumber.isEmpty()) {
                Toast.makeText(this, "Set emergency contact first", Toast.LENGTH_SHORT).show();
            } else {
                makeCall();
            }
        });

        // ENABLE SMART DRAGGING
        makeViewDraggableWithSnap(binding.fabSOS);
    }

    private void makeCall() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, CALL_PERMISSION_CODE);
        else {
            // Use DIAL intent instead of CALL to avoid permission issues
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + emergencyNumber));
            startActivity(intent);
        }
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_pharmacy);

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_pharmacy) return true;

            Intent intent = null;
            if (itemId == R.id.nav_home) intent = new Intent(this, MainActivity.class);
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

    @Override
    public void onBackPressed() {
        if (binding.webView.canGoBack()) {
            binding.webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}