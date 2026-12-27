package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Deep navy/violet animated background: shifting gradient, soft glow
 *  blobs and slowly rising sparkle particles. Original artwork. */
public class AnimatedBackgroundView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final long startNs = System.nanoTime();

    public AnimatedBackgroundView(Context c) { super(c); setLayerType(LAYER_TYPE_HARDWARE, null); }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        LinearGradient grad = new LinearGradient(0, 0, w * 0.3f, h,
                new int[]{Color.rgb(5, 4, 22), Color.rgb(18, 6, 46),
                          Color.rgb(8, 10, 38), Color.rgb(3, 6, 20)},
                new float[]{0f, 0.38f, 0.72f, 1f}, Shader.TileMode.CLAMP);
        p.setShader(grad);
        p.setStyle(Paint.Style.FILL);
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // drifting glow blobs
        blob(cv, w * (0.22f + 0.05f * (float) Math.sin(t * 0.21)), h * 0.24f, w * 0.55f,
                Color.argb(64, 140, 60, 255));
        blob(cv, w * (0.82f + 0.04f * (float) Math.cos(t * 0.17)), h * 0.55f, w * 0.48f,
                Color.argb(48, 40, 90, 255));
        blob(cv, w * 0.5f, h * (0.92f + 0.02f * (float) Math.sin(t * 0.26)), w * 0.62f,
                Color.argb(40, 200, 60, 220));

        // rising particles
        for (int i = 0; i < 55; i++) {
            float rx = fract((float) Math.sin(i * 91.7) * 24634.63f);
            float ry = fract((float) Math.sin(i * 157.3) * 9871.41f);
            float speed = 0.008f + rx * 0.02f;
            float y = (1f - ((ry + t * speed) % 1f)) * h;
            float x = rx * w + (float) Math.sin(t * 0.6 + i) * 10f;
            float tw = 0.5f + 0.5f * (float) Math.sin(t * 1.8 + i * 2.3f);
            p.setColor(Color.argb((int) (36 + 120 * tw), 205, 180, 255));
            cv.drawCircle(x, y, 1.1f + 1.8f * tw, p);
        }
        postInvalidateDelayed(33);
    }

    private void blob(Canvas cv, float cx, float cy, float r, int color) {
        RadialGradient g = new RadialGradient(cx, cy, r,
                new int[]{color, Color.TRANSPARENT}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawCircle(cx, cy, r, p);
        p.setShader(null);
    }

    private float fract(float v) { return v - (float) Math.floor(v); }
}
