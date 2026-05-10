package com.smarthospital.activities.face;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.YuvImage;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.smarthospital.R;
import com.smarthospital.utils.FaceEmbeddingHelper;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Live camera preview with on-device ML Kit face detection.
 *
 * Modes (passed via Intent extra {@link #EXTRA_MODE}):
 *   - MODE_REGISTER  : capture one frame when user taps "Capture",
 *                      return the embedding to the calling Activity.
 *   - MODE_RECOGNIZE : continuously scan frames, return the best-match
 *                      userId when score ≤ threshold.
 *
 * Result extras:
 *   RESULT_EMBEDDING  – Base64-encoded float[] (register mode)
 *   RESULT_THUMBNAIL  – Base64 JPEG of cropped face (register mode)
 *   RESULT_USER_ID    – matched userId (recognize mode)
 *   RESULT_SCORE      – double match distance (recognize mode)
 */
public class FaceCameraActivity extends AppCompatActivity {

    private static final String TAG = "FaceCameraActivity";

    // ── Intent keys ──────────────────────────────────────────────────────────
    public static final String EXTRA_MODE          = "mode";
    public static final String EXTRA_EMBEDDINGS    = "stored_embeddings"; // not used via Intent
    public static final String RESULT_EMBEDDING    = "embedding";
    public static final String RESULT_THUMBNAIL    = "thumbnail";
    public static final String RESULT_USER_ID      = "userId";
    public static final String RESULT_SCORE        = "score";

    public static final int MODE_REGISTER   = 1;
    public static final int MODE_RECOGNIZE  = 2;

    private static final int REQUEST_CAMERA = 101;

    // ── Views ─────────────────────────────────────────────────────────────────
    private PreviewView previewView;
    private FaceOverlayView overlayView;
    private Button btnCapture;
    private TextView tvStatus;

    // ── Camera / ML ───────────────────────────────────────────────────────────
    private ExecutorService cameraExecutor;
    private FaceDetector faceDetector;
    private int mode = MODE_REGISTER;

    // ── State ─────────────────────────────────────────────────────────────────
    private volatile boolean captureRequested = false;
    private volatile boolean recognitionDone  = false;

    /** Embeddings injected from the calling Activity (recognize mode only). */
    public static java.util.Map<String, float[]> storedEmbeddings = new java.util.HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_camera);

        previewView = findViewById(R.id.previewView);
        overlayView = findViewById(R.id.overlayView);
        btnCapture  = findViewById(R.id.btnCapture);
        tvStatus    = findViewById(R.id.tvStatus);

        mode = getIntent().getIntExtra(EXTRA_MODE, MODE_REGISTER);

        if (mode == MODE_RECOGNIZE) {
            btnCapture.setVisibility(View.GONE);
            tvStatus.setText("Position your face in the frame…");
        } else {
            tvStatus.setText("Centre your face, then tap Capture.");
        }

        btnCapture.setOnClickListener(v -> captureRequested = true);

        cameraExecutor = Executors.newSingleThreadExecutor();

        FaceDetectorOptions opts = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setMinFaceSize(0.20f)
                .build();
        faceDetector = FaceDetection.getClient(opts);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            Toast.makeText(this, "Camera permission is required.", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(this);

        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis analyser = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analyser.setAnalyzer(cameraExecutor, this::analyseFrame);

                CameraSelector selector = CameraSelector.DEFAULT_FRONT_CAMERA;
                provider.unbindAll();
                provider.bindToLifecycle(this, selector, preview, analyser);

            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Camera bind failed", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyseFrame(@NonNull ImageProxy imageProxy) {
        if (imageProxy.getImage() == null) { imageProxy.close(); return; }

        InputImage inputImage = InputImage.fromMediaImage(
                imageProxy.getImage(), imageProxy.getImageInfo().getRotationDegrees());

        faceDetector.process(inputImage)
                .addOnSuccessListener(faces -> handleFaces(faces, imageProxy))
                .addOnFailureListener(e -> imageProxy.close());
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void handleFaces(@NonNull List<Face> faces, @NonNull ImageProxy proxy) {
        // Update overlay on UI thread
        runOnUiThread(() -> {
            overlayView.setFaces(faces,
                    proxy.getWidth(), proxy.getHeight(),
                    previewView.getWidth(), previewView.getHeight());
            if (faces.isEmpty()) {
                tvStatus.setText(mode == MODE_REGISTER
                        ? "No face detected."
                        : "No face detected. Keep looking at the camera.");
                btnCapture.setEnabled(false);
            } else {
                tvStatus.setText(faces.size() == 1
                        ? (mode == MODE_REGISTER ? "Face detected! Tap Capture." : "Scanning…")
                        : "Multiple faces – please face alone.");
                btnCapture.setEnabled(faces.size() == 1);
            }
        });

        if (faces.size() == 1) {
            if (mode == MODE_REGISTER && captureRequested) {
                captureRequested = false;
                Bitmap bmp = proxyToBitmap(proxy);
                proxy.close();
                if (bmp != null) processRegister(bmp, faces.get(0).getBoundingBox());
                return;
            }

            if (mode == MODE_RECOGNIZE) {
                Bitmap bmp = proxyToBitmap(proxy);
                proxy.close();
                if (bmp != null) processRecognize(bmp, faces.get(0).getBoundingBox());
                return;
            }
        }
        proxy.close();
    }

    // ── Register mode ────────────────────────────────────────────────────────

    private void processRegister(Bitmap full, Rect box) {
        Bitmap cropped = FaceEmbeddingHelper.cropFace(full, box);
        if (cropped == null) {
            runOnUiThread(() -> tvStatus.setText("Crop failed – try again."));
            return;
        }
        float[] embedding = FaceEmbeddingHelper.toEmbedding(cropped);

        Intent result = new Intent();
        result.putExtra(RESULT_EMBEDDING, FaceEmbeddingHelper.embeddingToBase64(embedding));
        result.putExtra(RESULT_THUMBNAIL, FaceEmbeddingHelper.bitmapToBase64(cropped));
        setResult(RESULT_OK, result);
        finish();
    }

    // ── Recognize mode ───────────────────────────────────────────────────────

    private void processRecognize(Bitmap full, Rect box) {
        if (recognitionDone) return;
        Bitmap cropped = FaceEmbeddingHelper.cropFace(full, box);
        if (cropped == null) return;

        float[] embedding = FaceEmbeddingHelper.toEmbedding(cropped);

        FaceEmbeddingHelper.matchFace(embedding, storedEmbeddings, new FaceEmbeddingHelper.MatchCallback() {
            @Override
            public void onMatch(String userId, double score) {
                recognitionDone = true;
                Intent result = new Intent();
                result.putExtra(RESULT_USER_ID, userId);
                result.putExtra(RESULT_SCORE, score);
                setResult(RESULT_OK, result);
                finish();
            }

            @Override
            public void onNoMatch() {
                runOnUiThread(() -> tvStatus.setText("Scanning..."));
            }

            @Override
            public void onError(Exception e) {
                runOnUiThread(() -> tvStatus.setText("Error: " + e.getMessage()));
            }
        });
    }

    // ── Utility ───────────────────────────────────────────────────────────────

    @OptIn(markerClass = ExperimentalGetImage.class)
    private Bitmap proxyToBitmap(ImageProxy proxy) {
        @OptIn(markerClass = ExperimentalGetImage.class)
        android.media.Image image = proxy.getImage();
        if (image == null) return null;

        // Use a more robust way to handle YUV_420_888
        ByteBuffer yBuffer = image.getPlanes()[0].getBuffer();
        ByteBuffer uBuffer = image.getPlanes()[1].getBuffer();
        ByteBuffer vBuffer = image.getPlanes()[2].getBuffer();

        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();

        byte[] nv21 = new byte[ySize + uSize + vSize];

        yBuffer.get(nv21, 0, ySize);
        vBuffer.get(nv21, ySize, vSize);
        uBuffer.get(nv21, ySize + vSize, uSize);

        try {
            YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21, image.getWidth(), image.getHeight(), null);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            yuvImage.compressToJpeg(new Rect(0, 0, yuvImage.getWidth(), yuvImage.getHeight()), 100, out);
            byte[] imageBytes = out.toByteArray();
            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);

            // Fix Rotation and Mirroring
            Matrix matrix = new Matrix();
            matrix.postRotate(proxy.getImageInfo().getRotationDegrees());
            // Front camera needs mirroring
            matrix.postScale(-1, 1, bitmap.getWidth() / 2f, bitmap.getHeight() / 2f);

            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        } catch (Exception e) {
            Log.e("CAMERA", "Conversion failed", e);
            return null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (faceDetector  != null) faceDetector.close();
    }
}
