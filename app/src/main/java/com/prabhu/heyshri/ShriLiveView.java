package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/**
 * Original live neon artwork drawn in code: a violet female silhouette
 * with long flowing light-strand hair, a flower, sparkles and a glowing
 * core. Loop animation — glow pulse, strand shimmer, breathing zoom.
 * States: 0 idle, 1 listening (cyan rings/waveform), 2 speaking (pink
 * glow), 3 thinking (orange). No copied assets.
 */
public class ShriLiveView extends View {
    public int state = 0;
    private float level = 0f, smooth = 0f;
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Allocations kam: palettes/arrays static, Path/RectF reuse,
    // hair gradients cache (34 strands x har frame naye gradient
    // banna sabse mehenga tha).
    private static final int[][] PALETTES = {
        {Color.rgb(205,165,255), Color.rgb(150,70,255), Color.rgb(80,90,255)},
        {Color.rgb(120,240,255), Color.rgb(0,190,255), Color.rgb(130,80,255)},
        {Color.rgb(255,170,240), Color.rgb(215,80,255), Color.rgb(120,60,255)},
        {Color.rgb(255,220,150), Color.rgb(255,150,80), Color.rgb(200,80,255)}
    };
    private static final float[] GRAD_POS_3 = {0f, 0.45f, 1f};
    private static final float[] GRAD_POS_2 = {0f, 1f};
    private static final int[] FILL_COLORS = {
        Color.argb(235, 46, 18, 96), Color.argb(225, 96, 36, 180),
        Color.argb(215, 30, 14, 78), Color.argb(200, 10, 8, 44)};
    private static final float[] FILL_POS = {0f, 0.38f, 0.72f, 1f};
    private static final float[] CORE_POS = {0f, 0.22f, 0.52f, 0.82f, 1f};
    private final int[] coreColors = new int[5];
    private final Path hairPath = new Path();
    private final Path bodyPath = new Path();
    private final RectF tmpRect = new RectF();
    private final LinearGradient[] hairGrads = new LinearGradient[34];
    private int hairGradKey = Integer.MIN_VALUE;
    private RadialGradient haloGrad;
    private int haloGradKey = Integer.MIN_VALUE;

    public ShriLiveView(Context c) { super(c); setLayerType(LAYER_TYPE_HARDWARE, null); }
    public void setState(int s) {
        if (state != s) { state = s; invalidate(); }
    }
    public void setLevel(float l) { level = Math.max(0f, Math.min(1f, l)); }
    /** Alpha hamesha 0..255 ke andar (pulse/energy se upar ja sakta tha). */
    private static int clampAlpha(float a) {
        return a < 0f ? 0 : a > 255f ? 255 : (int) a;
    }
    private float time() { return (System.nanoTime() - startNs) / 1_000_000_000f; }
    private float fract(float v) { return v - (float) Math.floor(v); }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float t = time(), w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float target = state == 2
                ? 0.45f + 0.35f * (float) Math.abs(Math.sin(t * 7.0) * Math.sin(t * 3.1))
                : state == 1 ? level : 0f;
        smooth += (target - smooth) * 0.18f;
        float energy = smooth;

        int[] pal = PALETTES[state >= 0 && state < PALETTES.length ? state : 0];

        // breathing zoom around centre
        float zoom = 1f + 0.018f * (float) Math.sin(t * 0.9) + energy * 0.02f;
        cv.save();
        cv.scale(zoom, zoom, w / 2f, h * 0.46f);

        float cx = w * 0.56f;                 // figure slightly right of centre
        float headR = w * 0.115f;
        float headY = h * 0.335f;
        float pulse = 0.75f + 0.25f * (float) Math.sin(t * 1.7) + energy * 0.35f;

        drawHalo(cv, cx, headY, w * 0.42f, pal[1], pulse);
        drawHair(cv, t, cx, headY, headR, w, h, pal, energy);
        drawSilhouette(cv, t, cx, headY, headR, w, h, pal, pulse);
        drawFlower(cv, cx - headR * 0.95f, headY - headR * 0.72f, headR * 0.34f, t, pal[0]);
        drawSparkles(cv, t, w, h, pal[0]);
        drawCore(cv, t, w * 0.5f, h * 0.60f, w * 0.085f, pal, energy);
        cv.restore();

