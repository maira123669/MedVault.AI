
package com.example.medvaultai;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.io.File;

public class ReportsActivity extends AppCompatActivity {

    private TextView reportCount;
    private TextView emptyReportsMessage;

    private MaterialCardView emptyReportsCard;
    private LinearLayout reportListContainer;

    private FirebaseFirestore db;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        reportCount = findViewById(R.id.reportCount);
        emptyReportsMessage = findViewById(R.id.emptyReportsMessage);

        emptyReportsCard = findViewById(R.id.emptyReportsCard);
        reportListContainer = findViewById(R.id.reportListContainer);

        db = FirebaseFirestore.getInstance();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }

        userId = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        MaterialButton uploadReportButton =
                findViewById(R.id.uploadReportButton);

        uploadReportButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ReportsActivity.this,
                    UploadReportActivity.class
            );

            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (db != null && userId != null) {
            loadReports();
        }
    }

    // LOAD REPORTS FROM FIRESTORE

    private void loadReports() {

        db.collection("users")
                .document(userId)
                .collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    reportListContainer.removeAllViews();

                    int total = querySnapshot.size();

                    reportCount.setText(
                            total + (total == 1 ? " Report" : " Reports")
                    );

                    if (total == 0) {

                        emptyReportsCard.setVisibility(View.VISIBLE);
                        reportListContainer.setVisibility(View.GONE);

                        emptyReportsMessage.setText(
                                "No reports uploaded yet"
                        );

                        return;
                    }

                    emptyReportsCard.setVisibility(View.GONE);
                    reportListContainer.setVisibility(View.VISIBLE);

                    for (DocumentSnapshot document :
                            querySnapshot.getDocuments()) {

                        String fileName =
                                document.getString("fileName");

                        String filePath =
                                document.getString("filePath");

                        if (fileName == null) {
                            fileName = "Medical Report";
                        }

                        addReportCard(
                                document.getId(),
                                fileName,
                                filePath
                        );
                    }
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            ReportsActivity.this,
                            "Could not load reports: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // CREATE REPORT CARD

    private void addReportCard(
            String documentId,
            String fileName,
            String filePath) {

        MaterialCardView card = new MaterialCardView(this);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, dp(14));

        card.setLayoutParams(cardParams);
        card.setRadius(dp(16));
        card.setCardElevation(dp(2));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(0xFFE2EFEB);
        card.setCardBackgroundColor(0xFFFFFFFF);

        LinearLayout content = new LinearLayout(this);

        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(16));

        // Report Icon

        TextView icon = new TextView(this);
        icon.setText("📄");
        icon.setTextSize(28);

        content.addView(icon);

        // Report Details

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        detailsParams.setMargins(dp(14), 0, dp(8), 0);

        details.setLayoutParams(detailsParams);

        TextView name = new TextView(this);
        name.setText(fileName);
        name.setTextColor(0xFF173E3B);
        name.setTextSize(15);
        name.setMaxLines(2);
        name.setEllipsize(
                android.text.TextUtils.TruncateAt.END
        );

        TextView status = new TextView(this);
        status.setText("Saved successfully");
        status.setTextColor(0xFF10988B);
        status.setTextSize(12);

        details.addView(name);
        details.addView(status);

        content.addView(details);

        // Open Button

        TextView openButton = new TextView(this);
        openButton.setText("Open");
        openButton.setTextColor(0xFF10988B);
        openButton.setTextSize(14);
        openButton.setPadding(dp(8), dp(8), dp(8), dp(8));

        content.addView(openButton);

        // Delete Button

        TextView deleteButton = new TextView(this);
        deleteButton.setText("Delete");
        deleteButton.setTextColor(0xFFD9534F);
        deleteButton.setTextSize(14);
        deleteButton.setPadding(dp(8), dp(8), dp(8), dp(8));

        content.addView(deleteButton);

        card.addView(content);

        reportListContainer.addView(card);

        // Open Report

        openButton.setOnClickListener(v ->
                openReport(filePath)
        );

        // Delete Confirmation

        deleteButton.setOnClickListener(v -> {

            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Delete Report")
                    .setMessage(
                            "Are you sure you want to delete this report?"
                    )
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (dialog, which) ->
                            deleteReport(documentId, filePath)
                    )
                    .show();
        });
    }

    // OPEN REPORT USING FILEPROVIDER

    private void openReport(String filePath) {

        if (filePath == null || filePath.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Report file path is missing",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        File file = new File(filePath);

        if (!file.exists()) {

            Toast.makeText(
                    this,
                    "Report file is not available on this device",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        try {

            Uri contentUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    file
            );

            String extension = "";

            int dot = file.getName().lastIndexOf(".");

            if (dot >= 0) {
                extension = file.getName()
                        .substring(dot + 1)
                        .toLowerCase();
            }

            String mimeType =
                    MimeTypeMap.getSingleton()
                            .getMimeTypeFromExtension(extension);

            if (mimeType == null) {
                mimeType = "*/*";
            }

            Intent intent = new Intent(Intent.ACTION_VIEW);

            intent.setDataAndType(contentUri, mimeType);

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            Toast.makeText(
                    this,
                    "No PDF or image viewer is available",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to open report: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // DELETE REPORT FROM FIRESTORE AND LOCAL STORAGE

    private void deleteReport(String documentId, String filePath) {

        db.collection("users")
                .document(userId)
                .collection("reports")
                .document(documentId)
                .delete()
                .addOnSuccessListener(unused -> {

                    // Delete corresponding local file

                    if (filePath != null && !filePath.trim().isEmpty()) {

                        File file = new File(filePath);

                        if (file.exists() && !file.delete()) {
                            Toast.makeText(
                                    this,
                                    "Database record deleted, but local file could not be deleted",
                                    Toast.LENGTH_LONG
                            ).show();
                            loadReports();
                            return;
                        }
                    }

                    Toast.makeText(
                            this,
                            "Report deleted successfully",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadReports();
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Delete failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // DP CONVERSION

    private int dp(int value) {

        return (int) (value *
                getResources().getDisplayMetrics().density);
    }
}
