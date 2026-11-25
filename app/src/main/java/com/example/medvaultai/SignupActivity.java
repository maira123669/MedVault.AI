
package com.example.medvaultai;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.UserProfileChangeRequest;

public class SignupActivity extends AppCompatActivity {

    private EditText signupName, signupEmail;
    private EditText signupPassword, confirmPassword;

    private MaterialButton createAccountButton;
    private TextView backToLoginButton;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        mAuth = FirebaseAuth.getInstance();

        signupName = findViewById(R.id.signupName);
        signupEmail = findViewById(R.id.signupEmail);
        signupPassword = findViewById(R.id.signupPassword);
        confirmPassword = findViewById(R.id.confirmPassword);

        createAccountButton = findViewById(R.id.createAccountButton);
        backToLoginButton = findViewById(R.id.backToLoginButton);

        createAccountButton.setOnClickListener(v -> createAccount());

        backToLoginButton.setOnClickListener(v -> finish());
    }

    private void createAccount() {

        String name = signupName.getText().toString().trim();
        String email = signupEmail.getText().toString().trim();
        String password = signupPassword.getText().toString();
        String confirm = confirmPassword.getText().toString();

        if (name.isEmpty()) {
            signupName.setError("Enter your full name");
            signupName.requestFocus();
            return;
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            signupEmail.setError("Enter a valid email address");
            signupEmail.requestFocus();
            return;
        }

        if (password.length() < 6) {
            signupPassword.setError("Password must be at least 6 characters");
            signupPassword.requestFocus();
            return;
        }

        if (!password.equals(confirm)) {
            confirmPassword.setError("Passwords do not match");
            confirmPassword.requestFocus();
            return;
        }

        createAccountButton.setEnabled(false);
        createAccountButton.setText("Creating Account...");

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        if (mAuth.getCurrentUser() == null) {
                            showError("Account created, but user session is unavailable.");
                            return;
                        }

                        UserProfileChangeRequest profileUpdate =
                                new UserProfileChangeRequest.Builder()
                                        .setDisplayName(name)
                                        .build();

                        mAuth.getCurrentUser()
                                .updateProfile(profileUpdate)
                                .addOnCompleteListener(profileTask -> {

                                    if (profileTask.isSuccessful()) {

                                        Toast.makeText(this,
                                                "Account created successfully!",
                                                Toast.LENGTH_SHORT).show();

                                        Intent intent = new Intent(
                                                SignupActivity.this,
                                                MainActivity.class
                                        );

                                        startActivity(intent);
                                        finishAffinity();

                                    } else {
                                        showError("Account created, but profile setup failed. Please sign in again.");
                                    }
                                });

                    } else {
                        String message = task.getException() != null
                                ? task.getException().getMessage()
                                : "Please try again.";

                        showError(message);
                    }
                });
    }

    private void showError(String message) {
        createAccountButton.setEnabled(true);
        createAccountButton.setText("Create Account");

        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
