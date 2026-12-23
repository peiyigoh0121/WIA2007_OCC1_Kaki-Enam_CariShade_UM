package com.um.carishade.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.um.carishade.R;
import com.um.carishade.data.SessionManager;
import com.um.carishade.data.UserDatabaseHelper;
import com.um.carishade.model.User;

public class ProfileActivity extends AppCompatActivity {

    private ImageButton backButton;
    private ShapeableImageView profilePic;
    private FloatingActionButton changePhotoButton;
    private TextView profileName, profileEmail, profileFaculty;
    private EditText StudentFullName, StudentMatricNum;
    private TextView StudentEmail;
    private Spinner spinnerFaculty;
    private MaterialButton btnSaveDetails;
    private MaterialSwitch coveredWalkway, acShortcuts, heatAlertSwitch;
    private ChipGroup heatSensitivityGroup;
    private TextView changePasswordRow;
    private MaterialButton logoutButton;

    private SessionManager sessionManager;
    private UserDatabaseHelper dbHelper;
    private String currentUserEmail;

    private static final String[] UM_FACULTIES = {
            "FSKTM",
            "Faculty of Engineering",
            "Faculty of Science",
            "Faculty of Business & Economics",
            "Faculty of Law",
            "Faculty of Arts & Social Sciences",
            "Faculty of Medicine",
            "Faculty of Built Environment",
            "Faculty of Languages & Linguistics",
            "Faculty of Education"
    };

    private final ActivityResultLauncher<String[]> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null && currentUserEmail != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (SecurityException ignored) {
                    }
                    profilePic.setImageURI(uri);
                    dbHelper.updateProfileUri(currentUserEmail, uri.toString());
                    Toast.makeText(this, "Profile picture updated!", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        sessionManager = new SessionManager(this);
        dbHelper = new UserDatabaseHelper(this);

        currentUserEmail = sessionManager.getUserEmail();
        if (currentUserEmail == null) {
            goToLogin();
            return;
        }

        // Link XML views
        backButton = findViewById(R.id.backButton);
        profilePic = findViewById(R.id.profilePic);
        changePhotoButton = findViewById(R.id.changePhotoButton);
        profileName = findViewById(R.id.profileName);
        profileEmail = findViewById(R.id.profileEmail);
        profileFaculty = findViewById(R.id.profileFaculty);
        StudentFullName = findViewById(R.id.StudentFullName);
        StudentEmail = findViewById(R.id.StudentEmail);
        StudentMatricNum = findViewById(R.id.StudentMatricNum);
        spinnerFaculty = findViewById(R.id.spinnerFaculty);
        btnSaveDetails = findViewById(R.id.btnSaveDetails);
        coveredWalkway = findViewById(R.id.coveredWalkway);
        acShortcuts = findViewById(R.id.acShortcuts);
        heatSensitivityGroup = findViewById(R.id.heatSensitivityGroup);
        heatAlertSwitch = findViewById(R.id.heatAlertSwitch);
        changePasswordRow = findViewById(R.id.changePasswordRow);
        logoutButton = findViewById(R.id.logoutButton);

        ArrayAdapter<String> facultyAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, UM_FACULTIES
        );
        spinnerFaculty.setAdapter(facultyAdapter);

        loadUserProfile();

        backButton.setOnClickListener(v -> finish());

        changePhotoButton.setOnClickListener(v ->
                pickImageLauncher.launch(new String[]{"image/*"})
        );

        btnSaveDetails.setOnClickListener(v -> saveStudentDetails());

        coveredWalkway.setOnCheckedChangeListener((buttonView, isChecked) -> saveAllPreferences());
        acShortcuts.setOnCheckedChangeListener((buttonView, isChecked) -> saveAllPreferences());
        heatAlertSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> saveAllPreferences());
        heatSensitivityGroup.setOnCheckedStateChangeListener((group, checkedIds) -> saveAllPreferences());

        changePasswordRow.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, ResetPwActivity.class);
            intent.putExtra("USER_EMAIL", currentUserEmail);
            startActivity(intent);
        });

        logoutButton.setOnClickListener(v -> {
            sessionManager.logout();
            Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
            goToLogin();
        });

        AppNavHelper.attachBottomNav(this, AppNavHelper.TAB_PROFILE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        AppNavHelper.attachBottomNav(this, AppNavHelper.TAB_PROFILE);
    }

    private void loadUserProfile() {
        User user = dbHelper.getUserByEmail(currentUserEmail);
        if (user == null) {
            goToLogin();
            return;
        }

        String faculty = !TextUtils.isEmpty(user.getFaculty()) ? user.getFaculty() : "FSKTM";

        profileName.setText(user.getFullName());
        profileEmail.setText(user.getEmail());
        profileFaculty.setText(faculty);
        StudentFullName.setText(user.getFullName());
        StudentEmail.setText(user.getEmail());
        StudentMatricNum.setText(user.getMatricNo());

        for (int i = 0; i < UM_FACULTIES.length; i++) {
            if (UM_FACULTIES[i].equalsIgnoreCase(faculty)) {
                spinnerFaculty.setSelection(i);
                break;
            }
        }

        coveredWalkway.setChecked(user.isPrioritizeCovered());
        acShortcuts.setChecked(user.isIncludeAcShortcuts());
        heatAlertSwitch.setChecked(user.isHeatNotifications());

        String heatLevel = user.getHeatSensitivity();
        if ("Low".equalsIgnoreCase(heatLevel)) {
            heatSensitivityGroup.check(R.id.chipHeatLow);
        } else if ("High".equalsIgnoreCase(heatLevel)) {
            heatSensitivityGroup.check(R.id.chipHeatHigh);
        } else {
            heatSensitivityGroup.check(R.id.chipHeatModerate);
        }

        if (user.getProfileUri() != null && !user.getProfileUri().isEmpty()) {
            try {
                profilePic.setImageURI(Uri.parse(user.getProfileUri()));
            } catch (Exception ignored) {
            }
        }
    }

    private void saveStudentDetails() {
        String newName = StudentFullName.getText().toString().trim();
        String newMatric = StudentMatricNum.getText().toString().trim().toUpperCase();
        String selectedFaculty = spinnerFaculty.getSelectedItem().toString();

        if (TextUtils.isEmpty(newName)) {
            StudentFullName.setError("Full name cannot be empty");
            StudentFullName.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(newMatric)) {
            StudentMatricNum.setError("Matric No. cannot be empty");
            StudentMatricNum.requestFocus();
            return;
        }

        boolean updated = dbHelper.updateProfileDetails(currentUserEmail, newName, newMatric, selectedFaculty);
        if (updated) {
            profileName.setText(newName);
            profileFaculty.setText(selectedFaculty);
            Toast.makeText(this, "Profile details updated!", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Failed to update details", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveAllPreferences() {
        String heatSensitivity = "Moderate";
        int checkedId = heatSensitivityGroup.getCheckedChipId();
        if (checkedId == R.id.chipHeatLow) {
            heatSensitivity = "Low";
        } else if (checkedId == R.id.chipHeatHigh) {
            heatSensitivity = "High";
        }

        dbHelper.updateShadeAndHeatPreferences(
                currentUserEmail,
                coveredWalkway.isChecked(),
                acShortcuts.isChecked(),
                heatSensitivity,
                heatAlertSwitch.isChecked()
        );
    }

    private void setupUpNavigation() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            androidx.core.app.NavUtils.navigateUpFromSameTask(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void goToLogin() {
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}