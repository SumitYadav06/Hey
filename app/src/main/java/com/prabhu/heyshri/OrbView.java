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
 * Chalta hua saathi (v7.36) — original code se bani pyari billi,
 * 3D jaisi chamak/shadow ke saath. Koi download model nahi.
 * Har haalat ka alag animation:
 *  0 soya: band aankhein, Zzz, poonchh dheere, saans
 *  1 sunna: kaan khade, awaaz ki lehar, ek panja kaan par
 *  2 bolna: munh khulta, panje hilte, sur ke note, uchhal
 *  3 sochna: upar dekhti aankhein, panja thuddi par, bulbule
 * Overlay me chhota, home par bada — wahi saathi.
 */
public class OrbView extends View {
    public int state = 0;
    private float level = 0f, smooth = 0f, awake = 0f;
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private final Path path = new Path();
    private final float[][] cur = new float[3][3];
    private boolean curInit = false;

    private static final int[][] PAL = {
        {Color.rgb(255, 205, 170), Color.rgb(255, 150, 110), Color.rgb(190, 90, 200)},
        {Color.rgb(170, 240, 255), Color.rgb(90, 200, 255), Color.rgb(130, 90, 255)},
        {Color.rgb(255, 190, 235), Color.rgb(255, 110, 200), Color.rgb(160, 70, 255)},
        {Color.rgb(255, 230, 170), Color.rgb(255, 180, 90), Color.rgb(210, 110, 255)}
    };

