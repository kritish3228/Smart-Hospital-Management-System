package com.smarthospital.activities.face;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.smarthospital.R;
import com.smarthospital.activities.SplashActivity;
import com.smarthospital.models.User;
import com.smarthospital.utils.FaceEmbeddingHelper;
import com.smarthospital.utils.FaceRepository;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;

import java.util.Map;

/**
 * Alternative login screen using face recognition.
 *
 * Flow:
 *  1. Load all embeddings from Firebase.
 *  2. Open FaceCameraActivity in MODE_RECOGNIZE (embeddings passed via static field).
 *  3. Camera returns the matching userId + score.
 *  4. We fetch that user's profile and create a session → route via SplashActivity.
 *
 * Add a "Login with Face" button in LoginActivity that starts this Activity.
 */
public class FaceLoginActivity extends AppCompatActivity {

    private static final int REQUEST_FACE_RECOGNIZE = 202;

    private ProgressBar progressBar;
    private TextView    tvStatus;
    private Button      btnScanFace;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_login);

        progressBar = findViewById(R.id.progressBarFaceLogin);
        tvStatus    = findViewById(R.id.tvFaceLoginStatus);
        btnScanFace = findViewById(R.id.btnScanFace);

        btnScanFace.setOnClickListener(v -> loadEmbeddingsThenScan());

        loadEmbeddingsThenScan();
    }

    private void loadEmbeddingsThenScan() {
        setLoading(true, "Loading face database…");

        FaceRepository.getInstance().loadAllEmbeddings(new FaceRepository.LoadAllCallback() {
            @Override
            public void onLoaded(Map<String, float[]> embeddings) {
                if (embeddings.isEmpty()) {
                    setLoading(false, "No faces registered in the system.");
                    return;
                }
                // Inject into static field (safe; Activity lifecycle-bound)
                FaceCameraActivity.storedEmbeddings = embeddings;
                setLoading(false, "Ready. Look at the camera.");
                openCamera();
            }

            @Override
            public void onError(Exception e) {
                setLoading(false, "Failed to load faces: " + e.getMessage());
            }
        });
    }

    private void openCamera() {
        Intent intent = new Intent(this, FaceCameraActivity.class);
        intent.putExtra(FaceCameraActivity.EXTRA_MODE, FaceCameraActivity.MODE_RECOGNIZE);
        startActivityForResult(intent, REQUEST_FACE_RECOGNIZE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != REQUEST_FACE_RECOGNIZE) return;

        if (resultCode != RESULT_OK || data == null) {
            tvStatus.setText("Recognition cancelled.");
            return;
        }

        String userId = data.getStringExtra(FaceCameraActivity.RESULT_USER_ID);
        double score  = data.getDoubleExtra(FaceCameraActivity.RESULT_SCORE, Double.MAX_VALUE);

        if (userId == null) {
            tvStatus.setText("No match found. Try again or use email/password.");
            return;
        }

        setLoading(true, "Match found (score=" + String.format("%.2f", score) + "). Signing in…");
        fetchAndCreateSession(userId);
    }

    private void fetchAndCreateSession(String userId) {
        FirebaseHelper.getInstance().getUsersRef().child(userId)
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                        if (!snapshot.exists()) {
                            setLoading(false, "User profile not found.");
                            return;
                        }
                        User user = snapshot.getValue(User.class);
                        if (user == null) {
                            setLoading(false, "Failed to read user profile.");
                            return;
                        }

                        // Create local session (no Firebase Auth sign-in for face login;
                        // if you need full Auth session, call signInWithCustomToken here.)
                        SessionManager.getInstance(FaceLoginActivity.this)
                                .createSession(
                                        user.getUid(),
                                        user.getName(),
                                        user.getEmail(),
                                        user.getRole(),
                                        user.getProfileImageUrl() != null
                                                ? user.getProfileImageUrl() : "");

                        // Re-use SplashActivity routing logic
                        Intent intent = new Intent(
                                FaceLoginActivity.this, SplashActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onCancelled(@androidx.annotation.NonNull
                                            com.google.firebase.database.DatabaseError error) {
                        setLoading(false, "DB error: " + error.getMessage());
                    }
                });
    }

    private void setLoading(boolean loading, String message) {
        runOnUiThread(() -> {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            btnScanFace.setEnabled(!loading);
            tvStatus.setText(message);
        });
    }
}
