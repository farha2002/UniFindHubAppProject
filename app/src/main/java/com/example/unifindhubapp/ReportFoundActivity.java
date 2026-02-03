package com.example.unifindhubapp;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.graphics.Color;

import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.ByteArrayOutputStream;

public class ReportFoundActivity extends AppCompatActivity {

    private static final int REQUEST_CAMERA = 100;
    private static final int REQUEST_MAP = 101;

    // UI
    private EditText editTextItemName, editTextDescription;
    private TextView textViewLocation, textViewContactInfo;
    private ImageView imageViewItem;
    private Button buttonRemovePhoto;

    // Data
    private Bitmap capturedBitmap;
    private String uploadedImageBase64 = "";
    private String selectedLocationName = "";

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_found);

        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        loadUserContactInfo();
        checkPermissions();
    }

    private void initializeViews() {
        editTextItemName = findViewById(R.id.editTextItemName);
        editTextDescription = findViewById(R.id.editTextDescription);
        textViewLocation = findViewById(R.id.textViewLocation);
        textViewContactInfo = findViewById(R.id.textViewContactInfo);
        imageViewItem = findViewById(R.id.imageViewItem);
        buttonRemovePhoto = findViewById(R.id.buttonRemovePhoto);

        textViewLocation.setText("Tap to select location");
    }

    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
        }
    }

    // ================= LOAD USER CONTACT =================

    private void loadUserContactInfo() {
        mDatabase.child("users").child(currentUser.getUid())
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String fullName = snapshot.child("fullName").getValue(String.class);
                            String phone = snapshot.child("phone").getValue(String.class);
                            String email = snapshot.child("email").getValue(String.class);

                            String contactInfo = fullName + "\n" + phone + "\n" + email;
                            textViewContactInfo.setText(contactInfo);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                        textViewContactInfo.setText("Failed to load contact info");
                    }
                });
    }

    // ================= BUTTON ACTIONS =================

    public void goBack(View view) {
        onBackPressed();
    }

    public void openMapPicker(View view) {
        Intent intent = new Intent(this, MapPickerActivity.class);
        startActivityForResult(intent, REQUEST_MAP);
    }

    public void takePhoto(View view) {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        startActivityForResult(intent, REQUEST_CAMERA);
    }

    public void removePhoto(View view) {
        capturedBitmap = null;
        uploadedImageBase64 = "";
        imageViewItem.setImageResource(R.drawable.ic_camera);
        buttonRemovePhoto.setVisibility(View.GONE);
    }

    // ================= SUBMIT REPORT =================

    public void submitReport(View view) {
        String itemName = editTextItemName.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();

        if (TextUtils.isEmpty(itemName)) {
            editTextItemName.setError("Required");
            return;
        }
        if (TextUtils.isEmpty(description)) {
            editTextDescription.setError("Required");
            return;
        }
        if (TextUtils.isEmpty(selectedLocationName)) {
            Toast.makeText(this, "Please select location", Toast.LENGTH_SHORT).show();
            return;
        }

        if (capturedBitmap != null) {
            uploadedImageBase64 = bitmapToBase64(capturedBitmap);
        }

        // Fetch reporter info
        mDatabase.child("users").child(currentUser.getUid())
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String fullName = snapshot.child("fullName").getValue(String.class);
                            String phone = snapshot.child("phone").getValue(String.class);

                            // Generate item ID
                            String itemId = mDatabase.child("items").push().getKey();
                            if (itemId == null) {
                                Toast.makeText(ReportFoundActivity.this,
                                        "Failed to generate item ID", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            // Build ReportItem
                            ReportItem item = new ReportItem(
                                    itemId,
                                    itemName,
                                    description,
                                    "found",
                                    selectedLocationName,
                                    currentUser.getUid(),
                                    fullName != null ? fullName : "Anonymous",
                                    phone != null ? phone : ""
                            );
                            item.setImageUrl(uploadedImageBase64);

                            // Save report and update FoundCount
                            saveReportAndUpdateCount(itemId, item);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                        Toast.makeText(ReportFoundActivity.this,
                                "Failed to load user data", Toast.LENGTH_SHORT).show();
                    }
                });
    }


    private void saveReportAndUpdateCount(String itemId, ReportItem item) {
        // Save report
        mDatabase.child("items").child(itemId).setValue(item.toMap())
                .addOnSuccessListener(unused -> {
                    // Update FoundCount
                    DatabaseReference countRef = mDatabase.child("users")
                            .child(currentUser.getUid())
                            .child("FoundCount");

                    countRef.get().addOnSuccessListener(snapshot -> {
                        long currentCount = 0;
                        if (snapshot.exists() && snapshot.getValue() != null) {
                            try {
                                currentCount = Long.parseLong(snapshot.getValue().toString());
                            } catch (NumberFormatException ignored) {}
                        }
                        countRef.setValue(currentCount + 1)
                                .addOnSuccessListener(unused1 -> {
                                    Toast.makeText(ReportFoundActivity.this,
                                            "Found report submitted successfully!",
                                            Toast.LENGTH_SHORT).show();

// SHOW NOTIFICATION (Lab 6 practice)
                                    showSuccessNotification();

// Go back to MainActivity
                                    Intent intent = new Intent(ReportFoundActivity.this, MainActivity.class);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                                    startActivity(intent);
                                    finish();

                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(ReportFoundActivity.this,
                                            "Failed to update FoundCount: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show();
                                });
                    }).addOnFailureListener(e -> {
                        Toast.makeText(ReportFoundActivity.this,
                                "Failed to retrieve FoundCount: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ReportFoundActivity.this,
                            "Failed to submit report: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }


    //Notification
    private void showSuccessNotification() {

        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        String CHANNEL_ID = "UNIFINDHUB_FOUND_CHANNEL";

        // Create Notification Channel (Android O+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @SuppressLint("WrongConstant")
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Found Item Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notification for successful found item report");
            channel.enableLights(true);
            channel.setLightColor(Color.GREEN);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 1000, 500, 1000});

            notificationManager.createNotificationChannel(channel);
        }

        // Open MainActivity when notification tapped
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_app_logo)
                        .setContentTitle("Report Submitted Successfully")
                        .setContentText("Thank you for reporting a found item.")
                        .setContentInfo("UniFindHub")
                        .setAutoCancel(true)
                        .setDefaults(Notification.DEFAULT_ALL)
                        .setWhen(System.currentTimeMillis())
                        .setContentIntent(pendingIntent);

        notificationManager.notify(1001, builder.build());
    }


    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos);
        byte[] byteArray = baos.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }

    // ================= RESULT HANDLING =================

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != Activity.RESULT_OK || data == null) return;

        if (requestCode == REQUEST_CAMERA) {
            capturedBitmap = (Bitmap) data.getExtras().get("data");
            if (capturedBitmap != null) {
                imageViewItem.setImageBitmap(capturedBitmap);
                buttonRemovePhoto.setVisibility(View.VISIBLE);
            }
        } else if (requestCode == REQUEST_MAP) {
            selectedLocationName = data.getStringExtra("locationName");
            textViewLocation.setText(!TextUtils.isEmpty(selectedLocationName)
                    ? selectedLocationName
                    : "Location selected");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == REQUEST_CAMERA) {
            if (grantResults.length == 0 || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Camera permission is required", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
