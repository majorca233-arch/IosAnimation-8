package com.example.iosanim;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/**
 * Рисует снимок окна сеткой (drawBitmapMesh) с эффектом «джинна»:
 * нижняя часть окна сужается в горлышко и тянется к иконке.
 */
final class GenieView extends View {
    private static final int ROWS = 28;
    private final float[] verts = new float[(ROWS + 1) * 2 * 2];
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private Bitmap bmp;
    private boolean ready = false;

    GenieView(Context c, Bitmap b) {
        super(c);
        bmp = b;
        setWillNotDraw(false);
    }

    /**
     * p: 0 — иконка, 1 — окно на весь экран; strength — сила эффекта;
     * tx — горизонтальное положение иконки в долях ширины (0..1), 0.5 — по центру.
     */
    void update(float p, float tx, float strength) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float q = (float) Math.pow(Math.max(0f, Math.min(1f, p)), 0.75);
        float g = 4f * q * (1f - q) * strength;           // колокол: сильнее всего посередине пути
        g = Math.max(0f, Math.min(1.2f, g));
        float txPx = Math.max(-0.5f, Math.min(1.5f, tx)) * w;
        for (int i = 0; i <= ROWS; i++) {
            float s = i / (float) ROWS;
            float pinch = (float) Math.pow(s, 2.2);       // низ сужается сильнее верха
            float half = (w / 2f) * (1f - Math.min(0.92f, g * 0.9f * pinch));
            float cx = w / 2f + (txPx - w / 2f) * Math.min(1f, g) * (float) Math.pow(pinch, 1.5);
            float y = h * s;
            int k = i * 4;
            verts[k] = cx - half; verts[k + 1] = y;
            verts[k + 2] = cx + half; verts[k + 3] = y;
        }
        ready = true;
        invalidate();
    }

    void release() { ready = false; bmp = null; }

    @Override protected void onDraw(Canvas canvas) {
        Bitmap b = bmp;
        if (!ready || b == null || b.isRecycled()) return;
        canvas.drawBitmapMesh(b, 1, ROWS, verts, 0, null, 0, paint);
    }
}
