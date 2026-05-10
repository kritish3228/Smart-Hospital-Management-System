# Smart Hospital System — Android App

## Tech Stack
- Native Android (Java)
- XML Layouts (Material Design 3)
- Firebase Authentication + Realtime Database
- Google Maps SDK
- Firebase Cloud Messaging (Push Notifications)

## Setup Instructions

### 1. Firebase Setup
1. Create a project at https://console.firebase.google.com
2. Add Android app with package name: `com.smarthospital`
3. Download `google-services.json` → place in `app/` folder
4. Enable **Authentication → Email/Password**
5. Enable **Realtime Database** → start in test mode
6. Copy rules from `firebase-database-rules.json` into your database rules

### 2. Google Maps API Key
1. Go to https://console.cloud.google.com
2. Enable **Maps SDK for Android**
3. Create an API key
4. In `app/build.gradle` replace:
   ```
   manifestPlaceholders = [MAPS_API_KEY: "YOUR_GOOGLE_MAPS_API_KEY"]
   ```

### 3. JitPack (for MPAndroidChart)
Add to `settings.gradle`:
```groovy
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

### 4. Build & Run
- Open in Android Studio Hedgehog or newer
- Sync Gradle
- Run on device/emulator (API 24+)

## App Architecture

### Role-Based Authentication Flow
```
Splash → check Firebase Auth
  ├── Not logged in → Login → RoleSelection → Register
  └── Logged in → route by role:
        ├── patient  → PatientDashboard
        ├── doctor   → DoctorDashboard
        ├── admin    → AdminDashboard
        └── pharmacy → PharmacyDashboard
```

### Patient Features
- Profile setup with medical history
- Book appointments with doctor selection, calendar & time slots
- Order medicines with cart & delivery address
- Emergency SOS with Google Maps, countdown, call 112
- Medical records (prescriptions, appointments, orders)

### Doctor / Medical Staff Features
- Today's Schedule dashboard (stats: total/completed/pending)
- Expandable shift cards (Morning/Afternoon/Night) with patient tasks
- Priority-colored patient cards (HIGH=red, MEDIUM=yellow, LOW=green)
- Schedule Calendar with date picker
- Appointment management (confirm/complete/cancel/reschedule)
- Prescribe medicines with multi-item prescription forms
- Patient detail view with admit/discharge actions

### Admin Features
- Real-time stats: staff count, active emergency alerts
- Approve/reject leave requests
- Approve/reject transfer requests
- Approve reschedule requests
- Manage and approve staff accounts

### Pharmacy Features
- Inventory management (add/edit/delete medicines)
- Order processing (Pending → Processing → Out for Delivery → Delivered)
- Low-stock alerts (stock < 10 highlighted in red)

## Firebase Database Structure
```
/users/{uid}
/patients/{uid}
/doctors/{uid}
/admins/{uid}
/pharmacies/{uid}
/appointments/{appointmentId}
/prescriptions/{prescriptionId}
/medicines/{medicineId}
/orders/{orderId}
/shifts/{shiftId}
/emergency_alerts/{alertId}
/leave_requests/{requestId}
/transfer_requests/{requestId}
/notifications/{uid}/{notifId}
```

## File Count
- Java files: 43
- XML layouts: 43
- Drawable XMLs: 33
- Menu XMLs: 4
- Value XMLs: 5
