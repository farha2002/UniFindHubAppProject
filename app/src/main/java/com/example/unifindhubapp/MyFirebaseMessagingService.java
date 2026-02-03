package com.example.unifindhubapp;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "UniFindHubFCM";
    private static final String CHANNEL_ID = "unifindhub_notifications";
    private static final String CHANNEL_NAME = "UniFind Hub Notifications";
    private static final String CHANNEL_DESCRIPTION = "Notifications for lost and found items";

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        Log.d(TAG, "From: " + remoteMessage.getFrom());

        // Check if message contains a notification payload
        if (remoteMessage.getNotification() != null) {
            Log.d(TAG, "Message Notification Body: " + remoteMessage.getNotification().getBody());
            sendNotification(
                    remoteMessage.getNotification().getTitle(),
                    remoteMessage.getNotification().getBody(),
                    remoteMessage.getData()
            );
        } else if (remoteMessage.getData().size() > 0) {
            Log.d(TAG, "Message data payload: " + remoteMessage.getData());
            sendNotification(
                    "UniFind Hub",
                    remoteMessage.getData().get("message"),
                    remoteMessage.getData()
            );
        }
    }

    @Override
    public void onNewToken(String token) {
        Log.d(TAG, "Refreshed token: " + token);
        sendRegistrationToServer(token);
    }

    private void sendRegistrationToServer(String token) {
        // TODO: Implement this method to send token to your app server
        // This is where you would send the FCM token to your backend
        Log.d(TAG, "FCM Token: " + token);
    }

    private void sendNotification(String title, String messageBody, Map<String, String> data) {
        // Create intent to open MainActivity
        Intent intent = new Intent(this, MainActivity.class);

        // Add any data from the notification
        if (data != null && !data.isEmpty()) {
            for (Map.Entry<String, String> entry : data.entrySet()) {
                intent.putExtra(entry.getKey(), entry.getValue());
            }
        }

        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        // Create pending intent
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        // Create notification channel for Android O and above
        createNotificationChannel();

        // Set notification sound
        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        // Build notification
        NotificationCompat.Builder notificationBuilder =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(title != null ? title : "UniFind Hub")
                        .setContentText(messageBody)
                        .setAutoCancel(true)
                        .setSound(defaultSoundUri)
                        .setContentIntent(pendingIntent)
                        .setPriority(NotificationCompat.PRIORITY_HIGH);

        // Add large icon if available
        notificationBuilder.setLargeIcon(
                android.graphics.BitmapFactory.decodeResource(getResources(), R.drawable.ic_app_logo));

        // Add actions based on notification type
        if (data != null && data.containsKey("type")) {
            String type = data.get("type");

            if ("new_found_item".equals(type)) {
                // Add action to view found items
                Intent foundItemsIntent = new Intent(this, MainActivity.class);
                foundItemsIntent.putExtra("open_tab", "found");
                PendingIntent foundItemsPendingIntent = PendingIntent.getActivity(this, 1,
                        foundItemsIntent, PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

                notificationBuilder.addAction(
                        R.drawable.ic_view_all,
                        "View Found Items",
                        foundItemsPendingIntent
                );
            } else if ("status_update".equals(type)) {
                // Add action to view item
                if (data.containsKey("itemId")) {
                    Intent itemIntent = new Intent(this, ItemDetailActivity.class);
                    itemIntent.putExtra("itemId", data.get("itemId"));
                    PendingIntent itemPendingIntent = PendingIntent.getActivity(this, 2,
                            itemIntent, PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

                    notificationBuilder.addAction(
                            R.drawable.ic_view_all,
                            "View Item",
                            itemPendingIntent
                    );
                }
            }
        }

        // Get notification manager
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Show notification
        int notificationId = (int) System.currentTimeMillis(); // Unique ID
        notificationManager.notify(notificationId, notificationBuilder.build());
    }

    private void createNotificationChannel() {
        // Create the NotificationChannel, but only on API 26+ because
        // the NotificationChannel class is new and not in the support library
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESCRIPTION);
            channel.enableLights(true);
            channel.enableVibration(true);
            channel.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);

            // Register the channel with the system
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }
}