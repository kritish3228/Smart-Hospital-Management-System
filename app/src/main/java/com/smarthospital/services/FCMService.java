package com.smarthospital.services;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.smarthospital.R;
import com.smarthospital.SmartHospitalApp;
import com.smarthospital.activities.SplashActivity;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;
import java.util.Map;
import java.util.Random;

public class FCMService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        // Save FCM token to Firebase when refreshed
        String uid = FirebaseHelper.getInstance().getCurrentUserId();
        if (uid != null) {
            FirebaseHelper.getInstance().getUsersRef()
                    .child(uid).child("fcmToken").setValue(token);
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        String title = "HealthCare App";
        String body = "You have a new notification";
        String channelId = SmartHospitalApp.CHANNEL_ID_GENERAL;

        // From notification payload
        if (remoteMessage.getNotification() != null) {
            title = remoteMessage.getNotification().getTitle() != null
                    ? remoteMessage.getNotification().getTitle() : title;
            body = remoteMessage.getNotification().getBody() != null
                    ? remoteMessage.getNotification().getBody() : body;
        }

        // From data payload
        Map<String, String> data = remoteMessage.getData();
        if (!data.isEmpty()) {
            if (data.containsKey("title")) title = data.get("title");
            if (data.containsKey("body")) body = data.get("body");
            String type = data.get("type");
            if (type != null) {
                switch (type) {
                    case "appointment":
                        channelId = SmartHospitalApp.CHANNEL_ID_APPOINTMENTS;
                        break;
                    case "emergency":
                        channelId = SmartHospitalApp.CHANNEL_ID_EMERGENCY;
                        break;
                    case "order":
                        channelId = SmartHospitalApp.CHANNEL_ID_ORDERS;
                        break;
                }
            }
        }

        showNotification(title, body, channelId);
    }

    private void showNotification(String title, String body, String channelId) {
        Intent intent = new Intent(this, SplashActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_hospital_logo)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setPriority(channelId.equals(SmartHospitalApp.CHANNEL_ID_EMERGENCY)
                        ? NotificationCompat.PRIORITY_MAX
                        : NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body));

        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(new Random().nextInt(1000), builder.build());
        }
    }
}
