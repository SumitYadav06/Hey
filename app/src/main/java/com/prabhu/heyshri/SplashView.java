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
import android.graphics.Typeface;
import android.view.View;

/** v7.52 app open animation — code se premium entry:
 *  andhera gradient, chamakte sitaare, phailti glow ring,
 *  pyara robot uchhal kar aaye, "HeyShri" akshar ek-ek karke,
 *  tagline + shimmer bar. ~2.6 second, tap par skip
 *  (MainActivity sambhalta hai). */
public class SplashView extends View {
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int N = 42;
    private final float[] sx = new float[N], sy = new float[N],
            ss = new float[N], sp = new float[N];

    public SplashView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        java.util.Random r = new java.util.Random(752);
        for (int i = 0; i < N; i++) {
            sx[i] = r.nextFloat(); sy[i] = r.nextFloat();
            ss[i] = 0.6f + r.nextFloat() * 1.6f;
            sp[i] = r.nextFloat() * 6.28f;
        }
        setClickable(true);
        setContentDescription("HeyShri khul raha hai, tap karke skip karo");
    }

    private static float clamp01(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }
    /** 0..1 progress kisi hisse ke liye. */
    private static float seg(float t, float a, float b) {
        return clamp01((t - a) / (b - a));
    }
    private static float easeOut(float v) {
        return 1f - (1f - v) * (1f - v) * (1f - v);
    }
    private static float overshoot(float v) {
        float u = v - 1f;
        return 1f + 2.4f * u * u * u + 1.4f * u * u;
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float cx = w / 2f, cy = h * 0.40f;

        // Andhera premium gradient.
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{Color.rgb(10, 6, 38), Color.rgb(26, 10, 66),
                        Color.rgb(8, 20, 54)},
                null, Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.FILL);
        cv.drawRect(0, 0, w, h, p);
        p.setShader(null);
        // Beech me naram glow.
        float glowA = easeOut(seg(t, 0f, 0.8f));
        p.setShader(new RadialGradient(cx, cy, w * 0.62f,
                Color.argb((int) (110 * glowA), 130, 80, 255),
                Color.TRANSPARENT, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, w * 0.62f, p);
        p.setShader(null);

        // Chamakte sitaare.
        for (int i = 0; i < N; i++) {
            float x = sx[i] * w + (float) Math.sin(t * 0.5 + sp[i]) * 8f * d;
            float y = sy[i] * h;
            float tw = 0.3f + 0.7f * Math.abs(
                    (float) Math.sin(t * (0.9 + ss[i]) + sp[i]));
            int col = i % 3 == 0 ? Color.rgb(255, 214, 150)
                    : i % 3 == 1 ? Color.rgb(150, 225, 255)
                    : Color.rgb(255, 170, 230);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb((int) (tw * 170), Color.red(col),
                    Color.green(col), Color.blue(col)));
            float r = ss[i] * 1.6f * d;
            cv.drawCircle(x, y, r, p);
            if (ss[i] > 1.6f) {
                p.setStrokeWidth(1.1f * d);
                p.setStyle(Paint.Style.STROKE);
                float L = r * 3.2f;
                cv.drawLine(x - L, y, x + L, y, p);
                cv.drawLine(x, y - L, x, y + L, p);
            }
        }

        // Phailti glow ring — teen, ek ke baad ek.
        int[] ringCol = {Color.rgb(60, 220, 255),
                Color.rgb(170, 90, 255), Color.rgb(255, 110, 220)};
        for (int i = 0; i < 3; i++) {
            float rp = seg(t, 0.15f + i * 0.35f, 1.9f + i * 0.35f);
            if (rp <= 0 || rp >= 1) continue;
            float rr = (34f + rp * 150f) * d;
            int col = ringCol[i];
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth((3.2f - rp * 2.2f) * d);
            p.setColor(Color.argb((int) ((1f - rp) * 200),
                    Color.red(col), Color.green(col), Color.blue(col)));
            cv.drawCircle(cx, cy, rr, p);
        }

        // Robot — uchhal kar aaye, phir dheere tairta rahe.
        float popIn = seg(t, 0.1f, 0.85f);
        float pop = 0.9f + 0.1f * overshoot(popIn);
        float bob = (float) Math.sin(t * 2.4) * 5f * d
                * seg(t, 0.85f, 1.3f);
        float S = 92f * d * Math.max(0.01f, pop); // aadha size
        float ry = cy + bob;
        // Neeche parchhai / platform glow.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, ry + S * 1.28f, S * 1.05f,
                Color.argb(120, 90, 160, 255), Color.TRANSPARENT,
                Shader.TileMode.CLAMP));
        cv.drawOval(new RectF(cx - S * 1.05f, ry + S * 1.05f,
                cx + S * 1.05f, ry + S * 1.5f), p);
        p.setShader(null);
        // Kaan.
        p.setColor(Color.rgb(70, 60, 170));
        cv.drawRoundRect(new RectF(cx - S * 1.14f, ry - S * 0.34f,
                cx - S * 0.92f, ry + S * 0.34f), S * 0.16f, S * 0.16f, p);
        cv.drawRoundRect(new RectF(cx + S * 0.92f, ry - S * 0.34f,
                cx + S * 1.14f, ry + S * 0.34f), S * 0.16f, S * 0.16f, p);
        // Sir — glass gradient.
        p.setShader(new LinearGradient(cx - S, ry - S, cx + S, ry + S,
                new int[]{Color.rgb(240, 248, 255), Color.rgb(170, 205, 255),
                        Color.rgb(150, 130, 255)},
                null, Shader.TileMode.CLAMP));
        cv.drawRoundRect(new RectF(cx - S, ry - S * 0.92f,
                cx + S, ry + S * 0.92f), S * 0.52f, S * 0.52f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.2f * d);
        p.setColor(Color.argb(220, 255, 255, 255));
        cv.drawRoundRect(new RectF(cx - S, ry - S * 0.92f,
                cx + S, ry + S * 0.92f), S * 0.52f, S * 0.52f, p);
        // Chehra — gehra glass.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cx, ry - S * 0.7f, cx, ry + S * 0.7f,
                new int[]{Color.rgb(24, 18, 66), Color.rgb(10, 10, 38)},
                null, Shader.TileMode.CLAMP));
        cv.drawRoundRect(new RectF(cx - S * 0.78f, ry - S * 0.68f,
                cx + S * 0.78f, ry + S * 0.68f), S * 0.42f, S * 0.42f, p);
        p.setShader(null);
        // Antenna + chamakta dil-gola.
        p.setStrokeWidth(4f * d);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Color.rgb(190, 210, 255));
        cv.drawLine(cx, ry - S * 0.92f, cx, ry - S * 1.22f, p);
        float pulse = 0.8f + 0.35f * (float) Math.sin(t * 5.5);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, ry - S * 1.34f, S * 0.3f * pulse,
                Color.argb(190, 255, 110, 220), Color.TRANSPARENT,
                Shader.TileMode.CLAMP));
        cv.drawCircle(cx, ry - S * 1.34f, S * 0.3f * pulse, p);
        p.setShader(null);
        p.setColor(Color.rgb(255, 110, 220));
        cv.drawCircle(cx, ry - S * 1.34f, S * 0.13f * pulse, p);
        p.setColor(Color.WHITE);
        cv.drawCircle(cx - S * 0.045f, ry - S * 1.39f, S * 0.04f, p);
        // Aankhein — chamakti, ek baar palak jhapke.
        float blink = 1f;
        float bt = (t - 1.55f) / 0.16f;
        if (bt > 0 && bt < 1) blink = 1f - (float) Math.sin(bt * Math.PI) * 0.88f;
        float eyeY = ry - S * 0.16f, eyeDX = S * 0.36f;
        for (int s = -1; s <= 1; s += 2) {
            float ex = cx + s * eyeDX;
            p.setShader(new RadialGradient(ex, eyeY, S * 0.24f,
                    Color.argb(170, 60, 220, 255), Color.TRANSPARENT,
                    Shader.TileMode.CLAMP));
            cv.drawCircle(ex, eyeY, S * 0.24f, p);
            p.setShader(null);
            p.setColor(Color.rgb(120, 235, 255));
            cv.drawOval(new RectF(ex - S * 0.11f, eyeY - S * 0.17f * blink,
                    ex + S * 0.11f, eyeY + S * 0.17f * blink), p);
            if (blink > 0.4f) {
                p.setColor(Color.WHITE);
                cv.drawCircle(ex - S * 0.035f, eyeY - S * 0.06f,
                        S * 0.04f, p);
            }
        }
        // Gaal + muskurahat.
        p.setColor(Color.argb(120, 255, 130, 200));
        cv.drawOval(new RectF(cx - S * 0.66f, ry + S * 0.08f,
                cx - S * 0.38f, ry + S * 0.3f), p);
        cv.drawOval(new RectF(cx + S * 0.38f, ry + S * 0.08f,
                cx + S * 0.66f, ry + S * 0.3f), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4.5f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(Color.rgb(160, 240, 255));
        float smile = easeOut(seg(t, 0.7f, 1.2f));
        cv.drawArc(new RectF(cx - S * 0.26f, ry + S * 0.02f,
                cx + S * 0.26f, ry + S * 0.44f),
                25f, 130f * smile, false, p);

        // "HeyShri" — akshar ek-ek karke upar aayein.
        String name = "HeyShri";
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        p.setTextSize(46f * d);
        float total = p.measureText(name);
        float x = cx - total / 2f;
        float baseY = cy + 168f * d;
        int[] letterCol = {Color.WHITE, Color.WHITE, Color.WHITE,
                Color.rgb(120, 235, 255), Color.rgb(170, 140, 255),
                Color.rgb(255, 140, 225), Color.rgb(255, 140, 225)};
        for (int i = 0; i < name.length(); i++) {
            String ch = name.substring(i, i + 1);
            float lp = easeOut(seg(t, 0.55f + i * 0.09f,
                    1.15f + i * 0.09f));
            int col = letterCol[Math.min(i, letterCol.length - 1)];
            p.setColor(Color.argb((int) (255 * lp),
                    Color.red(col), Color.green(col), Color.blue(col)));
            p.setShadowLayer(12f * d, 0, 3f * d,
                    Color.argb((int) (150 * lp), 90, 60, 255));
            cv.drawText(ch, x, baseY + (1f - lp) * 26f * d, p);
            x += p.measureText(ch);
        }
        p.clearShadowLayer();

        // Tagline.
        float tagP = easeOut(seg(t, 1.25f, 1.8f));
        p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        p.setTextSize(13.5f * d);
        p.setLetterSpacing(0.22f);
        String tag = "DEKHE  •  SUNE  •  SAMJHE";
        p.setColor(Color.argb((int) (225 * tagP), 190, 215, 255));
        cv.drawText(tag, cx - p.measureText(tag) / 2f,
                baseY + 46f * d, p);
        p.setLetterSpacing(0f);

        // Shimmer progress bar.
        float barP = seg(t, 0.35f, 2.1f);
        float bw = Math.min(w * 0.52f, 230f * d);
        float bx = cx - bw / 2f, by = baseY + 66f * d;
        p.setColor(Color.argb(70, 170, 190, 255));
        cv.drawRoundRect(new RectF(bx, by, bx + bw, by + 5f * d),
                3f * d, 3f * d, p);
        if (barP > 0) {
            p.setShader(new LinearGradient(bx, 0, bx + bw, 0,
                    new int[]{Color.rgb(60, 220, 255),
                            Color.rgb(170, 90, 255),
                            Color.rgb(255, 110, 220)},
                    null, Shader.TileMode.CLAMP));
            cv.drawRoundRect(new RectF(bx, by,
                    bx + bw * easeOut(barP), by + 5f * d),
                    3f * d, 3f * d, p);
            p.setShader(null);
            // Aage chamakta gola.
            p.setColor(Color.WHITE);
            cv.drawCircle(bx + bw * easeOut(barP), by + 2.5f * d,
                    4f * d, p);
        }
        if (isShown()) postInvalidateDelayed(16);
    }

    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == VISIBLE) invalidate();
    }
}
