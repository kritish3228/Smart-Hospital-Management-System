package com.smarthospital.activities.face;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.google.mlkit.vision.face.Face;

import java.util.Collections;
import java.util.List;

/**
 * Transparent overlay that draws real-time face bounding-boxes on top of
 * the CameraX {@link androidx.camera.view.PreviewView}.
 *
 * The image coordinates from ML Kit must be scaled to the view's dimensions
 * and mirrored horizontally (front camera).
 */
public class FaceOverlayView extends View {

    private final Paint boxPaint;
    private final Paint dotPaint;

    private List<Face> faces = Collections.emptyList();
    private int imageWidth  = 1;
    private int imageHeight = 1;

    public FaceOverlayView(Context context) { this(context, null); }
    public FaceOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(6f);
        boxPaint.setColor(Color.parseColor("#00E676")); // Material Green A400

        dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(Color.parseColor("#00E676"));
    }

    /**
     * Call from the image-analysis callback (any thread – postInvalidate is safe).
     *
     * @param faces       faces returned by ML Kit
     * @param imageW      width  of the image fed to ML Kit
     * @param imageH      height of the image fed to ML Kit
     * @param viewW       current width  of this view
     * @param viewH       current height of this view
     */
    public void setFaces(List<Face> faces, int imageW, int imageH, int viewW, int viewH) {
        this.faces       = faces != null ? faces : Collections.emptyList();
        this.imageWidth  = imageW > 0 ? imageW : 1;
        this.imageHeight = imageH > 0 ? imageH : 1;
        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (faces.isEmpty()) return;

        float scaleX = (float) getWidth()  / imageWidth;
        float scaleY = (float) getHeight() / imageHeight;

        for (Face face : faces) {
            android.graphics.Rect b = face.getBoundingBox();

            // Mirror X for front camera
            float left  = getWidth() - b.right  * scaleX;
            float right = getWidth() - b.left   * scaleX;
            float top   =             b.top     * scaleY;
            float bot   =             b.bottom  * scaleY;

            RectF rect = new RectF(left, top, right, bot);
            canvas.drawRoundRect(rect, 16f, 16f, boxPaint);

            // Corner accent dots
            float r = 10f;
            canvas.drawCircle(left,  top, r, dotPaint);
            canvas.drawCircle(right, top, r, dotPaint);
            canvas.drawCircle(left,  bot, r, dotPaint);
            canvas.drawCircle(right, bot, r, dotPaint);
        }
    }
}
