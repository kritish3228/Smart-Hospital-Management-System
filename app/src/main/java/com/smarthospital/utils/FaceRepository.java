package com.smarthospital.utils;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Thin repository that stores / loads face embeddings in Firebase Realtime DB.
 *
 * Firebase structure:
 * face_embeddings/
 *   {userId}/
 *     embedding : "<base64-encoded float[]>"
 *     thumbnail : "<base64 JPEG – optional, for admin UI>"
 *     registeredAt : <epoch ms>
 *     role        : "patient" | "doctor" | ...
 */
public class FaceRepository {

    public static final String NODE_FACE_EMBEDDINGS = "face_embeddings";

    private static FaceRepository instance;

    private final DatabaseReference faceRef;

    private FaceRepository() {
        faceRef = FirebaseHelper.getInstance()
                .getDatabase()
                .child(NODE_FACE_EMBEDDINGS);
    }

    public static synchronized FaceRepository getInstance() {
        if (instance == null) instance = new FaceRepository();
        return instance;
    }

    // ─────────────────────── Write ───────────────────────────────────────────

    public interface SaveCallback {
        void onSuccess();
        void onError(Exception e);
    }

    /**
     * Register (or update) the face embedding for {@code userId}.
     *
     * @param userId    Firebase Auth UID
     * @param role      user role string (for indexing in admin UI)
     * @param embedding float[] produced by {@link FaceEmbeddingHelper#toEmbedding}
     * @param thumbnail optional cropped-face bitmap; pass null to skip
     */
    public void saveFace(
            @NonNull String userId,
            @NonNull String role,
            @NonNull float[] embedding,
            android.graphics.Bitmap thumbnail,
            @NonNull SaveCallback callback) {

        Map<String, Object> data = new HashMap<>();
        data.put("embedding", FaceEmbeddingHelper.embeddingToBase64(embedding));
        data.put("registeredAt", System.currentTimeMillis());
        data.put("role", role);
        if (thumbnail != null) {
            data.put("thumbnail", FaceEmbeddingHelper.bitmapToBase64(thumbnail));
        }

        faceRef.child(userId)
                .setValue(data)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) callback.onSuccess();
                    else callback.onError(task.getException() != null
                            ? task.getException()
                            : new Exception("Unknown Firebase error"));
                });
    }

    // ─────────────────────── Read ────────────────────────────────────────────

    public interface LoadAllCallback {
        /** @param embeddings map of userId → float[] embedding */
        void onLoaded(Map<String, float[]> embeddings);
        void onError(Exception e);
    }

    /**
     * Load ALL registered face embeddings into memory.
     * Call once at login-screen startup so matching is instant.
     */
    public void loadAllEmbeddings(@NonNull LoadAllCallback callback) {
        faceRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, float[]> result = new HashMap<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    String b64 = child.child("embedding").getValue(String.class);
                    if (b64 != null && !b64.isEmpty()) {
                        try {
                            result.put(child.getKey(),
                                    FaceEmbeddingHelper.base64ToEmbedding(b64));
                        } catch (Exception ignored) { /* skip corrupt entries */ }
                    }
                }
                callback.onLoaded(result);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.toException());
            }
        });
    }

    public interface LoadOneCallback {
        void onLoaded(float[] embedding);
        void onNotFound();
        void onError(Exception e);
    }

    /** Load the embedding for a single user (e.g. to verify after login). */
    public void loadEmbedding(@NonNull String userId, @NonNull LoadOneCallback callback) {
        faceRef.child(userId).child("embedding")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String b64 = snapshot.getValue(String.class);
                        if (b64 != null && !b64.isEmpty()) {
                            callback.onLoaded(FaceEmbeddingHelper.base64ToEmbedding(b64));
                        } else {
                            callback.onNotFound();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError(error.toException());
                    }
                });
    }

    // ─────────────────────── Delete ──────────────────────────────────────────

    /** Remove face data when a user is deleted or requests removal. */
    public void deleteFace(@NonNull String userId, @NonNull SaveCallback callback) {
        faceRef.child(userId)
                .removeValue()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) callback.onSuccess();
                    else callback.onError(task.getException() != null
                            ? task.getException()
                            : new Exception("Delete failed"));
                });
    }

    /** Check whether a user has a registered face. */
    public void hasFace(@NonNull String userId, @NonNull OnCompleteListener<DataSnapshot> listener) {
        faceRef.child(userId).child("embedding").get().addOnCompleteListener(listener);
    }
}
