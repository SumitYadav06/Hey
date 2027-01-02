package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/** v7.53 app open animation — robot nahi, cinematic entry:
 *  andhere me roshni ki lakeer, girl ki jhalak dheere saaf,
 *  voice-wave ka jeevant gola (sunne ki pehchan), phir
 *  "HeyShri" bada naam roshni ki lehar ke saath.
 *  ~3 second, tap = skip (MainActivity sambhalta hai). */
public class SplashView extends View {
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap poster;
    private static final int N = 90;
    private final float[] pa = new float[N], pr = new float[N],
            ps = new float[N], pp = new float[N];

    public SplashView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            poster = BitmapFactory.decodeResource(getResources(),
                    R.drawable.heyshri_poster, o);
        } catch (Throwable ignored) {}
        java.util.Random r = new java.util.Random(753);
        for (int i = 0; i < N; i++) {
            pa[i] = r.nextFloat() * 6.283f;          // kon
            pr[i] = 0.25f + r.nextFloat() * 1.15f;   // doori
            ps[i] = 0.7f + r.nextFloat() * 2.0f;     // size
            pp[i] = r.nextFloat() * 6.283f;          // phase
        }
        setClickable(true);
        setContentDescription("HeyShri khul raha hai, tap karke skip karo");
    }

    private static float clamp01(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }
    private static float seg(float t, float a, float b) {
        return clamp01((t - a) / (b - a));
    }
    /** Strong ease-out cubic-bezier(0.23,1,0.32,1) ka andaz. */
    private static float easeOut(float v) {
        float u = 1f - v;
        return 1f - u * u * u;
    }
    private static float easeInOut(float v) {
        return v < 0.5f ? 4f * v * v * v
                : 1f - (float) Math.pow(-2f * v + 2f, 3) / 2f;
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float cx = w / 2f;
        float orbY = h * 0.705f;

        // 1) Andhera — gehra indigo, kinare kaale.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{Color.rgb(4, 3, 16), Color.rgb(16, 8, 44),
                        Color.rgb(5, 4, 22)},
                null, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // 2) Girl ki jhalak — dheere saaf, camera zoom feel
        //    (bada se asal size, halka upar sarakta hua).
        if (poster != null) {
            float reveal = easeInOut(seg(t, 0.25f, 1.7f));
            float scale = 1.22f - 0.20f * easeOut(seg(t, 0f, 3f));
            float pw = poster.getWidth(), ph = poster.getHeight();
            float base = Math.max(w / pw, h / ph) * scale;
            float dw = pw * base, dh = ph * base;
            float dx = cx - dw / 2f;
            float dy = h * 0.46f - dh / 2f
                    + (1f - easeOut(seg(t, 0f, 3f))) * 26f * d;
            p.setAlpha((int) (255 * reveal));
            cv.drawBitmap(poster, null,
                    new RectF(dx, dy, dx + dw, dy + dh), p);
            p.setAlpha(255);
        }
        // Upar-neeche andhera parda — naam aur gola saaf dikhe.
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{Color.argb(190, 3, 2, 14),
                        Color.argb(30, 3, 2, 14),
                        Color.argb(120, 3, 2, 14),
                        Color.argb(245, 3, 2, 14)},
                new float[]{0f, 0.34f, 0.58f, 0.86f},
                Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // 3) Roshni ki lakeer — beech se phailti hui pehli chamak.
        float slit = seg(t, 0.05f, 0.9f);
        if (slit > 0 && slit < 1) {
            float len = w * 0.46f * easeOut(slit);
            int a = (int) (220 * Math.sin(slit * Math.PI));
            p.setShader(new LinearGradient(cx - len, 0, cx + len, 0,
                    new int[]{Color.TRANSPARENT,
                            Color.argb(a, 190, 225, 255),
                            Color.TRANSPARENT},
                    null, Shader.TileMode.CLAMP));
            cv.drawRect(cx - len, orbY - 1.2f * d,
                    cx + len, orbY + 1.2f * d, p);
            p.setShader(null);
        }

        // 4) Glow particles — pehle gole ki taraf, phir bahar tairte.
        float gather = easeInOut(seg(t, 0.1f, 1.15f));
        float drift = seg(t, 1.15f, 3f);
        for (int i = 0; i < N; i++) {
            float dist = pr[i] * w * 0.62f * (1f - 0.78f * gather)
                    + drift * 30f * d;
            float ang = pa[i] + t * 0.12f * (i % 2 == 0 ? 1 : -1);
            float x = cx + (float) Math.cos(ang) * dist;
            float y = orbY + (float) Math.sin(ang) * dist * 0.72f
                    - drift * (14f + ps[i] * 16f) * d;
            float tw = 0.35f + 0.65f * Math.abs(
                    (float) Math.sin(t * (1.1 + ps[i]) + pp[i]));
            int col = i % 4 == 0 ? Color.rgb(255, 214, 150)
                    : i % 4 == 1 ? Color.rgb(120, 235, 255)
                    : i % 4 == 2 ? Color.rgb(190, 140, 255)
                    : Color.rgb(255, 150, 225);
            float alpha = seg(t, 0.05f, 0.5f) * tw;
            p.setColor(Color.argb((int) (alpha * 210),
                    Color.red(col), Color.green(col), Color.blue(col)));
            cv.drawCircle(x, y, ps[i] * 1.5f * d, p);
            if (ps[i] > 2.2f) { // bade kano par halki chamak
                p.setShader(new RadialGradient(x, y, ps[i] * 6f * d,
                        Color.argb((int) (alpha * 90),
                                Color.red(col), Color.green(col),
                                Color.blue(col)),
                        Color.TRANSPARENT, Shader.TileMode.CLAMP));
                cv.drawCircle(x, y, ps[i] * 6f * d, p);
                p.setShader(null);
            }
        }

        // 5) Voice-wave gola — jeevant core + ghumti lehar-baar.
        float orbIn = easeOut(seg(t, 0.35f, 1.25f));
        float breathe = 1f + 0.045f * (float) Math.sin(t * 3.1);
        float R = 38f * d * (0.72f + 0.28f * orbIn) * breathe;
        if (orbIn > 0) {
            // Bahari naram roshni.
            p.setShader(new RadialGradient(cx, orbY, R * 3.4f,
                    Color.argb((int) (130 * orbIn), 130, 90, 255),
                    Color.TRANSPARENT, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, orbY, R * 3.4f, p);
            p.setShader(null);
            // Lehar-baar (voice wave) gole ke chaaron or.
            int bars = 56;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < bars; i++) {
                double ang = i * 6.28318 / bars + t * 0.35;
                float wave = 0.5f + 0.5f * (float) Math.sin(
                        t * 4.6 + i * 0.85)
                        * (float) Math.sin(t * 1.7 + i * 0.23);
                float inner = R * 1.32f;
                float outer = inner + (5f + 21f * wave) * d * orbIn;
                int col = i % 3 == 0 ? Color.rgb(90, 225, 255)
                        : i % 3 == 1 ? Color.rgb(175, 125, 255)
                        : Color.rgb(255, 135, 220);
                p.setStrokeWidth(2.6f * d);
                p.setColor(Color.argb((int) (215 * orbIn),
                        Color.red(col), Color.green(col), Color.blue(col)));
                cv.drawLine(cx + (float) Math.cos(ang) * inner,
                        orbY + (float) Math.sin(ang) * inner,
                        cx + (float) Math.cos(ang) * outer,
                        orbY + (float) Math.sin(ang) * outer, p);
            }
            // Do patli ghumti ring.
            for (int k = 0; k < 2; k++) {
                float rr = R * (1.18f + k * 0.34f);
                float start = (t * (k == 0 ? 55f : -38f) + k * 130f) % 360f;
                p.setStrokeWidth(1.6f * d);
                p.setColor(Color.argb((int) ((k == 0 ? 190 : 110) * orbIn),
                        k == 0 ? 150 : 255, k == 0 ? 225 : 190,
                        k == 0 ? 255 : 150));
                cv.drawArc(new RectF(cx - rr, orbY - rr, cx + rr, orbY + rr),
                        start, 105f, false, p);
            }
            // Core — glass gola, andar roshni.
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(cx - R * 0.35f, orbY - R * 0.4f,
                    R * 1.7f,
                    new int[]{Color.rgb(235, 250, 255),
                            Color.rgb(120, 200, 255),
                            Color.rgb(130, 80, 255),
                            Color.rgb(52, 22, 130)},
                    new float[]{0f, 0.35f, 0.72f, 1f},
                    Shader.TileMode.CLAMP));
            p.setAlpha((int) (255 * orbIn));
            cv.drawCircle(cx, orbY, R, p);
            p.setAlpha(255);
            p.setShader(null);
            // Core ke andar awaaz ki lehar (sine).
            Path wavePath = new Path();
            float amp = R * 0.34f * (0.55f + 0.45f
                    * (float) Math.sin(t * 3.4));
            for (int i = 0; i <= 40; i++) {
                float fx = -0.62f + i * (1.24f / 40f);
                float fy = (float) Math.sin(fx * 9f - t * 7f)
                        * amp * (1f - Math.abs(fx) * 0.85f);
                if (i == 0) wavePath.moveTo(cx + fx * R, orbY + fy);
                else wavePath.lineTo(cx + fx * R, orbY + fy);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.2f * d);
            p.setColor(Color.argb((int) (235 * orbIn), 255, 255, 255));
            cv.drawPath(wavePath, p);
            // Upar chamak.
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb((int) (120 * orbIn), 255, 255, 255));
            cv.drawOval(new RectF(cx - R * 0.52f, orbY - R * 0.78f,
                    cx + R * 0.1f, orbY - R * 0.34f), p);
        }

        // 6) Naam — bada, akshar upar uthte hue, roshni lehar.
        String name = "HeyShri";
        float nameY = h * 0.835f;
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        p.setTextSize(58f * d);
        float total = p.measureText(name);
        float x = cx - total / 2f;
        for (int i = 0; i < name.length(); i++) {
            String ch = name.substring(i, i + 1);
            float lp = easeOut(seg(t, 1.05f + i * 0.085f,
                    1.75f + i * 0.085f));
            if (lp > 0) {
                float cw = p.measureText(ch);
                p.setShader(new LinearGradient(x, nameY - 58f * d,
                        x + cw, nameY,
                        new int[]{Color.WHITE, Color.rgb(190, 220, 255),
                                Color.rgb(200, 160, 255)},
                        null, Shader.TileMode.CLAMP));
                p.setAlpha((int) (255 * lp));
                p.setShadowLayer(18f * d, 0, 4f * d,
                        Color.argb((int) (170 * lp), 110, 70, 255));
                cv.drawText(ch, x, nameY + (1f - lp) * 34f * d, p);
                p.clearShadowLayer();
                p.setAlpha(255);
                p.setShader(null);
            }
            x += p.measureText(ch);
        }
        // 7) Sunehri lakeer + tagline.
        float lineP = easeOut(seg(t, 1.8f, 2.35f));
        if (lineP > 0) {
            float lw = 74f * d * lineP;
            p.setShader(new LinearGradient(cx - lw, 0, cx + lw, 0,
                    new int[]{Color.TRANSPARENT,
                            Color.rgb(255, 214, 150),
                            Color.TRANSPARENT},
                    null, Shader.TileMode.CLAMP));
            cv.drawRect(cx - lw, nameY + 20f * d,
                    cx + lw, nameY + 21.6f * d, p);
            p.setShader(null);
        }
        float tagP = easeOut(seg(t, 2.0f, 2.55f));
        if (tagP > 0) {
            p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            p.setTextSize(13f * d);
            p.setLetterSpacing(0.34f);
            String tag = "DEKHE • SUNE • SAMJHE";
            p.setColor(Color.argb((int) (230 * tagP), 205, 220, 255));
            cv.drawText(tag, cx - p.measureText(tag) / 2f,
                    nameY + 52f * d, p);
            p.setLetterSpacing(0f);
        }
        if (isShown()) postInvalidateDelayed(16);
    }

    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == VISIBLE) invalidate();
    }
}
