package com.prabhu.heyshri;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Floating Siri-orb (v4.8). Pehle tap par poora app khul jata tha —
 * floating ka matlab hi khatm. Ab:
 *  - Idle: chhota gol neon orb, drag karke kahin bhi rakho.
 *  - Tap: orb neeche beech me bada hota hai, WAHI par sunta hai
 *    (apna recognizer + apna UI, Google wala popup nahi), suna hua
 *    text orb ke upar dikhta hai, command wahi execute hota hai —
 *    chat kholna, type karna, send, scroll, screen padhna sab
 *    Accessibility se, dusri app chhode bina.
 *  - Command ka asal dimag MainActivity me hai: woh background me
 *    zinda ho to command use de dete hain (screen par nahi aata,
 *    jawab awaaz me aata hai). Na ho to aam kaam yahin ho jate
 *    hain; bada kaam ho tabhi app khulta hai.
 *  - "Hey Siri" wake par bhi yahi orb on hota hai (WakeListenerService
 *    ACTION_ORB_LISTEN bhejta hai), poora app khulna zaruri nahi.
 *  - Kaam khatm: orb chhota, wake listener wapas sunne lagta hai.
 */
public class OverlayService extends Service {
    public static volatile boolean running = false;
    /** Orb abhi sun/bol raha hai — wake listener takraav na kare. */
    public static volatile boolean orbBusy = false;
    private static volatile OverlayService instance;

    /** v7.37 app khula ho to overlay saathi chhupa rahe — ghar
     *  par ek hi mic (call button), double saathi/mic nahi.
     *  Dusri app par jaate hi saathi wapas dikhega. */
    public static void refreshHomeVisibility() {
        OverlayService o = instance;
        if (o == null || o.box == null) return;
        o.ui.post(() -> {
            if (o.box == null) return;
            boolean show = o.expanded || o.listening
                    || (!o.hidden && !MainActivity.foreground);
            o.box.setVisibility(show ? View.VISIBLE : View.GONE);
        });
    }

    private static final int NOTIF_ID = 79;
    private static final int REQ_ORB = 7921;
    private static final int REQ_STOP = 7922;
    private static final int REQ_HIDE = 7923;
    static final String ACTION_STOP = "com.prabhu.heyshri.action.STOP_OVERLAY";
    static final String ACTION_TOGGLE_HIDE = "com.prabhu.heyshri.action.TOGGLE_HIDE_OVERLAY";
    /** Hide = orb sirf dikhna band, app/sunna band NAHI. Wake sunta
     *  rahega; command session ke time orb dikhega, phir chhup jayega.
     *  Stop dabane par hi poora band. */
    private boolean hidden = false;
    static final String ACTION_ORB_LISTEN = "com.prabhu.heyshri.action.ORB_LISTEN";
    /** Call aate/lagte hi robot ON (v7.17). */
    static final String ACTION_CALL_ROBOT = "com.prabhu.heyshri.action.CALL_ROBOT";

    private WindowManager wm;
    private LinearLayout box;
    private OrbView orb;
    private TextView statusPill;
    private android.view.View statusDot;
    private int expandedShiftX = 0, expandedShiftY = 0;
    private EdgeGlowView edgeGlow;
    private WindowManager.LayoutParams lp;
    private int idleSize;
    private boolean expanded = false;
    private boolean keepPrefOnDestroy = false;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private boolean listening = false;
    private boolean forceGoogleOnce = false;
    private boolean forceVoskOnce = false;
    private boolean forceGeminiOnce = false;
    private boolean forceTinyOnce = false;
    private boolean googleTriedOnce = false;
    private boolean voskTriedOnce = false;
    private boolean geminiTriedOnce = false;
    private boolean tinyTriedOnce = false;
    private String pendingWakeCmd = null;
    private int session = 0;
    private int retry = 0;
    private String lastPartial = "";
    /** Is baar kaun sun raha hai — orb par sach dikhega. */
    private String micRouteLabel = "";
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean ttsInitDone = false;
    private Runnable finishPoll;
    // v5.1 mic watchdog: callback na aaye / final na aaye to orb
    // "sun rahi hoon" par atka na rahe.
    private Runnable micWatchdog;
    private Runnable partialDeliver;
    private int earlyOpenedSession = -1;
    private volatile long micLastCallbackAt = 0;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
    private void setOverlayPref(boolean on) {
        try {
            getSharedPreferences("shri", MODE_PRIVATE).edit()
                    .putBoolean("overlay_on", on).apply();
        } catch (Throwable ignored) {}
    }
    private boolean overlayPref() {
        return getSharedPreferences("shri", MODE_PRIVATE)
                .getBoolean("overlay_on", false);
    }
    private boolean canOverlay() {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        try { return onStartInner(intent, startId); }
        catch (Throwable t) {
            running = false; orbBusy = false;
            try { stopForeground(true); } catch (Throwable ignored) {}
            try { stopSelf(); } catch (Throwable ignored) {}
            return START_NOT_STICKY;
        }
    }

