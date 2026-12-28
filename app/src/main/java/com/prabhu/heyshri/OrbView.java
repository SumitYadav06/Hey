package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Floating robot (v7.21) — gol circle wala orb band, ab apna
 * original chhota robot: antenna, kaan, chehra-screen par
 * chamakti aankhein, munh ki jagah awaaz wali lehar, chhota
 * shareer. Koi copy asset nahi, sab code se banta hai.
 *  - idle: shaant, sirf kabhi-kabhi palak jhapkegi, ghumna nahi
 *  - sunte waqt cyan, bolte waqt gulabi, sochte waqt sunahra
 *  - munh ki lehar asal awaaz ke level se hilegi
 * States: 0 idle, 1 sun rahi, 2 bol rahi, 3 soch rahi.
 */
public class OrbView extends View {
    public int state = 0;
    private float level = 0f, smooth = 0f;
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private final Path path = new Path();
    private final float[][] cur = new float[3][3];
    private boolean curInit = false;
    private float awake = 0f; // 0 soya, 1 jaaga — smooth badlega

    private static final int[][] PAL = {
        {Color.rgb(205,165,255), Color.rgb(150,70,255), Color.rgb(70,90,255)},
        {Color.rgb(130,245,255), Color.rgb(0,190,255), Color.rgb(130,80,255)},
        {Color.rgb(255,175,240), Color.rgb(215,80,255), Color.rgb(120,60,255)},
        {Color.rgb(255,225,155), Color.rgb(255,150,80), Color.rgb(200,80,255)}
    };

