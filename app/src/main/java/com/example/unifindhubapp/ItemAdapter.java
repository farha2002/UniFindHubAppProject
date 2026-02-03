package com.example.unifindhubapp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ItemViewHolder> {

    private final List<ReportItem> itemList;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(ReportItem item);
    }

    public ItemAdapter(List<ReportItem> itemList, OnItemClickListener listener) {
        this.itemList = itemList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Use the correct XML layout
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.activity_item_adapter, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        ReportItem item = itemList.get(position);
        holder.bind(item, listener);
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {

        private final ImageView imageViewItem;
        private final TextView textViewItemName;
        private final TextView textViewDescription;
        private final TextView textViewLocation;
        private final TextView textViewDate;
        private final TextView textViewTypeBadge;
        private final Button buttonView;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);

            // Use the exact IDs from your XML
            imageViewItem = itemView.findViewById(R.id.imageViewItem);
            textViewItemName = itemView.findViewById(R.id.textViewItemName);
            textViewDescription = itemView.findViewById(R.id.textViewDescription);
            textViewLocation = itemView.findViewById(R.id.textViewLocation);
            textViewDate = itemView.findViewById(R.id.textViewDate);
            textViewTypeBadge = itemView.findViewById(R.id.textViewTypeBadge);
            buttonView = itemView.findViewById(R.id.buttonViewDetails);
        }

        public void bind(final ReportItem item, final OnItemClickListener listener) {
            if (item == null) return;

            textViewItemName.setText(item.getItemName() != null ? item.getItemName() : "Unknown Item");
            textViewDescription.setText(item.getDescription() != null ? item.getDescription() : "");
            textViewLocation.setText(item.getLocationName() != null ? item.getLocationName() : "Unknown Location");

            // Format timestamp
            String dateTime = new java.text.SimpleDateFormat("MMM dd, yyyy • hh:mm a")
                    .format(new java.util.Date(item.getTimestamp()));
            textViewDate.setText(dateTime);

            // Set type badge
            if ("lost".equalsIgnoreCase(item.getType())) {
                textViewTypeBadge.setText("LOST");
                textViewTypeBadge.setBackgroundResource(R.drawable.badge_lost);
            } else {
                textViewTypeBadge.setText("FOUND");
                textViewTypeBadge.setBackgroundResource(R.drawable.badge_found);
            }

            // Load image from Base64
            if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
                try {
                    byte[] decodedString = Base64.decode(item.getImageUrl(), Base64.DEFAULT);
                    Bitmap bitmap = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                    imageViewItem.setImageBitmap(bitmap);
                } catch (Exception e) {
                    imageViewItem.setImageResource(R.drawable.ic_default_item);
                }
            } else {
                imageViewItem.setImageResource(R.drawable.ic_default_item);
            }

            buttonView.setOnClickListener(v -> {
                Context context = v.getContext();
                Intent intent = new Intent(context, ItemDetailActivity.class);
                intent.putExtra("itemId", item.getItemId()); // Pass itemId to detail activity
                context.startActivity(intent);
            });

            // Handle item click
            itemView.setOnClickListener(v -> listener.onItemClick(item));
        }

    }
}
