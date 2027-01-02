package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Proper mic icon (v7.50) — emoji nahi, code se bana saaf
 *  microphone: gol capsule, jaali lakeerein, cradle arc,
 *  stem aur base. Sab app jaisa saaf, premium gradient. */
public class MicButtonView extends View {
    public int state = 0; // 0 ready, 1 sun rahi hai
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();

    public MicButtonView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription("Bolkar likho");
        setClickable(true);
        setFocusable(true);
    }
    public void setState(int s) {
        if (state != s) { state = s; invalidate(); }
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f;
        // gol glass background
        LinearGradient bg = new LinearGradient(cx - r, cy - r,
                cx + r, cy + r,
                state == 1
                        ? new int[]{Color.rgb(255, 90, 90),
                                Color.rgb(200, 50, 160)}
                        : new int[]{Color.argb(110, 70, 70, 160),
                                Color.argb(90, 35, 35, 105)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(bg);
        cv.drawCircle(cx, cy, r * 0.94f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * 0.035f);
        p.setColor(Color.argb(160, 190, 215, 255));
        cv.drawCircle(cx, cy, r * 0.94f, p);

        float u = r / 50f;
        // mic capsule
        LinearGradient cap = new LinearGradient(cx - 11f * u,
                cy - 26f * u, cx + 11f * u, cy + 8f * u,
                new int[]{Color.WHITE, Color.rgb(190, 225, 255)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(cap);
        tmp.set(cx - 10.5f * u, cy - 27f * u,
                cx + 10.5f * u, cy + 7f * u);
        cv.drawRoundRect(tmp, 10.5f * u, 10.5f * u, p);
        p.setShader(null);
        // capsule jaali
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2.6f * u);
        p.setColor(Color.argb(170, 70, 110, 220));
        for (int i = 0; i < 3; i++) {
            float y = cy + (-17f + i * 8f) * u;
            cv.drawLine(cx - 5.5f * u, y, cx + 5.5f * u, y, p);
        }
        // cradle arc
        p.setStrokeWidth(4.2f * u);
        p.setColor(Color.WHITE);
        tmp.set(cx - 19f * u, cy - 14f * u,
                cx + 19f * u, cy + 18f * u);
        cv.drawArc(tmp, 15f, 150f, false, p);
        // stem + base
        cv.drawLine(cx, cy + 18f * u, cx, cy + 27f * u, p);
        p.setStrokeWidth(4.6f * u);
        cv.drawLine(cx - 11f * u, cy + 28f * u,
                cx + 11f * u, cy + 28f * u, p);
    }
}
