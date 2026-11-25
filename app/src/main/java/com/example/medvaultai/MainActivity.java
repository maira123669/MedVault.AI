
package com.example.medvaultai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    private TextView userName;
    private TextView profileInitial;
    private TextView myProfileInitial;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();

        FirebaseUser user = mAuth.getCurrentUser();

        // Check whether the user is signed in
        if (user == null) {
            openLogin();
            return;
        }

        setContentView(R.layout.activity_main);
        findViewById(R.id.navUpload).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, UploadReportActivity.class);
            startActivity(intent);
        });

        // Connect dashboard views
        userName = findViewById(R.id.userName);
        profileInitial = findViewById(R.id.profileInitial);
        myProfileInitial = findViewById(R.id.myProfileInitial);

        // Get current user's name
        String name = user.getDisplayName();

        if (name == null || name.trim().isEmpty()) {
            name = "User";
        }

        // Display user's name
        userName.setText("Welcome, " + name + "!");

        // Get first letter of user's name
        String initial = name.trim()
                .substring(0, 1)
                .toUpperCase();

        profileInitial.setText(initial);
        myProfileInitial.setText(initial);

        findViewById(R.id.navReports).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ReportsActivity.class);
            startActivity(intent);
        });


        // Open Profile screen
        findViewById(R.id.navProfile).setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    ProfileActivity.class
            );
            startActivity(intent);
        });
    }

    private void openLogin() {

        Intent intent = new Intent(
                MainActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
