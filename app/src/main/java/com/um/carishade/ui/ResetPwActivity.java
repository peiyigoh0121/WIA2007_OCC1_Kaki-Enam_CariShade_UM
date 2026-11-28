package com.um.carishade.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.um.carishade.R;
import com.um.carishade.data.UserDatabaseHelper; // Adjust if your helper is in another subpackage

public class ResetPwActivity extends AppCompatActivity {

    private ImageButton backButton;
    private TextView resetTitle;
    private TextInputLayout emailLayout, matricLayout, newPasswordLayout, confirmNewPasswordLayout;
    private TextInputEditText emailInput, matricInput, newPasswordInput, confirmNewPasswordInput;
    private MaterialButton resetPasswordButton;
    private TextView backToLoginText;

    private UserDatabaseHelper dbHelper;
    private boolean isLoggedInFlow = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_resetpw);

        // Initialize SQLite helper
        dbHelper = new UserDatabaseHelper(this);

        // Link XML views
        backButton = findViewById(R.id.backButton);
        resetTitle = findViewById(R.id.resetTitle);
        emailLayout = findViewById(R.id.emailLayout);
        emailInput = findViewById(R.id.emailInput);
        matricLayout = findViewById(R.id.matricLayout);
        matricInput = findViewById(R.id.matricInput);
        newPasswordLayout = findViewById(R.id.newPasswordLayout);
        newPasswordInput = findViewById(R.id.newPasswordInput);
        confirmNewPasswordLayout = findViewById(R.id.confirmNewPasswordLayout);
        confirmNewPasswordInput = findViewById(R.id.confirmNewPasswordInput);
        resetPasswordButton = findViewById(R.id.resetPasswordButton);
        backToLoginText = findViewById(R.id.backToLoginText);

        // Check if opened from ProfileActivity (logged-in user changing password)
        String loggedInEmail = getIntent().getStringExtra("USER_EMAIL");
        if (loggedInEmail != null && !loggedInEmail.isEmpty()) {
            isLoggedInFlow = true;
            emailInput.setText(loggedInEmail);
            emailInput.setEnabled(false);
            matricLayout.setVisibility(View.GONE);
            backToLoginText.setVisibility(View.GONE);
            resetTitle.setText("Change Password");
        }

        // Back navigation
        backButton.setOnClickListener(v -> finish());
        backToLoginText.setOnClickListener(v -> finish());

        // Submit password update
        resetPasswordButton.setOnClickListener(v -> handlePasswordReset());
    }

    private void handlePasswordReset() {
        emailLayout.setError(null);
        matricLayout.setError(null);
        newPasswordLayout.setError(null);
        confirmNewPasswordLayout.setError(null);

        String email = getTrimmedText(emailInput).toLowerCase();
        String matricNo = getTrimmedText(matricInput).toUpperCase();
        String newPassword = getTrimmedText(newPasswordInput);
        String confirmPassword = getTrimmedText(confirmNewPasswordInput);

        // 1. Validate UM Email
        if (TextUtils.isEmpty(email)) {
            emailLayout.setError("Please enter your UM email");
            emailInput.requestFocus();
            return;
        }
        if (!email.endsWith("@siswa.um.edu.my") && !email.endsWith("@um.edu.my")) {
            emailLayout.setError("Use a valid @siswa.um.edu.my or @um.edu.my email");
            emailInput.requestFocus();
            return;
        }

        // 2. Validate Matric No. only when opened from Forgot Password (logged-out flow)
        if (!isLoggedInFlow && TextUtils.isEmpty(matricNo)) {
            matricLayout.setError("Please enter your Matric No. or Staff ID");
            matricInput.requestFocus();
            return;
        }

        // 3. Validate New Password
        if (TextUtils.isEmpty(newPassword)) {
            newPasswordLayout.setError("Please enter a new password");
            newPasswordInput.requestFocus();
            return;
        }
        if (newPassword.length() < 6) {
            newPasswordLayout.setError("Password must be at least 6 characters");
            newPasswordInput.requestFocus();
            return;
        }

        // 4. Validate Confirm Password
        if (!newPassword.equals(confirmPassword)) {
            confirmNewPasswordLayout.setError("Passwords do not match");
            confirmNewPasswordInput.requestFocus();
            return;
        }

        // 5. Verify identity and update password in SQLite
        if (isLoggedInFlow) {
            boolean updated = dbHelper.updatePasswordByEmail(email, newPassword);
            if (updated) {
                Toast.makeText(this, "Password updated successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update password. Please try again.", Toast.LENGTH_SHORT).show();
            }
        } else {
            boolean verified = dbHelper.verifyEmailAndMatric(email, matricNo);
            if (!verified) {
                matricLayout.setError("UM email and Matric No. do not match any account");
                matricInput.requestFocus();
                return;
            }

            boolean updated = dbHelper.updatePasswordByEmail(email, newPassword);
            if (updated) {
                Toast.makeText(this, "Password reset! Please log in with your new password.", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to reset password. Please try again.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String getTrimmedText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}