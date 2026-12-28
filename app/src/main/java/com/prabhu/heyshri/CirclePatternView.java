package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.view.View;

/**
 * Beech wala mast circle pattern (v7.23) — ghoomte ring, arc,
 * bindu aur beech me chamakta gola. Is par tap = overlay robot ON.
 * Overlay khud robot hi rahega, ye pattern sirf Home ke beech hai.
 * Halka hai: idle me dheere, sunte/bolte tez — app fast rahe.
 * States: 0 idle, 1 sun rahi, 2 bol rahi, 3 soch rahi.
 */
public class CirclePatternView extends View {
    public int state = 0;
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private float pulse = 0f;

    private static final int[][] PAL = {
        {Color.rgb(190, 140, 255), Color.rgb(0, 210, 255),
         Color.rgb(255, 110, 220)},
        {Color.rgb(120, 245, 255), Color.rgb(0, 190, 255),
         Color.rgb(140, 255, 220)},
        {Color.rgb(255, 170, 240), Color.rgb(215, 80, 255),
         Color.rgb(255, 120, 170)},
        {Color.rgb(255, 225, 155), Color.rgb(255, 150, 80),
         Color.rgb(255, 200, 120)}
    };

    public CirclePatternView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription("Robot on karne ke liye dabaiye");
    }

    public void setState(int s) {
        if (state != s) { state = s; invalidate(); }
    }

    /** Tap par ek lehar bahar jayegi. */
    public void tapPulse() { pulse = 1f; invalidate(); }

    private float time() {
        return (System.nanoTime() - startNs) / 1_000_000_000f;
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float cx = w / 2f, cy = h / 2f;
        float R = Math.min(w, h) / 2f - 6f;
        float t = time();
        int[] pal = PAL[state >= 0 && state < PAL.length ? state : 0];
        float speed = state == 0 ? 14f : 55f;   // degree/second
        float rot = (t * speed) % 360f;
        float breathe = 1f + 0.018f * (float) Math.sin(t * 2.0);

        // peeche naram chamak
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(Color.argb(38, Color.red(pal[1]),
                Color.green(pal[1]), Color.blue(pal[1])));
        cv.drawCircle(cx, cy, R * breathe, p);

        // bahari bindu wala ring (ghoomta)
        int dots = 36;
        for (int i = 0; i < dots; i++) {
            double a = Math.toRadians(rot + i * 360.0 / dots);
            float rr = R * 0.97f * breathe;
            float x = cx + (float) Math.cos(a) * rr;
            float y = cy + (float) Math.sin(a) * rr;
            float dr = (i % 3 == 0 ? 3.4f : 1.9f) * (R / 120f);
            p.setColor(i % 3 == 0 ? pal[2] : pal[1]);
            p.setAlpha(i % 3 == 0 ? 235 : 150);
            cv.drawCircle(x, y, Math.max(1.2f, dr), p);
        }
        p.setAlpha(255);

        // teen arc ring — alag disha, alag raftaar
        arcRing(cv, cx, cy, R * 0.86f * breathe, -rot * 1.4f,
                pal, 5.5f * R / 120f, new float[]{70, 40, 110, 55, 85});
        arcRing(cv, cx, cy, R * 0.72f * breathe, rot * 2.1f,
                new int[]{pal[1], pal[2], pal[0]},
                4f * R / 120f, new float[]{120, 60, 90, 90});
        arcRing(cv, cx, cy, R * 0.58f * breathe, -rot * 2.8f,
                new int[]{pal[2], pal[0], pal[1]},
                3.2f * R / 120f, new float[]{55, 45, 55, 45, 55, 105});

        // patle poore ring
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, 1.1f * R / 120f));
        p.setColor(Color.argb(110, 255, 255, 255));
        cv.drawCircle(cx, cy, R * 0.79f * breathe, p);
        p.setColor(Color.argb(70, Color.red(pal[0]),
                Color.green(pal[0]), Color.blue(pal[0])));
        cv.drawCircle(cx, cy, R * 0.50f * breathe, p);

        // tap lehar
        if (pulse > 0.01f) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3f * R / 120f);
            p.setColor(pal[1]);
            p.setAlpha((int) (pulse * 200));
            cv.drawCircle(cx, cy, R * (1.02f - pulse * 0.45f), p);
            p.setAlpha(255);
            pulse *= 0.90f;
        }

        // beech ka chamakta gola + mic nishaan
        float cr = R * 0.34f * breathe;
        SweepGradient sg = new SweepGradient(cx, cy,
                new int[]{pal[0], pal[1], pal[2], pal[0]}, null);
        p.setStyle(Paint.Style.FILL);
        p.setShader(sg);
        cv.save();
        cv.rotate(rot, cx, cy);
        cv.drawCircle(cx, cy, cr, p);
        cv.restore();
        p.setShader(null);
        p.setColor(Color.argb(70, 10, 5, 40));
        cv.drawCircle(cx, cy, cr * 0.78f, p);
        // mic: gol sir + danda + aadha ring
        p.setColor(Color.WHITE);
        float mw = cr * 0.30f, mh = cr * 0.52f;
        tmp.set(cx - mw / 2f, cy - mh * 0.72f, cx + mw / 2f,
                cy + mh * 0.28f);
        cv.drawRoundRect(tmp, mw / 2f, mw / 2f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(2f, cr * 0.07f));
        tmp.set(cx - cr * 0.34f, cy - cr * 0.34f,
                cx + cr * 0.34f, cy + cr * 0.40f);
        cv.drawArc(tmp, 15f, 150f, false, p);
        cv.drawLine(cx, cy + cr * 0.40f, cx, cy + cr * 0.58f, p);

        if (!isShown()) return;
        // idle dheere redraw (battery/fast), active smooth
        if (state == 0 && pulse <= 0.01f) postInvalidateDelayed(90);
        else postInvalidateOnAnimation();
    }

    private void arcRing(Canvas cv, float cx, float cy, float r,
                         float startDeg, int[] pal, float width,
                         float[] segs) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.6f, width));
        tmp.set(cx - r, cy - r, cx + r, cy + r);
        float a = startDeg;
        for (int i = 0; i < segs.length; i++) {
            p.setColor(pal[i % pal.length]);
            p.setAlpha(225);
            cv.drawArc(tmp, a, segs[i], false, p);
            a += segs[i] + 18f;
        }
        p.setAlpha(255);
    }

    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == VISIBLE) invalidate();
    }
}
