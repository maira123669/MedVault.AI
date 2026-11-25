
package com.example.medvaultai;

import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class UploadReportActivity extends AppCompatActivity {

    private TextView selectedFileName;
    private MaterialButton uploadReportButton;

    private Uri selectedFileUri;
    private String selectedFileMimeType;

    private FirebaseFirestore db;
    private String userId;

    private final ActivityResultLauncher<String[]> filePicker =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri != null) {
                            selectedFileUri = uri;

                            selectedFileMimeType =
                                    getContentResolver().getType(uri);

                            selectedFileName.setText(getFileName(uri));
                            uploadReportButton.setEnabled(true);
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_report);

        selectedFileName = findViewById(R.id.selectedFileName);
        uploadReportButton = findViewById(R.id.uploadReportButton);

        MaterialButton chooseReportButton =
                findViewById(R.id.chooseReportButton);

        db = FirebaseFirestore.getInstance();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }

        userId = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        uploadReportButton.setEnabled(false);

        chooseReportButton.setOnClickListener(v ->
                filePicker.launch(new String[]{
                        "application/pdf",
                        "image/*"
                })
        );

        uploadReportButton.setOnClickListener(v -> saveReport());
    }

    private String getFileName(Uri uri) {

        String name = "Medical_Report";

        try (Cursor cursor = getContentResolver()
                .query(uri, null, null, null, null)) {

            if (cursor != null &&
                    cursor.moveToFirst()) {

                int index = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                );

                if (index >= 0) {
                    name = cursor.getString(index);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return name;
    }

    private void saveReport() {

        if (selectedFileUri == null) {
            Toast.makeText(this,
                    "Please select a report first",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        uploadReportButton.setEnabled(false);
        uploadReportButton.setText("Saving...");

        String fileName = getFileName(selectedFileUri);

        try {

            File reportsFolder = new File(
                    getFilesDir(), "medical_reports"
            );

            if (!reportsFolder.exists()) {
                reportsFolder.mkdirs();
            }

            String uniqueName =
                    UUID.randomUUID().toString() + "_" + fileName;

            File destinationFile =
                    new File(reportsFolder, uniqueName);

            try (InputStream input =
                         getContentResolver()
                                 .openInputStream(selectedFileUri);

                 FileOutputStream output =
                         new FileOutputStream(destinationFile)) {

                if (input == null) {
                    throw new Exception("Unable to open selected file");
                }

                byte[] buffer = new byte[8192];
                int length;

                while ((length = input.read(buffer)) > 0) {
                    output.write(buffer, 0, length);
                }
            }

            Map<String, Object> report = new HashMap<>();

            report.put("fileName", fileName);
            report.put("filePath", destinationFile.getAbsolutePath());
            report.put("mimeType", selectedFileMimeType);
            report.put("createdAt", FieldValue.serverTimestamp());
            report.put("status", "Saved");

            db.collection("users")
                    .document(userId)
                    .collection("reports")
                    .add(report)
                    .addOnSuccessListener(documentReference -> {

                        Toast.makeText(this,
                                "Report saved successfully!",
                                Toast.LENGTH_LONG).show();

                        finish();
                    })
                    .addOnFailureListener(e -> {

                        destinationFile.delete();

                        uploadReportButton.setEnabled(true);
                        uploadReportButton.setText("Save Report");

                        Toast.makeText(this,
                                "Database error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });

        } catch (Exception e) {

            uploadReportButton.setEnabled(true);
            uploadReportButton.setText("Save Report");

            Toast.makeText(this,
                    "File saving failed: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
