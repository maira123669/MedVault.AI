
package com.example.medvaultai;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private SharedPreferences preferences;
    private DocumentReference profileRef;

    private TextView profileName, profileEmail, profileAvatar;
    private TextView completionText;
    private TextView bloodGroupText, genderText, dobText, cityText;
    private TextView allergiesText, conditionsText;
    private TextView emergencyNameText, emergencyPhoneText;

    private ProgressBar profileProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            openLogin();
            return;
        }

        preferences = getSharedPreferences(
                "profile_" + user.getUid(),
                MODE_PRIVATE
        );

        profileRef = db.collection("users")
                .document(user.getUid())
                .collection("profile")
                .document("data");

        // Connect XML views
        profileName = findViewById(R.id.profileName);
        profileEmail = findViewById(R.id.profileEmail);
        profileAvatar = findViewById(R.id.profileAvatar);

        completionText = findViewById(R.id.completionText);
        profileProgress = findViewById(R.id.profileProgress);

        bloodGroupText = findViewById(R.id.bloodGroupText);
        genderText = findViewById(R.id.genderText);
        dobText = findViewById(R.id.dobText);
        cityText = findViewById(R.id.cityText);

        allergiesText = findViewById(R.id.allergiesText);
        conditionsText = findViewById(R.id.conditionsText);

        emergencyNameText = findViewById(R.id.emergencyNameText);
        emergencyPhoneText = findViewById(R.id.emergencyPhoneText);

        // Connect buttons
        TextView editProfileButton =
                findViewById(R.id.editProfileButton);

        MaterialButton editPersonalButton =
                findViewById(R.id.editPersonalButton);

        MaterialButton editMedicalButton =
                findViewById(R.id.editMedicalButton);

        MaterialButton editEmergencyButton =
                findViewById(R.id.editEmergencyButton);

        MaterialButton logoutButton =
                findViewById(R.id.logoutButton);

        editProfileButton.setOnClickListener(v -> editName());
        editPersonalButton.setOnClickListener(v -> editPersonal());
        editMedicalButton.setOnClickListener(v -> editMedical());
        editEmergencyButton.setOnClickListener(v -> editEmergency());
        logoutButton.setOnClickListener(v -> confirmLogout());

        loadProfile();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mAuth != null && mAuth.getCurrentUser() != null
                && profileRef != null) {
            loadProfile();
        }
    }

    // Load profile from local cache first, then Firestore
    private void loadProfile() {

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            openLogin();
            return;
        }

        String name = user.getDisplayName();

        if (name == null || name.trim().isEmpty()) {
            name = preferences.getString("name", "User");
        }

        profileName.setText(name);
        profileEmail.setText(user.getEmail());

        profileAvatar.setText(
                name.trim().substring(0, 1).toUpperCase()
        );

        updateProfileViews();

        profileRef.get().addOnSuccessListener(document -> {

            if (document.exists()) {

                Map<String, Object> data = document.getData();

                if (data != null) {

                    SharedPreferences.Editor editor =
                            preferences.edit();

                    for (String key : data.keySet()) {

                        Object value = data.get(key);

                        if (value instanceof String) {
                            editor.putString(key, (String) value);
                        }
                    }

                    editor.apply();

                    String savedName = document.getString("name");

                    if (savedName != null &&
                            !savedName.trim().isEmpty()) {

                        profileName.setText(savedName);

                        profileAvatar.setText(
                                savedName.trim()
                                        .substring(0, 1)
                                        .toUpperCase()
                        );
                    }

                    updateProfileViews();
                }
            }

        }).addOnFailureListener(e -> {

            Toast.makeText(
                    this,
                    "Could not sync profile. Showing saved information.",
                    Toast.LENGTH_SHORT
            ).show();

        });
    }

    private void updateProfileViews() {

        bloodGroupText.setText(
                "Blood Group: " + getValue("blood")
        );

        genderText.setText(
                "Gender: " + getValue("gender")
        );

        dobText.setText(
                "Date of Birth: " + getValue("dob")
        );

        cityText.setText(
                "City: " + getValue("city")
        );

        allergiesText.setText(
                "Allergies: " + getValue("allergies")
        );

        conditionsText.setText(
                "Medical Conditions: " + getValue("conditions")
        );

        emergencyNameText.setText(
                "Contact: " + getValue("emergencyName")
        );

        emergencyPhoneText.setText(
                "Phone: " + getValue("emergencyPhone")
        );

        updateProgress();
    }

    private String getValue(String key) {
        return preferences.getString(key, "Not added");
    }

    // Save information locally and in Firestore
    private void saveProfileData(Map<String, Object> data) {

        SharedPreferences.Editor editor = preferences.edit();

        for (String key : data.keySet()) {

            Object value = data.get(key);

            if (value instanceof String) {
                editor.putString(key, (String) value);
            }
        }

        editor.apply();

        profileRef.set(data, SetOptions.merge())
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Information saved successfully",
                            Toast.LENGTH_SHORT
                    ).show();

                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Cloud save failed. Information remains on this device.",
                            Toast.LENGTH_LONG
                    ).show();

                });

        updateProfileViews();
    }

    // Editable information dialog
    private void showEditDialog(
            String title,
            String[] labels,
            String[] keys
    ) {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 10, 35, 0);

        EditText[] fields = new EditText[labels.length];

        for (int i = 0; i < labels.length; i++) {

            fields[i] = new EditText(this);
            fields[i].setHint(labels[i]);
            fields[i].setSingleLine(true);

            fields[i].setText(
                    preferences.getString(keys[i], "")
            );

            if (keys[i].equals("emergencyPhone")) {
                fields[i].setInputType(
                        InputType.TYPE_CLASS_PHONE
                );
            }

            layout.addView(fields[i]);
        }

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {

                    Map<String, Object> data = new HashMap<>();

                    for (int i = 0; i < keys.length; i++) {

                        data.put(
                                keys[i],
                                fields[i].getText()
                                        .toString().trim()
                        );
                    }

                    saveProfileData(data);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Edit user's name
    private void editName() {

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) return;

        EditText nameInput = new EditText(this);
        nameInput.setHint("Enter your full name");
        nameInput.setSingleLine(true);
        nameInput.setText(user.getDisplayName());

        new AlertDialog.Builder(this)
                .setTitle("Edit Profile Name")
                .setView(nameInput)
                .setPositiveButton("Save", (dialog, which) -> {

                    String name = nameInput.getText()
                            .toString().trim();

                    if (name.isEmpty()) {

                        Toast.makeText(
                                this,
                                "Name cannot be empty",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    UserProfileChangeRequest update =
                            new UserProfileChangeRequest.Builder()
                                    .setDisplayName(name)
                                    .build();

                    user.updateProfile(update)
                            .addOnCompleteListener(task -> {

                                if (task.isSuccessful()) {

                                    Map<String, Object> data =
                                            new HashMap<>();

                                    data.put("name", name);

                                    preferences.edit()
                                            .putString("name", name)
                                            .apply();

                                    profileRef.set(
                                            data,
                                            SetOptions.merge()
                                    ).addOnSuccessListener(unused -> {

                                        loadProfile();

                                        Toast.makeText(
                                                this,
                                                "Name updated successfully",
                                                Toast.LENGTH_SHORT
                                        ).show();

                                    }).addOnFailureListener(e -> {

                                        loadProfile();

                                        Toast.makeText(
                                                this,
                                                "Name updated locally, but cloud sync failed.",
                                                Toast.LENGTH_LONG
                                        ).show();
                                    });

                                } else {

                                    Toast.makeText(
                                            this,
                                            "Unable to update name",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void editPersonal() {

        showEditDialog(
                "Personal Information",
                new String[]{
                        "Blood Group",
                        "Gender",
                        "Date of Birth",
                        "City"
                },
                new String[]{
                        "blood",
                        "gender",
                        "dob",
                        "city"
                }
        );
    }

    private void editMedical() {

        showEditDialog(
                "Medical Information",
                new String[]{
                        "Allergies",
                        "Medical Conditions"
                },
                new String[]{
                        "allergies",
                        "conditions"
                }
        );
    }

    private void editEmergency() {

        showEditDialog(
                "Emergency Contact",
                new String[]{
                        "Contact Name",
                        "Phone Number"
                },
                new String[]{
                        "emergencyName",
                        "emergencyPhone"
                }
        );
    }

    // Calculate profile completion
    private void updateProgress() {

        String[] keys = {
                "blood",
                "gender",
                "dob",
                "city",
                "allergies",
                "conditions",
                "emergencyName",
                "emergencyPhone"
        };

        int completed = 0;

        for (String key : keys) {

            String value = preferences.getString(key, "");

            if (value != null && !value.trim().isEmpty()) {
                completed++;
            }
        }

        int percentage = completed * 100 / keys.length;

        profileProgress.setProgress(percentage);

        completionText.setText(
                percentage + "% completed"
        );
    }

    // Confirm logout
    private void confirmLogout() {

        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {

                    mAuth.signOut();
                    openLogin();

                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openLogin() {

        Intent intent = new Intent(
                ProfileActivity.this,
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
