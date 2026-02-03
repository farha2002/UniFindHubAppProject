package com.example.unifindhubapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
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
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;


public class ReportLostActivity extends AppCompatActivity {

    private static final int REQUEST_GALLERY = 1;
    private static final int REQUEST_MAP = 2;

    // REMOVED: editTextDate, editTextTime, editTextReward
    private EditText editTextItemName, editTextDescription;
    private TextView textViewLocation, textViewContactInfo;
    private ImageView imageViewItem;
    private Button buttonRemovePhoto;

    private String selectedLocationName = "";
    private double selectedLatitude = 0.0;
    private double selectedLongitude = 0.0;

    private String uploadedImageBase64 = "";
    private Bitmap uploadedBitmap = null;

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_lost);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize views
        initializeViews();

        // Load user contact info
        loadUserContactInfo();
    }

    private void initializeViews() {
        editTextItemName = findViewById(R.id.editTextItemName);
        editTextDescription = findViewById(R.id.editTextDescription);
        textViewLocation = findViewById(R.id.textViewLocation);
        textViewContactInfo = findViewById(R.id.textViewContactInfo);
        imageViewItem = findViewById(R.id.imageViewItem);
        buttonRemovePhoto = findViewById(R.id.buttonRemovePhoto);

        // Set default location text
        textViewLocation.setText("Tap to select location");
    }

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

    // ============ Button Click Handlers ============

    public void goBack(View view) {
        onBackPressed();
    }

    public void openMapPicker(View view) {
        Intent intent = new Intent(this, MapPickerActivity.class);
        startActivityForResult(intent, REQUEST_MAP);
    }

    public void uploadPhoto(View view) {

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                        REQUEST_GALLERY);
            } else {
                openGallery();
            }

        } else {
            // Android 12 and below
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                        REQUEST_GALLERY);
            } else {
                openGallery();
            }
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "Select Image"), REQUEST_GALLERY);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_GALLERY) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                Toast.makeText(this,
                        "Gallery permission is required to upload photo",
                        Toast.LENGTH_LONG).show();
            }
        }
    }


    public void removePhoto(View view) {
        uploadedImageBase64 = "";
        uploadedBitmap = null;
        imageViewItem.setImageResource(R.drawable.ic_gallery);
        buttonRemovePhoto.setVisibility(View.GONE);
        Toast.makeText(this, "Photo removed", Toast.LENGTH_SHORT).show();
    }

    public void submitReport(View view) {
        // Validate inputs
        if (!validateInputs()) {
            return;
        }

        // Get user data
        mDatabase.child("users").child(currentUser.getUid())
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String fullName = snapshot.child("fullName").getValue(String.class);
                            String phone = snapshot.child("phone").getValue(String.class);

                            // Create report item
                            String itemId = mDatabase.child("items").push().getKey();
                            ReportItem item = new ReportItem(
                                    itemId,
                                    editTextItemName.getText().toString().trim(),
                                    editTextDescription.getText().toString().trim(),
                                    "lost",
                                    selectedLocationName,
                                    currentUser.getUid(),
                                    fullName,
                                    phone
                            );

                            // Set image
                            item.setImageUrl(uploadedImageBase64);

                            // Save to database
                            saveReportToDatabase(itemId, item);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                        Toast.makeText(ReportLostActivity.this,
                                "Failed to load user data", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean validateInputs() {
        String itemName = editTextItemName.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();

        if (TextUtils.isEmpty(itemName)) {
            editTextItemName.setError("Item name is required");
            editTextItemName.requestFocus();
            return false;
        }

        if (TextUtils.isEmpty(description)) {
            editTextDescription.setError("Description is required");
            editTextDescription.requestFocus();
            return false;
        }

        if (selectedLatitude == 0.0 && selectedLongitude == 0.0) {
            Toast.makeText(this, "Please select a location", Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }


    private void saveReportToDatabase(String itemId, ReportItem item) {
        // Show loading
        showLoading(true);

        mDatabase.child("items").child(itemId).setValue(item.toMap())
                .addOnCompleteListener(task -> {
                    showLoading(false);

                    if (task.isSuccessful()) {
                        Toast.makeText(ReportLostActivity.this,
                                "Lost report submitted successfully!", Toast.LENGTH_SHORT).show();

                        // SHOW NOTIFICATION (Lab 6 practice)
                        showLostReportNotification();

                        // Go back to MainActivity
                        Intent intent = new Intent(ReportLostActivity.this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        startActivity(intent);
                        finish();
                } else {
                        Toast.makeText(ReportLostActivity.this,
                                "Failed to submit report: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    //Notification
    private void showLostReportNotification() {

        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        String CHANNEL_ID = "UNIFINDHUB_LOST_CHANNEL";

        // Create notification channel (Android O+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @SuppressLint("WrongConstant")
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Lost Item Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notification for successful lost item report");
            channel.enableLights(true);
            channel.setLightColor(Color.GREEN);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 1000, 500, 1000});

            notificationManager.createNotificationChannel(channel);
        }

        // Open MainActivity when tapped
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
                        .setContentTitle("Lost Report Submitted")
                        .setContentText("Your lost item report has been submitted successfully.")
                        .setContentInfo("UniFindHub")
                        .setAutoCancel(true)
                        .setDefaults(Notification.DEFAULT_ALL)
                        .setWhen(System.currentTimeMillis())
                        .setContentIntent(pendingIntent);

        notificationManager.notify(2001, builder.build());
    }



    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == Activity.RESULT_OK) {
            if (requestCode == REQUEST_GALLERY && data != null) {
                // Handle gallery result
                Uri selectedImageUri = data.getData();
                if (selectedImageUri != null) {
                    try {
                        InputStream inputStream = getContentResolver().openInputStream(selectedImageUri);
                        Bitmap bitmap = BitmapFactory.decodeStream(inputStream);

                        if (bitmap != null) {
                            uploadedBitmap = bitmap;
                            imageViewItem.setImageBitmap(bitmap);
                            buttonRemovePhoto.setVisibility(View.VISIBLE);

                            // Convert to Base64 for Firebase
                            uploadedImageBase64 = bitmapToBase64(bitmap);
                        }
                    } catch (IOException e) {
                        Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
                    }
                }
            } else if (requestCode == REQUEST_MAP && data != null) {
                // Handle map picker result
                selectedLatitude = data.getDoubleExtra("latitude", 0.0);
                selectedLongitude = data.getDoubleExtra("longitude", 0.0);
                selectedLocationName = data.getStringExtra("locationName");

                if (!TextUtils.isEmpty(selectedLocationName)) {
                    textViewLocation.setText(selectedLocationName);
                } else {
                    textViewLocation.setText("Location selected");
                }
            }
        }
    }

    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }

    private void showLoading(boolean show) {
        // Implement loading indicator
    }
}