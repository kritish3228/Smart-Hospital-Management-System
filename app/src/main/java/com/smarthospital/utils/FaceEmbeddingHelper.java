package com.smarthospital.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.exifinterface.media.ExifInterface;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Handles all face detection, cropping, and embedding operations.
 *
 * Strategy:
 *  - ML Kit detects face bounding boxes on-device (no cloud needed).
 *  - The cropped face is resized to a fixed 128×128 px tile and stored
 *    in Firebase Realtime DB as a Base64 string (< 25 KB per face).
 *  - Recognition at login time works by comparing the stored embedding
 *    (pixel histogram / simple distance) against a freshly captured frame.
 *
 * For production-grade accuracy swap the simple pixel-comparison step
 * with TensorFlow Lite MobileFaceNet or similar.
 */
public class FaceEmbeddingHelper {

    private static final String TAG = "FaceEmbeddingHelper";

    /** Square size to which every cropped face is normalised. */
    public static final int FACE_SIZE = 128;

    /** Padding added around the detected bounding box before crop. */
    private static final float PADDING_RATIO = 0.25f;

    /** Maximum L2-distance between two embeddings to call them "matching". */
    public static final double MATCH_THRESHOLD = 100.0;

    // ──────────────────────── Detector setup ────────────────────────────────

    private static FaceDetector buildDetector(boolean landmarksNeeded) {
        FaceDetectorOptions.Builder builder = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setMinFaceSize(0.15f);

        if (landmarksNeeded) {
            builder.setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL);
        }
        return FaceDetection.getClient(builder.build());
    }

    // ──────────────────────── Public API ────────────────────────────────────

    /** Callback returned after detection + crop. */
    public interface FaceCallback {
        void onSuccess(Bitmap croppedFace, float[] embedding);
        void onNoFace();
        void onError(Exception e);
    }

    /** Callback for recognition result. */
    public interface MatchCallback {
        void onMatch(String userId, double score);
        void onNoMatch();
        void onError(Exception e);
    }

    /**
     * Detect the largest face in {@code bitmap}, crop it, and return both
     * the cropped bitmap and a float[] embedding to the caller.
     */
    public static void extractFace(@NonNull Bitmap bitmap, @NonNull FaceCallback callback) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        FaceDetector detector = buildDetector(false);

        detector.process(image)
                .addOnSuccessListener(faces -> {
                    if (faces == null || faces.isEmpty()) {
                        callback.onNoFace();
                        return;
                    }
                    // Pick the largest face
                    Face largest = largestFace(faces);
                    Bitmap cropped = cropFace(bitmap, largest.getBoundingBox());
                    if (cropped == null) {
                        callback.onNoFace();
                        return;
                    }
                    float[] embedding = toEmbedding(cropped);
                    callback.onSuccess(cropped, embedding);
                })
                .addOnFailureListener(callback::onError)
                .addOnCompleteListener(t -> detector.close());
    }

    /**
     * Compare {@code embedding} against every stored face embedding in
     * {@code storedEmbeddings} (map: userId → embedding) and return the
     * best matching user via {@code callback}.
     */
    public static void matchFace(
            @NonNull float[] embedding,
            @NonNull java.util.Map<String, float[]> storedEmbeddings,
            @NonNull MatchCallback callback) {

        if (storedEmbeddings.isEmpty()) {
            callback.onNoMatch();
            return;
        }

        String bestUser = null;
        double bestScore = Double.MAX_VALUE;

        for (java.util.Map.Entry<String, float[]> entry : storedEmbeddings.entrySet()) {
            double dist = l2Distance(embedding, entry.getValue());
            Log.d("FACE_MATCH", "User: " + entry.getKey() + " Distance: " + dist);
            if (dist < bestScore) {
                bestScore = dist;
                bestUser = entry.getKey();
            }
        }

        if (bestUser != null && bestScore <= MATCH_THRESHOLD) {
            callback.onMatch(bestUser, bestScore);
        } else {
            callback.onNoMatch();
        }
    }

    // ──────────────────────── Embedding I/O ─────────────────────────────────

    /** Encode a float[] embedding to a compact Base64 string for Firebase. */
    public static String embeddingToBase64(@NonNull float[] embedding) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(embedding.length * 4);
        java.nio.ByteBuffer buf = java.nio.ByteBuffer.allocate(4);
        for (float v : embedding) {
            buf.clear();
            buf.putFloat(v);
            bos.write(buf.array(), 0, 4);
        }
        return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
    }

    /** Decode a Base64 string back to a float[] embedding. */
    public static float[] base64ToEmbedding(@NonNull String b64) {
        byte[] bytes = Base64.decode(b64, Base64.NO_WRAP);
        float[] embedding = new float[bytes.length / 4];
        java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(bytes);
        for (int i = 0; i < embedding.length; i++) {
            embedding[i] = buf.getFloat();
        }
        return embedding;
    }

    /** Encode cropped face bitmap to Base64 JPEG (for optional thumbnail storage). */
    public static String bitmapToBase64(@NonNull Bitmap bitmap) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, bos);
        return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
    }

    /** Decode a Base64 JPEG string back to a Bitmap. */
    public static Bitmap base64ToBitmap(@NonNull String b64) {
        byte[] bytes = Base64.decode(b64, Base64.NO_WRAP);
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
    }

    // ──────────────────────── Helpers ───────────────────────────────────────

    private static Face largestFace(List<Face> faces) {
        Face largest = faces.get(0);
        int maxArea = area(largest.getBoundingBox());
        for (int i = 1; i < faces.size(); i++) {
            int a = area(faces.get(i).getBoundingBox());
            if (a > maxArea) { maxArea = a; largest = faces.get(i); }
        }
        return largest;
    }

    private static int area(Rect r) { return r.width() * r.height(); }

    /**
     * Crop the face region from the source bitmap, adding {@link #PADDING_RATIO}
     * of extra context on all sides, then scale to {@link #FACE_SIZE}×{@link #FACE_SIZE}.
     */
    public static Bitmap cropFace(@NonNull Bitmap src, @NonNull Rect box) {
        int pad = (int) (Math.max(box.width(), box.height()) * PADDING_RATIO);
        int left   = Math.max(0, box.left   - pad);
        int top    = Math.max(0, box.top    - pad);
        int right  = Math.min(src.getWidth(),  box.right  + pad);
        int bottom = Math.min(src.getHeight(), box.bottom + pad);

        int w = right - left;
        int h = bottom - top;
        if (w <= 0 || h <= 0) return null;

        Bitmap cropped = Bitmap.createBitmap(src, left, top, w, h);
        return Bitmap.createScaledBitmap(cropped, FACE_SIZE, FACE_SIZE, true);
    }

    /**
     * Convert a FACE_SIZE×FACE_SIZE grayscale bitmap to a normalised float[].
     * Each pixel luminance is mapped to [0, 1].
     *
     * Swap this method for a TFLite model inference call if you need
     * higher recognition accuracy.
     */
    public static float[] toEmbedding(@NonNull Bitmap face) {
        Bitmap scaled = face;
        if (face.getWidth() != FACE_SIZE || face.getHeight() != FACE_SIZE) {
            scaled = Bitmap.createScaledBitmap(face, FACE_SIZE, FACE_SIZE, true);
        }

        int[] pixels = new int[FACE_SIZE * FACE_SIZE];
        scaled.getPixels(pixels, 0, FACE_SIZE, 0, 0, FACE_SIZE, FACE_SIZE);

        float[] embedding = new float[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            float r = ((p >> 16) & 0xFF) / 255f;
            float g = ((p >>  8) & 0xFF) / 255f;
            float b = ( p        & 0xFF) / 255f;
            // ITU-R BT.601 luminance
            embedding[i] = 0.299f * r + 0.587f * g + 0.114f * b;
        }
        return embedding;
    }

    /** Euclidean (L2) distance between two equal-length float arrays. */
    static double l2Distance(float[] a, float[] b) {
        if (a.length != b.length) return Double.MAX_VALUE;
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            double d = a[i] - b[i];
            sum += d * d;
        }
        return Math.sqrt(sum);
    }

    /**
     * Fix EXIF orientation in a bitmap loaded from a file URI or camera result.
     * Pass the InputStream BEFORE reading the Bitmap.
     */
    public static Bitmap fixOrientation(@NonNull Bitmap bitmap, @NonNull InputStream exifStream) {
        try {
            ExifInterface exif = new ExifInterface(exifStream);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
            Matrix matrix = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:  matrix.postRotate(90);  break;
                case ExifInterface.ORIENTATION_ROTATE_180: matrix.postRotate(180); break;
                case ExifInterface.ORIENTATION_ROTATE_270: matrix.postRotate(270); break;
                default: return bitmap;
            }
            return Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        } catch (IOException e) {
            Log.w(TAG, "EXIF read failed", e);
            return bitmap;
        }
    }
}
