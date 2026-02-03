package com.example.unifindhubapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ViewItemsActivity extends AppCompatActivity {

    private RecyclerView recyclerViewItems;
    private Button buttonLostItems, buttonFoundItems;

    private ItemAdapter itemAdapter;
    private final List<ReportItem> itemList = new ArrayList<>();
    private final List<ReportItem> filteredList = new ArrayList<>();

    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_items);

        Log.d("ViewItemsActivity", "Activity started");

        // Firebase
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        recyclerViewItems = findViewById(R.id.recyclerViewItems);
        buttonLostItems = findViewById(R.id.buttonLostItems);
        buttonFoundItems = findViewById(R.id.buttonFoundItems);

        recyclerViewItems.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewItems.setHasFixedSize(true);

        itemAdapter = new ItemAdapter(filteredList, item -> {
            Intent intent = new Intent(ViewItemsActivity.this, ItemDetailActivity.class);
            intent.putExtra("itemId", item.getItemId());
            startActivity(intent);
        });

        recyclerViewItems.setAdapter(itemAdapter);

        buttonLostItems.setOnClickListener(v -> {
            filterItems("lost");
            updateButtonStates("lost");
        });

        buttonFoundItems.setOnClickListener(v -> {
            filterItems("found");
            updateButtonStates("found");
        });

        loadAllItems();
    }

    private void loadAllItems() {
        mDatabase.child("items")
                .orderByChild("timestamp")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        itemList.clear();

                        for (DataSnapshot ds : snapshot.getChildren()) {
                            ReportItem item = ds.getValue(ReportItem.class);
                            if (item != null) {
                                itemList.add(item);
                            }
                        }

                        Collections.sort(itemList,
                                (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

                        filterItems("all");
                        updateButtonStates("all");
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(ViewItemsActivity.this,
                                error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void filterItems(String filterType) {
        filteredList.clear();

        for (ReportItem item : itemList) {
            if (filterType.equals("all")) {
                filteredList.add(item);
            } else if (item.getType() != null && item.getType().equals(filterType)) {
                filteredList.add(item);
            }
        }

        itemAdapter.notifyDataSetChanged();

        if (filteredList.isEmpty()) {
            Toast.makeText(this, "No " + filterType + " items found", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateButtonStates(String selected) {

        buttonLostItems.setBackgroundTintList(
                ContextCompat.getColorStateList(this, R.color.gray_light));
        buttonFoundItems.setBackgroundTintList(
                ContextCompat.getColorStateList(this, R.color.gray_light));

        buttonLostItems.setTextColor(ContextCompat.getColor(this, R.color.black));
        buttonFoundItems.setTextColor(ContextCompat.getColor(this, R.color.black));

        if ("lost".equals(selected)) {
            buttonLostItems.setBackgroundTintList(
                    ContextCompat.getColorStateList(this, R.color.red));
            buttonLostItems.setTextColor(ContextCompat.getColor(this, R.color.white));
        }

        if ("found".equals(selected)) {
            buttonFoundItems.setBackgroundTintList(
                    ContextCompat.getColorStateList(this, R.color.green));
            buttonFoundItems.setTextColor(ContextCompat.getColor(this, R.color.white));
        }
    }

    public void goBack(View view) {
        finish();
    }
}
