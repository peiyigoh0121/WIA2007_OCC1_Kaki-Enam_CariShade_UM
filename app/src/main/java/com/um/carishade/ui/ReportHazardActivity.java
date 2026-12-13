package com.um.carishade.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.um.carishade.R;
import com.um.carishade.data.HazardDatabaseHelper;
import com.um.carishade.logic.HazardMediaGeoHelper;
import com.um.carishade.model.HeatHazardReport;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReportHazardActivity extends AppCompatActivity {

    private Spinner spinnerCategory;
    private EditText etTitle, etLocation, etDescription;
    private TextView tvGpsStatus;
    private ImageView ivPreview;

    private double currentLat = 3.1283;
    private double currentLng = 101.6505;
    private String currentPhotoPath = "";
    private Uri photoUri;

    private HazardDatabaseHelper dbHelper;

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && photoUri != null) {
                    ivPreview.setVisibility(View.VISIBLE);
                    ivPreview.setImageURI(photoUri);
                    Toast.makeText(this, "Photo attached!", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean locGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                if (Boolean.TRUE.equals(locGranted)) {
                    grabGpsCoordinates();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_hazard);

        dbHelper = new HazardDatabaseHelper(this);

        spinnerCategory = findViewById(R.id.spinnerCategory);
        etTitle = findViewById(R.id.etHazardTitle);
        etLocation = findViewById(R.id.etLocationName);
        etDescription = findViewById(R.id.etDescription);
        tvGpsStatus = findViewById(R.id.tvGpsStatus);
        ivPreview = findViewById(R.id.ivHazardPreview);

        Button btnRefreshGps = findViewById(R.id.btnRefreshGps);
        Button btnCapturePhoto = findViewById(R.id.btnCapturePhoto);
        Button btnSubmit = findViewById(R.id.btnSubmitReport);
        Button btnViewFeed = findViewById(R.id.btnViewFeed);

        String[] categories = {
                "Unshaded Bottleneck",
                "Broken Cooling / Air-Cond System",
                "Damaged Covered Walkway",
                "Extreme Heat Reflection Zone"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        spinnerCategory.setAdapter(adapter);

        requestPermissionsAndGps();

        btnRefreshGps.setOnClickListener(v -> requestPermissionsAndGps());
        btnCapturePhoto.setOnClickListener(v -> launchCamera());
        btnSubmit.setOnClickListener(v -> saveReport());
        btnViewFeed.setOnClickListener(v -> startActivity(new Intent(this, HazardFeedActivity.class)));
    }

    private void requestPermissionsAndGps() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            grabGpsCoordinates();
        } else {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.CAMERA
            });
        }
    }

    private void grabGpsCoordinates() {
        tvGpsStatus.setText("GPS: Detecting location...");
        HazardMediaGeoHelper.fetchCurrentGps(this, new HazardMediaGeoHelper.GeoCallback() {
            @Override
            public void onLocationFetched(double latitude, double longitude) {
                currentLat = latitude;
                currentLng = longitude;
                tvGpsStatus.setText(String.format(Locale.getDefault(),
                        "GPS Tagged: %.4f, %.4f", currentLat, currentLng));
            }

            @Override
            public void onLocationFailed(String reason) {
                tvGpsStatus.setText("GPS Tagged (UM Campus Default): 3.1283, 101.6505");
            }
        });
    }

    private void launchCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(new String[]{Manifest.permission.CAMERA});
            return;
        }
        try {
            File photoFile = HazardMediaGeoHelper.createImageFile(this);
            currentPhotoPath = photoFile.getAbsolutePath();
            photoUri = HazardMediaGeoHelper.getUriForFile(this, photoFile);
            takePictureLauncher.launch(photoUri);
        } catch (IOException e) {
            Toast.makeText(this, "Camera file error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveReport() {
        String title = etTitle.getText().toString().trim();
        String locationName = etLocation.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();

        if (title.isEmpty() || locationName.isEmpty()) {
            Toast.makeText(this, "Please fill in the hazard title and campus landmark.", Toast.LENGTH_SHORT).show();
            return;
        }

        String timestamp = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
        HeatHazardReport report = new HeatHazardReport(
                title, category, locationName, description,
                currentLat, currentLng, currentPhotoPath, "Reported", timestamp
        );

        long rowId = dbHelper.insertHazardReport(report);
        if (rowId != -1) {
            Toast.makeText(this, "Heat hazard reported successfully!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, HazardFeedActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Failed to save report.", Toast.LENGTH_SHORT).show();
        }
    }
}