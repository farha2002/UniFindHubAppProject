package com.example.unifindhubapp;

import android.graphics.Bitmap;

public class ReportItem {
    private String itemId;
    private String itemName;
    private String description;
    private String type; // "lost" or "found"
    private String locationName;
    private String reporterId;
    private String reporterName;
    private String reporterPhone;
    private String imageUrl;
    private long timestamp;
    private Bitmap localImageBitmap;

    // Default constructor for Firebase
    public ReportItem() {}

    // Constructor with 8 parameters (exactly what you need)
    public ReportItem(String itemId, String itemName, String description,
                      String type, String locationName,
                      String reporterId, String reporterName, String reporterPhone) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.description = description;
        this.type = type;
        this.locationName = locationName;
        this.reporterId = reporterId;
        this.reporterName = reporterName;
        this.reporterPhone = reporterPhone;
        this.timestamp = System.currentTimeMillis();
    }

    // For Firebase saving
    public java.util.Map<String, Object> toMap() {
        java.util.HashMap<String, Object> map = new java.util.HashMap<>();
        map.put("itemId", itemId);
        map.put("itemName", itemName);
        map.put("description", description);
        map.put("type", type);
        map.put("locationName", locationName);
        map.put("reporterId", reporterId);
        map.put("reporterName", reporterName);
        map.put("reporterPhone", reporterPhone);
        map.put("imageUrl", imageUrl);
        map.put("timestamp", timestamp);
        return map;
    }

    // Getters and setters only
    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }

    public String getReporterId() { return reporterId; }
    public void setReporterId(String reporterId) { this.reporterId = reporterId; }

    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }

    public String getReporterPhone() { return reporterPhone; }
    public void setReporterPhone(String reporterPhone) { this.reporterPhone = reporterPhone; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public Bitmap getLocalImageBitmap() { return localImageBitmap; }
    public void setLocalImageBitmap(Bitmap bitmap) { this.localImageBitmap = bitmap; }
}

