package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Premium Siri-jaisa gol chamakta orb — floating mic ka chehra.
 * Floating overlay jaisa hai waisa hi hai, bas orb ab premium hai:
 *  - idle me bilkul shaant: gol-gol ghumna band (v6.9), sirf
 *    command sunne/bolne/sochne par hilega. Hamesha on rahega,
 *    aas-paas ki baat par kuch nahi karega.
 *  - sunte waqt cyan lehrain asal awaaz ke level se hilti hain
 *  - bolte waqt gulabi/baijani rang, sochte waqt sunahra
 *  - rang ek state se dusri me dheere ghulta hai, jhatka nahi
 *  - battery: idle me dheere (20 fps), chhupa ho to bilkul band,
 *    active me hi vsync animation. Sab code se, koi asset nahi.
 * States: 0 idle, 1 sun rahi, 2 bol rahi, 3 soch rahi.
 */
public class OrbView extends View {
    public int state = 0;
    private float level = 0f, smooth = 0f;
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private final Path clip = new Path();
    // Rang dheere ghule: current palette target ki taraf badhta hai
    private final float[][] cur = new float[3][3];
    private boolean curInit = false;

    private static final int[][] PAL = {
        {Color.rgb(205,165,255), Color.rgb(150,70,255), Color.rgb(70,90,255)},
        {Color.rgb(130,245,255), Color.rgb(0,190,255), Color.rgb(130,80,255)},
        {Color.rgb(255,175,240), Color.rgb(215,80,255), Color.rgb(120,60,255)},
        {Color.rgb(255,225,155), Color.rgb(255,150,80), Color.rgb(200,80,255)}
    };

