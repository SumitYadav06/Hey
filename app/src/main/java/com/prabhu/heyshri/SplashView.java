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
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/**
 * v7.54 app-open animation.
 *
 * Girl wahi hai; badlav sirf motion ka hai. Poori entry ek hi
 * choreography hai: poster ka slow cinematic settle, particles ka
 * naram converge, voice orb ka saans jaisa ubhar, phir naam.
 * Har hissa agle hisse se overlap karta hai, isliye koi segment
 * achanak shuru/khatm nahi hota. Curves Emil wale strong
 * ease-out / ease-in-out hain aur drawing objects cached hain,
 * taaki frame ke beech allocation se jhatka na aaye.
 */
public class SplashView extends View {
    private static final int PARTICLES = 64;
    private static final int BARS = 52;
    private static final String NAME = "HeyShri";
    private static final String TAGLINE = "DEKHE  •  SUNE  •  SAMJHE";

    private final long startNs = System.nanoTime();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path wavePath = new Path();
    private final RectF rect = new RectF();
    private final float[] angle = new float[PARTICLES];
    private final float[] distance = new float[PARTICLES];
    private final float[] size = new float[PARTICLES];
    private final float[] phase = new float[PARTICLES];
    private final float[] speed = new float[PARTICLES];
    private final int[] particleColor = new int[PARTICLES];

    private Bitmap poster;
    private Shader backgroundShader;
    private Shader shadeShader;
    private Shader vignetteShader;
    private Shader orbShader;
    private Shader nameShader;

    public SplashView(Context context) {
        super(context);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 2;
            poster = BitmapFactory.decodeResource(getResources(),
                    R.drawable.heyshri_poster, options);
        } catch (Throwable ignored) {
        }