    public OrbView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription("Hey Siri robot");
    }

    public void setState(int s) {
        if (state != s) { state = s; invalidate(); }
    }
    public void setLevel(float l) { level = Math.max(0f, Math.min(1f, l)); }

    private float time() {
        return (System.nanoTime() - startNs) / 1_000_000_000f;
    }
    private static int clampA(float a) {
        return a < 0 ? 0 : a > 255 ? 255 : (int) a;
    }

    private int[] blendedPal() {
        int[] target = PAL[state >= 0 && state < PAL.length ? state : 0];
        if (!curInit) {
            for (int i = 0; i < 3; i++) {
                cur[i][0] = Color.red(target[i]);
                cur[i][1] = Color.green(target[i]);
                cur[i][2] = Color.blue(target[i]);
            }
            curInit = true;
        }
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            cur[i][0] += (Color.red(target[i]) - cur[i][0]) * 0.10f;
            cur[i][1] += (Color.green(target[i]) - cur[i][1]) * 0.10f;
            cur[i][2] += (Color.blue(target[i]) - cur[i][2]) * 0.10f;
            out[i] = Color.rgb((int) cur[i][0], (int) cur[i][1],
                    (int) cur[i][2]);
        }
        return out;
    }

    private void roundRect(Canvas cv, float l, float t, float r,
                           float b, float rad, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(color);
        tmp.set(l, t, r, b);
        cv.drawRoundRect(tmp, rad, rad, p);
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float t = time();
        float target = state == 1 ? level
                : state == 2 ? 0.45f + 0.35f * (float) Math.abs(
                        Math.sin(t * 7.0) * Math.sin(t * 3.1))
                : 0f;
        smooth += (target - smooth) * (target > smooth ? 0.45f : 0.12f);
        int[] pal = blendedPal();
        float u = Math.min(w, h) / 100f;      // 100x100 wala hisaab
        float cx = w / 2f;
        // Bolte/sunte halka sa upar-neeche, idle bilkul shaant
        awake += ((state == 0 ? 0.22f : 1f) - awake) * 0.06f; // idle bhi animated, poora stop nahi
        float bob = (float) Math.sin(t * (0.9 + awake * 1.5))
                * (0.7f + awake * 0.9f) * u - smooth * 2.2f * u;
        float top = h / 2f - 50f * u + bob;

        // peeche naram roshni (gol orb nahi, sirf halki chamak)
        p.setStyle(Paint.Style.FILL);
        RadialGradient glow = new RadialGradient(cx, top + 46f * u,
                52f * u,
                new int[]{Color.argb(45 + (int) (awake * 55 + smooth * 70
                        + awake * 25 * Math.sin(t * 3.0)),
                        Color.red(pal[1]), Color.green(pal[1]),
                        Color.blue(pal[1])),
                        Color.argb(0, Color.red(pal[1]),
                                Color.green(pal[1]),
                                Color.blue(pal[1]))},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setShader(glow);
        cv.drawCircle(cx, top + 46f * u, 52f * u, p);
        p.setShader(null);
        // neeche parchaai
        p.setColor(Color.argb(70, 0, 0, 20));
        tmp.set(cx - 26f * u, top + 93f * u, cx + 26f * u,
                top + 99f * u);
        cv.drawOval(tmp, p);

        // ---- baahen (shareer ke peeche) ----
        float armSwing = awake * (float) Math.sin(t * 6.0)
                * (state == 2 ? 7f : 3.5f) * u;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(8f * u);
        p.setColor(pal[2]);
        cv.drawLine(cx - 20f * u, top + 74f * u,
                cx - 33f * u, top + 84f * u + armSwing, p);
        cv.drawLine(cx + 20f * u, top + 74f * u,
                cx + 33f * u, top + 84f * u - armSwing, p);
        // haath
        p.setStyle(Paint.Style.FILL);
        p.setColor(pal[0]);
        cv.drawCircle(cx - 34f * u, top + 85f * u + armSwing, 5f * u, p);
        cv.drawCircle(cx + 34f * u, top + 85f * u - armSwing, 5f * u, p);

        // ---- pair (v7.26) ----
        float legSwing = awake * (float) Math.sin(t * 6.0)
                * (state == 2 ? 4f : 2f) * u;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(7f * u);
        p.setColor(pal[2]);
        cv.drawLine(cx - 10f * u, top + 92f * u,
                cx - 12f * u, top + 99f * u + legSwing, p);
        cv.drawLine(cx + 10f * u, top + 92f * u,
                cx + 12f * u, top + 99f * u - legSwing, p);
        // joote
        p.setStyle(Paint.Style.FILL);
        p.setColor(pal[0]);
        tmp.set(cx - 19f * u, top + 97f * u + legSwing,
                cx - 5f * u, top + 102f * u + legSwing);
        cv.drawRoundRect(tmp, 3f * u, 3f * u, p);
        tmp.set(cx + 5f * u, top + 97f * u - legSwing,
                cx + 19f * u, top + 102f * u - legSwing);
        cv.drawRoundRect(tmp, 3f * u, 3f * u, p);

        // ---- shareer ----
        LinearGradient bodyG = new LinearGradient(cx, top + 66f * u,
                cx, top + 96f * u,
                new int[]{pal[1], pal[2]}, null, Shader.TileMode.CLAMP);
        p.setShader(bodyG);
        tmp.set(cx - 21f * u, top + 66f * u, cx + 21f * u,
                top + 96f * u);
        cv.drawRoundRect(tmp, 13f * u, 13f * u, p);
        p.setShader(null);
        // chhaati ki roshni — dil jaisi chhoti chamak
        float heart = 4.6f * u * (1f + smooth * 0.45f);
        p.setColor(Color.argb(235, 255, 255, 255));
        cv.drawCircle(cx, top + 80f * u, heart, p);
        p.setColor(Color.argb(160, Color.red(pal[0]),
                Color.green(pal[0]), Color.blue(pal[0])));
        cv.drawCircle(cx, top + 80f * u, heart * 1.7f, p);

        // ---- antenna ----
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.4f * u);
        p.setColor(pal[0]);
        float sway = awake * (float) Math.sin(t * 3.2) * 3f * u;
        cv.drawLine(cx, top + 16f * u, cx + sway, top + 6f * u, p);
        p.setStyle(Paint.Style.FILL);
        float tip = (5.2f + smooth * 2.4f) * u;
        p.setColor(Color.argb(90, Color.red(pal[0]),
                Color.green(pal[0]), Color.blue(pal[0])));
        cv.drawCircle(cx + sway, top + 5f * u, tip * 1.9f, p);
        p.setColor(pal[0]);
        cv.drawCircle(cx + sway, top + 5f * u, tip, p);
        p.setColor(Color.argb(220, 255, 255, 255));
        cv.drawCircle(cx + sway - tip * 0.3f, top + 5f * u - tip * 0.3f,
                tip * 0.32f, p);

        // ---- kaan ----
        roundRect(cv, cx - 39f * u, top + 34f * u, cx - 30f * u,
                top + 54f * u, 4.5f * u, pal[2]);
        roundRect(cv, cx + 30f * u, top + 34f * u, cx + 39f * u,
                top + 54f * u, 4.5f * u, pal[2]);
        p.setColor(pal[0]);
        cv.drawCircle(cx - 34.5f * u, top + 44f * u, 2.6f * u, p);
        cv.drawCircle(cx + 34.5f * u, top + 44f * u, 2.6f * u, p);

        // ---- sir ----
        LinearGradient headG = new LinearGradient(cx - 32f * u,
                top + 14f * u, cx + 32f * u, top + 70f * u,
                new int[]{Color.rgb(248, 246, 255), pal[0], pal[1]},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL);
        p.setShader(headG);
        tmp.set(cx - 32f * u, top + 14f * u, cx + 32f * u,
                top + 70f * u);
        cv.drawRoundRect(tmp, 20f * u, 20f * u, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f * u);
        p.setColor(Color.argb(170, 255, 255, 255));
        cv.drawRoundRect(tmp, 20f * u, 20f * u, p);

        // ---- chehra screen ----
        LinearGradient faceG = new LinearGradient(cx, top + 22f * u,
                cx, top + 63f * u,
                new int[]{Color.rgb(24, 16, 58), Color.rgb(8, 6, 32)},
                null, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL);
        p.setShader(faceG);
        tmp.set(cx - 25f * u, top + 22f * u, cx + 25f * u,
                top + 63f * u);
        cv.drawRoundRect(tmp, 15f * u, 15f * u, p);
        p.setShader(null);

        // ---- aankhein ----
        // Palak: har ~3.4 second me ek chhoti jhapak
        float blinkPhase = t % 3.4f;
        float blink = blinkPhase > 3.22f
                ? Math.max(0.1f, 1f - (blinkPhase - 3.22f) * 9f) : 1f;
        float eyeOpen = awake * blink; // soya = aankhein band
        float eyeH = Math.max(1.2f * u, (state == 1 ? 11f : 9.5f) * u * eyeOpen)
                * (1f + smooth * 0.15f);
        float eyeW = 6.4f * u;
        float eyeY = top + 36f * u;
        float look = awake * (float) Math.sin(t * (state == 3 ? 1.7 : 0.8))
                * (state == 3 ? 3.2f : 1.6f) * u;
        for (int side = -1; side <= 1; side += 2) {
            float ex = cx + side * 11.5f * u + look;
            // chamak
            p.setColor(Color.argb(80, Color.red(pal[0]),
                    Color.green(pal[0]), Color.blue(pal[0])));
            cv.drawCircle(ex, eyeY, eyeW * 1.35f, p);
            roundRect(cv, ex - eyeW / 2f, eyeY - eyeH / 2f,
                    ex + eyeW / 2f, eyeY + eyeH / 2f,
                    eyeW / 2f, pal[0]);
            if (eyeOpen > 0.5f) {
                p.setColor(Color.argb(235, 255, 255, 255));
                cv.drawCircle(ex - eyeW * 0.16f, eyeY - eyeH * 0.22f,
                        1.5f * u, p);
            }
        }
        // gaal
        p.setColor(Color.argb(120, 255, 140, 200));
        tmp.set(cx - 21f * u, top + 45f * u, cx - 14f * u,
                top + 49.5f * u);
        cv.drawOval(tmp, p);
        tmp.set(cx + 14f * u, top + 45f * u, cx + 21f * u,
                top + 49.5f * u);
        cv.drawOval(tmp, p);

        // ---- munh: awaaz wali lehar / muskurahat ----
        float mouthY = top + 54f * u;
        if (state == 1 || state == 2) {
            p.setStyle(Paint.Style.FILL);
            int bars = 7;
            float gap = 4.6f * u, bw = 2.6f * u;
            for (int i = 0; i < bars; i++) {
                float f = i / (float) (bars - 1);
                float env = (float) Math.sin(f * Math.PI);
                float wave = 0.35f + 0.65f * Math.abs(
                        (float) Math.sin(t * 7.0 + i * 0.95));
                float bh = (2.2f + env * wave
                        * (3f + smooth * 11f)) * u;
                float x = cx + (i - (bars - 1) / 2f) * gap;
                p.setColor(Color.argb(245, 255, 255, 255));
                tmp.set(x - bw / 2f, mouthY - bh / 2f,
                        x + bw / 2f, mouthY + bh / 2f);
                cv.drawRoundRect(tmp, bw / 2f, bw / 2f, p);
            }
        } else if (state == 3) {
            // sochte waqt chhota gol munh
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.2f * u);
            p.setColor(Color.argb(230, 255, 255, 255));
            cv.drawCircle(cx, mouthY, 3.2f * u, p);
        } else {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.6f * u);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Color.argb(235, 255, 255, 255));
            path.reset();
            path.moveTo(cx - 7f * u, mouthY - 2f * u);
            path.quadTo(cx, mouthY + 4.5f * u,
                    cx + 7f * u, mouthY - 2f * u);
            cv.drawPath(path, p);
        }

        // jaaga ho to rang-birange taare chaaron or ghoomte
        if (awake > 0.05f) {
            for (int i = 0; i < 6; i++) {
                double a = t * 1.6 + i * Math.PI / 3.0;
                float sx = cx + (float) Math.cos(a) * 44f * u;
                float sy = top + 46f * u + (float) Math.sin(a) * 40f * u;
                float sr = (1.6f + (float) Math.sin(t * 4 + i) * 0.7f) * u;
                p.setStyle(Paint.Style.FILL);
                p.setColor(pal[i % 3]);
                p.setAlpha((int) (awake * 200));
                cv.drawCircle(sx, sy, Math.max(0.8f * u, sr), p);
            }
            p.setAlpha(255);
        }
        // soya ho to Zzz upar uthta
        if (awake < 0.6f) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb((int) ((0.6f - awake) * 320),
                    200, 190, 255));
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.35f + i / 3f) % 1f;
                p.setTextSize((7f + i * 3f) * u);
                cv.drawText("Z", cx + 30f * u + ph * 8f * u,
                        top + 22f * u - ph * 18f * u, p);
            }
        }
        if (!isShown()) return;
        if (state == 0) {
            postInvalidateDelayed(50); // ek jagah animated rahe
        } else {
            postInvalidateOnAnimation();
        }
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) invalidate();
    }
}
