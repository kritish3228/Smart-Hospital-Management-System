package com.smarthospital.activities.face;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.smarthospital.R;
import com.smarthospital.utils.FaceEmbeddingHelper;
import com.smarthospital.utils.FaceRepository;
import com.smarthospital.utils.FirebaseHelper;
import com.smarthospital.utils.SessionManager;

/**
 * Lets any logged-in user register their face.
 *
 * Flow:
 *  1. User taps "Open Camera"  → FaceCameraActivity (MODE_REGISTER)
 *  2. Camera returns embedding + thumbnail Base64 strings.
 *  3. We save to Firebase via FaceRepository.
 *
 * Launch this from the Profile screen of each role
 * (PatientProfileActivity, DoctorProfileActivity, etc.).
 */
public class FaceRegisterActivity extends AppCompatActivity {

    private static final int REQUEST_FACE_CAPTURE = 201;

    private ImageView ivThumbnail;
    private TextView  tvStatus;
    private Button    btnOpenCamera;
    private Button    btnSave;
    private ProgressBar progressBar;

    private String pendingEmbedding;
    private String pendingThumbnail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_register); // Load UI FIRST

        ivThumbnail   = findViewById(R.id.ivFaceThumbnail);
        tvStatus      = findViewById(R.id.tvFaceStatus);
        btnOpenCamera = findViewById(R.id.btnOpenCamera);
        btnSave       = findViewById(R.id.btnSaveFace);
        progressBar   = findViewById(R.id.progressBarFace);

        btnSave.setEnabled(false);

        // Don't auto-open camera in onCreate.
        // Let the user click the button, or check permissions properly first.
        btnOpenCamera.setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, 100);
            } else {
                openCamera();
            }
        });

        btnSave.setOnClickListener(v -> saveFace());
    }

    private void openCamera() {
        Intent intent = new Intent(this, FaceCameraActivity.class);
        intent.putExtra(FaceCameraActivity.EXTRA_MODE, FaceCameraActivity.MODE_REGISTER);
        startActivityForResult(intent, REQUEST_FACE_CAPTURE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_FACE_CAPTURE
                && resultCode == RESULT_OK && data != null) {

            pendingEmbedding = data.getStringExtra(FaceCameraActivity.RESULT_EMBEDDING);
            pendingThumbnail = data.getStringExtra(FaceCameraActivity.RESULT_THUMBNAIL);

            if (pendingEmbedding != null) {
                tvStatus.setText("Face captured! Tap Save to register.");
                btnSave.setEnabled(true);

                if (pendingThumbnail != null) {
                    Bitmap thumb = FaceEmbeddingHelper.base64ToBitmap(pendingThumbnail);
                    ivThumbnail.setImageBitmap(thumb);
                    ivThumbnail.setVisibility(View.VISIBLE);
                }
            } else {
                tvStatus.setText("Capture failed – please try again.");
            }
        }
    }

    private void saveFace() {
        if (pendingEmbedding == null) return;

        String uid  = FirebaseHelper.getInstance().getCurrentUserId();
        String role = SessionManager.getInstance(this).getUserRole();

        if (uid == null) {
            Toast.makeText(this, "Not logged in.", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        float[] embedding = FaceEmbeddingHelper.base64ToEmbedding(pendingEmbedding);
        Bitmap  thumb     = pendingThumbnail != null
                ? FaceEmbeddingHelper.base64ToBitmap(pendingThumbnail) : null;

        FaceRepository.getInstance().saveFace(
                uid, role != null ? role : "unknown", embedding, thumb,
                new FaceRepository.SaveCallback() {
                    @Override
                    public void onSuccess() {
                        setLoading(false);
                        Toast.makeText(FaceRegisterActivity.this,
                                "Face registered successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(Exception e) {
                        setLoading(false);
                        Toast.makeText(FaceRegisterActivity.this,
                                "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading);
        btnOpenCamera.setEnabled(!loading);
    }
}