        java.util.Random random = new java.util.Random(754);
        int[] colors = {
                Color.rgb(125, 232, 255),
                Color.rgb(190, 145, 255),
                Color.rgb(255, 155, 224),
                Color.rgb(255, 216, 154)
        };
        for (int i = 0; i < PARTICLES; i++) {
            angle[i] = random.nextFloat() * 6.2831855f;
            distance[i] = 0.34f + random.nextFloat() * 0.78f;
            size[i] = 0.65f + random.nextFloat() * 1.75f;
            phase[i] = random.nextFloat() * 6.2831855f;
            speed[i] = 0.55f + random.nextFloat() * 0.8f;
            particleColor[i] = colors[i % colors.length];
        }
        setClickable(true);
        setContentDescription("HeyShri khul raha hai, tap karke skip karo");
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        if (w <= 0 || h <= 0) return;
        backgroundShader = new LinearGradient(0, 0, 0, h,
                new int[]{Color.rgb(3, 3, 18), Color.rgb(17, 8, 46),
                        Color.rgb(4, 3, 20)},
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP);
        shadeShader = new LinearGradient(0, 0, 0, h,
                new int[]{Color.argb(168, 3, 2, 15),
                        Color.argb(18, 3, 2, 15),
                        Color.argb(74, 3, 2, 15),
                        Color.argb(238, 3, 2, 15)},
                new float[]{0f, 0.34f, 0.60f, 0.88f},
                Shader.TileMode.CLAMP);
        vignetteShader = new RadialGradient(w * 0.5f, h * 0.43f,
                Math.max(w, h) * 0.72f,
                new int[]{Color.TRANSPARENT, Color.argb(92, 0, 0, 8)},
                new float[]{0.48f, 1f}, Shader.TileMode.CLAMP);
        nameShader = new LinearGradient(w * 0.22f, 0, w * 0.78f, 0,
                new int[]{Color.WHITE, Color.rgb(196, 226, 255),
                        Color.rgb(216, 178, 255), Color.WHITE},
                new float[]{0f, 0.38f, 0.74f, 1f},
                Shader.TileMode.CLAMP);
    }

    private static float clamp01(float value) {
        return value < 0f ? 0f : Math.min(value, 1f);
    }

    private static float segment(float time, float start, float end) {
        return clamp01((time - start) / (end - start));
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    /** Cubic-bezier ka exact y, Newton + bisection fallback ke saath. */
    private static float cubicBezier(float x, float x1, float y1,
                                     float x2, float y2) {
        x = clamp01(x);
        if (x == 0f || x == 1f) return x;
        float u = x;
        for (int i = 0; i < 5; i++) {
            float inv = 1f - u;
            float curveX = 3f * inv * inv * u * x1
                    + 3f * inv * u * u * x2 + u * u * u;
            float slope = 3f * inv * inv * x1
                    + 6f * inv * u * (x2 - x1)
                    + 3f * u * u * (1f - x2);
            if (Math.abs(slope) < 0.000001f) break;
            u -= (curveX - x) / slope;
            if (u < 0f || u > 1f) break;
        }
        if (u < 0f || u > 1f) {
            float low = 0f, high = 1f;
            u = x;
            for (int i = 0; i < 18; i++) {
                float inv = 1f - u;
                float curveX = 3f * inv * inv * u * x1
                        + 3f * inv * u * u * x2 + u * u * u;
                if (curveX < x) low = u; else high = u;
                u = (low + high) * 0.5f;
            }
        }
        float inv = 1f - u;
        return 3f * inv * inv * u * y1
                + 3f * inv * u * u * y2 + u * u * u;
    }

    private static float easeOut(float value) {
        return cubicBezier(value, 0.23f, 1f, 0.32f, 1f);
    }

    private static float easeInOut(float value) {
        return cubicBezier(value, 0.77f, 0f, 0.175f, 1f);
    }

    private static float drawerEase(float value) {
        return cubicBezier(value, 0.32f, 0.72f, 0f, 1f);
    }

    /** Dono kinaron par velocity zero — alpha/scale ke liye. */
    private static float smooth(float value) {
        value = clamp01(value);
        return value * value * value
                * (value * (value * 6f - 15f) + 10f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        if (width <= 0 || height <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float cx = width * 0.5f;
        float orbY = height * 0.688f;

        drawBackground(canvas, width, height, cx, orbY, density, t);
        drawParticles(canvas, width, cx, orbY, density, t);
        drawOrb(canvas, cx, orbY, density, t);
        drawName(canvas, width, height, cx, density, t);

        if (isShown() && t < 3.05f) postInvalidateOnAnimation();
    }

    private void drawBackground(Canvas canvas, float width, float height,
                                float cx, float orbY, float density,
                                float t) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(backgroundShader);
        paint.setAlpha(255);
        canvas.drawRect(0, 0, width, height, paint);
        paint.setShader(null);

        if (poster != null) {
            float reveal = drawerEase(segment(t, 0.08f, 1.55f));
            float settle = easeInOut(segment(t, 0f, 2.85f));
            float scale = lerp(1.075f, 1.0f, settle);
            float base = Math.max(width / poster.getWidth(),
                    height / poster.getHeight()) * scale;
            float drawW = poster.getWidth() * base;
            float drawH = poster.getHeight() * base;
            float dx = cx - drawW * 0.5f;
            float dy = height * 0.455f - drawH * 0.5f
                    + lerp(18f, 0f, settle) * density;
            bitmapPaint.setAlpha((int) (255f * reveal));
            rect.set(dx, dy, dx + drawW, dy + drawH);
            canvas.drawBitmap(poster, null, rect, bitmapPaint);
            bitmapPaint.setAlpha(255);

            float sweep = easeInOut(segment(t, 0.42f, 1.72f));
            if (sweep > 0f && sweep < 1f) {
                float band = width * 0.34f;
                float sx = lerp(-band, width + band, sweep);
                float alpha = (float) Math.sin(sweep * Math.PI);
                paint.setShader(new LinearGradient(
                        sx - band, 0, sx + band, height * 0.72f,
                        new int[]{Color.TRANSPARENT,
                                Color.argb((int) (34f * alpha),
                                        190, 225, 255),
                                Color.TRANSPARENT},
                        null, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, width, height, paint);
                paint.setShader(null);
            }
        }

        paint.setShader(shadeShader);
        canvas.drawRect(0, 0, width, height, paint);
        paint.setShader(vignetteShader);
        canvas.drawRect(0, 0, width, height, paint);
        paint.setShader(null);

        float glowIn = smooth(segment(t, 0.35f, 1.45f));
        float glowPulse = 0.92f + 0.08f
                * (float) Math.sin(t * 2.15f - 1.1f);
        float glowR = 150f * density * lerp(0.82f, 1f, glowIn);
        paint.setShader(new RadialGradient(cx, orbY, glowR,
                Color.argb((int) (92f * glowIn * glowPulse),
                        124, 82, 255),
                Color.TRANSPARENT, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, orbY, glowR, paint);
        paint.setShader(null);
    }

    private void drawParticles(Canvas canvas, float width, float cx,
                               float orbY, float density, float t) {
        float appear = smooth(segment(t, 0.12f, 0.85f));
        float converge = easeInOut(segment(t, 0.18f, 1.48f));
        float release = easeInOut(segment(t, 1.48f, 2.85f));
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);

        for (int i = 0; i < PARTICLES; i++) {
            float orbit = angle[i]
                    + t * 0.055f * speed[i] * (i % 2 == 0 ? 1f : -1f);
            float startDistance = distance[i] * width * 0.58f;
            float ringDistance = (0.20f + (i % 7) * 0.012f) * width;
            float dist = lerp(startDistance, ringDistance, converge);
            dist += release * (10f + size[i] * 9f) * density;
            float x = cx + (float) Math.cos(orbit) * dist;
            float y = orbY + (float) Math.sin(orbit) * dist * 0.74f
                    - release * (5f + size[i] * 5f) * density;
            float twinkle = 0.72f + 0.28f
                    * (float) Math.sin(t * (0.85f + speed[i]) + phase[i]);
            int color = particleColor[i];
            int alpha = (int) (150f * appear * twinkle);
            paint.setColor(Color.argb(alpha, Color.red(color),
                    Color.green(color), Color.blue(color)));
            canvas.drawCircle(x, y, size[i] * 1.05f * density, paint);
        }
        paint.setAlpha(255);
    }

    private void drawOrb(Canvas canvas, float cx, float orbY,
                         float density, float t) {
        float enter = easeOut(segment(t, 0.48f, 1.42f));
        if (enter <= 0f) return;
        float settle = smooth(segment(t, 1.15f, 2.0f));
        float breathe = 1f + settle * 0.012f
                * (float) Math.sin(t * 2.15f - 1.1f);
        float radius = 37f * density * lerp(0.92f, 1f, enter) * breathe;

        if (orbShader == null) {
            float r = 37f * density;
            orbShader = new RadialGradient(-r * 0.36f, -r * 0.42f,
                    r * 1.72f,
                    new int[]{Color.rgb(240, 252, 255),
                            Color.rgb(122, 204, 255),
                            Color.rgb(132, 82, 255),
                            Color.rgb(48, 20, 124)},
                    new float[]{0f, 0.36f, 0.73f, 1f},
                    Shader.TileMode.CLAMP);
        }

        canvas.save();
        canvas.translate(cx, orbY);

        float waveEnvelope = smooth(segment(t, 0.72f, 1.55f));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(2.45f * density);
        for (int i = 0; i < BARS; i++) {
            double a = i * 6.28318530718 / BARS + t * 0.16;
            float wave = 0.5f + 0.28f * (float) Math.sin(
                    t * 3.4f + i * 0.62f)
                    + 0.22f * (float) Math.sin(
                    t * 1.35f - i * 0.21f);
            float inner = radius * 1.30f;
            float outer = inner + (4f + 17f * wave * waveEnvelope)
                    * density;
            int color = i % 3 == 0 ? Color.rgb(92, 226, 255)
                    : i % 3 == 1 ? Color.rgb(178, 128, 255)
                    : Color.rgb(255, 138, 222);
            paint.setColor(Color.argb((int) (198f * enter),
                    Color.red(color), Color.green(color),
                    Color.blue(color)));
            canvas.drawLine((float) Math.cos(a) * inner,
                    (float) Math.sin(a) * inner,
                    (float) Math.cos(a) * outer,
                    (float) Math.sin(a) * outer, paint);
        }

        for (int k = 0; k < 2; k++) {
            float rr = radius * (1.16f + k * 0.31f);
            float start = t * (k == 0 ? 18f : -13f) + k * 128f;
            paint.setStrokeWidth(1.35f * density);
            paint.setColor(k == 0
                    ? Color.argb((int) (150f * enter), 150, 226, 255)
                    : Color.argb((int) (86f * enter), 255, 196, 154));
            rect.set(-rr, -rr, rr, rr);
            canvas.drawArc(rect, start, 112f, false, paint);
        }

        canvas.save();
        float coreScale = radius / (37f * density);
        canvas.scale(coreScale, coreScale);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(orbShader);
        paint.setAlpha((int) (255f * enter));
        canvas.drawCircle(0, 0, 37f * density, paint);
        paint.setAlpha(255);
        paint.setShader(null);
        canvas.restore();

        wavePath.reset();
        float amp = radius * 0.27f * waveEnvelope
                * (0.82f + 0.18f * (float) Math.sin(t * 2.15f));
        for (int i = 0; i <= 44; i++) {
            float fx = -0.60f + i * (1.20f / 44f);
            float fy = (float) Math.sin(fx * 8.2f - t * 4.3f)
                    * amp * (1f - Math.abs(fx) * 0.82f);
            if (i == 0) wavePath.moveTo(fx * radius, fy);
            else wavePath.lineTo(fx * radius, fy);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f * density);
        paint.setColor(Color.argb((int) (228f * enter),
                255, 255, 255));
        canvas.drawPath(wavePath, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb((int) (70f * enter),
                255, 255, 255));
        rect.set(-radius * 0.50f, -radius * 0.76f,
                radius * 0.08f, -radius * 0.36f);
        canvas.drawOval(rect, paint);
        canvas.restore();
    }

    private void drawName(Canvas canvas, float width, float height,
                          float cx, float density, float t) {
        float nameY = height * 0.828f;
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(57f * density);
        paint.setLetterSpacing(0.005f);
        float total = paint.measureText(NAME);
        float x = cx - total * 0.5f;

        for (int i = 0; i < NAME.length(); i++) {
            String letter = NAME.substring(i, i + 1);
            float letterWidth = paint.measureText(letter);
            float progress = easeOut(segment(
                    t, 1.16f + i * 0.034f, 1.78f + i * 0.034f));
            if (progress > 0f) {
                paint.setShader(nameShader);
                paint.setAlpha((int) (255f * progress));
                paint.setShadowLayer(16f * density, 0, 4f * density,
                        Color.argb((int) (132f * progress),
                                112, 72, 255));
                canvas.drawText(letter, x,
                        nameY + (1f - progress) * 17f * density, paint);
                paint.clearShadowLayer();
                paint.setAlpha(255);
                paint.setShader(null);
            }
            x += letterWidth;
        }
        paint.setLetterSpacing(0f);

        float line = easeInOut(segment(t, 1.72f, 2.28f));
        if (line > 0f) {
            float half = 72f * density * line;
            paint.setShader(new LinearGradient(cx - half, 0, cx + half, 0,
                    new int[]{Color.TRANSPARENT,
                            Color.rgb(255, 216, 154),
                            Color.TRANSPARENT},
                    null, Shader.TileMode.CLAMP));
            canvas.drawRect(cx - half, nameY + 19f * density,
                    cx + half, nameY + 20.4f * density, paint);
            paint.setShader(null);
        }

        float tag = easeOut(segment(t, 1.94f, 2.48f));
        if (tag > 0f) {
            paint.setTypeface(Typeface.create(
                    "sans-serif", Typeface.NORMAL));
            paint.setTextSize(12.5f * density);
            paint.setLetterSpacing(0.30f);
            paint.setColor(Color.argb((int) (222f * tag),
                    208, 224, 255));
            canvas.drawText(TAGLINE,
                    cx - paint.measureText(TAGLINE) * 0.5f,
                    nameY + 50f * density + (1f - tag) * 7f * density,
                    paint);
            paint.setLetterSpacing(0f);
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) postInvalidateOnAnimation();
    }
}
