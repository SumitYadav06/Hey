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
        // safed phone — sahi Material call shape, billi pose nahi
        float s = r * 0.052f; // 24-unit icon scale
        cv.save();
        cv.translate(cx - 12f * s, cy - 12f * s);
        cv.scale(s, s);
        if (state == 1) cv.rotate(135f, 12f, 12f);
        phone.reset();
        phone.moveTo(6.62f, 10.79f);
        phone.cubicTo(8.06f, 13.62f, 10.38f, 15.93f, 13.21f, 17.38f);
        phone.lineTo(15.41f, 15.18f);
        phone.cubicTo(15.68f, 14.91f, 16.08f, 14.82f, 16.43f, 14.94f);
        phone.cubicTo(17.55f, 15.31f, 18.76f, 15.51f, 20f, 15.51f);
        phone.cubicTo(20.55f, 15.51f, 21f, 15.96f, 21f, 16.51f);
        phone.lineTo(21f, 20f);
        phone.cubicTo(21f, 20.55f, 20.55f, 21f, 20f, 21f);
        phone.cubicTo(10.61f, 21f, 3f, 13.39f, 3f, 4f);
        phone.cubicTo(3f, 3.45f, 3.45f, 3f, 4f, 3f);
        phone.lineTo(7.5f, 3f);
        phone.cubicTo(8.05f, 3f, 8.5f, 3.45f, 8.5f, 4f);
        phone.cubicTo(8.5f, 5.25f, 8.7f, 6.45f, 9.07f, 7.57f);
        phone.cubicTo(9.18f, 7.92f, 9.1f, 8.31f, 8.82f, 8.59f);
        phone.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(70, 40, 0, 80));
        cv.save(); cv.translate(0, 0.7f); cv.drawPath(phone, p);
        cv.restore();
        p.setColor(Color.WHITE);
        cv.drawPath(phone, p);
        cv.restore();
        if (isShown()) postInvalidateDelayed(state == 0 ? 66 : 33);
    }
}
