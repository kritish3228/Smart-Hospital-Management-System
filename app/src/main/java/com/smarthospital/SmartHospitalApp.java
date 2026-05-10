package com.smarthospital;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.FirebaseDatabase;

public class SmartHospitalApp extends Application {

    public static final String CHANNEL_ID_APPOINTMENTS = "appointments_channel";
    public static final String CHANNEL_ID_EMERGENCY = "emergency_channel";
    public static final String CHANNEL_ID_ORDERS = "orders_channel";
    public static final String CHANNEL_ID_GENERAL = "general_channel";

    public static final String DB_URL =
            "https://smart-hospital-system-b37c2-default-rtdb.asia-southeast1.firebasedatabase.app";

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);
        try {
            FirebaseDatabase.getInstance(DB_URL).setPersistenceEnabled(true);
        } catch (Exception ignored) {}
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) return;
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID_APPOINTMENTS, "Appointments", NotificationManager.IMPORTANCE_HIGH));
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID_EMERGENCY, "Emergency Alerts", NotificationManager.IMPORTANCE_MAX));
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID_ORDERS, "Medicine Orders", NotificationManager.IMPORTANCE_DEFAULT));
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID_GENERAL, "General", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }
}