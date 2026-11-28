package com.um.carishade.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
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
    private TextView profileName, profileEmail;
    private TextView StudentFullName, StudentEmail, StudentMatricNum;
    private MaterialSwitch coveredWalkway, acShortcuts;
    private TextView changePasswordRow;
    private MaterialButton logoutButton;

    private SessionManager sessionManager;
    private UserDatabaseHelper dbHelper;
    private String currentUserEmail;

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
        StudentFullName = findViewById(R.id.StudentFullName);
        StudentEmail = findViewById(R.id.StudentEmail);
        StudentMatricNum = findViewById(R.id.StudentMatricNum);
        coveredWalkway = findViewById(R.id.coveredWalkway);
        acShortcuts = findViewById(R.id.acShortcuts);
        changePasswordRow = findViewById(R.id.changePasswordRow);
        logoutButton = findViewById(R.id.logoutButton);

        loadUserProfile();

        backButton.setOnClickListener(v -> finish());

        changePhotoButton.setOnClickListener(v ->
                pickImageLauncher.launch(new String[]{"image/*"})
        );

        coveredWalkway.setOnCheckedChangeListener((buttonView, isChecked) ->
                dbHelper.updateShadePreferences(currentUserEmail, isChecked, acShortcuts.isChecked())
        );

        acShortcuts.setOnCheckedChangeListener((buttonView, isChecked) ->
                dbHelper.updateShadePreferences(currentUserEmail, coveredWalkway.isChecked(), isChecked)
        );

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
    }

    private void loadUserProfile() {
        User user = dbHelper.getUserByEmail(currentUserEmail);
        if (user == null) {
            goToLogin();
            return;
        }

        profileName.setText(user.getFullName());
        profileEmail.setText(user.getEmail());
        StudentFullName.setText(user.getFullName());
        StudentEmail.setText(user.getEmail());
        StudentMatricNum.setText(user.getMatricNo());

        coveredWalkway.setChecked(user.isPrioritizeCovered());
        acShortcuts.setChecked(user.isIncludeAcShortcuts());

        if (user.getProfileUri() != null && !user.getProfileUri().isEmpty()) {
            try {
                profilePic.setImageURI(Uri.parse(user.getProfileUri()));
            } catch (Exception ignored) {
            }
        }
    }

    private void goToLogin() {
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}