package com.smarthospital.utils;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.smarthospital.SmartHospitalApp;

public class FirebaseHelper {

    public static final String NODE_USERS = "users";
    public static final String NODE_PATIENTS = "patients";
    public static final String NODE_DOCTORS = "doctors";
    public static final String NODE_ADMINS = "admins";
    public static final String NODE_PHARMACIES = "pharmacies";
    public static final String NODE_APPOINTMENTS = "appointments";
    public static final String NODE_PRESCRIPTIONS = "prescriptions";
    public static final String NODE_MEDICINES = "medicines";
    public static final String NODE_ORDERS = "orders";
    public static final String NODE_SHIFTS = "shifts";
    public static final String NODE_NOTIFICATIONS = "notifications";
    public static final String NODE_EMERGENCY = "emergency_alerts";
    public static final String NODE_ROOMS = "rooms";
    public static final String NODE_LEAVE_REQUESTS = "leave_requests";
    public static final String NODE_TRANSFER_REQUESTS = "transfer_requests";

    private static FirebaseHelper instance;
    private final FirebaseDatabase database;
    private final FirebaseAuth auth;

    private FirebaseHelper() {
        database = FirebaseDatabase.getInstance(SmartHospitalApp.DB_URL);
        auth = FirebaseAuth.getInstance();
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }

    public FirebaseAuth getAuth() { return auth; }
    public FirebaseUser getCurrentUser() { return auth.getCurrentUser(); }
    public String getCurrentUserId() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }
    public DatabaseReference getDatabase() { return database.getReference(); }
    public DatabaseReference getUsersRef() { return database.getReference(NODE_USERS); }
    public DatabaseReference getPatientsRef() { return database.getReference(NODE_PATIENTS); }
    public DatabaseReference getDoctorsRef() { return database.getReference(NODE_DOCTORS); }
    public DatabaseReference getAdminsRef() { return database.getReference(NODE_ADMINS); }
    public DatabaseReference getPharmaciesRef() { return database.getReference(NODE_PHARMACIES); }
    public DatabaseReference getAppointmentsRef() { return database.getReference(NODE_APPOINTMENTS); }
    public DatabaseReference getPrescriptionsRef() { return database.getReference(NODE_PRESCRIPTIONS); }
    public DatabaseReference getMedicinesRef() { return database.getReference(NODE_MEDICINES); }
    public DatabaseReference getOrdersRef() { return database.getReference(NODE_ORDERS); }
    public DatabaseReference getShiftsRef() { return database.getReference(NODE_SHIFTS); }
    public DatabaseReference getNotificationsRef() { return database.getReference(NODE_NOTIFICATIONS); }
    public DatabaseReference getEmergencyRef() { return database.getReference(NODE_EMERGENCY); }
    public DatabaseReference getRoomsRef() { return database.getReference(NODE_ROOMS); }
    public DatabaseReference getLeaveRequestsRef() { return database.getReference(NODE_LEAVE_REQUESTS); }
    public DatabaseReference getTransferRequestsRef() { return database.getReference(NODE_TRANSFER_REQUESTS); }
    public void signOut() { auth.signOut(); }
}