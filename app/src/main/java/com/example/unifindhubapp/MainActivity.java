package com.example.unifindhubapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    private TextView textViewWelcome, textViewLostCount, textViewFoundCount, textViewNoRecent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // Views
        textViewWelcome = findViewById(R.id.textViewWelcome);
        textViewLostCount = findViewById(R.id.textViewLostCount);
        textViewFoundCount = findViewById(R.id.textViewFoundCount);
        textViewNoRecent = findViewById(R.id.textViewNoRecent);

        // Auth check
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Load data
        loadUserData(currentUser.getUid());
        loadItemCounts();
        loadRecentActivity();

        // FCM topic
        FirebaseMessaging.getInstance().subscribeToTopic("allUsers")
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d("UniFindHubFCM", "Subscribed to allUsers");
                    }
                });
    }

    // ================= USER DATA =================

    private void loadUserData(String userId) {
        mDatabase.child("users").child(userId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String name = snapshot.child("fullName").getValue(String.class);
                            textViewWelcome.setText(
                                    name != null ? "Welcome, " + name + "!" : "Welcome!"
                            );
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(MainActivity.this,
                                "Failed to load user data",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loadItemCounts() {
        mDatabase.child("items").orderByChild("type").equalTo("lost")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        textViewLostCount.setText(String.valueOf(snapshot.getChildrenCount()));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        textViewLostCount.setText("0");
                    }
                });

        mDatabase.child("items").orderByChild("type").equalTo("found")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        textViewFoundCount.setText(String.valueOf(snapshot.getChildrenCount()));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        textViewFoundCount.setText("0");
                    }
                });
    }

    private void loadRecentActivity() {
        mDatabase.child("items").orderByChild("timestamp").limitToLast(5)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        textViewNoRecent.setVisibility(
                                snapshot.exists() && snapshot.getChildrenCount() > 0
                                        ? View.GONE
                                        : View.VISIBLE
                        );
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        textViewNoRecent.setVisibility(View.VISIBLE);
                    }
                });
    }

    // ================= CLICK HANDLERS (REQUIRED BY XML) =================

    public void openReportFound(View view) {
        startActivity(new Intent(this, ReportFoundActivity.class));
    }

    public void openReportLost(View view) {
        startActivity(new Intent(this, ReportLostActivity.class));
    }

    public void openViewItems(View view) {
        startActivity(new Intent(this, ViewItemsActivity.class));
    }

    public void logoutUser(View view) {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    mAuth.signOut();
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("No", null)
                .show();
    }

    // ================= BACK =================

    @Override
    public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setTitle("Exit App")
                .setMessage("Are you sure you want to exit?")
                .setPositiveButton("Yes", (dialog, which) -> finishAffinity())
                .setNegativeButton("No", null)
                .show();
    }
}
