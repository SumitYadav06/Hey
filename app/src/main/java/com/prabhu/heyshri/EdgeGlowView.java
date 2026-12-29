package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.BlurMaskFilter;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.view.View;

/** Screen kinare rang-biranga glow (v7.16, apna original design):
 *  orb sun/bol raha ho to kinare par naram rang ghoomta hai,
 *  taaki dusri app me bhi pata chale Siri sun rahi hai.
 *  Chhoona band (NOT_TOUCHABLE window) — kaam me rukawat nahi. */
public class EdgeGlowView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float angle = 0f;
    private float fade = 0f; // smooth on/off, jhatka nahi
    private boolean running = false;
    private long lastNs = 0;

    public EdgeGlowView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        setSoundEffectsEnabled(false);
    }

    public void startGlow() {
        running = true;
        lastNs = System.nanoTime();
        postInvalidateOnAnimation();
    }

    public void stopGlow() {
        running = false;
        postInvalidateOnAnimation(); // fade hokar band hoga
    }

    @Override protected void onDetachedFromWindow() {
        stopGlow();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w < 40 || h < 40) return;
        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f
                : Math.min(0.05f, (now - lastNs) / 1e9f);
        lastNs = now;
        angle = (angle + dt * 28f) % 360f;
        fade += ((running ? 1f : 0f) - fade) * Math.min(1f, dt * (running ? 4f : 1.2f)); // band dheere, lamba glow
        if (fade < 0.01f && !running) return;
        float d = getResources().getDisplayMetrics().density;
        // v7.32: koi hard line nahi — bahut si halki parat,
        // kinare se andar tak alpha dheere-dheere ghata hua,
        // blur ke saath. Corner par sakht rekha nahi banegi.
        float pulse = 0.9f + 0.1f * (float) Math.sin(angle * Math.PI / 90f);
        for (int i = 0; i < 14; i++) {
            float t = i / 13f;                 // 0 bahar, 1 andar
            float stroke = (52f - 44f * t) * d;
            int alpha = (int) ((10 + 95 * t * t) * fade * pulse);
            drawEdge(canvas, w, h, stroke, alpha, (16f - 9f * t) * d);
        }
        if (isShown()) postInvalidateOnAnimation();
    }

    public boolean isGlowing() { return running; }

    private void drawEdge(Canvas canvas, int w, int h,
                          float stroke, int alpha, float blur) {
        // Rang bhi dheere badle: beech ke rang jode, achanak
        // kataav nahi (screenshot jaisa soft reflection).
        int[] colors = {
                Color.argb(alpha, 0, 215, 255),
                Color.argb(alpha, 70, 140, 255),
                Color.argb(alpha, 150, 80, 255),
                Color.argb(alpha, 215, 70, 230),
                Color.argb(alpha, 255, 80, 170),
                Color.argb(alpha, 255, 130, 90),
                Color.argb(alpha, 255, 190, 60),
                Color.argb(alpha, 140, 220, 120),
                Color.argb(alpha, 0, 215, 255)};
        SweepGradient g = new SweepGradient(w / 2f, h / 2f, colors, null);
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.setRotate(angle, w / 2f, h / 2f);
        g.setLocalMatrix(m);
        paint.setShader(g);
        paint.setStrokeWidth(stroke);
        paint.setMaskFilter(new BlurMaskFilter(
                Math.max(1f, blur), BlurMaskFilter.Blur.NORMAL));
        float inset = stroke / 2f;
        RectF r = new RectF(inset, inset, w - inset, h - inset);
        float rad = 42f * getResources().getDisplayMetrics().density;
        canvas.drawRoundRect(r, rad, rad, paint);
        paint.setMaskFilter(null);
        paint.setShader(null);
    }
}