    public OrbView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription("Hey Siri saathi");
    }

    public void setState(int s) {
        if (state != s) { state = s; invalidate(); }
    }
    public void setLevel(float l) {
        level = Math.max(0f, Math.min(1f, l));
    }
    private float time() {
        return (System.nanoTime() - startNs) / 1_000_000_000f;
    }

    private int[] pal() {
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
            cur[i][0] += (Color.red(target[i]) - cur[i][0]) * 0.08f;
            cur[i][1] += (Color.green(target[i]) - cur[i][1]) * 0.08f;
            cur[i][2] += (Color.blue(target[i]) - cur[i][2]) * 0.08f;
            out[i] = Color.rgb((int) cur[i][0], (int) cur[i][1],
                    (int) cur[i][2]);
        }
        return out;
    }

    private void fill(int color) {
        p.setStyle(Paint.Style.FILL); p.setShader(null); p.setColor(color);
    }
    private void oval(Canvas cv, float cx, float cy, float rx, float ry) {
        tmp.set(cx - rx, cy - ry, cx + rx, cy + ry);
        cv.drawOval(tmp, p);
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float t = time();
        float target = state == 1 ? level
                : state == 2 ? 0.45f + 0.35f * Math.abs(
                        (float) (Math.sin(t * 7.0) * Math.sin(t * 3.1)))
                : 0f;
        smooth += (target - smooth) * (target > smooth ? 0.45f : 0.12f);
        awake += ((state == 0 ? 0.15f : 1f) - awake) * 0.06f;
        int[] pal = pal();
        float u = Math.min(w, h) / 100f;
        float cx = w / 2f;
        float bob = state == 0 ? (float) Math.sin(t * 1.1) * 0.7f * u
                : state == 1 ? (float) Math.sin(t * 2.4) * 0.8f * u
                : state == 2 ? -Math.abs((float) Math.sin(t * 5.4)) * 3f * u
                : (float) Math.sin(t * 1.6) * 1.1f * u;
        float top = h / 2f - 50f * u + bob;
        float tilt = state == 0 ? -4f + (float) Math.sin(t * 1.1) * 1.2f
                : state == 3 ? 6f + (float) Math.sin(t * 1.6) * 2f
                : state == 2 ? (float) Math.sin(t * 5.4) * 2.5f
                : (float) Math.sin(t * 2.4) * 1.4f;
        cv.save();
        cv.rotate(tilt, cx, top + 60f * u);

        // naram roshni + parchaai (3D gehraai)
        RadialGradient glow = new RadialGradient(cx, top + 48f * u, 52f * u,
                new int[]{Color.argb(70 + (int) (smooth * 70),
                        Color.red(pal[1]), Color.green(pal[1]),
                        Color.blue(pal[1])), Color.TRANSPARENT},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(glow);
        cv.drawCircle(cx, top + 48f * u, 52f * u, p);
        p.setShader(null);
        fill(Color.argb(80, 0, 0, 25));
        oval(cv, cx, top + 96f * u, 27f * u, 4.5f * u);

        // poonchh — haalat ke hisaab se hilti
        float wag = (float) Math.sin(t * (state == 2 ? 7f : state == 1 ? 4f : 1.6f))
                * (state == 0 ? 3f : 8f) * u;
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(7f * u); p.setColor(pal[2]);
        path.reset();
        path.moveTo(cx + 18f * u, top + 88f * u);
        path.cubicTo(cx + 38f * u, top + 92f * u,
                cx + 42f * u + wag, top + 68f * u,
                cx + 36f * u + wag, top + 52f * u);
        cv.drawPath(path, p);
        fill(pal[0]);
        cv.drawCircle(cx + 36f * u + wag, top + 52f * u, 5f * u, p);

        // shareer (gradient = gol 3D look)
        LinearGradient bodyG = new LinearGradient(cx - 20f * u, top + 62f * u,
                cx + 20f * u, top + 96f * u,
                new int[]{pal[0], pal[1], pal[2]},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(bodyG);
        oval(cv, cx, top + 80f * u, 21f * u, 17f * u);
        p.setShader(null);
        fill(Color.argb(235, 255, 248, 240)); // pet
        oval(cv, cx, top + 84f * u, 12f * u, 11f * u);
        // pair
        fill(pal[1]);
        oval(cv, cx - 13f * u, top + 95f * u, 8f * u, 4.5f * u);
        oval(cv, cx + 13f * u, top + 95f * u, 8f * u, 4.5f * u);

        // panje — har haalat alag
        float swing = (float) Math.sin(t * 6.2) * 7f * u;
        float lx, ly, rx, ry;
        if (state == 0) {
            lx = cx - 24f * u; ly = top + 90f * u;
            rx = cx + 24f * u; ry = top + 90f * u;
        } else if (state == 1) {
            lx = cx - 26f * u; ly = top + 86f * u;
            rx = cx + 30f * u; ry = top + 40f * u
                    + (float) Math.sin(t * 3f) * 1.5f * u;
        } else if (state == 3) {
            lx = cx - 26f * u; ly = top + 86f * u;
            rx = cx + 13f * u; ry = top + 60f * u;
        } else {
            lx = cx - 29f * u; ly = top + 72f * u + swing;
            rx = cx + 29f * u; ry = top + 72f * u - swing;
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(8f * u);
        p.setColor(pal[1]);
        cv.drawLine(cx - 17f * u, top + 74f * u, lx, ly, p);
        cv.drawLine(cx + 17f * u, top + 74f * u, rx, ry, p);
        fill(Color.rgb(255, 248, 240));
        cv.drawCircle(lx, ly, 5.5f * u, p);
        cv.drawCircle(rx, ry, 5.5f * u, p);

        // kaan — sunte khade, sote dheele
        float earLift = state == 0 ? 4f * u : state == 1 ? -3f * u : 0f;
        for (int side = -1; side <= 1; side += 2) {
            float ex = cx + side * 20f * u;
            path.reset();
            path.moveTo(ex - 11f * u, top + 26f * u);
            path.lineTo(ex + side * 2f * u, top + 4f * u + earLift);
            path.lineTo(ex + 12f * u, top + 24f * u);
            path.close();
            fill(pal[1]); cv.drawPath(path, p);
            path.reset();
            path.moveTo(ex - 5f * u, top + 23f * u);
            path.lineTo(ex + side * 2f * u, top + 11f * u + earLift);
            path.lineTo(ex + 6f * u, top + 22f * u);
            path.close();
            fill(Color.rgb(255, 170, 200)); cv.drawPath(path, p);
        }
        // sunte awaaz ki lehar kaanon se
        if (state == 1) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * u);
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.9f + i / 3f) % 1f;
                float rr = (8f + ph * 15f) * u;
                p.setColor(Color.argb((int) ((1f - ph) * 210), 140, 240, 255));
                tmp.set(cx - 30f * u - rr, top + 30f * u - rr,
                        cx - 30f * u + rr, top + 30f * u + rr);
                cv.drawArc(tmp, 110f, 140f, false, p);
                tmp.set(cx + 30f * u - rr, top + 30f * u - rr,
                        cx + 30f * u + rr, top + 30f * u + rr);
                cv.drawArc(tmp, -70f, 140f, false, p);
            }
        }

        // sir — bada gol, gradient + chamak
        RadialGradient headG = new RadialGradient(cx - 12f * u, top + 22f * u,
                46f * u,
                new int[]{Color.rgb(255, 244, 230), pal[0], pal[1]},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(headG);
        oval(cv, cx, top + 40f * u, 30f * u, 27f * u);
        p.setShader(null);
        // maathe ki dhaariyaan
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f * u);
        p.setColor(Color.argb(150, Color.red(pal[2]),
                Color.green(pal[2]), Color.blue(pal[2])));
        for (int i = -1; i <= 1; i++)
            cv.drawLine(cx + i * 8f * u, top + 15f * u,
                    cx + i * 9f * u, top + 22f * u, p);
        // munh wala hissa
        fill(Color.argb(240, 255, 250, 244));
        oval(cv, cx, top + 52f * u, 15f * u, 10f * u);

        // aankhein — badi, palak, idhar-udhar
        float blinkPhase = t % 3.4f;
        float blink = blinkPhase > 3.22f
                ? Math.max(0.08f, 1f - (blinkPhase - 3.22f) * 9f) : 1f;
        float look = state == 3 ? 4f * u
                : awake * (float) Math.sin(t * 0.9) * 2f * u;
        float lookY = state == 3 ? -3f * u : 0f;
        for (int side = -1; side <= 1; side += 2) {
            float ex = cx + side * 12f * u + look;
            float ey = top + 38f * u + lookY;
            if (state == 0) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.8f * u);
                p.setColor(Color.rgb(90, 50, 90));
                path.reset();
                path.moveTo(ex - 6f * u, ey);
                path.quadTo(ex, ey + 4f * u, ex + 6f * u, ey);
                cv.drawPath(path, p);
                continue;
            }
            float eh = 8.5f * u * blink * awake + 1f * u;
            fill(Color.rgb(45, 25, 70));
            oval(cv, ex, ey, 5.2f * u, eh);
            fill(pal[1]);
            oval(cv, ex, ey + eh * 0.25f, 3.4f * u, eh * 0.62f);
            fill(Color.rgb(35, 20, 55));
            oval(cv, ex, ey + eh * 0.25f, 1.7f * u, eh * 0.5f);
            fill(Color.WHITE);
            cv.drawCircle(ex - 1.8f * u, ey - eh * 0.35f, 1.7f * u, p);
            cv.drawCircle(ex + 1.6f * u, ey + eh * 0.3f, 0.9f * u, p);
        }
        // gaal
        fill(Color.argb(130, 255, 140, 190));
        oval(cv, cx - 20f * u, top + 50f * u, 5f * u, 3f * u);
        oval(cv, cx + 20f * u, top + 50f * u, 5f * u, 3f * u);
        // naak + munh
        fill(Color.rgb(255, 110, 160));
        path.reset();
        path.moveTo(cx - 3.2f * u, top + 49f * u);
        path.lineTo(cx + 3.2f * u, top + 49f * u);
        path.lineTo(cx, top + 52.5f * u);
        path.close(); cv.drawPath(path, p);
        if (state == 2) {
            float mh = (2.5f + smooth * 7f
                    + Math.abs((float) Math.sin(t * 9f)) * 2.5f) * u;
            fill(Color.rgb(150, 45, 90));
            oval(cv, cx, top + 56f * u, 5f * u, mh);
            fill(Color.rgb(255, 150, 190));
            oval(cv, cx, top + 56f * u + mh * 0.35f, 3f * u, mh * 0.45f);
        } else {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * u);
            p.setColor(Color.rgb(120, 60, 100));
            path.reset();
            path.moveTo(cx, top + 52.5f * u);
            path.quadTo(cx - 4f * u, top + 57f * u, cx - 7.5f * u,
                    top + 54.5f * u);
            path.moveTo(cx, top + 52.5f * u);
            path.quadTo(cx + 4f * u, top + 57f * u, cx + 7.5f * u,
                    top + 54.5f * u);
            cv.drawPath(path, p);
        }
        // moonchh (whiskers)
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f * u);
        p.setColor(Color.argb(170, 255, 255, 255));
        for (int side = -1; side <= 1; side += 2)
            for (int i = 0; i < 3; i++) {
                float wy = top + (49f + i * 3.2f) * u;
                cv.drawLine(cx + side * 13f * u, wy,
                        cx + side * 27f * u,
                        wy + (i - 1) * 2.5f * u
                                + (float) Math.sin(t * 3f + i) * 0.7f * u, p);
            }
        // gale ki ghanti
        fill(Color.rgb(255, 205, 70));
        cv.drawCircle(cx, top + 66f * u, 4.2f * u, p);
        fill(Color.argb(220, 255, 255, 255));
        cv.drawCircle(cx - 1.4f * u, top + 64.6f * u, 1.3f * u, p);

        if (state == 3) {
            fill(Color.argb(230, 255, 225, 155));
            p.setTextSize(13f * u);
            cv.drawText("?", cx + 34f * u, top + 10f * u, p);
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.7f + i / 3f) % 1f;
                p.setColor(Color.argb((int) ((1f - ph) * 200),
                        255, 225, 155));
                cv.drawCircle(cx + 30f * u + ph * 9f * u,
                        top + 20f * u - ph * 18f * u, (2.4f + i) * u, p);
            }
        }
        if (state == 2) {
            p.setTextSize(11f * u);
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.55f + i / 3f) % 1f;
                p.setColor(Color.argb((int) ((1f - ph) * 220),
                        255, 175, 240));
                cv.drawText(i % 2 == 0 ? "♪" : "♫",
                        cx + (i - 1) * 32f * u, top + 26f * u - ph * 26f * u, p);
            }
        }
        if (awake > 0.1f) {
            for (int i = 0; i < 6; i++) {
                double a = t * 1.5 + i * Math.PI / 3.0;
                fill(pal[i % 3]);
                p.setAlpha((int) (awake * 190));
                cv.drawCircle(cx + (float) Math.cos(a) * 45f * u,
                        top + 48f * u + (float) Math.sin(a) * 42f * u,
                        1.7f * u, p);
            }
            p.setAlpha(255);
        }
        if (state == 0) {
            p.setTextSize(10f * u);
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.35f + i / 3f) % 1f;
                p.setColor(Color.argb((int) ((1f - ph) * 230),
                        210, 195, 255));
                p.setTextSize((7f + i * 3f) * u);
                cv.drawText("Z", cx + 30f * u + ph * 8f * u,
                        top + 22f * u - ph * 18f * u, p);
            }
        }
        cv.restore();
        if (!isShown()) return;
        if (state == 0) postInvalidateDelayed(50);
        else postInvalidateOnAnimation();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) invalidate();
    }
}
