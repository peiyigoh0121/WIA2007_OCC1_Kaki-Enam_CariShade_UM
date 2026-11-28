package com.um.carishade.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.um.carishade.MainActivity;
import com.um.carishade.R;
import com.um.carishade.data.SessionManager;
import com.um.carishade.data.UserDatabaseHelper;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout emailLayout, passwordLayout;
    private TextInputEditText inputEmail, inputPassword;
    private TextView tvForgotPassword, tvSignUp;
    private MaterialButton btnLogin;

    private UserDatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        // Skip login screen if user already has an active session
        if (sessionManager.isLoggedIn()) {
            navigateToMain();
            return;
        }

        setContentView(R.layout.activity_login);

        dbHelper = new UserDatabaseHelper(this);

        // Link XML views (matching exact IDs in activity_login.xml)
        emailLayout = findViewById(R.id.EmailLayout);
        inputEmail = findViewById(R.id.inputEmail);
        passwordLayout = findViewById(R.id.PasswordLayout);
        inputPassword = findViewById(R.id.inputPassword);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvSignUp = findViewById(R.id.tvSignUp);

        btnLogin.setOnClickListener(v -> handleLogin());

        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ResetPwActivity.class);
            startActivity(intent);
        });

        tvSignUp.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void handleLogin() {
        emailLayout.setError(null);
        passwordLayout.setError(null);

        String email = getTrimmedText(inputEmail).toLowerCase();
        String password = getTrimmedText(inputPassword);

        if (TextUtils.isEmpty(email)) {
            emailLayout.setError("Please enter your UM email");
            inputEmail.requestFocus();
            return;
        }
        if (!email.endsWith("@siswa.um.edu.my") && !email.endsWith("@um.edu.my")) {
            emailLayout.setError("Use a valid @siswa.um.edu.my or @um.edu.my email");
            inputEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            passwordLayout.setError("Please enter your password");
            inputPassword.requestFocus();
            return;
        }

        if (dbHelper.checkLogin(email, password)) {
            sessionManager.createLoginSession(email);
            Toast.makeText(this, "Welcome back!", Toast.LENGTH_SHORT).show();
            navigateToMain();
        } else {
            passwordLayout.setError("Incorrect UM email or password");
            inputPassword.requestFocus();
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private String getTrimmedText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