    private int onStartInner(Intent intent, int startId) {
        instance = this;
        String action = intent == null ? null : intent.getAction();
        if (ACTION_TOGGLE_HIDE.equals(action)) {
            if (box == null && canOverlay() && !createBubble()) {
                running = false; orbBusy = false;
                try { stopForeground(true); } catch (Throwable ignored) {}
                stopSelf();
                return START_NOT_STICKY;
            }
            // Ek hi button: Hide <-> Unhide. Service/sunna chalta rahega.
            hidden = !hidden;
            getSharedPreferences("shri", MODE_PRIVATE).edit()
                    .putBoolean("overlay_hidden", hidden).apply();
            if (box != null) box.setVisibility(hidden && !expanded
                    ? View.GONE : View.VISIBLE);
            goForeground(listening); // notification label badlo
            // v7.32: robot dikhte hi khud sunna shuru — type
            // karne ki zarurat nahi.
            if (!hidden && !listening && !orbBusy) {
                orbBusy = true;
                final int s0 = session;
                ui.post(() -> { if (s0 == session) startListening(); });
            }
            return START_STICKY;
        }
        if (ACTION_STOP.equals(action)) {
            hidden = false;
            getSharedPreferences("shri", MODE_PRIVATE).edit()
                    .putBoolean("overlay_hidden", false).apply();
            goForeground(listening);
            setOverlayPref(false);
            endSession(false);
            removeBubble();
            running = false;
            try { stopForeground(true); } catch (Throwable ignored) {}
            stopSelf();
            return START_NOT_STICKY;
        }
        // listening chal raha ho to mic type girao mat — dobara
        // start aane par background mic band ho jata tha.
        if (!goForeground(listening)) {
            running = false;
            keepPrefOnDestroy = true;
            stopSelf();
            return START_NOT_STICKY;
        }
        try { SilentMic.restoreIfNeeded(this); } catch (Throwable ignored) {}
        if (!canOverlay()) {
            if (ACTION_ORB_LISTEN.equals(action)) {
                String c = intent.getStringExtra("command");
                openMain(c, c == null || c.trim().isEmpty());
            }
            setOverlayPref(false);
            removeBubble();
            running = false;
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        setOverlayPref(true);
        if (box == null && !createBubble()) {
            running = false;
            keepPrefOnDestroy = true;
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        running = true;
        // Voice model RAM me pehle se load: orb dabate hi sunna shuru.
        VoskMic.ensureModel(this, null, () -> {}, why -> {});
        hidden = getSharedPreferences("shri", MODE_PRIVATE)
                .getBoolean("overlay_hidden", false);
        if (box != null && !expanded) refreshHomeVisibility();
        if (ACTION_CALL_ROBOT.equals(action)) {
            // v7.28: call par robot khud ON nahi hoga.
            return START_STICKY;
        }
        if (ACTION_ORB_LISTEN.equals(action)) {
            String cmd = intent.getStringExtra("command");
            if (orbBusy && (listening || expanded)) {
                // Command gayab na ho: session khatm hote hi chalega.
                if (cmd != null && cmd.trim().length() >= 3)
                    pendingWakeCmd = cmd.trim();
                return START_STICKY;
            }
            // v7.32: busy atka ho par sun/bol na raha ho to robot
            // ON hote hi sunna shuru karo, type na karna pade.
            orbBusy = false;
            orbBusy = true; // posted kaam se pehle hi busy mark
            final int s0 = session;
            if (cmd != null && cmd.trim().length() >= 3) {
                // Wake ke saath command bhi aaya: sunna nahi, seedha kaam.
                final String c = cmd.trim();
                ui.post(() -> { if (s0 == session) execute(c); });
            } else {
                ui.post(() -> {
                    if (s0 == session) startListening();
                });
            }
        }
        return START_STICKY;
    }

    // ---------- bubble / orb UI ----------

    private boolean createBubble() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (wm == null) return false;
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setSoundEffectsEnabled(false);

        statusPill = new TextView(this);
        statusPill.setTextColor(Color.WHITE);
        statusPill.setTextSize(13);
        statusPill.setGravity(Gravity.CENTER);
        statusPill.setSingleLine(true);
        statusPill.setEllipsize(android.text.TextUtils.TruncateAt.END);
        statusPill.setPadding(dp(10), dp(5), dp(10), dp(5));
        GradientDrawable pill = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.argb(235, 18, 20, 58),
                        Color.argb(235, 8, 28, 70)});
        pill.setCornerRadius(dp(24));
        pill.setStroke(Math.max(1, dp(1)), Color.argb(220, 0, 215, 255));
        statusPill.setBackground(pill);
        statusPill.setVisibility(View.GONE);
        box.addView(statusPill, new LinearLayout.LayoutParams(
                dp(176), LinearLayout.LayoutParams.WRAP_CONTENT));
        statusDot = new android.view.View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Color.rgb(0, 215, 255));
        statusDot.setBackground(dotBg);
        statusDot.setVisibility(View.GONE);
        LinearLayout.LayoutParams dotLp =
                new LinearLayout.LayoutParams(dp(8), dp(8));
        dotLp.topMargin = dp(3);
        box.addView(statusDot, dotLp);

        orb = new OrbView(this);
        idleSize = dp(62);
        LinearLayout.LayoutParams olp =
                new LinearLayout.LayoutParams(idleSize, idleSize);
        olp.topMargin = dp(4);
        box.addView(orb, olp);

        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        android.content.SharedPreferences sp =
                getSharedPreferences("shri", MODE_PRIVATE);
        lp.x = sp.getInt("overlay_x", 16);
        // v7.32: pehli baar robot neeche-right, popup upar.
        int scrH = getResources().getDisplayMetrics().heightPixels;
        lp.y = sp.getInt("overlay_y", Math.max(320, scrH - dp(260)));
        clampToScreen();

        orb.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY; int startX, startY; long downTime;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (lp == null || wm == null) return false;
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX(); downY = e.getRawY();
                        startX = lp.x; startY = lp.y;
                        downTime = System.currentTimeMillis();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = startX - (int) (e.getRawX() - downX);
                        lp.y = startY + (int) (e.getRawY() - downY);
                        clampToScreen();
                        try { wm.updateViewLayout(box, lp); }
                        catch (Exception ignored) {}
                        return true;
                    case MotionEvent.ACTION_UP: {
                        float slop = android.view.ViewConfiguration
                                .get(OverlayService.this)
                                .getScaledTouchSlop() * 2f;
                        boolean still = Math.abs(e.getRawX() - downX) < slop
                                && Math.abs(e.getRawY() - downY) < slop;
                        long held = System.currentTimeMillis() - downTime;
                        {
                            clampToScreen();
                            getSharedPreferences("shri", MODE_PRIVATE).edit()
                                    .putInt("overlay_x",
                                            lp.x + expandedShiftX)
                                    .putInt("overlay_y",
                                            lp.y + expandedShiftY).apply();
                            try { wm.updateViewLayout(box, lp); }
                            catch (Exception ignored) {}
                        }
                        if (orbBusy && !expanded && listening) {
                            // Wake-command chal raha hai — popup/glow dikhao.
                            expand("Boliye Boss...");
                        } else if (still && held >= 600 && !expanded) {
                            // Lamba dabao: screen padhkar batao, wahi par.
                            execute("screen par kya hai");
                        } else if (still && held < 600) {
                            // Tap karte hi wahi popup + kinare glow ON.
                            if (!listening) expand("Boliye Boss...");
                            // v7.48: sunte time tap = baat khatm,
                            // command turant chale. Pehle TinyASR
                            // par tap command cancel kar deta tha.
                            if (listening && (TinyAsrMic.finishNow("orb")
                                    || GeminiAudioMic.finishNow("orb")))
                                setStatus("Samajh rahi hoon Boss… 🧠");
                            else if (listening
                                    && !lastPartial.trim().isEmpty()) {
                                String heard = lastPartial.trim();
                                lastPartial = "";
                                cancelMicTimers();
                                listening = false;
                                session++;
                                VoskMic.cancelCommand("orb");
                                destroyRecognizer();
                                execute(heard);
                            }
                            else if (listening) cancelListening("Band kar diya Boss");
                            else if (!expanded) startListening();
                            else {
                                // Bol rahi hai — orb dabate hi chup,
                                // turant sunna shuru.
                                stopSpeakingAll();
                                session++;
                                startListening();
                            }
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                }
                return false;
            }
        });
        try {
            wm.addView(box, lp);
            return true;
        } catch (Throwable e) {
            box = null; orb = null; statusPill = null; lp = null;
            return false;
        }
    }

    /** Kinare rang-biranga glow (v7.16): sunte/bolte time hi,
     *  chhoona band taaki dusri app ka kaam na ruke. */
    private void showEdgeGlow() {
        try {
            if (wm == null) return;
            if (edgeGlow == null) {
                edgeGlow = new EdgeGlowView(this);
                WindowManager.LayoutParams glp =
                        new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams
                                .TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams
                                        .FLAG_NOT_TOUCHABLE
                                | WindowManager.LayoutParams
                                        .FLAG_LAYOUT_IN_SCREEN
                                | WindowManager.LayoutParams
                                        .FLAG_LAYOUT_NO_LIMITS,
                        PixelFormat.TRANSLUCENT);
                wm.addView(edgeGlow, glp);
            }
            edgeGlow.setVisibility(View.VISIBLE);
            edgeGlow.startGlow();
        } catch (Throwable ignored) { edgeGlow = null; }
    }

    private void hideEdgeGlow() {
        try {
            if (edgeGlow != null) {
                edgeGlow.stopGlow();
                // v7.32: turant GONE se glow kat jata tha — fade
                // pura hone do, phir chhupao (smooth band).
                final EdgeGlowView g = edgeGlow;
                ui.postDelayed(() -> {
                    try {
                        if (!g.isGlowing()) g.setVisibility(View.GONE);
                    } catch (Throwable ignored) {}
                }, 1100);
            }
        } catch (Throwable ignored) {}
    }

    private void clampToScreen() {
        if (lp == null || expanded) return;
        try {
            int screenW, screenH;
            if (Build.VERSION.SDK_INT >= 30 && wm != null) {
                android.graphics.Rect b = wm.getCurrentWindowMetrics().getBounds();
                screenW = b.width(); screenH = b.height();
            } else {
                DisplayMetrics dm = getResources().getDisplayMetrics();
                screenW = dm.widthPixels; screenH = dm.heightPixels;
            }
            lp.x = Math.max(0, Math.min(Math.max(0, screenW - idleSize), lp.x));
            lp.y = Math.max(0, Math.min(Math.max(0, screenH - idleSize), lp.y));
        } catch (Throwable ignored) {}
    }

    /** Robot par tap: wahi jagah "Boliye Boss" popup aur
     *  screen kinare reflection/glow turant ON (v7.29).
     *  Popup khulne se robot apni jagah se hate nahi —
     *  window ka shift utna hi peeche kar dete hain. */
    private void expand(String status) {
        if (box == null || lp == null) return;
        boolean wasExpanded = expanded;
        int oldW = box.getWidth(), oldH = box.getHeight();
        expanded = true;
        showEdgeGlow();
        box.setVisibility(View.VISIBLE);
        orbBusy = true;
        if (orb != null) {
            LinearLayout.LayoutParams olp =
                    new LinearLayout.LayoutParams(dp(84), dp(84));
            olp.topMargin = dp(2);
            orb.setLayoutParams(olp);
        }
        setStatus(status);
        lp.width = WindowManager.LayoutParams.WRAP_CONTENT;
        if (!wasExpanded && oldW > 0 && oldH > 0) {
            box.measure(
                    android.view.View.MeasureSpec.makeMeasureSpec(
                            0, android.view.View.MeasureSpec.UNSPECIFIED),
                    android.view.View.MeasureSpec.makeMeasureSpec(
                            0, android.view.View.MeasureSpec.UNSPECIFIED));
            int wantX = Math.max(0, (box.getMeasuredWidth() - oldW) / 2);
            int wantY = Math.max(0, box.getMeasuredHeight() - oldH);
            int newX = Math.max(0, lp.x - wantX);
            int newY = Math.max(0, lp.y - wantY);
            expandedShiftX = lp.x - newX;
            expandedShiftY = lp.y - newY;
            lp.x = newX; lp.y = newY;
        }
        try { wm.updateViewLayout(box, lp); } catch (Exception ignored) {}
        // Glow kisi wajah se na bana ho to ek baar phir try.
        if (edgeGlow == null) showEdgeGlow();
        else { edgeGlow.setVisibility(View.VISIBLE); edgeGlow.startGlow(); }
    }

    private void setStatus(String s) {
        if (statusPill == null) return;
        if (s == null || s.trim().isEmpty()) {
            statusPill.setVisibility(View.GONE);
            if (statusDot != null) statusDot.setVisibility(View.GONE);
        } else {
            String t = s.trim();
            if (t.startsWith("Boliye Boss")) t = "Boliye Boss...";
            else if (t.startsWith("Phir boliye Boss"))
                t = "Phir boliye Boss...";
            statusPill.setText(t);
            statusPill.setVisibility(View.VISIBLE);
            if (statusDot != null) statusDot.setVisibility(View.VISIBLE);
        }
    }

    /** Orb chhota karke apni jagah wapas; wake wapas sunne lage. */
    private void shrink() { shrink(true); }

    private void shrink(boolean resume) {
        expanded = false;
        expandedShiftX = 0; expandedShiftY = 0;
        hideEdgeGlow();
        orbBusy = false;
        refreshHomeVisibility();
        if (orb != null) {
            orb.setState(0);
            orb.setLevel(0f);
            LinearLayout.LayoutParams olp =
                    new LinearLayout.LayoutParams(idleSize, idleSize);
            olp.topMargin = dp(4);
            orb.setLayoutParams(olp);
        }
        setStatus("");
        if (box != null && lp != null && wm != null) {
            android.content.SharedPreferences sp =
                    getSharedPreferences("shri", MODE_PRIVATE);
            lp.gravity = Gravity.TOP | Gravity.END;
            lp.width = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.x = sp.getInt("overlay_x", 16);
            // v7.32: pehli baar robot neeche-right, popup upar.
        int scrH = getResources().getDisplayMetrics().heightPixels;
        lp.y = sp.getInt("overlay_y", Math.max(320, scrH - dp(260)));
            clampToScreen();
            try { wm.updateViewLayout(box, lp); } catch (Exception ignored) {}
        }
        // App khulne wala ho to wake abhi mat jagao — Main ke mic
        // se takrayega; Main background jaane par khud RESUME bhejega.
        if (pendingWakeCmd != null && resume) {
            String c = pendingWakeCmd; pendingWakeCmd = null;
            orbBusy = true;
            ui.post(() -> execute(c));
            return;
        }
        if (resume) resumeWake();
    }

    private void endSession(boolean resume) {
        session++;
        cancelMicTimers();
        listening = false;
        if (finishPoll != null) { ui.removeCallbacks(finishPoll); finishPoll = null; }
        destroyRecognizer();
        if (tts != null) { try { tts.stop(); } catch (Throwable ignored) {} }
        if (resume) shrink();
        else { expanded = false; orbBusy = false; }
    }

    // ---------- sunna (v5.8: Best = Google pehle, apna orb UI,
    // popup nahi; net na ho/Google fail = Vosk offline) ----------

    private boolean hasInternet() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);
            NetworkCapabilities nc =
                    cm.getNetworkCapabilities(cm.getActiveNetwork());
            return nc != null && nc.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Throwable e) { return false; }
    }

    private void pauseWake() {
        try {
            if (WakeListenerService.running) {
                startService(new Intent(this, WakeListenerService.class)
                        .setAction("PAUSE"));
            }
        } catch (Throwable ignored) {}
    }

    private void resumeWake() {
        try {
            if (!MainActivity.foreground
                    && getSharedPreferences("shri", MODE_PRIVATE)
                            .getBoolean("wake_listener", true)
                    && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED) {
                Intent wi = new Intent(this, WakeListenerService.class)
                        .setAction("RESUME");
                // Zinda FGS ko startService chalega; mara ho to FGS try.
                if (WakeListenerService.serviceAlive) startService(wi);
                else if (Build.VERSION.SDK_INT >= 26) startForegroundService(wi);
                else startService(wi);
            }
        } catch (Throwable ignored) {}
    }

    private void startListening() { startListening(true); }

    private void startListening(boolean fresh) {
        if (listening) return;
        if (box == null && !createBubble()) {
            openMain(null, true);
            return;
        }
        // Atka hua busy robot tap par khud theek ho (v7.28).
        if (fresh && !expanded) orbBusy = false;
        hidden = false;
        if (box != null) box.setVisibility(View.VISIBLE);
        // Tap/wake par popup + glow turant — mic route,
        // wake-pause delay ka intezaar nahi (v7.29).
        expand("Boliye Boss...");
        if (fresh) {
            googleTriedOnce = false; voskTriedOnce = false;
            geminiTriedOnce = false; tinyTriedOnce = false;
            forceGoogleOnce = false; forceVoskOnce = false;
            forceGeminiOnce = false; forceTinyOnce = false;
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            expand("Mic permission do Boss — app khol rahi hoon");
            if (orb != null) orb.setState(3);
            final int s0 = session;
            ui.postDelayed(() -> {
                if (s0 == session) { shrink(false); openMain(null, true); }
            }, 1400);
            return;
        }
        // Bolna band karke suno — apni awaaz sun kar atke nahi.
        stopSpeakingAll();
        // Wake mic pakde ho to pehle chhudao, 450ms ruk kar kholo —
        // turant kholne par BUSY aata tha aur command accept nahi
        // hoti thi (v5.1 fix).
        if (fresh && WakeListenerService.running
                && !WakeListenerService.paused) {
            pauseWake();
            expand("Boliye Boss...");
            if (orb != null) orb.setState(1);
            final int s0 = session;
            ui.postDelayed(() -> {
                if (s0 == session && !listening) startListening(false);
            }, 450);
            return;
        }
        pauseWake();
        goForeground(true); // mic type bhi, warna background me mic band
        // v7.45 route: TinyASR pehla/default, phir Google, Vosk,
        // Gemini sabse aakhri backup. Wake ke baad bhi yahi.
        boolean googleAvail = RecognizerFactory.isAvailable(this)
                || SpeechRecognizer.isRecognitionAvailable(this);
        String route;
        if (forceTinyOnce) route = VoiceRoute.TINY;
        else if (forceVoskOnce) route = VoiceRoute.VOSK;
        else if (forceGoogleOnce) route = VoiceRoute.GOOGLE;
        else if (forceGeminiOnce) route = VoiceRoute.GEMINI;
        else route = VoiceRoute.decide(
                getSharedPreferences("shri", MODE_PRIVATE)
                        .getString("voice_method", "tinyasr"),
                hasInternet(), googleAvail, VoskMic.modelReady(this),
                geminiAudioReady(), TinyAsrMic.ready(this));
        forceGoogleOnce = false; forceVoskOnce = false;
        forceGeminiOnce = false; forceTinyOnce = false;
        if (VoiceRoute.TINY.equals(route)) {
            if (TinyAsrMic.ready(this)) {
                startTinyListening(fresh);
                return;
            }
            TinyAsrMic.ensureModel(this, new TinyAsrMic.Listener() {
                public void onLevel(float l) {}
                public void onPartial(String t) {}
                public void onFinal(String t) {}
                public void onError(String w) {}
                public void onStatus(String st) { setStatus(st); }
            });
            tinyTriedOnce = true;
            if (fallbackListen(session)) return;
            startVoskListening(fresh);
            return;
        }
        if (VoiceRoute.GEMINI.equals(route)) {
            startGeminiListening(fresh);
            return;
        }
        if (VoiceRoute.VOSK.equals(route)) {
            if (VoskMic.modelReady(this)) {
                startVoskListening(fresh);
                return;
            }
            VoskMic.ensureModel(this, null, () -> {}, why -> {});
            if (!(googleAvail && hasInternet() && !googleTriedOnce)) {
                startVoskListening(fresh);
                return;
            }
            // Model download peeche, is baar Google sunega.
        }
        googleTriedOnce = true;
        micRouteLabel = VoiceRoute.label(VoiceRoute.GOOGLE);
        expand("Boliye Boss 🎤");
        if (orb != null) orb.setState(1);
        listening = true;
        lastPartial = "";
        if (fresh) retry = 0; // retry par reset = infinite BUSY loop tha
        final int s = ++session;
        destroyRecognizer();
        recognizer = RecognizerFactory.create(this);
        if (recognizer == null) {
            listening = false;
            if (!voskTriedOnce) {
                forceVoskOnce = true;
                setStatus("Boliye Boss 🎤");
                final int s0 = session;
                ui.postDelayed(() -> {
                    if (s0 == session && !listening) startListening(false);
                }, 300);
            } else {
                if (orb != null) orb.setState(3);
                speakReply("Voice recognizer nahi mila Boss");
            }
            return;
        }
        if (!RecognizerFactory.lastLabel().isEmpty())
            micRouteLabel = RecognizerFactory.lastLabel();
        setStatus("Boliye Boss 🎤");
        recognizer.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle p) {
                if (s != session) return;
                micLastCallbackAt = System.currentTimeMillis();
                RecognizerFactory.resetRotation(); // ye component chala
                SilentMic.unmuteDelayed(OverlayService.this, 250);
                setStatus("Boliye Boss 🎤");
            }
            public void onBeginningOfSpeech() {
                micLastCallbackAt = System.currentTimeMillis();
            }
            public void onRmsChanged(float rms) {
                micLastCallbackAt = System.currentTimeMillis();
                if (orb != null)
                    orb.setLevel(Math.max(0f, Math.min(1f, (rms + 2f) / 12f)));
            }
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {
                micLastCallbackAt = System.currentTimeMillis();
                if (orb != null) orb.setLevel(0f);
                SilentMic.mute(OverlayService.this);
                SilentMic.unmuteDelayed(OverlayService.this, 600);
                // Final na aaye to suna partial hi command banega.
                schedulePartialDeliver(s, CommandParser.partialDeliverDelayMs(lastPartial));
            }
            public void onError(int e) {
                if (s != session) return;
                cancelMicTimers();
                listening = false;
                if (orb != null) orb.setLevel(0f);
                SilentMic.mute(OverlayService.this);
                SilentMic.unmuteDelayed(OverlayService.this, 600);
                if ((e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                        || e == SpeechRecognizer.ERROR_CLIENT
                        || e == SpeechRecognizer.ERROR_AUDIO)
                        && retry < 1) {
                    retry++;
                    pauseWake();
                    destroyRecognizer();
                    setStatus("Phir boliye Boss 🎤");
                    ui.postDelayed(() -> { if (s == session) startListeningRetry(s); },
                            500L + retry * 400L);
                    return;
                }
                if (!lastPartial.trim().isEmpty()) {
                    String heard = lastPartial.trim();
                    lastPartial = "";
                    execute(heard);
                    return;
                }
                // Google fail: bacha raasta usi baar sunega.
                if (e != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        && fallbackListen(s)) {
                    return;
                }
                if (orb != null) orb.setState(3);
                speakReply(e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        ? "Mic permission do Boss"
                        : "Kuch suna nahi Boss — orb dabakar boliye");
            }
            public void onResults(Bundle r) {
                if (s != session) return;
                cancelMicTimers();
                listening = false;
                if (orb != null) orb.setLevel(0f);
                SilentMic.mute(OverlayService.this);
                SilentMic.unmuteDelayed(OverlayService.this, 600);
                ArrayList<String> m = r.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION);
                // Saare guess me se sabse sahi command (VoiceFix),
                // galat type sudhaar execute() me bhi hota hai.
                String top = VoiceFix.bestOf(m);
                if (top.isEmpty()) top = lastPartial.trim();
                if (top.isEmpty()) {
                    if (orb != null) orb.setState(3);
                    speakReply("Kuch suna nahi Boss — orb dabakar boliye");
                    return;
                }
                lastPartial = "";
                execute(top);
            }
            public void onPartialResults(Bundle r) {
                if (s != session) return;
                ArrayList<String> m = r.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION);
                if (m != null && !m.isEmpty() && m.get(0) != null
                        && !m.get(0).trim().isEmpty()) {
                    lastPartial = m.get(0).trim();
                    micLastCallbackAt = System.currentTimeMillis();
                    setStatus(lastPartial);
                    // v7.27: poori baat suno pehle
                }
            }
            public void onEvent(int t, Bundle p) {}
        });
        Intent i = RecognizerFactory.recognizeIntent("hi-IN");
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 8);
        i.putExtra("android.speech.extra.BIASING_STRINGS",
                new java.util.ArrayList<>(java.util.Arrays.asList(
                        VoiceFix.BIAS_WORDS)));
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 700L);
        SilentMic.mute(this); // sirf start-beep ke pal bhar
        try {
            recognizer.startListening(i);
            SilentMic.unmuteDelayed(this, 400);
            armMicWatchdog(s);
        } catch (Throwable e) {
            listening = false;
            SilentMic.unmuteDelayed(this, 600);
            if (fallbackListen(s)) {
                // bacha raasta sunega
            } else if (retry < 1) {
                retry++;
                pauseWake();
                destroyRecognizer();
                setStatus("Phir boliye Boss 🎤");
                ui.postDelayed(() -> { if (s == session) startListeningRetry(s); },
                        500L + retry * 400L);
            } else {
                if (orb != null) orb.setState(3);
                speakReply("Mic start nahi hua Boss, dobara dabaiye");
            }
        }
    }

    /** Agla fallback: TinyASR -> Google -> Vosk -> Gemini aakhir
     *  me (setting se band ho sakta hai). True = chal pada. */
    private boolean fallbackListen(final int s) {
        String next = null;
        if (!tinyTriedOnce && TinyAsrMic.ready(this)) next = VoiceRoute.TINY;
        else if (!googleTriedOnce && hasInternet()
                && (RecognizerFactory.isAvailable(this)
                    || SpeechRecognizer.isRecognitionAvailable(this)))
            next = VoiceRoute.GOOGLE;
        else if (!voskTriedOnce) next = VoiceRoute.VOSK;
        else if (!geminiTriedOnce && geminiAudioReady()
                && getSharedPreferences("shri", MODE_PRIVATE)
                        .getBoolean("gemini_backup", true))
            next = VoiceRoute.GEMINI;
        if (next == null) return false;
        if (VoiceRoute.TINY.equals(next)) forceTinyOnce = true;
        else if (VoiceRoute.GOOGLE.equals(next)) forceGoogleOnce = true;
        else if (VoiceRoute.VOSK.equals(next)) forceVoskOnce = true;
        else forceGeminiOnce = true;
        setStatus("Phir se boliye Boss 🎤");
        ui.postDelayed(() -> {
            if (s == session && !listening) startListening(false);
        }, 400);
        return true;
    }

    /** TinyASR offline sunna (v7.45) orb par: screen ke naam
     *  context-bias me, naam/ID sahi pakde. */
    private void startTinyListening(boolean fresh) {
        tinyTriedOnce = true;
        micRouteLabel = VoiceRoute.label(VoiceRoute.TINY);
        expand("Boliye Boss 🎤");
        if (orb != null) orb.setState(1);
        listening = true;
        lastPartial = "";
        if (fresh) retry = 0;
        final int s = ++session;
        String hint = "";
        try {
            ShriAccessibilityService acc = ShriAccessibilityService.instance;
            if (acc != null) {
                StringBuilder labels = new StringBuilder();
                int n = 0;
                for (String e : acc.screenElements()) {
                    String lab = e.replaceFirst(
                            "^\\d+\\. \\[[^]]+] ", "").trim();
                    if (lab.length() < 2 || lab.length() > 60) continue;
                    if (labels.length() > 0) labels.append(", ");
                    labels.append(lab);
                    if (++n >= 35 || labels.length() > 850) break;
                }
                hint = labels.toString();
            }
        } catch (Throwable ignored) {}
        TinyAsrMic.startCommand(this, "orb", hint, new TinyAsrMic.Listener() {
            public void onLevel(float level) {
                if (s == session && orb != null) orb.setLevel(level);
            }
            public void onPartial(String text) {
                if (s != session) return;
                lastPartial = text;
                micLastCallbackAt = System.currentTimeMillis();
                if (text != null && !text.isEmpty())
                    setStatus(text + " 🎤 chup hote hi chalega");
            }
            public void onFinal(String text) {
                if (s != session) return;
                cancelMicTimers();
                listening = false;
                if (orb != null) orb.setLevel(0f);
                lastPartial = "";
                execute(VoiceFix.correct(text));
            }
            public void onError(String why) {
                if (s != session) return;
                cancelMicTimers();
                listening = false;
                if (orb != null) orb.setLevel(0f);
                if ("no_speech".equals(why)) {
                    if (orb != null) orb.setState(3);
                    speakReply("Kuch suna nahi Boss — orb dabakar boliye");
                    return;
                }
                if (!fallbackListen(s)) {
                    if (orb != null) orb.setState(3);
                    speakReply("Mic nahi chala Boss, orb dobara dabaiye");
                }
            }
            public void onStatus(String status) {
                if (s == session) setStatus(status);
            }
        });
        armMicWatchdog(s);
    }

    private boolean geminiAudioReady() {
        android.content.SharedPreferences p =
                getSharedPreferences("shri", MODE_PRIVATE);
        return !p.getString("gemini_api_key", "").trim().isEmpty()
                && !p.getBoolean("gemini_key_bad", false)
                && hasInternet();
    }

    /** Sabse best sunna (v6.0): audio apni Gemini key se dimag ko,
     *  wahi sahi text nikaalega. Fail ho to Google, phir Vosk. */
    private void startGeminiListening(boolean fresh) {
        geminiTriedOnce = true;
        micRouteLabel = VoiceRoute.label(VoiceRoute.GEMINI);
        expand("Boliye Boss 🎤");
        if (orb != null) orb.setState(1);
        listening = true;
        lastPartial = "";
        if (fresh) retry = 0;
        final int s = ++session;
        String key = getSharedPreferences("shri", MODE_PRIVATE)
                .getString("gemini_api_key", "");
        String hint = "";
        try {
            ShriAccessibilityService acc = ShriAccessibilityService.instance;
            if (acc != null) {
                StringBuilder sb = new StringBuilder();
                if (!acc.currentPackage().isEmpty()
                        && !acc.currentPackage().equals(getPackageName()))
                    sb.append("Abhi khuli app: ")
                            .append(acc.currentPackage())
                            .append(" — command isi app ke andar ka "
                                    + "ho sakta hai. ");
                StringBuilder labels = new StringBuilder();
                int n = 0;
                for (String e : acc.screenElements()) {
                    String lab = e.replaceFirst(
                            "^\\d+\\. \\[[^]]+] ", "").trim();
                    if (lab.length() < 2 || lab.length() > 60) continue;
                    if (labels.length() > 0) labels.append(", ");
                    labels.append(lab);
                    if (++n >= 35 || labels.length() > 850) break;
                }
                if (labels.length() > 0)
                    sb.append("Screen par dikhe naam/button: ")
                            .append(labels).append(".");
                hint = sb.toString().trim();
            }
        } catch (Throwable ignored) {}
        GeminiAudioMic.start(this, "orb", key, hint,
                new GeminiAudioMic.Listener() {
            public void onLevel(float level) {
                if (s == session && orb != null) orb.setLevel(level);
            }
            public void onStatus(String st) {
                if (s == session) setStatus(st);
            }
            public void onTranscript(String text) {
                if (s != session) return;
                cancelMicTimers();
                listening = false;
                if (orb != null) orb.setLevel(0f);
                execute(text);
            }
            public void onError(String why) {
                if (s != session) return;
                cancelMicTimers();
                listening = false;
                if (orb != null) orb.setLevel(0f);
                if ("no_speech".equals(why)) {
                    if (orb != null) orb.setState(3);
                    speakReply("Kuch suna nahi Boss — orb dabakar boliye");
                    return;
                }
                if (!fallbackListen(s)) {
                    if (orb != null) orb.setState(3);
                    speakReply("Mic nahi chala Boss, orb dobara dabaiye");
                }
            }
        });
        // v6.4: Gemini orb me watchdog hi nahi tha — callback na
        // aaye to orb hamesha "sun rahi hoon" par atka, wake band.
        armMicWatchdog(s);
    }

    /** Vosk offline sunna: suna text live pill par, bolna khatm =
     *  command wahi execute. Model pehli baar download hoga (status
     *  pill par %), fail ho to Google fallback usi baar. */
    private void startVoskListening(boolean fresh) {
        voskTriedOnce = true;
        micRouteLabel = VoiceRoute.label(VoiceRoute.VOSK);
        expand(VoskMic.modelReady(this)
                ? "Boliye Boss 🎤"
                : "Hindi voice taiyaar ho raha hai Boss…");
        if (orb != null) orb.setState(1);
        listening = true;
        lastPartial = "";
        if (fresh) retry = 0;
        final int s = ++session;
        VoskMic.startCommand(this, "orb", new VoskMic.Listener() {
            public void onLevel(float level) {
                if (s == session && orb != null) orb.setLevel(level);
            }
            public void onPartial(String text) {
                if (s != session) return;
                lastPartial = text;
                micLastCallbackAt = System.currentTimeMillis();
                setStatus(text);
                // v7.27: poori baat suno pehle
                armVoskWatchdog(s); // bolte raho to watchdog band na kare
                // Final na aaye to suna partial hi command banega —
                // animation par atka kabhi nahi rahega.
                schedulePartialDeliver(s, CommandParser.partialDeliverDelayMs(text));
            }
            public void onFinal(String text) {
                onFinalAlts(text == null || text.trim().isEmpty()
                        ? java.util.Collections.emptyList()
                        : java.util.Collections.singletonList(text.trim()));
            }
            public void onFinalAlts(java.util.List<String> alts) {
                if (s != session) return;
                cancelMicTimers();
                listening = false;
                if (orb != null) orb.setLevel(0f);
                String heard = VoiceFix.bestOf(alts);
                if (heard.isEmpty()) heard = lastPartial.trim();
                lastPartial = "";
                if (heard.isEmpty()) {
                    if (orb != null) orb.setState(3);
                    speakReply("Kuch suna nahi Boss — orb dabakar paas se boliye");
                    return;
                }
                execute(heard);
            }
            public void onError(String why) {
                if (s != session) return;
                cancelMicTimers();
                VoskMic.cancelCommand("orb");
                listening = false;
                if (++retry > 3 || !fallbackListen(s)) {
                    if (orb != null) orb.setState(3);
                    speakReply("Mic nahi chala Boss, orb dobara dabaiye");
                }
            }
            public void onStatus(String status) {
                if (s == session) {
                    micLastCallbackAt = System.currentTimeMillis();
                    setStatus(status);
                    // v6.4: download 17s se zyada lage to session
                    // khud cancel ho jata tha. Progress aata rahe to
                    // watchdog aage badhao.
                    if (listening) armVoskWatchdog(s);
                }
            }
        });
        armVoskWatchdog(s);
    }

    /** Vosk session chup-chaap mar jaye to orb animation par atka na
     *  rahe: 17 sec me na partial na final = wajah bolkar Google
     *  fallback / dobara dabane ko kaho. */
    private void armVoskWatchdog(final int s) {
        if (micWatchdog != null) ui.removeCallbacks(micWatchdog);
        micLastCallbackAt = System.currentTimeMillis();
        micWatchdog = () -> {
            if (s != session || !listening) return;
            String heard = lastPartial == null ? "" : lastPartial.trim();
            listening = false;
            VoskMic.cancelCommand("orb");
            if (!heard.isEmpty()) { lastPartial = ""; execute(heard); return; }
            if (orb != null) orb.setState(3);
            speakReply("Mic se kuch suna nahi Boss — orb dabakar paas se boliye");
        };
        ui.postDelayed(micWatchdog, 35000);
    }

    private void startListeningRetry(int s) {
        listening = false;
        startListening(false); // retry ginati bani rahe, cap lage
    }

    private void cancelMicTimers() {
        if (micWatchdog != null) { ui.removeCallbacks(micWatchdog); micWatchdog = null; }
        if (partialDeliver != null) {
            ui.removeCallbacks(partialDeliver); partialDeliver = null;
        }
    }

    /** Ultra-fast (v6.3): partial me pakka "whatsapp open karo"
     *  sunte hi app turant kholo; orb sunta rahega, baaki command
     *  final aate hi usi app me aage badhega. */
    private void maybeEarlyOpen(String partial, int s) {
        try {
            if (earlyOpenedSession == s) return;
            CommandParser.Result r = CommandParser.earlyAppOpen(partial);
            if (r == null) return;
            for (String one : r.arg.split(",")) {
                Intent i = getPackageManager()
                        .getLaunchIntentForPackage(one.trim());
                if (i == null) continue;
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                // v6.4: safal launch ke baad hi mark karo — pehle
                // launch fail ho tab bhi session mark ho jata tha.
                earlyOpenedSession = s;
                setStatus(r.label + " khol diya, aage boliye Boss…");
                return;
            }
        } catch (Throwable ignored) {}
    }

    /** Final result na aaye to suna partial hi execute karo. */
    private void schedulePartialDeliver(final int s, long delayMs) {
        if (partialDeliver != null) ui.removeCallbacks(partialDeliver);
        partialDeliver = () -> {
            if (s != session || !listening) return;
            String heard = lastPartial == null ? "" : lastPartial.trim();
            if (heard.isEmpty()) return;
            cancelMicTimers();
            listening = false;
            session++; // purana final ab command do baar nahi chalayega
            VoskMic.cancelCommand("orb");
            if (orb != null) orb.setLevel(0f);
            destroyRecognizer();
            SilentMic.unmuteNow(this);
            lastPartial = "";
            execute(heard);
        };
        ui.postDelayed(partialDeliver, delayMs);
    }

    /** Mic hang watchdog: 9 sec koi callback nahi = atka hai.
     *  Partial ho to wahi chalao, warna ek auto-retry, phir saaf
     *  bata kar band — "sun rahi hoon" jhootha nahi dikhega. */
    private void armMicWatchdog(final int s) {
        if (micWatchdog != null) ui.removeCallbacks(micWatchdog);
        micLastCallbackAt = System.currentTimeMillis();
        micWatchdog = () -> {
            if (s != session || !listening) return;
            if (System.currentTimeMillis() - micLastCallbackAt < 9000) {
                long keep = micLastCallbackAt;
                armMicWatchdog(s);
                micLastCallbackAt = keep;
                return;
            }
            String heard = lastPartial == null ? "" : lastPartial.trim();
            cancelMicTimers();
            listening = false;
            destroyRecognizer();
            SilentMic.unmuteDelayed(this, 500);
            if (!heard.isEmpty()) { lastPartial = ""; execute(heard); return; }
            if (!voskTriedOnce) {
                // Google atka hai: Vosk offline sunega, mic band nahi.
                forceVoskOnce = true;
                setStatus("Boliye Boss 🎤");
                ui.postDelayed(() -> {
                    if (s == session && !listening) startListening(false);
                }, 400);
            } else if (retry < 1) {
                retry++;
                pauseWake();
                setStatus("Phir boliye Boss 🎤");
                ui.postDelayed(() -> { if (s == session) startListeningRetry(s); }, 600);
            } else {
                if (orb != null) orb.setState(3);
                speakReply("Mic atka tha Boss, orb dobara dabaiye");
            }
        };
        ui.postDelayed(micWatchdog, 9000);
    }

    /** Apni + Main ki awaaz band (mic khulne se pehle). */
    private void stopSpeakingAll() {
        if (tts != null) try { tts.stop(); } catch (Throwable ignored) {}
        MainActivity main = MainActivity.instance;
        if (main != null) try { main.stopSpeaking(); } catch (Throwable ignored) {}
    }

    private void cancelListening(String msg) {
        VoskMic.cancelCommand("orb"); GeminiAudioMic.cancel("orb");
        TinyAsrMic.cancelCommand("orb");
        session++;
        cancelMicTimers();
        listening = false;
        destroyRecognizer();
        SilentMic.mute(this);
        SilentMic.unmuteDelayed(this, 600);
        setStatus(msg);
        if (orb != null) orb.setState(0);
        final int s0 = session;
        ui.postDelayed(() -> { if (s0 == session) shrink(); }, 900);
    }

    private void destroyRecognizer() {
        VoskMic.cancelCommand("orb"); GeminiAudioMic.cancel("orb");
        TinyAsrMic.cancelCommand("orb");
        if (recognizer != null) {
            try { recognizer.cancel(); } catch (Throwable ignored) {}
            try { recognizer.destroy(); } catch (Throwable ignored) {}
            recognizer = null;
        }
    }

    // ---------- command wahi execute ----------

    private void execute(String raw) {
        if (raw == null || raw.trim().isEmpty()) { shrink(); return; }
        final String cmd = VoiceFix.correct(raw.trim());
        expand(VoiceFix.sunaLabel(raw.trim(), cmd));
        if (orb != null) orb.setState(3);
        pauseWake();
        // Screen sawal ho to dusri app ki screen pehle pakdo.
        String screenText = "";
        try {
            String a = CommandParser.parse(cmd).action;
            if ((a.equals("SCREEN_READ") || a.equals("SCREEN_ASK"))
                    && ShriAccessibilityService.instance != null) {
                String t = ShriAccessibilityService.instance.readScreen();
                if (t != null) screenText = t.trim();
            }
        } catch (Throwable ignored) {}

        // Asal dimag MainActivity me hai — background me zinda ho to
        // command wahi chalega, screen par app nahi aayega.
        MainActivity main = MainActivity.instance;
        if (main != null && main.handleFromOverlay(cmd, screenText)) {
            pollMainFinish();
            return;
        }
        // Garbled/placeholder par Google garbage kabhi nahi (v6.0):
        // app khulega, wahan saaf sawal + mic khud on hoga.
        if (VoiceFix.isPlaceholder(cmd)
                || VoiceFix.isGarbledFragment(cmd)) {
            setStatus("Phir se boliye Boss?");
            final int s1 = session;
            ui.post(() -> {
                if (s1 == session) { shrink(false); openMain(cmd, false); }
            });
            return;
        }
        // Main zinda nahi: aam kaam yahin, bada kaam ho to app khulega.
        String reply = executeLocal(cmd);
        if (reply == null) {
            setStatus("App khol rahi hoon Boss…");
            final int s0 = session;
            ui.post(() -> {
                if (s0 == session) { shrink(false); openMain(cmd, false); }
            });
            return;
        }
        speakReply(reply);
    }

    /** Main jawab bol raha hai / sawal poochha hai — uske hisaab se
     *  ya to phir suno (jawab ke liye) ya orb chhota karo. */
    private void pollMainFinish() {
        if (finishPoll != null) ui.removeCallbacks(finishPoll);
        final long started = System.currentTimeMillis();
        final int s0 = session;
        finishPoll = new Runnable() {
            @Override public void run() {
                if (s0 != session || listening) return;
                MainActivity main = MainActivity.instance;
                long waited = System.currentTimeMillis() - started;
                if (main == null) { shrink(); return; }
                // v6.4: 20s cap pehle — speaking flag atke to orb
                // hamesha bada rehta tha, wake band.
                if (waited > 20000) { shrink(); return; }
                if (main.overlaySpeaking()) {
                    if (orb != null) orb.setState(2);
                    ui.postDelayed(this, 300);
                    return;
                }
                if (waited < 600) { ui.postDelayed(this, 200); return; }
                if (main.overlayPendingQuestion()) {
                    // Siri ne sawal poochha — jawab yahi suno.
                    startListening();
                    return;
                }
                shrink();
            }
        };
        ui.postDelayed(finishPoll, 150);
    }

    /** Main ke bina ho sakne wale kaam. null = app kholna padega. */
    private String executeLocal(String cmd) {
        try {
            CommandParser.Result r = CommandParser.parse(cmd);
            ShriAccessibilityService acc = ShriAccessibilityService.instance;
            switch (r.action) {
                case "TYPE_TEXT":
                    if (acc == null) return needAccess(cmd);
                    return acc.typeText(r.arg)
                            ? "Likh diya Boss: " + r.arg
                            : "Boss, likhne wala box nahi mila. Chat kholkar dabaiye.";
                case "SEND_NOW":
                    if (acc == null) return needAccess(cmd);
                    return acc.clickSendButton()
                            ? "Bhej diya Boss ✅"
                            : "Boss, Send button nahi mila. Chat khuli hai na?";
                case "OPEN_CHAT":
                    if (acc == null) return needAccess(cmd);
                    if (r.arg.trim().isEmpty())
                        return "Boss, kiski chat kholun? Naam boliye.";
                    return acc.clickText(r.arg.trim())
                            ? cap(r.arg.trim()) + " ki chat khol di Boss."
                            : "Boss, '" + r.arg.trim() + "' screen par nahi mila.";
                case "CLICK_TEXT":
                    if (acc == null) return needAccess(cmd);
                    return acc.clickText(r.arg)
                            ? "Click kar diya Boss: " + r.arg
                            : "Boss, '" + r.arg + "' screen par nahi mila.";
                case "BACK":
                    return acc != null && acc.back()
                            ? "Back kar diya Boss." : needAccess(cmd);
                case "HOME":
                    return acc != null && acc.home()
                            ? "Home par aa gaye Boss." : needAccess(cmd);
                case "RECENTS":
                    return acc != null && acc.recents()
                            ? "Recent apps khol diye Boss." : needAccess(cmd);
                case "SCROLL":
                    return acc != null && acc.swipe(r.arg.equals("down"))
                            ? "Scroll kar diya Boss." : needAccess(cmd);
                case "LONG_SCROLL":
                    if (acc == null) return needAccess(cmd);
                    acc.startLongScroll();
                    return "Theek hai Boss, reel khatm hote hi "
                            + "scroll karti rahungi. Band bolna to "
                            + "ruk jaungi.";
                case "STOP_CONTEXT":
                    if (ShriAccessibilityService.longScrollRunning()) {
                        ShriAccessibilityService.stopLongScroll();
                        return "Band kar diya Boss ✅ Scroll ruk gaya.";
                    }
                    return null;
                case "LOCK":
                    return acc != null && acc.lock()
                            ? "Phone lock kar diya Boss." : needAccess(cmd);
                case "SCREENSHOT":
                    return acc != null && acc.screenshot()
                            ? "Screenshot le liya Boss." : needAccess(cmd);
                case "NOTIFICATION_PANEL":
                    return acc != null && acc.notifications()
                            ? "Panel khol diya Boss." : needAccess(cmd);
                case "SCREEN_READ":
                case "SCREEN_ASK": {
                    if (acc == null) return needAccess(cmd);
                    String t = acc.readScreen();
                    if (t == null || t.trim().isEmpty())
                        return "Screen par kuch padhne ko nahi mila Boss.";
                    String x = t.replaceAll("\\s+", " ").trim();
                    return "Boss, screen par ye hai: "
                            + (x.length() > 300 ? x.substring(0, 300) + "…" : x);
                }
                case "TIME":
                    return "Boss, samay hai " + new SimpleDateFormat(
                            "h:mm a", Locale.ENGLISH).format(new Date()) + ".";
                case "DATE":
                    return "Boss, aaj " + new SimpleDateFormat(
                            "EEEE, d MMMM", new Locale("hi", "IN"))
                            .format(new Date()) + " hai.";
                case "BATTERY": {
                    Intent bi = registerReceiver(null,
                            new android.content.IntentFilter(
                                    Intent.ACTION_BATTERY_CHANGED));
                    int lvl = bi == null ? -1 : bi.getIntExtra(
                            BatteryManager.EXTRA_LEVEL, -1);
                    return lvl < 0 ? "Battery nahi pata Boss."
                            : "Boss, battery " + lvl + " percent hai.";
                }
                case "TORCH":
                    return setTorch(r.arg.equals("on"));
                case "OPEN_APP": {
                    String pkg = knownPackage(r.arg);
                    if (pkg != null && launchPackage(pkg))
                        return cap(r.arg) + " khol diya Boss.";
                    return null;
                }
                case "YOUTUBE_SEARCH": {
                    String q = r.arg == null ? "" : r.arg.trim();
                    if (q.isEmpty()) return null;
                    Intent i = new Intent(Intent.ACTION_SEARCH);
                    i.setPackage("com.google.android.youtube");
                    i.putExtra("query", q);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { startActivity(i); }
                    catch (Throwable e) { return null; }
                    if ("play".equals(r.arg2)) scheduleFirstVideo(q, 0);
                    return "Boss, '" + q + "' laga rahi hoon.";
                }
                case "WEB_SEARCH": {
                    if (VoiceFix.isPlaceholder(r.arg))
                        return "Phir se boliye Boss?";
                    Intent i = new Intent(Intent.ACTION_WEB_SEARCH);
                    i.putExtra(android.app.SearchManager.QUERY, r.arg);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { startActivity(i); return "Search kar diya Boss: " + r.arg; }
                    catch (Throwable e) { return null; }
                }
                case "BOSS_AGREE":
                    return ConversationBrain.BOSS_AGREE_REPLY;
                case "CREATOR":
                    return ConversationBrain.OWNER_REPLY;
                case "OWNER_PROFILE_OPEN": {
                    Intent pi = new Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse(
                                    ConversationBrain.OWNER_PROFILE_URL));
                    pi.setPackage("com.instagram.android");
                    pi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try {
                        startActivity(pi);
                        return "Boss, Sumit Yadav ki profile khol di.";
                    } catch (Throwable ignored) {}
                    try {
                        Intent bi = new Intent(Intent.ACTION_VIEW,
                                android.net.Uri.parse(
                                        ConversationBrain.OWNER_PROFILE_URL));
                        bi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(bi);
                        return "Boss, Sumit Yadav ki profile khol di.";
                    } catch (Throwable ignored) {}
                    return "Boss, profile nahi khuli. Dobara bolo.";
                }
                case "GREETING":
                    return "Namaste Boss! Boliye, kya kaam karun?";
                case "HOW_ARE_YOU":
                    return "Main badhiya hoon Boss! Aap bataiye, kya karun?";
                case "THANKS":
                    return "Welcome Boss! Aur kuch?";
                case "END_CHAT":
                    return "Theek hai Boss, jab chahiye orb daba dijiye.";
                default:
                    return null;
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private String needAccess(String cmd) {
        if (ShriAccessibilityService.enabledInSettings(this)) {
            // ON hai to koi message nahi — judte hi kaam khud
            // hoga, dobara bolna nahi padega (v7.22).
            final long t0 = System.currentTimeMillis();
            final Runnable[] poll = new Runnable[1];
            poll[0] = () -> {
                if (ShriAccessibilityService.instance != null) {
                    String r = executeLocal(cmd);
                    if (r != null) speakReply(r);
                    return;
                }
                if (System.currentTimeMillis() - t0 < 5 * 60_000L)
                    ui.postDelayed(poll[0], 300);
            };
            ui.postDelayed(poll[0], 300);
            return "Kar rahi hoon Boss…";
        }
        try {
            Intent i = new Intent(
                    android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable ignored) {}
        return "Boss, Accessibility band hai — setting khol di hai, "
                + "Hey Shri ON kar do.";
    }

    private static String cap(String s) {
        if (s == null || s.isEmpty()) return s == null ? "" : s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private String knownPackage(String key) {
        if (key == null) return null;
        switch (key.toLowerCase(Locale.US).trim()) {
            case "youtube": return "com.google.android.youtube";
            case "whatsapp": return "com.whatsapp";
            case "telegram": return "org.telegram.messenger";
            case "instagram": return "com.instagram.android";
            case "facebook": return "com.facebook.katana";
            case "chrome": return "com.android.chrome";
            case "gmail": return "com.google.android.gm";
            case "maps": return "com.google.android.apps.maps";
            case "playstore": case "play store": return "com.android.vending";
            case "spotify": return "com.spotify.music";
            case "settings": return "com.android.settings";
            case "camera": return "com.android.camera";
            case "gallery": return "com.google.android.apps.photos";
            default: return null;
        }
    }

    private boolean launchPackage(String pkg) {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Throwable t) { return false; }
    }

    private void scheduleFirstVideo(final String q, final int attempt) {
        final int s0 = session;
        if (attempt > 10) {
            speakReply("Boss, '" + q + "' video play nahi ho "
                    + "paya, baar-baar koshish kar li.");
            return;
        }
        ui.postDelayed(() -> {
            if (s0 != session) return;   // purana command, ab click nahi
            ShriAccessibilityService acc = ShriAccessibilityService.instance;
            if (acc == null || !acc.clickFirstVideo(q))
                scheduleFirstVideo(q, attempt + 1);
        }, attempt == 0 ? 1300 : 1100);
    }

    private String setTorch(boolean on) {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            if (cm == null) return "Torch nahi chali Boss.";
            for (String id : cm.getCameraIdList()) {
                Boolean flash = cm.getCameraCharacteristics(id).get(
                        android.hardware.camera2.CameraCharacteristics
                                .FLASH_INFO_AVAILABLE);
                if (flash != null && flash) {
                    cm.setTorchMode(id, on);
                    return on ? "Torch chalu kar di Boss 🔦"
                            : "Torch band kar di Boss.";
                }
            }
            return "Is phone me torch nahi mili Boss.";
        } catch (Throwable t) {
            return "Torch nahi chali Boss.";
        }
    }

    // ---------- jawab bolna (apni awaaz, orb pink) ----------

    private void speakReply(final String reply) {
        final int s0 = session;
        setStatus(reply);
        // "Har jawab bolo" OFF ho to orb par sirf likha aayega.
        if (!getSharedPreferences("shri", MODE_PRIVATE)
                .getBoolean("speak_all", true)) {
            if (orb != null) orb.setState(3);
            ui.postDelayed(() -> { if (s0 == session) shrink(); }, 2800);
            return;
        }
        if (orb != null) orb.setState(2);
        ensureTts(() -> {
            if (tts != null && ttsReady) {
                tts.setOnUtteranceProgressListener(
                        new UtteranceProgressListener() {
                            public void onStart(String id) {}
                            public void onDone(String id) {
                                ui.postDelayed(() -> {
                                    if (s0 == session) shrink();
                                }, 500);
                            }
                            public void onError(String id) {
                                ui.postDelayed(() -> {
                                    if (s0 == session) shrink();
                                }, 500);
                            }
                        });
                tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "orb_reply");
                // TTS callback na aaye to bhi orb atka na rahe; bol
                // raha ho to dobara check (ek baar dekh kar chhod
                // dene se orb hamesha expanded reh jata tha).
                Runnable[] check = new Runnable[1];
                check[0] = () -> {
                    if (s0 != session || !expanded || listening) return;
                    if (tts != null && tts.isSpeaking())
                        ui.postDelayed(check[0], 3000);
                    else shrink();
                };
                ui.postDelayed(check[0],
                        Math.min(12000, 2500 + reply.length() * 90L));
            } else {
                ui.postDelayed(() -> { if (s0 == session) shrink(); }, 2800);
            }
        });
    }

    private void ensureTts(Runnable then) {
        if (tts != null && ttsReady) { then.run(); return; }
        if (tts != null && ttsInitDone && !ttsReady) {
            // Pehle fail hua tha: hamesha chup mat raho, dobara banao.
            try { tts.shutdown(); } catch (Throwable ignored) {}
            tts = null; ttsInitDone = false;
        } else if (tts != null) {
            // Init chal raha hai: thoda ruk kar phir dekho.
            ui.postDelayed(() -> ensureTts(then), 600);
            return;
        }
        try {
            tts = new TextToSpeech(this, status -> {
                ttsInitDone = true;
                ttsReady = status == TextToSpeech.SUCCESS;
                if (ttsReady && tts != null) {
                    int r = tts.setLanguage(new Locale("hi", "IN"));
                    if (r == TextToSpeech.LANG_MISSING_DATA
                            || r == TextToSpeech.LANG_NOT_SUPPORTED)
                        tts.setLanguage(Locale.getDefault());
                    // Main app wali chuni awaaz + pitch/speed hi
                    // orb par bhi (v7.45 — pehle alag sunti thi).
                    android.content.SharedPreferences pp =
                            getSharedPreferences("shri", MODE_PRIVATE);
                    try {
                        String vn = pp.getString("tts_voice", "");
                        if (vn != null && !vn.isEmpty()
                                && tts.getVoices() != null)
                            for (android.speech.tts.Voice v
                                    : tts.getVoices())
                                if (vn.equals(v.getName())) {
                                    tts.setVoice(v);
                                    break;
                                }
                    } catch (Throwable ignored) {}
                    tts.setPitch(pp.getFloat("tts_pitch", 0.95f));
                    tts.setSpeechRate(pp.getFloat("tts_rate", 0.98f));
                }
                ui.post(then);
            });
        } catch (Throwable t) {
            tts = null; ttsReady = false; ttsInitDone = false;
            then.run();
        }
    }

    private void openMain(String command, boolean listen) {
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.setAction("com.prabhu.heyshri.action.OVERLAY_LISTEN");
            if (command != null && !command.trim().isEmpty())
                i.putExtra("command", command.trim());
            if (listen) i.putExtra("listen", true);
            i.putExtra("wake", true); // lock screen ke upar khule
            InternalToken.stamp(this, i);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        } catch (Throwable ignored) {}
    }

    // ---------- foreground / safai ----------

    private String assistantName() {
        String n = getSharedPreferences("shri", MODE_PRIVATE)
                .getString("assistant_name", "");
        return (n == null || n.trim().isEmpty()) ? "Siri" : n.trim();
    }

    private boolean goForeground(boolean mic) {
        try {
            NotificationManager nm = (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26 && nm != null
                    && nm.getNotificationChannel("overlay") == null) {
                nm.createNotificationChannel(new NotificationChannel(
                        "overlay", "Hey Shri Floating Orb",
                        NotificationManager.IMPORTANCE_LOW));
            }
            Intent orbTap = new Intent(this, OverlayService.class)
                    .setAction(ACTION_ORB_LISTEN);
            PendingIntent orbPi = PendingIntent.getService(this, REQ_ORB, orbTap,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            Intent stop = new Intent(this, OverlayService.class)
                    .setAction(ACTION_STOP);
            PendingIntent stopPi = PendingIntent.getService(this, REQ_STOP, stop,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            Intent hide = new Intent(this, OverlayService.class)
                    .setAction(ACTION_TOGGLE_HIDE);
            PendingIntent hidePi = PendingIntent.getService(this, REQ_HIDE, hide,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, "overlay")
                    : new Notification.Builder(this);
            Notification n = b
                    .setContentTitle("Hey " + assistantName() + " — floating orb ON")
                    .setContentText(hidden
                            ? "Orb chhupa hai. \"Hey " + assistantName()
                                    + "\" bolo, command legi."
                            : "Orb dabao aur bolo — kaam wahi hoga.")
                    .setSmallIcon(R.drawable.ic_launcher)
                    .setContentIntent(orbPi)
                    .addAction(new Notification.Action.Builder(
                            null, hidden ? "Unhide" : "Hide", hidePi).build())
                    .addAction(new Notification.Action.Builder(
                            null, "Stop", stopPi).build())
                    .setOngoing(true)
                    .build();
            if (Build.VERSION.SDK_INT >= 34) {
                int type = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
                if (mic) type |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
                try {
                    startForeground(NOTIF_ID, n, type);
                } catch (Throwable t) {
                    // Mic type roka gaya ho to specialUse se chalo.
                    startForeground(NOTIF_ID, n,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                }
            } else {
                startForeground(NOTIF_ID, n);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void removeBubble() {
        hideEdgeGlow();
        if (edgeGlow != null && wm != null) {
            try { wm.removeView(edgeGlow); } catch (Exception ignored) {}
        }
        edgeGlow = null;
        if (box != null && wm != null) {
            try { wm.removeView(box); } catch (Exception ignored) {}
        }
        box = null; orb = null; statusPill = null; lp = null;
    }

    @Override public void onConfigurationChanged(
            android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        try {
            if (!canOverlay()) {
                setOverlayPref(false);
                endSession(false);
                removeBubble();
                running = false;
                stopForeground(true);
                stopSelf();
                return;
            }
            if (box != null && wm != null && lp != null && !expanded) {
                clampToScreen();
                wm.updateViewLayout(box, lp);
            }
        } catch (Throwable ignored) {}
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        if (overlayPref() && canOverlay()) {
            try {
                Intent restart = new Intent(this, OverlayService.class);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(restart);
                else startService(restart);
            } catch (Throwable ignored) {}
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override public void onDestroy() {
        if (instance == this) instance = null;
        running = false;
        orbBusy = false;
        pendingWakeCmd = null;
        session++;
        try { ui.removeCallbacksAndMessages(null); } catch (Throwable ignored) {}
        listening = false;
        if (finishPoll != null) ui.removeCallbacks(finishPoll);
        destroyRecognizer();
        if (tts != null) {
            try { tts.stop(); tts.shutdown(); } catch (Throwable ignored) {}
            tts = null;
        }
        if (!keepPrefOnDestroy) setOverlayPref(false);
        removeBubble();
        try { stopForeground(true); } catch (Throwable ignored) {}
        // Orb band hua to wake sunna wapas (toggle ON ho tabhi).
        resumeWake();
        super.onDestroy();
    }
}
