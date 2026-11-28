package com.um.carishade.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.um.carishade.R;
import com.um.carishade.data.UserDatabaseHelper;

public class RegisterActivity extends AppCompatActivity {

    private ImageButton backButton;
    private TextInputLayout fullNameLayout, emailLayout, matricLayout, passwordLayout, confirmPasswordLayout;
    private TextInputEditText fullNameInput, emailInput, matricInput, passwordInput, confirmPasswordInput;
    private MaterialButton registerButton;
    private TextView loginText;

    private UserDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        dbHelper = new UserDatabaseHelper(this);

        backButton = findViewById(R.id.backButton);
        fullNameLayout = findViewById(R.id.fullNameLayout);
        fullNameInput = findViewById(R.id.fullNameInput);
        emailLayout = findViewById(R.id.emailLayout);
        emailInput = findViewById(R.id.emailInput);
        matricLayout = findViewById(R.id.matricLayout);
        matricInput = findViewById(R.id.matricInput);
        passwordLayout = findViewById(R.id.passwordLayout);
        passwordInput = findViewById(R.id.passwordInput);
        confirmPasswordLayout = findViewById(R.id.confirmPasswordLayout);
        confirmPasswordInput = findViewById(R.id.confirmPasswordInput);
        registerButton = findViewById(R.id.registerButton);
        loginText = findViewById(R.id.loginText);

        backButton.setOnClickListener(v -> finish());
        loginText.setOnClickListener(v -> finish());
        registerButton.setOnClickListener(v -> handleRegister());
    }

    private void handleRegister() {
        fullNameLayout.setError(null);
        emailLayout.setError(null);
        matricLayout.setError(null);
        passwordLayout.setError(null);
        confirmPasswordLayout.setError(null);

        String fullName = getTrimmedText(fullNameInput);
        String email = getTrimmedText(emailInput).toLowerCase();
        String matricNo = getTrimmedText(matricInput).toUpperCase();
        String password = getTrimmedText(passwordInput);
        String confirmPassword = getTrimmedText(confirmPasswordInput);

        if (TextUtils.isEmpty(fullName)) {
            fullNameLayout.setError("Please enter your full name");
            fullNameInput.requestFocus();
            return;
        }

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

        if (TextUtils.isEmpty(matricNo)) {
            matricLayout.setError("Please enter your Matric No. / Staff ID");
            matricInput.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password) || password.length() < 6) {
            passwordLayout.setError("Password must be at least 6 characters");
            passwordInput.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            confirmPasswordLayout.setError("Passwords do not match");
            confirmPasswordInput.requestFocus();
            return;
        }

        if (dbHelper.isEmailExists(email)) {
            emailLayout.setError("This UM email is already registered");
            emailInput.requestFocus();
            return;
        }

        boolean inserted = dbHelper.registerUser(fullName, email, matricNo, password);
        if (inserted) {
            Toast.makeText(this, "Account created! Please log in.", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Registration failed. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    private String getTrimmedText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
