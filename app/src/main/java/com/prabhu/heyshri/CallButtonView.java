package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** Premium colorful call button (v7.36) — emoji nahi, code se
 *  bana gol gradient button, safed phone, chamakti ring.
 *  Sunte cyan, bolte gulabi. Ek hi mic button hai ye. */
public class CallButtonView extends View {
    public int state = 0;
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path phone = new Path();

    public CallButtonView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription("Call button — dabao on, phir dabao off");
    }
    public void setState(int s) {
        if (state != s) { state = s; invalidate(); }
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f;
        // v7.39 sunte laal call-cut look: phir tap = band.
        int[] cols = state == 1
                ? new int[]{Color.rgb(255, 90, 90), Color.rgb(240, 40, 90),
                        Color.rgb(180, 30, 160)}
                : state == 2
                ? new int[]{Color.rgb(255, 90, 210), Color.rgb(200, 60, 255),
                        Color.rgb(90, 80, 255)}
                : new int[]{Color.rgb(255, 80, 200), Color.rgb(160, 60, 255),
                        Color.rgb(0, 200, 255)};
        // bahari chamak
        RadialGradient halo = new RadialGradient(cx, cy, r,
                new int[]{Color.argb(90, Color.red(cols[0]),
                        Color.green(cols[0]), Color.blue(cols[0])),
                        Color.TRANSPARENT},
                new float[]{0.55f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(halo);
        cv.drawCircle(cx, cy, r, p); p.setShader(null);
        // ghoomti ring
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * 0.045f);
        for (int i = 0; i < 3; i++) {
            p.setColor(cols[i]);
            float start = (t * 60f + i * 120f) % 360f;
            cv.drawArc(cx - r * 0.93f, cy - r * 0.93f,
                    cx + r * 0.93f, cy + r * 0.93f, start, 80f, false, p);
        }
        // gol button gradient
        LinearGradient g = new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                cols, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(g);
        float pulse = state == 0 ? 0f
                : (float) Math.sin(t * 5f) * r * 0.015f;
        cv.drawCircle(cx, cy, r * 0.82f + pulse, p);
        p.setShader(null);
        // upar chamak (3D)
        RadialGradient shine = new RadialGradient(cx - r * 0.3f,
                cy - r * 0.35f, r * 0.75f,
                new int[]{Color.argb(150, 255, 255, 255), Color.TRANSPARENT},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setShader(shine);
        cv.drawCircle(cx, cy, r * 0.82f + pulse, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.03f);
        p.setColor(Color.argb(220, 255, 255, 255));
        cv.drawCircle(cx, cy, r * 0.82f + pulse, p);
        // safed phone (code se, emoji nahi)
        float s = r * 0.42f;
        cv.save();
        cv.translate(cx, cy);
        cv.rotate(state == 1 ? 135f + (float) Math.sin(t * 8f) * 5f : -8f);
        phone.reset();
        phone.moveTo(-0.62f * s, -0.55f * s);
        phone.cubicTo(-0.75f * s, -0.1f * s, -0.45f * s, 0.45f * s,
                0.05f * s, 0.72f * s);
        phone.cubicTo(0.35f * s, 0.88f * s, 0.62f * s, 0.82f * s,
                0.72f * s, 0.55f * s);
        phone.lineTo(0.78f * s, 0.28f * s);
        phone.cubicTo(0.8f * s, 0.12f * s, 0.68f * s, 0.02f * s,
                0.5f * s, -0.02f * s);
        phone.lineTo(0.22f * s, -0.1f * s);
        phone.cubicTo(0.02f * s, -0.3f * s, -0.12f * s, -0.48f * s,
                -0.2f * s, -0.66f * s);
        phone.cubicTo(-0.24f * s, -0.82f * s, -0.4f * s, -0.88f * s,
                -0.55f * s, -0.8f * s);
        phone.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(70, 40, 0, 80));
        cv.save(); cv.translate(0, r * 0.035f); cv.drawPath(phone, p);
        cv.restore();
        p.setColor(Color.WHITE);
        cv.drawPath(phone, p);
        cv.restore();
        if (isShown()) postInvalidateDelayed(state == 0 ? 66 : 33);
    }
}
