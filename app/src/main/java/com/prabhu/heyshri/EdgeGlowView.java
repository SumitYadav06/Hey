package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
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
    private boolean running = false;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            angle = (angle + 2.2f) % 360f;
            invalidate();
            postDelayed(this, 33);
        }
    };

    public EdgeGlowView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        setSoundEffectsEnabled(false);
    }

    public void startGlow() {
        if (running) return;
        running = true;
        removeCallbacks(tick);
        post(tick);
    }

    public void stopGlow() {
        running = false;
        removeCallbacks(tick);
    }

    @Override protected void onDetachedFromWindow() {
        stopGlow();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w < 40 || h < 40) return;
        float d = getResources().getDisplayMetrics().density;
        // Bahar naram chauda glow, andar saaf patli rekha.
        drawEdge(canvas, w, h, 14f * d, 70);
        drawEdge(canvas, w, h, 4f * d, 210);
    }

    private void drawEdge(Canvas canvas, int w, int h,
                          float stroke, int alpha) {
        int[] colors = {
                Color.argb(alpha, 0, 220, 255),
                Color.argb(alpha, 150, 80, 255),
                Color.argb(alpha, 255, 80, 190),
                Color.argb(alpha, 255, 190, 60),
                Color.argb(alpha, 0, 220, 255)};
        SweepGradient g = new SweepGradient(w / 2f, h / 2f, colors, null);
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.setRotate(angle, w / 2f, h / 2f);
        g.setLocalMatrix(m);
        paint.setShader(g);
        paint.setStrokeWidth(stroke);
        float inset = stroke / 2f;
        RectF r = new RectF(inset, inset, w - inset, h - inset);
        float rad = 26f * getResources().getDisplayMetrics().density;
        canvas.drawRoundRect(r, rad, rad, paint);
        paint.setShader(null);
    }
}
