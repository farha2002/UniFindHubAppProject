package com.example.unifindhubapp;

import android.content.Context;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import android.app.NotificationManager;

import com.example.unifindhubapp.R;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;
import java.util.Map;

public class NotificationHelper {

    private static final String CHANNEL_ID = "unifindhub_notifications";

    public static void sendNewFoundItemNotification(String itemName, String reporterName) {
        DatabaseReference database = FirebaseDatabase.getInstance().getReference();
        String notificationId = database.child("notifications").push().getKey();

        if (notificationId != null) {
            Map<String, Object> notification = new HashMap<>();
            notification.put("notificationId", notificationId);
            notification.put("type", "new_found_item");
            notification.put("title", "New Found Item!");
            notification.put("message", reporterName + " found: " + itemName);
            notification.put("timestamp", System.currentTimeMillis());
            notification.put("read", false);

            // Save notification in DB
            database.child("notifications").child(notificationId).setValue(notification);

            // Send FCM notification to all users via topic
            sendFCMToAllUsers(notification);
        }
    }

    private static void sendFCMToAllUsers(Map<String, Object> notification) {
        // Create the FCM payload
        Map<String, String> dataPayload = new HashMap<>();
        dataPayload.put("type", (String) notification.get("type"));
        dataPayload.put("message", (String) notification.get("message"));

        com.google.firebase.messaging.FirebaseMessaging.getInstance()
                .send(new com.google.firebase.messaging.RemoteMessage.Builder(
                        "allUsers@fcm.googleapis.com") // special topic address
                        .setMessageId(String.valueOf(System.currentTimeMillis()))
                        .setData(dataPayload)
                        .build());

        Log.d("UniFindHubFCM", "FCM sent to all users");
    }

    // Optional: local notification (for testing)
    public static void createLocalNotification(Context context, String title, String message) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        int notificationId = (int) System.currentTimeMillis();
        if (notificationManager != null) {
            notificationManager.notify(notificationId, builder.build());
        }
    }
}
