package com.example.unifindhubapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ItemDetailActivity extends AppCompatActivity {

    private ImageView imageViewItem, imageViewBack;
    private TextView textViewItemName, textViewDescription;
    private TextView textViewLocation, textViewDateTime, textViewReporterName;
    private TextView textViewReporterEmail; // Actually shows phone
    private TextView textViewTypeBadge;
    private Button buttonCall, buttonDelete;

    private String itemId;
    private ReportItem currentItem;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_detail);

        // Get item ID from intent
        itemId = getIntent().getStringExtra("itemId");
        if (itemId == null) {
            Toast.makeText(this, "Item not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize Firebase
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // Initialize views
        initializeViews();

        // Load item details
        loadItemDetails();
    }

    private void initializeViews() {
        imageViewBack = findViewById(R.id.imageViewBack);
        imageViewItem = findViewById(R.id.imageViewItem);
        textViewItemName = findViewById(R.id.textViewItemName);
        textViewDescription = findViewById(R.id.textViewDescription);
        textViewLocation = findViewById(R.id.textViewLocation);
        textViewDateTime = findViewById(R.id.textViewDateTime);
        textViewReporterName = findViewById(R.id.textViewReporterName);
        textViewReporterEmail = findViewById(R.id.textViewReporterEmail); // Actually phone
        textViewTypeBadge = findViewById(R.id.textViewTypeBadge);
        buttonCall = findViewById(R.id.buttonCall);
        buttonDelete = findViewById(R.id.buttonDelete);

        // Set click listeners
        imageViewBack.setOnClickListener(v -> finish());
        buttonCall.setOnClickListener(v -> callReporter());
        buttonDelete.setOnClickListener(v -> deleteItem());
    }

    private void loadItemDetails() {
        mDatabase.child("items").child(itemId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            currentItem = snapshot.getValue(ReportItem.class);
                            if (currentItem != null) {
                                displayItemDetails();
                            }
                        } else {
                            Toast.makeText(ItemDetailActivity.this, "Item not found", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        Toast.makeText(ItemDetailActivity.this, "Failed to load item details", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void displayItemDetails() {
        if (currentItem == null) return;

        // Set basic info
        textViewItemName.setText(currentItem.getItemName());
        textViewDescription.setText(currentItem.getDescription());
        textViewLocation.setText(currentItem.getLocationName());

        // Set formatted date
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault());
        textViewDateTime.setText(sdf.format(new Date(currentItem.getTimestamp())));

        // Set reporter info
        textViewReporterName.setText(currentItem.getReporterName());
        textViewReporterEmail.setText(currentItem.getReporterPhone()); // shows phone

        // Set type badge and button text safely
        if ("lost".equalsIgnoreCase(currentItem.getType())) {
            textViewTypeBadge.setText("LOST");
            textViewTypeBadge.setBackgroundResource(R.drawable.badge_lost);
            buttonCall.setText("📞 CALL OWNER");
        } else if ("found".equalsIgnoreCase(currentItem.getType())) {
            textViewTypeBadge.setText("FOUND");
            textViewTypeBadge.setBackgroundResource(R.drawable.badge_found);
            buttonCall.setText("📞 CALL REPORTER");
        } else {
            textViewTypeBadge.setText("UNKNOWN");
            buttonCall.setText("📞 CALL");
        }

        // Load image (snapped image first, then database fallback)
        loadItemImage();
    }

    private void loadItemImage() {
        if (currentItem == null) return;

        // 1️⃣ Check if the user just snapped a new image
        if (currentItem.getLocalImageBitmap() != null) {
            imageViewItem.setImageBitmap(currentItem.getLocalImageBitmap());
            return;
        }

        // 2️⃣ Otherwise, load Base64 image from database
        String base64Image = currentItem.getImageUrl();
        if (base64Image != null && !base64Image.isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(base64Image, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                imageViewItem.setImageBitmap(bitmap);
            } catch (Exception e) {
                imageViewItem.setImageResource(R.drawable.ic_default_item);
            }
        } else {
            imageViewItem.setImageResource(R.drawable.ic_default_item);
        }
    }

    private void callReporter() {
        if (currentItem == null || currentItem.getReporterPhone() == null || currentItem.getReporterPhone().isEmpty()) {
            Toast.makeText(this, "Phone number not available", Toast.LENGTH_SHORT).show();
            return;
        }

        // Sanitize phone number: keep digits and plus sign only
        String phoneNumber = currentItem.getReporterPhone().replaceAll("[^0-9+]", "");
        if (!phoneNumber.isEmpty()) {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            startActivity(intent);
        } else {
            Toast.makeText(this, "Phone number not valid", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteItem() {
        Toast.makeText(this, "Delete function not implemented", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }
}