        if (state == 0) postInvalidateDelayed(66); // v7.12 idle battery bache
        else postInvalidateOnAnimation();
    }

    private void drawHalo(Canvas cv, float cx, float cy, float r, int col, float pulse) {
        p.setStyle(Paint.Style.FILL);
        int key = ((int) cx * 31 + (int) cy) * 31 + (int) r;
        key = key * 31 + col;
        if (haloGrad == null || key != haloGradKey) {
            haloGradKey = key;
            haloGrad = new RadialGradient(cx, cy, r,
                    new int[]{Color.argb(90, Color.red(col), Color.green(col), Color.blue(col)),
                              Color.TRANSPARENT},
                    GRAD_POS_2, Shader.TileMode.CLAMP);
        }
        p.setShader(haloGrad);
        p.setAlpha(clampAlpha(255f * pulse));
        cv.drawCircle(cx, cy, r, p);
        p.setAlpha(255);
        p.setShader(null);
    }

    /** Long flowing light-strand hair sweeping down both sides. */
    private void drawHair(Canvas cv, float t, float cx, float headY, float headR,
                          float w, float h, int[] pal, float energy) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        int strands = 34;
        int gradKey = ((int) w * 31 + (int) h) * 31 + state;
        if (gradKey != hairGradKey) {
            hairGradKey = gradKey;
            java.util.Arrays.fill(hairGrads, null);
        }
        for (int i = 0; i < strands; i++) {
            float f = i / (float) (strands - 1);          // 0 left .. 1 right
            float side = f - 0.5f;
            float shimmer = 0.55f + 0.45f * (float) Math.sin(t * 2.1 - i * 0.55);
            float sway = (float) Math.sin(t * 0.85 + i * 0.45) * w * (0.016f + energy * 0.02f);
            float x0 = cx + side * headR * 1.7f;
            float y0 = headY - headR * (1.05f - Math.abs(side) * 0.85f);
            float x3 = cx + side * w * 0.86f + sway * 2.2f;
            float y3 = h * (0.86f + 0.10f * fract(i * 0.37f));
            float x1 = cx + side * w * 0.52f - sway;
            float y1 = headY + h * 0.16f;
            float x2 = cx + side * w * 0.40f + sway * 1.8f;
            float y2 = h * 0.62f;
            Path path = hairPath;
            path.reset();
            path.moveTo(x0, y0);
            path.cubicTo(x1, y1, x2, y2, x3, y3);
            int col = pal[i % pal.length];
            if (hairGrads[i] == null) {
                hairGrads[i] = new LinearGradient(0, y0, 0, y3,
                        new int[]{Color.argb(0, Color.red(col), Color.green(col), Color.blue(col)),
                                  Color.argb(190, Color.red(col), Color.green(col), Color.blue(col)),
                                  Color.argb(0, Color.red(col), Color.green(col), Color.blue(col))},
                        GRAD_POS_3, Shader.TileMode.CLAMP);
            }
            p.setShader(hairGrads[i]);
            p.setStrokeWidth(6.5f); p.setAlpha(clampAlpha(55f * shimmer + 20f));
            cv.drawPath(path, p);
            p.setStrokeWidth(1.9f); p.setAlpha(clampAlpha(150 + 90 * shimmer));
            cv.drawPath(path, p);
            p.setShader(null); p.setAlpha(255);
        }
    }

    /** Elegant female silhouette: head, neck, shoulders, draped glow. */
    private void drawSilhouette(Canvas cv, float t, float cx, float headY, float headR,
                                float w, float h, int[] pal, float pulse) {
        float bob = (float) Math.sin(t * 1.1) * h * 0.004f;
        float hy = headY + bob;
        Path body = bodyPath;
        body.reset();
        // head (slightly oval) into neck and shoulders, symmetric drape
        body.moveTo(cx, hy - headR * 1.18f);
        body.cubicTo(cx + headR * 0.92f, hy - headR * 1.15f,
                     cx + headR * 0.98f, hy - headR * 0.25f,
                     cx + headR * 0.72f, hy + headR * 0.55f);          // right cheek/jaw
        body.cubicTo(cx + headR * 0.52f, hy + headR * 1.05f,
                     cx + headR * 0.46f, hy + headR * 1.45f,
                     cx + headR * 0.55f, hy + headR * 1.85f);          // neck right
        body.cubicTo(cx + w * 0.30f, hy + headR * 2.25f,
                     cx + w * 0.40f, h * 0.72f,
                     cx + w * 0.42f, h * 0.98f);                       // right shoulder/drape
        body.lineTo(cx - w * 0.42f, h * 0.98f);
        body.cubicTo(cx - w * 0.40f, h * 0.72f,
                     cx - w * 0.30f, hy + headR * 2.25f,
                     cx - headR * 0.55f, hy + headR * 1.85f);          // left shoulder
        body.cubicTo(cx - headR * 0.46f, hy + headR * 1.45f,
                     cx - headR * 0.52f, hy + headR * 1.05f,
                     cx - headR * 0.72f, hy + headR * 0.55f);          // neck left
        body.cubicTo(cx - headR * 0.98f, hy - headR * 0.25f,
                     cx - headR * 0.92f, hy - headR * 1.15f,
                     cx, hy - headR * 1.18f);
        body.close();

        // soft outer glow (few expanding strokes)
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        for (int i = 4; i >= 1; i--) {
            p.setStrokeWidth(i * 7f);
            p.setColor(Color.argb(clampAlpha(16 * pulse + 6),
                    Color.red(pal[1]), Color.green(pal[1]), Color.blue(pal[1])));
            cv.drawPath(body, p);
        }
        // body fill: deep violet with moving sheen
        float sheenX = cx + (float) Math.sin(t * 0.55) * w * 0.22f;
        LinearGradient fill = new LinearGradient(sheenX - w * 0.4f, hy - headR, sheenX + w * 0.4f, h,
                FILL_COLORS, FILL_POS, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL);
        p.setShader(fill);
        cv.drawPath(body, p);
        p.setShader(null);
        // neon rim
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.6f);
        p.setColor(Color.argb(clampAlpha(170 + 70 * pulse),
                Color.red(pal[0]), Color.green(pal[0]), Color.blue(pal[0])));
        cv.drawPath(body, p);

        // closed-eye serene line + lips hint (minimal, elegant)
        p.setStrokeWidth(2.4f);
        p.setColor(Color.argb(215, 255, 225, 255));
        float eyeY = hy + headR * 0.02f;
        tmpRect.set(cx - headR * 0.52f, eyeY - headR * 0.16f,
                    cx - headR * 0.10f, eyeY + headR * 0.16f);
        cv.drawArc(tmpRect, 15, 150, false, p);
        tmpRect.set(cx + headR * 0.10f, eyeY - headR * 0.16f,
                    cx + headR * 0.52f, eyeY + headR * 0.16f);
        cv.drawArc(tmpRect, 15, 150, false, p);
        p.setColor(Color.argb(200, 255, 150, 220));
        tmpRect.set(cx - headR * 0.20f, hy + headR * 0.42f,
                    cx + headR * 0.20f, hy + headR * 0.66f);
        cv.drawArc(tmpRect, 20, 140, false, p);
        // bindi sparkle
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(240, 255, 240, 255));
        cv.drawCircle(cx, hy - headR * 0.34f, headR * 0.045f + 1.5f * pulse, p);
    }

    /** Glowing core orb + state rings/waveform near bottom centre. */
    private void drawCore(Canvas cv, float t, float cx, float cy, float base,
                          int[] pal, float energy) {
        float breathe = state == 0 ? 1f
                : 1f + 0.05f * (float) Math.sin(t * 1.8) + energy * 0.16f;
        float r = base * breathe;
        p.setStyle(Paint.Style.FILL);
        for (int i = 4; i >= 1; i--) {
            p.setColor(Color.argb(16 + i * 5, Color.red(pal[1]), Color.green(pal[1]), Color.blue(pal[1])));
            cv.drawCircle(cx, cy, r + i * base * 0.22f, p);
        }
        coreColors[0] = Color.WHITE;
        coreColors[1] = pal[0];
        coreColors[2] = pal[1];
        coreColors[3] = pal[2];
        coreColors[4] = Color.rgb(16, 6, 48);
        RadialGradient g = new RadialGradient(cx - r * 0.35f, cy - r * 0.4f, r * 1.8f,
                coreColors, CORE_POS, Shader.TileMode.CLAMP);
        p.setShader(g);
        cv.drawCircle(cx, cy, r, p);
        p.setShader(null);

        // sonar ripples while listening/speaking
        if (state == 1 || state == 2) {
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 3; i++) {
                float f = ((t * 0.55f) + i / 3f) % 1f;
                int col = pal[0];
                p.setColor(Color.argb(clampAlpha((1f - f) * (100 + energy * 130)),
                        Color.red(col), Color.green(col), Color.blue(col)));
                p.setStrokeWidth(2.6f);
                cv.drawCircle(cx, cy, base * (1.25f + f * 1.9f), p);
            }
        }
        // Ring arcs: idle me sthir, gol-gol ghumna band (v6.9);
        // sirf command sunne/bolne/sochne par ghumegi.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        float speed = state == 1 ? 95f : state == 3 ? 150f
                : state == 2 ? 40f : 0f;
        for (int i = 0; i < 2; i++) {
            float rr = base * (1.45f + i * 0.34f);
            int col = pal[i % pal.length];
            p.setColor(Color.argb(165 - i * 40, Color.red(col), Color.green(col), Color.blue(col)));
            p.setStrokeWidth(3.4f - i * 0.8f);
            float start = ((state == 0 ? 0f : t * speed * (i == 0 ? 1 : -1))
                    + i * 130f) % 360f;
            tmpRect.set(cx - rr, cy - rr, cx + rr, cy + rr);
            cv.drawArc(tmpRect, start, 110, false, p);
            cv.drawArc(tmpRect, start + 195, 55, false, p);
        }
        // waveform bars across the core
        p.setStyle(Paint.Style.FILL);
        int bars = 19;
        float gap = base * 0.16f, bw = base * 0.075f, totalW = bars * gap;
        for (int i = 0; i < bars; i++) {
            float f = i / (float) (bars - 1);
            float env = (float) Math.sin(f * Math.PI);
            float wave = state == 0 ? 0.55f
                    : 0.35f + 0.65f * Math.abs((float) Math.sin(t * 6.5 + i * 0.85));
            float amp = state == 0 ? 0.12f : 0.20f + energy * 1.0f;
            float bh = base * 1.25f * env * wave * amp + 3f;
            float x = cx - totalW / 2f + i * gap;
            p.setColor(Color.argb(state == 0 ? 120 : 240, 255, 255, 255));
            cv.drawRoundRect(x - bw / 2f, cy - bh / 2f, x + bw / 2f, cy + bh / 2f,
                    bw / 2f, bw / 2f, p);
        }
    }

    private void drawSparkles(Canvas cv, float t, float w, float h, int col) {
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 46; i++) {
            float rx = fract((float) Math.sin(i * 127.1) * 43758.5453f);
            float ry = fract((float) Math.sin(i * 311.7) * 12543.123f);
            float tw = 0.5f + 0.5f * (float) Math.sin(t * (1.2f + rx * 2f) + i * 1.7f);
            float x = rx * w;
            float y = ((ry + t * 0.010f * (0.5f + rx)) % 1f) * h;
            float r = 1.2f + 2.6f * tw;
            p.setColor(Color.argb(clampAlpha(50 + 180 * tw), Color.red(col), Color.green(col), Color.blue(col)));
            cv.drawCircle(x, y, r, p);
            if (tw > 0.86f) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f);
                float gl = r * 3.4f;
                cv.drawLine(x - gl, y, x + gl, y, p);
                cv.drawLine(x, y - gl, x, y + gl, p);
                p.setStyle(Paint.Style.FILL);
            }
        }
    }

    private void drawFlower(Canvas cv, float cx, float cy, float r, float t, int col) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.2f);
        float pulse = 1f + 0.14f * (float) Math.sin(t * 2.2);
        for (int i = 0; i < 5; i++) {
            double ang = Math.toRadians(i * 72 - 90 + Math.sin(t) * 7);
            float px = cx + r * pulse * (float) Math.cos(ang);
            float py = cy + r * pulse * (float) Math.sin(ang);
            p.setColor(Color.argb(225, Color.red(col), Color.green(col), Color.blue(col)));
            cv.drawCircle(px, py, r * 0.62f, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(245, 255, 230, 250));
        cv.drawCircle(cx, cy, r * 0.30f, p);
    }
}
