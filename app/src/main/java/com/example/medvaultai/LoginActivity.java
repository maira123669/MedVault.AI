package com.example.medvaultai;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.concurrent.Executors;

import static com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL;

public class LoginActivity extends AppCompatActivity {

    private EditText loginEmail, loginPassword;
    private Button loginButton;
    private TextView createAccountButton, forgotPasswordButton;
    private MaterialButton googleSignInButton;

    private FirebaseAuth mAuth;
    private CredentialManager credentialManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        credentialManager = CredentialManager.create(this);

        loginEmail = findViewById(R.id.loginEmail);
        loginPassword = findViewById(R.id.loginPassword);
        loginButton = findViewById(R.id.loginButton);

        createAccountButton = findViewById(R.id.createAccountButton);
        forgotPasswordButton = findViewById(R.id.forgotPasswordButton);
        googleSignInButton = findViewById(R.id.googleSignInButton);

        loginButton.setOnClickListener(v -> loginUser());

        createAccountButton.setOnClickListener(v -> {
            startActivity(new Intent(this, SignupActivity.class));
        });

        forgotPasswordButton.setOnClickListener(v -> resetPassword());

        googleSignInButton.setOnClickListener(v -> signInWithGoogle());
    }

    private void loginUser() {

        String email = loginEmail.getText().toString().trim();
        String password = loginPassword.getText().toString();

        if (email.isEmpty()) {
            loginEmail.setError("Enter your email");
            loginEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            loginPassword.setError("Enter your password");
            loginPassword.requestFocus();
            return;
        }

        loginButton.setEnabled(false);
        loginButton.setText("Logging in...");

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    loginButton.setEnabled(true);
                    loginButton.setText("Login");

                    if (task.isSuccessful()) {
                        openDashboard();
                    } else {
                        Toast.makeText(this,
                                "Login failed. Check your details.",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void resetPassword() {

        String email = loginEmail.getText().toString().trim();

        if (email.isEmpty()) {
            loginEmail.setError("Enter your email first");
            loginEmail.requestFocus();
            return;
        }

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this,
                                "Password reset email sent.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this,
                                "Unable to send reset email.",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void signInWithGoogle() {

        googleSignInButton.setEnabled(false);
        googleSignInButton.setText("Connecting...");

        GetGoogleIdOption googleIdOption =
                new GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(
                                getString(R.string.default_web_client_id))
                        .build();

        GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build();

        credentialManager.getCredentialAsync(
                this,
                request,
                new CancellationSignal(),
                Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {

                    @Override
                    public void onResult(GetCredentialResponse result) {
                        handleGoogleCredential(result.getCredential());
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        runOnUiThread(() -> {
                            googleSignInButton.setEnabled(true);
                            googleSignInButton.setText("Sign in with Google");

                            Toast.makeText(LoginActivity.this,
                                    "Google sign-in cancelled or failed.",
                                    Toast.LENGTH_LONG).show();
                        });
                    }
                }
        );
    }

    private void handleGoogleCredential(Credential credential) {

        if (credential instanceof CustomCredential
                && credential.getType().equals(
                TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)) {

            GoogleIdTokenCredential googleCredential =
                    GoogleIdTokenCredential.createFrom(
                            ((CustomCredential) credential).getData());

            AuthCredential firebaseCredential =
                    GoogleAuthProvider.getCredential(
                            googleCredential.getIdToken(), null);

            mAuth.signInWithCredential(firebaseCredential)
                    .addOnCompleteListener(this, task -> {

                        googleSignInButton.setEnabled(true);
                        googleSignInButton.setText("Sign in with Google");

                        if (task.isSuccessful()) {
                            openDashboard();
                        } else {
                            Toast.makeText(this,
                                    "Google authentication failed.",
                                    Toast.LENGTH_LONG).show();
                        }
                    });

        } else {
            runOnUiThread(() -> {
                googleSignInButton.setEnabled(true);
                googleSignInButton.setText("Sign in with Google");

                Toast.makeText(this,
                        "Invalid Google credential.",
                        Toast.LENGTH_LONG).show();
            });
        }
    }

    private void openDashboard() {

        Toast.makeText(this,
                "Login successful!",
                Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(
                LoginActivity.this,
                MainActivity.class
        );

        startActivity(intent);
        finish();
    }
}
