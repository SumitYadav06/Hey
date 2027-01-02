package com.prabhu.heyshri;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/** v7.51 jeevant premium asar: halke udte sitaare (background
 *  harkat, ladki ka face saaf) aur sunne/sochne ki wave.
 *  Mode 0 = sirf sitaare, 1 = wave bhi (sunna/sochna). */
public class PremiumFxView extends View {
    public int mode = 0;
    private final long startNs = System.nanoTime();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int N = 26;
    private final float[] sx = new float[N], sy = new float[N],
            ss = new float[N], sp = new float[N];

    public PremiumFxView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        java.util.Random r = new java.util.Random(751);
        for (int i = 0; i < N; i++) {
            sx[i] = r.nextFloat(); sy[i] = r.nextFloat();
            ss[i] = 0.6f + r.nextFloat() * 1.5f;
            sp[i] = r.nextFloat() * 6.28f;
        }
        setClickable(false); setFocusable(false);
    }
    public void setMode(int m) {
        if (mode != m) { mode = m; invalidate(); }
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float d = getResources().getDisplayMetrics().density;
        // Udte sitaare — dheere upar, chamak badalti rahe.
        for (int i = 0; i < N; i++) {
            float x = sx[i] * w + (float) Math.sin(t * 0.4 + sp[i]) * 9f * d;
            float y = ((sy[i] - t * 0.008f * ss[i]) % 1f + 1f) % 1f * h;
            float tw = 0.35f + 0.65f * Math.abs(
                    (float) Math.sin(t * (0.8 + ss[i]) + sp[i]));
            int a = (int) (tw * 120);
            int col = i % 3 == 0 ? Color.rgb(255, 214, 150)
                    : i % 3 == 1 ? Color.rgb(150, 225, 255)
                    : Color.rgb(255, 170, 230);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(a, Color.red(col),
                    Color.green(col), Color.blue(col)));
            float r = ss[i] * 1.7f * d;
            cv.drawCircle(x, y, r, p);
            if (ss[i] > 1.5f) { // bada sitaara: chaar kirnein
                p.setStrokeWidth(1.1f * d);
                p.setStyle(Paint.Style.STROKE);
                float L = r * 3.4f;
                cv.drawLine(x - L, y, x + L, y, p);
                cv.drawLine(x, y - L, x, y + L, p);
            }
        }
        // Sunne/sochne ki wave — neeche beech me nachti lakeer.
        if (mode == 1) {
            float cy = h - 118f * d;
            int bars = 27;
            float bw = 4.5f * d, gap = 5.5f * d;
            float total = bars * (bw + gap) - gap;
            float x0 = (w - total) / 2f;
            for (int i = 0; i < bars; i++) {
                float ph = (float) Math.sin(t * 6.5 - i * 0.55);
                float env = 1f - Math.abs(i - bars / 2f) / (bars / 2f);
                float bh = (5f + 17f * env * Math.abs(ph)) * d;
                int col = i % 2 == 0 ? Color.rgb(60, 220, 255)
                        : Color.rgb(255, 110, 220);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.argb(215, Color.red(col),
                        Color.green(col), Color.blue(col)));
                float x = x0 + i * (bw + gap);
                cv.drawRoundRect(x, cy - bh / 2f, x + bw,
                        cy + bh / 2f, bw / 2f, bw / 2f, p);
            }
        }
        if (isShown()) postInvalidateDelayed(50);
    }

    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == VISIBLE) invalidate();
    }
}
