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
 * Nova robot saathi (v7.39) — original code se bana poora unique
 * robot: chamakta helmet, kaala visor, chaand-taara antenna,
 * kaan-disc, seene me chamakta core, joint wale haath-pair,
 * peeche chhote pankh. Cat hata diya.
 * Har haalat ka alag animation:
 *  0 soya: band aankhein, Zzz, sir jhuka, core dheema
 *  1 sunna: aankhein badi, kaan se lehar, haath kaan par
 *  2 bolna: visor me awaaz ki lakeerein, haath hilte, note
 *  3 sochna: aankhein upar, haath thuddi par, bulbule, ?
 * Home par bada, overlay me chhota — wahi robot.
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
    private long stateAtNs = System.nanoTime();
    private int prevState = 0;

    private static final int[][] PAL = {
        {Color.rgb(190, 175, 255), Color.rgb(125, 95, 255), Color.rgb(70, 60, 190)},
        {Color.rgb(150, 240, 255), Color.rgb(40, 190, 255), Color.rgb(90, 80, 255)},
        {Color.rgb(255, 175, 240), Color.rgb(235, 80, 220), Color.rgb(140, 60, 255)},
        {Color.rgb(255, 225, 160), Color.rgb(255, 165, 70), Color.rgb(200, 90, 255)}
    };

    public OrbView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription("Hey Siri robot saathi");
    }

    public void setState(int s) {
        if (state != s) {
            prevState = state; state = s;
            stateAtNs = System.nanoTime();
            invalidate();
        }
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
    private void rrect(Canvas cv, float l, float t, float r, float b,
                       float rad) {
        tmp.set(l, t, r, b);
        cv.drawRoundRect(tmp, rad, rad, p);
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float t = time();
        float target = state == 1 ? Math.max(level, 0.25f)
                : state == 2 ? 0.45f + 0.35f * Math.abs(
                        (float) (Math.sin(t * 7.0) * Math.sin(t * 3.1)))
                : 0f;
        smooth += (target - smooth) * (target > smooth ? 0.45f : 0.12f);
        awake += ((state == 0 ? 0.12f : 1f) - awake) * 0.06f;
        int[] pal = pal();
        float u = Math.min(w, h) / 100f;
        float cx = w / 2f;
        float bob = state == 0 ? (float) Math.sin(t * 1.1) * 0.7f * u
                : state == 1 ? (float) Math.sin(t * 2.4) * 0.9f * u
                : state == 2 ? -Math.abs((float) Math.sin(t * 5.4)) * 3.2f * u
                : (float) Math.sin(t * 1.6) * 1.2f * u;
        float top = h / 2f - 50f * u + bob;
        float tilt = state == 0 ? -5f + (float) Math.sin(t * 1.1) * 1.2f
                : state == 3 ? 6f + (float) Math.sin(t * 1.6) * 2f
                : state == 2 ? (float) Math.sin(t * 5.4) * 2.5f
                : (float) Math.sin(t * 2.4) * 1.4f;
        cv.save();
        // v7.50 wake pop: soye se jaagte hi chhota uchhal.
        float sinceState = (System.nanoTime() - stateAtNs)
                / 1_000_000_000f;
        float pop = prevState == 0 && state != 0
                && sinceState < 0.55f
                ? 0.10f * (float) Math.sin(sinceState / 0.55f
                        * Math.PI) : 0f;
        float breathe = 1f + pop + (state == 0 ? 0.012f : 0.022f)
                * (float) Math.sin(t * (state == 2 ? 5.4 : 2.2))
                + smooth * 0.03f;
        cv.scale(breathe, breathe, cx, top + 50f * u);
        cv.rotate(tilt, cx, top + 58f * u);

        // naram roshni + parchaai (3D gehraai)
        RadialGradient glow = new RadialGradient(cx, top + 48f * u, 54f * u,
                new int[]{Color.argb(75 + (int) (smooth * 80),
                        Color.red(pal[1]), Color.green(pal[1]),
                        Color.blue(pal[1])), Color.TRANSPARENT},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(glow);
        cv.drawCircle(cx, top + 48f * u, 54f * u, p);
        p.setShader(null);
        fill(Color.argb(85, 0, 0, 25));
        oval(cv, cx, top + 97f * u, 26f * u, 4.5f * u);
        // v7.41 professional platform: robot ke neeche chamakti
        // ring, haalat ke rang me dheere ghumti hui. Soya ho to
        // sthir/dheemi, sunte/bolte tez aur chamak zyada.
        {
            float ringPulse = 1f + smooth * 0.10f
                    + 0.03f * (float) Math.sin(t * 2.2);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 2; i++) {
                float rr = (30f - i * 6f) * u * ringPulse;
                int col = pal[i % pal.length];
                p.setColor(Color.argb(state == 0 ? 70 : 150 - i * 45,
                        Color.red(col), Color.green(col),
                        Color.blue(col)));
                p.setStrokeWidth((2.6f - i * 0.8f) * u);
                float start = (state == 0 ? 0f
                        : t * (state == 1 ? 70f : state == 3 ? 110f : 45f)
                                * (i == 0 ? 1f : -1f)) + i * 140f;
                tmp.set(cx - rr, top + 97f * u - rr * 0.30f,
                        cx + rr, top + 97f * u + rr * 0.30f);
                cv.drawArc(tmp, start, 120f, false, p);
                cv.drawArc(tmp, start + 200f, 70f, false, p);
            }
            // aas-paas chhote taare (jaga ho tabhi)
            if (awake > 0.25f) {
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0
                            + Math.sin(t * 0.7 + i) * 0.25;
                    float dist = (43f + 4f * (float) Math.sin(
                            t * 1.8 + i * 1.3)) * u;
                    float sx = cx + (float) Math.cos(a) * dist;
                    float sy = top + 48f * u
                            + (float) Math.sin(a) * dist * 0.92f;
                    float tw = 0.5f + 0.5f * (float) Math.sin(
                            t * 3f + i * 1.7f);
                    p.setColor(Color.argb(
                            (int) (awake * (60 + 150 * tw)),
                            255, 240, 255));
                    cv.drawCircle(sx, sy, (0.9f + tw) * u, p);
                }
            }
        }

        // peeche chhote pankh (unique pehchan)
        float flap = (float) Math.sin(t * (state == 2 ? 9f : 3f))
                * (state == 0 ? 1.5f : 5f) * u;
        for (int side = -1; side <= 1; side += 2) {
            LinearGradient wingG = new LinearGradient(
                    cx + side * 14f * u, top + 62f * u,
                    cx + side * 44f * u, top + 84f * u,
                    new int[]{pal[0], pal[2]},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            p.setStyle(Paint.Style.FILL); p.setShader(wingG);
            path.reset();
            path.moveTo(cx + side * 13f * u, top + 66f * u);
            path.cubicTo(cx + side * 34f * u, top + 52f * u - flap,
                    cx + side * 45f * u, top + 64f * u - flap,
                    cx + side * 40f * u, top + 76f * u);
            path.cubicTo(cx + side * 30f * u, top + 82f * u,
                    cx + side * 19f * u, top + 80f * u,
                    cx + side * 13f * u, top + 76f * u);
            path.close();
            cv.drawPath(path, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f * u);
            p.setColor(Color.argb(160, 255, 255, 255));
            cv.drawLine(cx + side * 16f * u, top + 70f * u,
                    cx + side * 38f * u, top + 68f * u - flap * 0.7f, p);
        }

        // pair — joint + bade joote
        float step = state == 2 ? (float) Math.sin(t * 10.8) * 2.2f * u : 0f;
        for (int side = -1; side <= 1; side += 2) {
            float lx = cx + side * 10f * u;
            float lift = side < 0 ? Math.max(0f, step) : Math.max(0f, -step);
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(7f * u); p.setColor(pal[2]);
            cv.drawLine(lx, top + 84f * u, lx + side * 2f * u,
                    top + 92f * u - lift, p);
            fill(pal[1]);
            cv.drawCircle(lx + side * 1f * u, top + 88f * u - lift, 3.4f * u, p);
            LinearGradient shoeG = new LinearGradient(lx - 8f * u,
                    top + 92f * u, lx + 9f * u, top + 99f * u,
                    new int[]{pal[0], pal[1]},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            p.setStyle(Paint.Style.FILL); p.setShader(shoeG);
            rrect(cv, lx - 8f * u, top + 92f * u - lift,
                    lx + 9f * u, top + 98.5f * u - lift, 3.5f * u);
            p.setShader(null);
            fill(Color.argb(230, 255, 255, 255));
            rrect(cv, lx - 8f * u, top + 96.6f * u - lift,
                    lx + 9f * u, top + 98.5f * u - lift, 1.8f * u);
        }

        // shareer — gol pet, gradient + chamak
        LinearGradient bodyG = new LinearGradient(cx - 19f * u, top + 58f * u,
                cx + 19f * u, top + 90f * u,
                new int[]{Color.rgb(255, 252, 255), pal[0], pal[1]},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(bodyG);
        rrect(cv, cx - 21f * u, top + 56f * u, cx + 21f * u,
                top + 90f * u, 14f * u);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f * u);
        p.setColor(Color.argb(190, 255, 255, 255));
        rrect(cv, cx - 21f * u, top + 56f * u, cx + 21f * u,
                top + 90f * u, 14f * u);
        // pet ki plate
        fill(Color.argb(235, 30, 25, 70));
        rrect(cv, cx - 14f * u, top + 64f * u, cx + 14f * u,
                top + 85f * u, 8f * u);
        // seene ka core — dil ki tarah dhadakta
        float corePulse = 1f + smooth * 0.35f
                + (state == 0 ? 0.05f : 0.12f) * (float) Math.sin(t * 4f);
        RadialGradient coreG = new RadialGradient(cx, top + 73f * u,
                9f * u * corePulse,
                new int[]{Color.WHITE, pal[1], Color.TRANSPARENT},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(coreG);
        cv.drawCircle(cx, top + 73f * u, 9f * u * corePulse, p);
        p.setShader(null);
        fill(state == 0 ? Color.argb(160, 200, 190, 255) : Color.WHITE);
        // taara core
        path.reset();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0 ? 4.6f : 2f) * u * corePulse;
            float px = cx + (float) Math.cos(a) * rr;
            float py = top + 73f * u + (float) Math.sin(a) * rr;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close(); cv.drawPath(path, p);
        // core ke chaaron or ghoomte bindu
        if (state != 0) {
            for (int i = 0; i < 3; i++) {
                double a = t * 2.6 + i * Math.PI * 2 / 3;
                fill(pal[i % 3]);
                cv.drawCircle(cx + (float) Math.cos(a) * 9.5f * u,
                        top + 73f * u + (float) Math.sin(a) * 7f * u,
                        1.5f * u, p);
            }
        }
        // kamar ki patti + button
        fill(pal[2]);
        rrect(cv, cx - 14f * u, top + 85f * u, cx + 14f * u,
                top + 88.5f * u, 2f * u);
        fill(Color.rgb(255, 215, 90));
        cv.drawCircle(cx, top + 86.7f * u, 2.2f * u, p);

        // haath — kandha gol, joint, ungliyon wala panja
        float swing = (float) Math.sin(t * 6.2) * 7f * u;
        float lx, ly, rx, ry;
        if (state == 0) {
            lx = cx - 27f * u; ly = top + 88f * u;
            rx = cx + 27f * u; ry = top + 88f * u;
        } else if (state == 1) {
            lx = cx - 29f * u; ly = top + 84f * u;
            rx = cx + 31f * u; ry = top + 38f * u
                    + (float) Math.sin(t * 3f) * 1.5f * u;
        } else if (state == 3) {
            lx = cx - 29f * u; ly = top + 84f * u;
            rx = cx + 12f * u; ry = top + 57f * u;
        } else {
            lx = cx - 31f * u; ly = top + 68f * u + swing;
            rx = cx + 31f * u; ry = top + 68f * u - swing;
        }
        for (int side = -1; side <= 1; side += 2) {
            float sx = cx + side * 18f * u, sy = top + 64f * u;
            float hx = side < 0 ? lx : rx, hy = side < 0 ? ly : ry;
            float ex = (sx + hx) / 2f + side * 5f * u;
            float ey = (sy + hy) / 2f + 4f * u;
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(7.5f * u); p.setColor(pal[1]);
            path.reset(); path.moveTo(sx, sy);
            path.quadTo(ex, ey, hx, hy); cv.drawPath(path, p);
            p.setStrokeWidth(4.5f * u); p.setColor(Color.argb(200, 255, 255, 255));
            path.reset(); path.moveTo(sx, sy - 1.5f * u);
            path.quadTo(ex, ey - 1.5f * u, hx, hy - 1.5f * u);
            cv.drawPath(path, p);
            fill(pal[2]); cv.drawCircle(ex, ey, 3.6f * u, p);
            fill(Color.WHITE); cv.drawCircle(ex, ey, 1.6f * u, p);
            // kandha
            RadialGradient shG = new RadialGradient(sx - 2f * u, sy - 3f * u,
                    9f * u, new int[]{Color.WHITE, pal[0], pal[1]},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            p.setStyle(Paint.Style.FILL); p.setShader(shG);
            cv.drawCircle(sx, sy, 7.5f * u, p); p.setShader(null);
            // panja + ungliyaan
            fill(Color.rgb(255, 252, 255));
            cv.drawCircle(hx, hy, 5.6f * u, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f * u);
            p.setColor(Color.rgb(255, 252, 255));
            for (int f = -1; f <= 1; f++)
                cv.drawLine(hx + f * 3f * u, hy + 3.5f * u,
                        hx + f * 4f * u, hy + 7.5f * u, p);
        }

        // gardan ke ring
        fill(pal[2]);
        rrect(cv, cx - 8f * u, top + 54f * u, cx + 8f * u,
                top + 59f * u, 2.5f * u);
        fill(Color.argb(220, 255, 255, 255));
        rrect(cv, cx - 8f * u, top + 55.6f * u, cx + 8f * u,
                top + 57f * u, 1.4f * u);

        // antenna — chaand + chamakta taara (unique pehchan)
        float antSway = (float) Math.sin(t * (state == 1 ? 4f : 2f)) * 2f * u;
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f * u);
        p.setColor(pal[1]);
        path.reset();
        path.moveTo(cx, top + 16f * u);
        path.quadTo(cx + 3f * u + antSway, top + 8f * u,
                cx + 7f * u + antSway, top + 5f * u);
        cv.drawPath(path, p);
        float starR = (4.6f + smooth * 2.2f
                + (float) Math.sin(t * 4f) * 0.7f) * u;
        RadialGradient starGlow = new RadialGradient(
                cx + 8f * u + antSway, top + 4.5f * u, starR * 2.4f,
                new int[]{Color.argb(200, 255, 225, 130),
                        Color.TRANSPARENT},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(starGlow);
        cv.drawCircle(cx + 8f * u + antSway, top + 4.5f * u,
                starR * 2.4f, p);
        p.setShader(null);
        fill(Color.rgb(255, 215, 90));
        path.reset();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5 + t * 0.6;
            float rr = i % 2 == 0 ? starR : starR * 0.45f;
            float px = cx + 8f * u + antSway + (float) Math.cos(a) * rr;
            float py = top + 4.5f * u + (float) Math.sin(a) * rr;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close(); cv.drawPath(path, p);

        // kaan-disc — sunte lehar nikalti hai
        for (int side = -1; side <= 1; side += 2) {
            float ex = cx + side * 29f * u, ey = top + 38f * u;
            RadialGradient earG = new RadialGradient(ex - side * 2f * u,
                    ey - 3f * u, 11f * u,
                    new int[]{Color.WHITE, pal[0], pal[2]},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            p.setStyle(Paint.Style.FILL); p.setShader(earG);
            cv.drawCircle(ex, ey, 8f * u, p); p.setShader(null);
            fill(pal[1]); cv.drawCircle(ex, ey, 4.6f * u, p);
            fill(Color.WHITE); cv.drawCircle(ex, ey, 2f * u, p);
        }
        if (state == 1) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * u);
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.9f + i / 3f) % 1f;
                float rr = (9f + ph * 15f) * u;
                p.setColor(Color.argb((int) ((1f - ph) * 215), 140, 240, 255));
                tmp.set(cx - 37f * u - rr, top + 38f * u - rr,
                        cx - 37f * u + rr, top + 38f * u + rr);
                cv.drawArc(tmp, 110f, 140f, false, p);
                tmp.set(cx + 37f * u - rr, top + 38f * u - rr,
                        cx + 37f * u + rr, top + 38f * u + rr);
                cv.drawArc(tmp, -70f, 140f, false, p);
            }
        }

        // helmet sir — safed chamak, upar rang ki patti
        RadialGradient headG = new RadialGradient(cx - 13f * u, top + 20f * u,
                52f * u,
                new int[]{Color.WHITE, Color.rgb(240, 238, 255), pal[0]},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(headG);
        rrect(cv, cx - 29f * u, top + 13f * u, cx + 29f * u,
                top + 56f * u, 21f * u);
        p.setShader(null);
        // upar ki patti
        LinearGradient stripeG = new LinearGradient(cx - 20f * u, top + 13f * u,
                cx + 20f * u, top + 22f * u,
                new int[]{pal[1], pal[2]},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        p.setShader(stripeG);
        rrect(cv, cx - 17f * u, top + 13.5f * u, cx + 17f * u,
                top + 20f * u, 3.5f * u);
        p.setShader(null);
        fill(Color.WHITE);
        cv.drawCircle(cx, top + 16.7f * u, 1.9f * u, p);

        // visor — kaala sheesha, andar chehra
        LinearGradient visorG = new LinearGradient(cx - 22f * u, top + 22f * u,
                cx + 22f * u, top + 53f * u,
                new int[]{Color.rgb(48, 38, 105), Color.rgb(14, 12, 45),
                        Color.rgb(35, 20, 80)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL); p.setShader(visorG);
        rrect(cv, cx - 23f * u, top + 22f * u, cx + 23f * u,
                top + 53f * u, 15f * u);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f * u);
        p.setColor(Color.argb(170, Color.red(pal[1]),
                Color.green(pal[1]), Color.blue(pal[1])));
        rrect(cv, cx - 23f * u, top + 22f * u, cx + 23f * u,
                top + 53f * u, 15f * u);
        // sheeshe ki chamak
        fill(Color.argb(55, 255, 255, 255));
        path.reset();
        path.moveTo(cx - 19f * u, top + 24f * u);
        path.lineTo(cx - 6f * u, top + 24f * u);
        path.lineTo(cx - 15f * u, top + 50f * u);
        path.lineTo(cx - 21f * u, top + 50f * u);
        path.close(); cv.drawPath(path, p);

        // aankhein — chamakti, palak, idhar-udhar
        float blinkPhase = t % 3.4f;
        float blink = blinkPhase > 3.22f
                ? Math.max(0.08f, 1f - (blinkPhase - 3.22f) * 9f) : 1f;
        float look = state == 3 ? 4.5f * u
                : awake * (float) Math.sin(t * 0.9) * 2.2f * u;
        float lookY = state == 3 ? -3.5f * u : 0f;
        for (int side = -1; side <= 1; side += 2) {
            float ex = cx + side * 11f * u + look;
            float ey = top + 35f * u + lookY;
            if (state == 0) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f * u);
                p.setColor(Color.argb(220, 170, 200, 255));
                path.reset();
                path.moveTo(ex - 5.5f * u, ey);
                path.quadTo(ex, ey + 4f * u, ex + 5.5f * u, ey);
                cv.drawPath(path, p);
                continue;
            }
            float eh = (state == 1 ? 9.5f : 8.2f) * u * blink * awake + 1f * u;
            RadialGradient eyeG = new RadialGradient(ex, ey, eh,
                    new int[]{Color.WHITE, pal[1], pal[2]},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            p.setStyle(Paint.Style.FILL); p.setShader(eyeG);
            oval(cv, ex, ey, 4.8f * u, eh);
            p.setShader(null);
            fill(Color.WHITE);
            cv.drawCircle(ex - 1.7f * u, ey - eh * 0.38f, 1.7f * u, p);
            cv.drawCircle(ex + 1.5f * u, ey + eh * 0.32f, 0.9f * u, p);
        }
        // v7.50 bhavein: sunna=unche khush, sochna=ek unchi,
        // bolna=khush, soya=neeche shaant.
        if (state != 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.4f * u);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Color.argb(225, 220, 245, 255));
            for (int side = -1; side <= 1; side += 2) {
                float bx = cx + side * 11f * u + look;
                float by = top + (state == 1 ? 23.5f
                        : state == 3 && side > 0 ? 22.5f
                        : state == 3 ? 25f : 24.5f) * u + lookY;
                path.reset();
                path.moveTo(bx - 5f * u, by + 1.5f * u);
                path.quadTo(bx, by - 2.2f * u,
                        bx + 5f * u, by + 1.5f * u);
                cv.drawPath(path, p);
            }
        }
        // gaal ki roshni
        fill(Color.argb(state == 0 ? 60 : 140, 255, 140, 200));
        oval(cv, cx - 17f * u, top + 44f * u, 4.6f * u, 2.8f * u);
        oval(cv, cx + 17f * u, top + 44f * u, 4.6f * u, 2.8f * u);

        // munh — bolte awaaz ki lakeerein, warna pyari muskaan
        if (state == 2) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = -3; i <= 3; i++) {
                float bh = (2f + smooth * 8f
                        * (0.45f + 0.55f * Math.abs(
                                (float) Math.sin(t * 9f + i * 1.3)))) * u;
                p.setStrokeWidth(2.6f * u);
                p.setColor(i % 2 == 0 ? Color.rgb(255, 175, 240)
                        : Color.rgb(150, 235, 255));
                cv.drawLine(cx + i * 3.6f * u, top + 47f * u - bh / 2f,
                        cx + i * 3.6f * u, top + 47f * u + bh / 2f, p);
            }
        } else if (state == 1) {
            fill(Color.argb(235, 190, 240, 255));
            oval(cv, cx, top + 47.5f * u, 3.4f * u,
                    (2.2f + smooth * 2.5f) * u);
        } else {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f * u);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Color.argb(235, 190, 240, 255));
            path.reset();
            path.moveTo(cx - 6f * u, top + 45.5f * u);
            path.quadTo(cx, top + (state == 0 ? 48f : 51f) * u,
                    cx + 6f * u, top + 45.5f * u);
            cv.drawPath(path, p);
        }

        if (state == 3) {
            fill(Color.argb(235, 255, 225, 155));
            p.setTextSize(13f * u);
            cv.drawText("?", cx + 33f * u, top + 12f * u, p);
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.7f + i / 3f) % 1f;
                p.setColor(Color.argb((int) ((1f - ph) * 200),
                        255, 225, 155));
                cv.drawCircle(cx + 29f * u + ph * 9f * u,
                        top + 22f * u - ph * 18f * u, (2.4f + i) * u, p);
            }
        }
        if (state == 2) {
            p.setTextSize(11f * u);
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.55f + i / 3f) % 1f;
                p.setColor(Color.argb((int) ((1f - ph) * 220),
                        255, 175, 240));
                cv.drawText(i % 2 == 0 ? "♪" : "♫",
                        cx + (i - 1) * 34f * u, top + 28f * u - ph * 26f * u, p);
            }
        }
        if (awake > 0.1f) {
            for (int i = 0; i < 6; i++) {
                double a = t * 1.5 + i * Math.PI / 3.0;
                fill(pal[i % 3]);
                p.setAlpha((int) (awake * 190));
                cv.drawCircle(cx + (float) Math.cos(a) * 46f * u,
                        top + 48f * u + (float) Math.sin(a) * 43f * u,
                        1.7f * u, p);
            }
            p.setAlpha(255);
        }
        // Jaagte hi dil chamke (v7.50).
        if (prevState == 0 && state == 1 && sinceState < 1.4f) {
            float a = 1f - sinceState / 1.4f;
            p.setTextSize(13f * u);
            p.setColor(Color.argb((int) (a * 235), 255, 140, 200));
            cv.drawText("\u2764", cx + 30f * u,
                    top + 20f * u - sinceState * 9f * u, p);
            cv.drawText("\u2726", cx - 38f * u,
                    top + 26f * u - sinceState * 7f * u, p);
        }
        if (state == 0) {
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.35f + i / 3f) % 1f;
                p.setColor(Color.argb((int) ((1f - ph) * 230),
                        210, 195, 255));
                p.setTextSize((7f + i * 3f) * u);
                cv.drawText("Z", cx + 31f * u + ph * 8f * u,
                        top + 24f * u - ph * 18f * u, p);
            }
        }
        // v7.51 hamesha halke twinkle sitaare robot ke aas-paas.
        for (int i = 0; i < 7; i++) {
            double a = t * 0.7 + i * Math.PI * 2 / 7.0;
            float tw = 0.4f + 0.6f * Math.abs(
                    (float) Math.sin(t * 2.2 + i * 1.7));
            p.setColor(Color.argb((int) (tw * 200), 255, 226, 160));
            float sx2 = cx + (float) Math.cos(a) * 44f * u;
            float sy2 = top + 46f * u + (float) Math.sin(a) * 40f * u;
            float L = (2.2f + tw * 2.4f) * u;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f * u);
            cv.drawLine(sx2 - L, sy2, sx2 + L, sy2, p);
            cv.drawLine(sx2, sy2 - L, sx2, sy2 + L, p);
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