    public OrbView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription("Hey Siri mic");
    }

    public void setState(int s) {
        if (state != s) { state = s; invalidate(); }
    }
    public void setLevel(float l) { level = Math.max(0f, Math.min(1f, l)); }

    private float time() { return (System.nanoTime() - startNs) / 1_000_000_000f; }
    private static int clampA(float a) { return a < 0 ? 0 : a > 255 ? 255 : (int) a; }

    /** Palette ko target ki taraf ghulao, ghula hua rang do. */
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
            cur[i][0] += (Color.red(target[i]) - cur[i][0]) * 0.08f;
            cur[i][1] += (Color.green(target[i]) - cur[i][1]) * 0.08f;
            cur[i][2] += (Color.blue(target[i]) - cur[i][2]) * 0.08f;
            out[i] = Color.rgb((int) cur[i][0], (int) cur[i][1],
                    (int) cur[i][2]);
        }
        return out;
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
        // Awaaz par tez uthe, dheere gire — lehrain natural lagein
        smooth += (target - smooth) * (target > smooth ? 0.45f : 0.12f);
        int[] pal = blendedPal();
        float cx = w / 2f, cy = h / 2f;
        float base = Math.min(w, h) * 0.30f;
        float breathe = state == 0 ? 1f
                : 1f + 0.04f * (float) Math.sin(t * 1.9)
                + smooth * 0.20f;
        float r = base * breathe;

        // bahari naram glow (awaaz se phoolta hai)
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        for (int i = 4; i >= 1; i--) {
            p.setColor(Color.argb(12 + i * 6 + (int) (smooth * 26),
                    Color.red(pal[1]), Color.green(pal[1]),
                    Color.blue(pal[1])));
            cv.drawCircle(cx, cy, r + i * base * (0.18f + smooth * 0.10f), p);
        }
        // sunte/bolte sonar lehrain
        if (state == 1 || state == 2) {
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 3; i++) {
                float f = ((t * 0.55f) + i / 3f) % 1f;
                p.setColor(Color.argb(clampA((1f - f) * (100 + smooth * 150)),
                        Color.red(pal[0]), Color.green(pal[0]),
                        Color.blue(pal[0])));
                p.setStrokeWidth(2.6f);
                cv.drawCircle(cx, cy, base * (1.2f + f * 0.85f), p);
            }
        }

        // ---- orb body: gehra base + ghumte rang ke badal ----
        RadialGradient g = new RadialGradient(cx - r * 0.3f, cy - r * 0.35f,
                r * 1.9f,
                new int[]{Color.WHITE, pal[0], pal[1], pal[2],
                        Color.rgb(12, 5, 42)},
                new float[]{0f, 0.20f, 0.50f, 0.82f, 1f},
                Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL);
        p.setShader(g);
        cv.drawCircle(cx, cy, r, p);
        p.setShader(null);

        cv.save();
        clip.reset();
        clip.addCircle(cx, cy, r, Path.Direction.CW);
        cv.clipPath(clip);
        // teen rang-badal alag raftaar se ghumte hain — Siri jaisa
        // jeeta-jagta andar ka rang, har pal thoda alag
        float spin = state == 3 ? 0.9f : state == 1 ? 0.55f
                : state == 2 ? 0.32f : 0f;
        for (int i = 0; i < 3; i++) {
            float ang = (state == 0 ? 0f
                    : t * spin * (i == 1 ? -1f : 1f)) + i * 2.1f;
            float bx = cx + (float) Math.cos(ang) * r * 0.45f;
            float by = cy + (float) Math.sin(ang * 1.3f) * r * 0.40f;
            float br = r * (0.85f - i * 0.14f) * (1f + smooth * 0.25f);
            int col = pal[i];
            RadialGradient bg = new RadialGradient(bx, by, br,
                    new int[]{Color.argb(150, Color.red(col),
                            Color.green(col), Color.blue(col)),
                            Color.argb(0, Color.red(col),
                                    Color.green(col), Color.blue(col))},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            p.setShader(bg);
            cv.drawCircle(bx, by, br, p);
        }
        p.setShader(null);
        // neeche ki gehrai — golai ka ehsaas
        RadialGradient shade = new RadialGradient(cx, cy + r * 0.75f,
                r * 1.25f,
                new int[]{Color.argb(0, 0, 0, 20),
                        Color.argb(120, 5, 0, 30)},
                new float[]{0.45f, 1f}, Shader.TileMode.CLAMP);
        p.setShader(shade);
        cv.drawCircle(cx, cy, r, p);
        p.setShader(null);
        cv.restore();

        // sheeshe wali chamak (upar-bayein)
        p.setColor(Color.argb(105, 255, 255, 255));
        cv.drawCircle(cx - r * 0.38f, cy - r * 0.46f, r * 0.17f, p);
        p.setColor(Color.argb(45, 255, 255, 255));
        cv.drawCircle(cx - r * 0.30f, cy - r * 0.38f, r * 0.30f, p);
        // glass kinara
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.4f, base * 0.035f));
        p.setColor(Color.argb(150, 255, 255, 255));
        cv.drawCircle(cx, cy, r - p.getStrokeWidth() / 2f, p);
        p.setColor(Color.argb(70, Color.red(pal[0]), Color.green(pal[0]),
                Color.blue(pal[0])));
        cv.drawCircle(cx, cy, r + base * 0.045f, p);

        // ghumti ring arcs
        p.setStrokeCap(Paint.Cap.ROUND);
        float speed = state == 1 ? 95f : state == 3 ? 160f
                : state == 2 ? 38f : 0f;
        for (int i = 0; i < 2; i++) {
            float rr = base * (1.32f + i * 0.26f);
            int col = pal[i % pal.length];
            p.setColor(Color.argb(175 - i * 45,
                    Color.red(col), Color.green(col), Color.blue(col)));
            p.setStrokeWidth(3.2f - i * 0.8f);
            float start = ((state == 0 ? 0f
                    : t * speed * (i == 0 ? 1 : -1)) + i * 130f) % 360f;
            tmp.set(cx - rr, cy - rr, cx + rr, cy + rr);
            cv.drawArc(tmp, start, 110, false, p);
            cv.drawArc(tmp, start + 195, 55, false, p);
        }
        // beech waveform — asal awaaz se nachti hai
        p.setStyle(Paint.Style.FILL);
        int bars = 15;
        float gap = base * 0.17f, bw = base * 0.085f, totalW = bars * gap;
        for (int i = 0; i < bars; i++) {
            float f = i / (float) (bars - 1);
            float env = (float) Math.sin(f * Math.PI);
            float wave = state == 0 ? 0.55f : 0.35f + 0.65f * Math.abs(
                    (float) Math.sin(t * 6.5 + i * 0.85));
            float amp = state == 0 ? 0.14f : 0.22f + smooth * 1.05f;
            float bh = base * 1.15f * env * wave * amp + 3f;
            float x = cx - totalW / 2f + i * gap;
            p.setColor(Color.argb(state == 0 ? 150 : 245, 255, 255, 255));
            cv.drawRoundRect(x - bw / 2f, cy - bh / 2f, x + bw / 2f,
                    cy + bh / 2f, bw / 2f, bw / 2f, p);
        }
        // Idle shaant: dobara draw hi nahi (ghumna band, battery
        // bhi bachegi). State badle to setState invalidate karega.
        if (!isShown() || state == 0) return;
        postInvalidateOnAnimation();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) invalidate();
    }
}
