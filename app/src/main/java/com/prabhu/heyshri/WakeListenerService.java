package com.prabhu.heyshri;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * Optional background wake-word listener.
 * Wake phrases: "Hey Siri", "Hey Shri", "Hey Max", "हे श्री", custom
 * naam (Latin ya Devanagari, dono script me match) + mishearings.
 * Foreground service with visible notification; loops the phone's
 * SpeechRecognizer (free, no model download). Honest note: battery
 * zyada lagegi — user kabhi bhi OFF kar sakta hai.
 * Ek hi saans me command bhi chalega: "Hey Siri, YouTube kholo".
 *
 * Khaas baatein:
 *  - Recognizer RecognizerFactory se explicit Google/bahari component
 *    par banta hai — apne hi ShriRecognitionService se recursion nahi.
 *  - PAUSE/STOP par recognizer TURANT cancel+destroy: main app
 *    foreground ho to wake mic bilkul band, warna main mic se takra
 *    kar ERROR_RECOGNIZER_BUSY aata hai aur voice command fail hota hai.
 *  - Partial results par bhi wake detect hota hai (final ka wait
 *    nahi), bas command adhoora na kate isliye partial sthir hone
 *    par 700ms me trigger.
 *  - SilentMic sirf beep ke pal bhar mute; listening bina mute ke.
 *  - Delayed stopSelf generation check ke saath: beech me naya start
 *    aa gaya ho to purana stop use nahi marega.
 */
public class WakeListenerService extends Service {
    public static volatile boolean running = false;
    /** Sachha status Settings ke liye: sun raha hai ya nahi, aakhri
     *  suna shabd aur aakhri error. Notification sirf service ka
     *  saboot hai, sunne ka nahi — isliye ye alag rakha hai. */
    public static volatile boolean listeningNow = false;
    /** Service zinda hai (FGS chal raha hai) — app foreground ho to
     *  mic pause rehta hai par service NAHI marti. Yahi v4.9 ka asal
     *  fix hai: pehle pause par stopSelf ho jata tha, phir background
     *  se mic FGS dobara start karna Android 12+ rok deta tha, isliye
     *  "Hey Siri" kabhi sunai hi nahi deta tha. */
    public static volatile boolean serviceAlive = false;
    public static volatile boolean paused = false;
    public static volatile String lastHeard = "";
    public static volatile String lastError = "";
    public static volatile long lastHeardAt = 0;

    private static final int NOTIF_ID = 77;
    private static final int NOTIF_OPEN_ID = 78;
    private static final int REQ_OPEN = 7701;
    private static final int REQ_STOP = 7702;
    private static final int REQ_FULLSCREEN = 7703;

    private SpeechRecognizer recognizer;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean restarting = false;
    private boolean stopping = false;
    private boolean listening = false;
    private int errorStreak = 0;
    /** Har start/stop par badhta hai; purane delayed kaam isse pehchane jate hain. */
    private int generation = 0;
    private int recognizerSeq = 0;
    private Runnable restartRunnable;
    private Runnable partialRunnable;
    private Runnable watchdogRunnable;
    private String pendingPartialCmd;
    private int busyStreak = 0;
    private volatile long lastCallbackAt = 0;
    /** Session kab shuru hua — turant NO_MATCH loop par backoff. */
    private volatile long sessionStartedAt = 0;
    private int noMatchStreak = 0;
    /** Language error par en-IN fallback ek baar. */
    private boolean langFallback = false;
    /** Har dusra session en-IN: "Hey Siri" English hai, Hindi
     *  recognizer use kabhi-kabhi pakadta hi nahi. Dono baari-baari. */
    private int sessionCount = 0;
    private volatile long pendingPartialAt = 0;
    private volatile long lastWakeOpenAt = 0;
    private volatile long lastOrbTryAt = 0;

    // Longest first, taaki command wala hissa sahi kate.
    // Sirf saaf wake phrase par jagegi — aam awaaz/baat par nahi.
    private static final String[] WAKE = {
        "hey siri", "hey shri", "hey shree", "hey max", "hello shri",
        "hello siri", "hello max", "hi shri", "hi siri",
        "हे श्री", "हे सिरी", "हे सीरी", "हे मैक्स", "ए सिरी", "हे शिरी",
        "हेसिरी", "heysiri",
        "हाय श्री", "हाय सिरी", "हैलो श्री", "हैलो सिरी", "हेलो श्री", "हेलो सिरी",
        "hai siri", "hey seeri", "aye siri", "o siri", "hey siree",
        "है सिरी", "ए सीरी", "ओ सिरी", "सुनो सिरी"
        ,
        // v6.8: Hindi model "Hey Max/Siri" ko aise bhi likhta hai —
        // pehle ye sunai dekar bhi wake nahi hota tha.
        "hai max", "hey macks", "hey meks", "aye max", "o max",
        "suno max", "suno siri", "ok siri", "okay siri", "ok max",
        "okay max", "hi max", "है मैक्स", "ए मैक्स", "हे मेक्स",
        "है मेक्स", "ओ मैक्स", "सुनो मैक्स", "हाय मैक्स",
        "हैलो मैक्स", "हेलो मैक्स", "हे सीरि", "है सीरी",
        "है श्री", "ए श्री", "है शिरी", "हे शिरी", "हाय शिरी",
        "hey shiri", "hai shri", "hey siri ji",
        // v7.50: "Hey Shri" ke aur roop
        "hey shree ji", "suno shri", "ok shri", "okay shri",
        "सुनो श्री", "ओ श्री", "हे श्री जी", "हाय श्री जी"
    };
    private String cachedName;
    private List<String> cachedPhrases;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
      try {
        String action = intent != null ? intent.getAction() : null;
        // FGS crash rok: startForegroundService se aaye hon to 5s ke
        // andar startForeground bulana hi padta hai — isliye sabse
        // pehle yahi, phir saare checks. Band hona ho to
        // stopForeground+stopSelf.
        boolean fg = goForeground();
        if ("STOP".equals(action)) {
            getSharedPreferences("shri", MODE_PRIVATE).edit()
                    .putBoolean("wake_listener", false).apply();
            final int gen = ++generation;
            stopping = true;
            running = false;
            paused = false;
            serviceAlive = false;
            listeningNow = false;
            releaseRecognizer();
            try { stopForeground(true); } catch (Throwable ignored) {}
            ui.postDelayed(() -> {
                if (gen == generation) stopSelf(startId);
            }, 700);
            return START_NOT_STICKY;
        }
        if ("PAUSE".equals(action)
                && !getSharedPreferences("shri", MODE_PRIVATE)
                        .getBoolean("wake_listener", true)) {
            // STOP ke baad queued PAUSE band listener ko zinda FGS
            // bankar wapas na khada kar de.
            generation++;
            running = false;
            paused = false;
            serviceAlive = false;
            listeningNow = false;
            releaseRecognizer();
            try { stopForeground(true); } catch (Throwable ignored) {}
            stopSelf();
            return START_NOT_STICKY;
        }
        if ("PAUSE".equals(action)) {
            // v4.9: PAUSE par service ZINDA rakho (FGS notification
            // rahegi), sirf mic chhodo. App background jaane par
            // RESUME isi zinda service ko milega — background se
            // naya mic FGS start karne ki Android rok lagegi hi nahi.
            generation++;
            paused = true;
            stopping = false;
            running = true;
            serviceAlive = fg;
            listeningNow = false;
            releaseRecognizer();
            return START_STICKY;
        }

        boolean prefOn = getSharedPreferences("shri", MODE_PRIVATE)
                .getBoolean("wake_listener", true);
        boolean notifyFail = intent != null
                && (intent.getBooleanExtra("from_boot", false)
                    || intent.getBooleanExtra("notify_on_fail", false));
        // Normal start me toggle pref check: STOP ke baad queued
        // purana start listener wapas na chalaye. Sticky restart
        // (intent null) par bhi yahi.
        if (!prefOn) {
            running = false;
            paused = false;
            serviceAlive = false;
            listeningNow = false;
            releaseRecognizer();
            try { stopForeground(true); } catch (Throwable ignored) {}
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!fg) {
            // Background/boot se mic FGS Android rok sakta hai.
            // Crash nahi — band karo aur user ko batao.
            running = false;
            paused = false;
            serviceAlive = false;
            listeningNow = false;
            stopping = true;
            releaseRecognizer();
            lastError = "Wake chalu nahi hua — app kholo to chalu hoga";
            saveStatus();
            BootReceiver.notifyOpenApp(this);
            try { stopSelf(); } catch (Throwable ignored) {}
            return START_NOT_STICKY;
        }
        // Mic permission bina microphone FGS Android 14+ par
        // SecurityException deta hai.
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            running = false;
            paused = false;
            serviceAlive = false;
            listeningNow = false;
            lastError = "Mic permission nahi hai — wake band hai";
            saveStatus();
            releaseRecognizer();
            try { stopForeground(true); } catch (Throwable ignored) {}
            if (notifyFail) BootReceiver.notifyOpenApp(this);
            stopSelf();
            return START_NOT_STICKY;
        }
        // MainActivity foreground ho to wake mic khud pause — mic
        // takraav race yahin khatam (PAUSE miss ho jaye tab bhi).
        // App background jaate hi onPause dobara start bhejega.
        serviceAlive = true;
        // v6.8: app khula ho tab bhi wake sunegi. Pehle yahan pause
        // ho jata tha — app ke saamne "Hey Siri/Max" bolne par on
        // hi nahi hoti thi. Asal mic chale tab Main khud PAUSE
        // bhejta hai.
        try { SilentMic.restoreIfNeeded(this); } catch (Throwable ignored) {}
        if (listening && running && !paused && !stopping) {
            // Duplicate RESUME: pehle se sun raha hai. Generation
            // badhaya to purana listener orphan ho jata tha aur
            // wake behra pad jata tha.
            return START_STICKY;
        }
        generation++;
        paused = false;
        stopping = false;
        running = true;
        ui.post(this::listenOnce);
        return START_STICKY;
      } catch (Throwable t) {
        running = false;
        paused = false;
        serviceAlive = false;
        listeningNow = false;
        releaseRecognizer(); // mic leak/takraav nahi
        try { stopForeground(true); } catch (Throwable ignored) {}
        try { stopSelf(); } catch (Throwable ignored) {}
        return START_NOT_STICKY;
      }
    }

    /** Foreground notification lagao. false = Android ne roka. */
    private boolean goForeground() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, buildNotification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            } else {
                startForeground(NOTIF_ID, buildNotification());
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** App foreground aa gaya — mic pause, service zinda (v4.9). */
    private void pauseSelf() {
        paused = true;
        running = true;
        listeningNow = false;
        stopping = false;
        generation++;
        releaseRecognizer();
    }

    /** Recognizer abhi ke abhi chhodo (PAUSE/STOP/wake par). */
    private void releaseRecognizer() {
        recognizerSeq++; // purane Google callback ab kuch nahi karenge
        VoskMic.cancelWake();
        listening = false;
        listeningNow = false;
        restarting = false;
        cancelPartial();
        if (watchdogRunnable != null) {
            ui.removeCallbacks(watchdogRunnable);
            watchdogRunnable = null;
        }
        if (restartRunnable != null) {
            ui.removeCallbacks(restartRunnable);
            restartRunnable = null;
        }
        if (recognizer != null) {
            SilentMic.mute(this); // cancel-beep ke pal bhar
            try { recognizer.cancel(); } catch (Throwable ignored) {}
            try { recognizer.destroy(); } catch (Throwable ignored) {}
            recognizer = null;
            SilentMic.unmuteDelayed(this, 600);
        }
    }

    private Notification buildNotification() {
        NotificationManager nm = (NotificationManager)
                getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null
                && nm.getNotificationChannel("wake") == null) {
            nm.createNotificationChannel(new NotificationChannel(
                    "wake", "Hey Shri Listener",
                    NotificationManager.IMPORTANCE_LOW));
        }
        Intent open = new Intent(this, MainActivity.class)
                .setAction("com.prabhu.heyshri.action.WAKE_OPEN")
                .putExtra("listen", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        InternalToken.stamp(this, open);
        PendingIntent openPi = PendingIntent.getActivity(this, REQ_OPEN, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stop = new Intent(this, WakeListenerService.class)
                .setAction("STOP");
        PendingIntent stopPi = PendingIntent.getService(this, REQ_STOP, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, "wake")
                : new Notification.Builder(this);
        String anm = getSharedPreferences("shri", MODE_PRIVATE)
                .getString("assistant_name", "Siri");
        String name = (anm == null || anm.trim().isEmpty()) ? "Siri" : anm.trim();
        return b.setContentTitle("Hey " + name + " sun rahi hai")
                .setContentText("Hey + koi bhi naam bolo, turant sunegi.")
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentIntent(openPi)
                .addAction(new Notification.Action.Builder(
                        null, "Stop", stopPi).build())
                .setOngoing(true)
                .build();
    }

    private void listenOnce() {
      try { listenOnceInner(); }
      catch (Throwable t) {
          listening = false;
          listeningNow = false;
          destroyRecognizer();
          scheduleRestart(3000);
      }
    }

    private void destroyRecognizer() { destroyRecognizer(false); }

    /** rotate=true sirf tab jab component hi kharab lage. Language/
     *  network/busy error par rotate karne se Google chhod kar kamzor
     *  recognizer par atak jate the (MainActivity ka mic bhi wahi
     *  global rotation use karta hai). */
    private void destroyRecognizer(boolean rotate) {
        if (recognizer != null) {
            try { recognizer.destroy(); } catch (Throwable ignored) {}
            recognizer = null;
        }
        if (rotate) RecognizerFactory.rotate();
    }

    /** Vosk se lagatar sunna: partial me wake dikhte hi taiyaar,
     *  command adhoora na kate isliye sthir hone par trigger —
     *  Google wale raaste jaisa hi vyavhaar. */
    private void startVoskWake() {
        listening = true;
        listeningNow = true;
        sessionStartedAt = System.currentTimeMillis();
        lastCallbackAt = sessionStartedAt;
        lastError = "";
        saveStatus();
        final int gen = generation;
        VoskMic.startWake(this, new VoskMic.WakeListener() {
            public void onHeard(String text, boolean isFinal) {
                if (gen != generation || !running || stopping || paused) return;
                lastCallbackAt = System.currentTimeMillis();
                listeningNow = true;
                errorStreak = 0;
                if (OverlayService.orbBusy) { pauseSelf(); return; }
                lastHeard = text;
                lastHeardAt = System.currentTimeMillis();
                String cmd = wakeCommand(text);
                if (cmd == null) {
                    if (isFinal) cancelPartial();
                    return;
                }
                pendingPartialCmd = cmd;
                pendingPartialAt = System.currentTimeMillis();
                if (partialRunnable != null) ui.removeCallbacks(partialRunnable);
                if (isFinal) {
                    cancelPartial();
                    wakeUp(cmd);
                    return;
                }
                partialRunnable = () -> {
                    partialRunnable = null;
                    String c = pendingPartialCmd;
                    pendingPartialCmd = null;
                    if (c != null && gen == generation && running && !stopping)
                        wakeUp(c);
                };
                ui.postDelayed(partialRunnable, cmd.isEmpty() ? 180
                        : CommandParser.partialDeliverDelayMs(cmd));
            }
            public void onError(String why) {
                if (gen != generation) return;
                listening = false;
                listeningNow = false;
                // Baar-baar fail ho to backoff badhao — 2 second ka
                // loop battery khata tha, wake phir bhi dead rehta.
                errorStreak++;
                lastError = "Mic dobara chalu kar rahi hoon";
                saveStatus();
                scheduleRestart(Math.min(30000,
                        2000L * (1L << Math.min(4, errorStreak - 1))));
            }
        });
        armWatchdog();
    }

    private void listenOnceInner() {
        if (!running || stopping || paused) return;
        // App khula hai par mic khaali hai to wake sunegi (v6.8).
        MainActivity mm = MainActivity.instance;
        if (MainActivity.foreground && mm != null && mm.micBusy()) {
            pauseSelf(); return;
        }
        // Orb session chal raha ho to wake mic takrayega nahi;
        // orb shrink par RESUME bhejega.
        if (OverlayService.orbBusy) { pauseSelf(); return; }
        if (listening) return; // pehle se sun raha hai, dobara start nahi
        // Wake hamesha Vosk offline Hindi se (v5.8) — background me
        // Google nahi chalta, "हे सिरी" bina net sunega. Wake ke baad
        // command Best route (Google pehle) se sunega. Model download
        // ho raha ho tab tak neeche Google wala raasta chalega.
        if (VoskMic.modelReady(this)) {
            startVoskWake();
            return;
        }
        if (!VoskMic.isDownloading()) {
            lastError = "Hindi voice download ho raha hai — tab tak Google se sun rahi hoon";
            saveStatus();
            VoskMic.ensureModel(this, null, () -> {
                // Model taiyaar: Google band karke Vosk par aa jao.
                // v7.50: app saamne ho tab bhi — pehle yahin ruk
                // jata tha, robot soya rehta tha.
                MainActivity mm2 = MainActivity.instance;
                if (running && !stopping && !paused
                        && !OverlayService.orbBusy
                        && !(MainActivity.foreground && mm2 != null
                                && mm2.micBusy())) {
                    releaseRecognizer();
                    generation++;
                    ui.post(this::listenOnce);
                }
            }, why -> {
                // Chup nahi: wajah status me, 1 minute me phir try.
                lastError = "Hindi voice download nahi hua: "
                        + why + " — phir try kar rahi hoon";
                saveStatus();
                ui.postDelayed(() -> {
                    if (running && !stopping && !paused
                            && !VoskMic.modelReady(this))
                        listenOnce();
                }, 60000);
            });
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            running = false;
            listeningNow = false;
            lastError = "Mic permission nahi hai — wake band hai";
            saveStatus();
            releaseRecognizer();
            try { stopForeground(true); } catch (Throwable ignored) {}
            stopSelf();
            return;
        }
        if (recognizer == null) {
            // Explicit bahari (Google) component — apne service se
            // recursion kabhi nahi.
            recognizer = RecognizerFactory.create(this);
            if (recognizer == null) {
                lastError = "Phone me speech recognizer nahi mila";
                saveStatus();
                scheduleRestart(8000);
                return;
            }
            final int mySeq = ++recognizerSeq;
            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) {
                    if (mySeq != recognizerSeq) return;
                    lastCallbackAt = System.currentTimeMillis();
                    listeningNow = true;
                    RecognizerFactory.resetRotation(); // ye component chala
                    // Listening shuru: beep ka pal khatam, awaaz wapas.
                    // Poori listening mute NAHI rehti.
                    SilentMic.unmuteDelayed(WakeListenerService.this, 500);
                }
                public void onBeginningOfSpeech() {
                    if (mySeq != recognizerSeq) return;
                    lastCallbackAt = System.currentTimeMillis();
                }
                public void onRmsChanged(float rms) {
                    if (mySeq != recognizerSeq) return;
                    lastCallbackAt = System.currentTimeMillis();
                }
                public void onBufferReceived(byte[] b) {
                    if (mySeq != recognizerSeq) return;
                    lastCallbackAt = System.currentTimeMillis();
                }
                public void onEndOfSpeech() {
                    if (mySeq != recognizerSeq) return;
                    lastCallbackAt = System.currentTimeMillis();
                    SilentMic.mute(WakeListenerService.this);
                    SilentMic.unmuteDelayed(WakeListenerService.this, 700);
                }
                public void onError(int e) {
                    if (mySeq != recognizerSeq) return;
                    listening = false;
                    listeningNow = false;
                    lastCallbackAt = System.currentTimeMillis();
                    if (!running || stopping || paused) { cancelPartial(); return; }
                    // v7.50: app saamne ho to bhi wake zinda —
                    // mic khaali ho to Vosk/restart, pause sirf
                    // asal mic chale tab.
                    if (MainActivity.foreground) {
                        MainActivity mm3 = MainActivity.instance;
                        if (mm3 != null && mm3.micBusy()) {
                            pauseSelf(); return;
                        }
                        if (VoskMic.modelReady(
                                WakeListenerService.this)) {
                            generation++;
                            ui.post(WakeListenerService.this
                                    ::listenOnce);
                            return;
                        }
                    }
                    // Partial me wake sun liya tha to error par use
                    // phenko mat — wahi asal "Hey Siri" tha. Lekin
                    // command adhoora ho sakta hai: sthir samay poora
                    // hone tak partial timer ko hi chalane do.
                    if (pendingPartialCmd != null) {
                        if (partialRunnable != null
                                && !pendingPartialCmd.isEmpty()) {
                            return; // timer wakeUp karega
                        }
                        String cmd = pendingPartialCmd;
                        cancelPartial();
                        wakeUp(cmd);
                        return;
                    }
                    cancelPartial();
                    long sessionMs = System.currentTimeMillis()
                            - sessionStartedAt;
                    long delay;
                    if (e == SpeechRecognizer.ERROR_NO_MATCH
                            || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        busyStreak = 0;
                        if (sessionMs < 1500) {
                            // Turant NO_MATCH loop: backoff, warna
                            // recognizer beep/CPU ki baarish karega.
                            noMatchStreak++;
                            delay = Math.min(5000L,
                                    350L << Math.min(noMatchStreak, 4));
                        } else {
                            noMatchStreak = 0;
                            errorStreak = 0;
                            delay = 400;
                        }
                    } else if (e == 12 || e == 13) {
                        // ERROR_LANGUAGE_NOT_SUPPORTED / _UNAVAILABLE:
                        // hi-IN na mile to en-IN fallback ek baar.
                        if (!langFallback) {
                            langFallback = true;
                            lastError = "Hindi recognizer nahi mila, "
                                    + "English se sun rahi hoon";
                            saveStatus();
                            destroyRecognizer();
                            delay = 600;
                        } else {
                            langFallback = false; // agli baar hi-IN phir
                            errorStreak++;
                            lastError = "Speech language nahi mil rahi";
                            saveStatus();
                            destroyRecognizer();
                            delay = 15000;
                        }
                    } else if (e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                        busyStreak++;
                        lastError = "Mic busy hai, dobara try kar rahi hoon";
                        saveStatus();
                        if (busyStreak >= 3) {
                            destroyRecognizer();
                            busyStreak = 0;
                        }
                        delay = 1500;
                    } else if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        running = false;
                        stopping = true;
                        lastError = "Mic permission nahi hai — wake band hai";
                        saveStatus();
                        releaseRecognizer();
                        try { stopForeground(true); } catch (Throwable ignored) {}
                        stopSelf();
                        return;
                    } else if (e == SpeechRecognizer.ERROR_NETWORK
                            || e == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                            || e == SpeechRecognizer.ERROR_SERVER) {
                        errorStreak++;
                        lastError = "Internet se sunna nahi ho raha";
                        saveStatus();
                        if (errorStreak >= 3) {
                            destroyRecognizer();
                            errorStreak = 0;
                        }
                        delay = Math.min(8000, 3000L * Math.max(1, errorStreak));
                    } else {
                        errorStreak++;
                        delay = Math.min(15000, 2000L * errorStreak);
                        // CLIENT/AUDIO type error: purana recognizer
                        // mar chuka ho sakta hai — naya banao, component
                        // bhi badlo.
                        destroyRecognizer(true);
                    }
                    scheduleRestart(delay);
                }
                public void onResults(Bundle r) {
                    if (mySeq != recognizerSeq) return;
                    listening = false;
                    listeningNow = false;
                    lastCallbackAt = System.currentTimeMillis();
                    errorStreak = 0; busyStreak = 0; noMatchStreak = 0;
                    langFallback = false; // safal session ke baad hi-IN phir try
                    if (!running || stopping || paused) { cancelPartial(); return; }
                    ArrayList<String> m = r != null ? r.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (m != null && !m.isEmpty()) {
                        lastHeard = m.get(0);
                        lastHeardAt = System.currentTimeMillis();
                        lastError = "";
                        saveStatus();
                    }
                    if (m != null) for (String s : m) {
                        String cmd = wakeCommand(s);
                        if (cmd != null) { cancelPartial(); wakeUp(cmd); return; }
                    }
                    // Final alag suna lekin partial me wake tha — use rakho.
                    if (pendingPartialCmd != null) {
                        String cmd = pendingPartialCmd;
                        cancelPartial();
                        wakeUp(cmd);
                        return;
                    }
                    cancelPartial();
                    scheduleRestart(400);
                }
                public void onPartialResults(Bundle r) {
                    if (mySeq != recognizerSeq) return;
                    lastCallbackAt = System.currentTimeMillis();
                    // Final ka wait nahi: partial me wake phrase dikhte
                    // hi taiyaar ho jao. Command adhoora na kate, isliye
                    // partial badalna band hone ke 700ms baad trigger;
                    // har naya partial timer reset karta hai.
                    if (!running || stopping || paused) return;
                    ArrayList<String> m = r != null ? r.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    String found = null;
                    if (m != null) for (String s : m) {
                        String cmd = wakeCommand(s);
                        if (cmd != null) { found = cmd; break; }
                    }
                    if (m != null && !m.isEmpty()) {
                        // Wake test/status ke liye aakhri suna hamesha.
                        lastHeard = m.get(0);
                        lastHeardAt = System.currentTimeMillis();
                    }
                    if (found == null) {
                        cancelPartial();
                        return;
                    }
                    if (m != null && !m.isEmpty()) {
                        lastHeard = m.get(0);
                        lastHeardAt = System.currentTimeMillis();
                    }
                    pendingPartialCmd = found;
                    pendingPartialAt = System.currentTimeMillis();
                    if (partialRunnable != null) {
                        ui.removeCallbacks(partialRunnable);
                    }
                    final int gen = generation;
                    partialRunnable = () -> {
                        partialRunnable = null;
                        String cmd = pendingPartialCmd;
                        pendingPartialCmd = null;
                        if (cmd != null && gen == generation
                                && running && !stopping) {
                            wakeUp(cmd);
                        }
                    };
                    // Sirf naam bola ho to jaldi, command ho to zyada
                    // ruko taaki adhoora command execute na ho.
                    ui.postDelayed(partialRunnable, found.isEmpty() ? 180
                            : CommandParser.partialDeliverDelayMs(found));
                }
                public void onEvent(int t, Bundle p) {
                    if (mySeq != recognizerSeq) return;
                    lastCallbackAt = System.currentTimeMillis();
                }
            });
        }
        sessionCount++;
        boolean englishTurn = langFallback || (sessionCount % 2 == 0);
        Intent i = RecognizerFactory.recognizeIntent(
                englishTurn ? "en-IN" : "hi-IN");
        // hi-IN / en-IN baari-baari, partial ON.
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                3000L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                2500L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L);
        SilentMic.mute(this); // start-beep ke pal bhar hi mute
        listening = true;
        sessionStartedAt = System.currentTimeMillis();
        lastCallbackAt = sessionStartedAt;
        try {
            recognizer.startListening(i);
            armWatchdog();
        } catch (Throwable e) {
            // Throw par recognizer destroy/recreate + watchdog jaisa
            // pakka restart — wedged recognizer par atke nahi.
            listening = false;
            listeningNow = false;
            lastError = "Mic start nahi hua, dobara try kar rahi hoon";
            saveStatus();
            destroyRecognizer();
            scheduleRestart(1500);
        }
    }

    /** Watchdog: recognizer callback hi na de to wo mar chuka hai —
     *  naya recognizer bana kar phir suno. Bina iske notification ON
     *  rehti thi aur mic hamesha ke liye behra ho jata tha. */
    private void armWatchdog() {
        if (watchdogRunnable != null) ui.removeCallbacks(watchdogRunnable);
        final int gen = generation;
        watchdogRunnable = () -> {
            watchdogRunnable = null;
            if (gen != generation || !running || stopping || !listening) return;
            if (System.currentTimeMillis() - lastCallbackAt < 10000) {
                armWatchdog();
                return;
            }
            // Vosk session chuppi me callback nahi deta — ye hang
            // nahi hai. Zinda session ko mat maro, phir dekho.
            if (recognizer == null && VoskMic.isListening()) {
                lastCallbackAt = System.currentTimeMillis();
                armWatchdog();
                return;
            }
            listening = false;
            listeningNow = false;
            cancelPartial();
            lastError = "Mic atak gaya tha, dobara chalu kiya";
            saveStatus();
            VoskMic.cancelWake();
            if (recognizer != null) {
                try { recognizer.cancel(); } catch (Throwable ignored) {}
            }
            destroyRecognizer();
            scheduleRestart(500);
        };
        ui.postDelayed(watchdogRunnable, 10000);
    }

    private void saveStatus() {
        try {
            getSharedPreferences("shri", MODE_PRIVATE).edit()
                    .putString("wake_last_heard", lastHeard)
                    .putString("wake_last_error", lastError)
                    .putLong("wake_last_heard_at", lastHeardAt)
                    .apply();
        } catch (Throwable ignored) {}
    }

    private void cancelPartial() {
        if (partialRunnable != null) {
            ui.removeCallbacks(partialRunnable);
            partialRunnable = null;
        }
        pendingPartialCmd = null;
    }

    // ---------- Wake phrase matching (Latin + Devanagari) ----------

    /**
     * Wake phrase mile to uske baad wala command return karo ("" = sirf
     * wake). Na mile to null. "Hey Siri YouTube kholo" -> "YouTube kholo",
     * "हे सिरी यूट्यूब खोलो" -> "यूट्यूब खोलो" (asal shabdon me).
     */
    /** Test ke liye: sirf built-in wake phrases se match. */
    static String wakeCommandBuiltin(String s) {
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        for (String x : WAKE) set.add(normalize(x));
        java.util.List<String> list = new java.util.ArrayList<>(set);
        list.sort((x, y) -> y.length() - x.length());
        return extractWakeCommand(s, list);
    }

    String wakeCommand(String s) {
        return extractWakeCommand(s, wakePhrases());
    }

    static String extractWakeCommand(String s, java.util.List<String> phrases) {
        if (s == null) return null;
        String x = normalize(s);
        if (x.isEmpty()) return null;
        for (String w : phrases) {
            int idx = x.indexOf(w);
            if (idx < 0) continue;
            // "okay hey siri" jaisa chhota filler pehle ho to bhi jago,
            // lekin lambi baat ke beech ka naam wake nahi hai.
            if (idx > 0 && x.substring(0, idx).trim().split("\\s+").length > 2)
                continue;
            int end = idx + w.length();
            // Shabd ki seema: pehle/baad me space ya kinara ho, taaki
            // "hey sirish" jaisi baat par na jage.
            if (idx > 0 && x.charAt(idx - 1) != ' ') continue;
            if (end < x.length() && x.charAt(end) != ' ') continue;
            // Command asal shabdon se kato. Shabd gin-ti normalize
            // wali hai, lekin asal text me hyphen bhi shabd todta
            // hai: "Hey-Siri YouTube kholo" me YouTube na khoye,
            // isliye asal text ke shabd-span gin kar kato.
            int words = x.substring(0, end).trim().split("\\s+").length;
            String cmd = afterWords(s.trim(), words);
            cmd = cmd.replaceAll("^[.,!?।\\-]+\\s*", "").trim();
            // Filler hatao: "Hey Siri please" / "Hey Siri sun" par
            // sirf listen khule, filler command bankar execute na ho.
            cmd = stripFillers(cmd);
            return cmd;
        }
        return genericHeyCommand(s, x);
    }

    /** v7.33: sirf "Hey" sunte hi on — naam koi bhi ho.
     *  "Hey Shriya YouTube kholo" -> "YouTube kholo",
     *  "Hey Max" / "हे श्रिया" -> "" (sirf wake, phir sunegi),
     *  "Hey YouTube kholo" me YouTube naam nahi, command hai. */
    private static String genericHeyCommand(String orig, String x) {
        String[] t = x.split("\\s+");
        int at = -1;
        for (int i = 0; i < t.length && i <= 2; i++) {
            if (isHeyTrigger(t[i])) { at = i; break; }
            if (!t[i].matches("ok|okay|are|arre|अरे|boss|बॉस|please|plz"))
                break;
        }
        if (at < 0) return null;
        // Jude hue roop: "heymax", "heyshriya" (heyday jaisa aam
        // shabd nahi — peeche command ho tabhi).
        if (t[at].startsWith("hey") && t[at].length() > 3
                && !isHeyTrigger(t[at])) {
            if (at + 1 >= t.length) return "";
            return stripFillers(afterWords(orig.trim(), at + 1)
                    .replaceAll("^[.,!?।\\-]+\\s*", "").trim());
        }
        if (at + 1 >= t.length) return "";
        int first = at + 1;
        int skip;
        if (isWakeCommandStart(t[first])) {
            skip = first; // Hey + seedha command
        } else if (first + 1 < t.length
                && isWakePossessive(t[first + 1])) {
            // "Hey Modi ki reel like karo": Modi kaam ka naam hai,
            // assistant ka naam nahi — command yahin se hai.
            skip = first;
        } else if (first + 2 == t.length
                && !t[first].matches("siri|shri|shree|max|seeri|shiri")
                && !isWakeCommandStart(t[first + 1])
                && !isWakePossessive(t[first + 1])) {
            skip = first + 2; // sirf do-shabd naam: Hey Priya Sharma
        } else if (first + 2 < t.length
                && !t[first].matches("siri|shri|shree|max|seeri|shiri")
                && !isWakeCommandStart(t[first + 1])
                && !isWakePossessive(t[first + 1])
                && !isWakePossessive(t[first + 2])
                && isWakeCommandStart(t[first + 2])) {
            skip = first + 2; // do-shabd naam, koi bhi: Hey Baby Doll ...
        } else {
            skip = first + 1; // ek-shabd naam, koi bhi
        }
        // Hindi model "हे" ko aksar "है" likhta hai, par "है" aam
        // shabd bhi hai: "है कोई घर पर" par wake nahi. Naam ke
        // baad asal command ho, ya sirf naam ho, tabhi jago.
        String origTrigger = wordAt(orig.trim(), at);
        if ("है".equals(origTrigger) || "hai".equals(origTrigger)) {
            String nm = t[first];
            if (nm.matches("कोइ|कोई|कुछ|ये|वो|वह|यह|घर|काम|बात|समय|"
                    + "koi|kuch|ye|wo|ghar|kaam|baat|samay")) return null;
            if (skip < t.length && !isWakeCommandStart(t[skip])
                    && !(skip + 1 < t.length
                        && isWakePossessive(t[skip + 1])))
                return null;
        }
        if (skip >= t.length) return "";
        String cmd = afterWords(orig.trim(), skip)
                .replaceAll("^[.,!?।\\-]+\\s*", "").trim();
        return stripFillers(cmd);
    }

    private static String wordAt(String orig, int index) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("[\\p{L}\\p{M}\\p{N}]+").matcher(orig);
        int i = 0;
        while (m.find()) {
            if (i++ == index) return m.group();
        }
        return "";
    }

    private static boolean isHeyTrigger(String t) {
        return t.equals("hey") || t.equals("heyy") || t.equals("hay")
                || t.equals("hai") || t.equals("he")
                || t.equals("hello") || t.equals("hi")
                || t.equals("हे") || t.equals("हाय") || t.equals("ए")
                || t.equals("हेलो") || t.equals("हैलो")
                || (t.startsWith("hey") && t.length() > 4);
    }

    private static boolean isWakeSurname(String t) {
        return t.matches("sharma|yadav|kumar|singh|devi|verma|gupta|"
                + "patel|khan|ali|rani|lal|prasad|chandra|mishra|"
                + "tiwari|pandey|dubey|shukla|chaudhary|choudhary|"
                + "rajput|thakur|das|roy|sen|pal|maurya|soni|"
                + "शर्मा|यादव|कुमार|सिंह|देवी|वर्मा|गुप्ता|पटेल|खान|"
                + "अली|रानी|लाल|प्रसाद|चंद्र|मिश्रा|तिवारी|पांडे|"
                + "दुबे|शुक्ला|चौधरी|राजपूत|ठाकुर|दास|राय|पाल|मौर्य|"
                + "सोनि|सोनी");
    }

    private static boolean isWakePossessive(String t) {
        return t.equals("ki") || t.equals("ka") || t.equals("ke")
                || t.equals("ko") || t.equals("par") || t.equals("pe")
                || t.equals("mein") || t.equals("me")
                || t.equals("कि") || t.equals("का") || t.equals("के")
                || t.equals("को") || t.equals("पर") || t.equals("में");
    }

    /** Hey ke baad ye shabd aaye to ye command ki shuruaat hai,
     *  assistant ka naam nahi. */
    private static boolean isWakeCommandStart(String t) {
        return t.matches("youtube|facebook|instagram|whatsapp|telegram|"
                + "chrome|camera|gallery|settings|phone|maps|gmail|play|"
                + "spotify|torch|alarm|timer|volume|brightness|wifi|"
                + "bluetooth|gana|song|music|video|reel|reels|post|story|"
                + "shorts|profile|call|message|sms|search|google|mausam|"
                + "weather|time|samay|battery|joke|shayari|screenshot|"
                + "notification|screen|home|back|scroll|lock|photo|mera|"
                + "meri|kya|kaun|kab|kahan|kaise|kyun|kitna|kitni|kitne|"
                + "open|kholo|khol|chalao|band|follow|unfollow|like|"
                + "comment|share|save|subscribe|unsubscribe|batao|dikhao|"
                + "sunao|lagao|bhejo|padho|likho|tap|click|dabao|aaj|kal|"
                + "subah|shaam|namaste|hello|hi|"
                + "यूट्यूब|फेसबुक|इंस्टाग्राम|व्हाट्सएप|टेलीग्राम|क्रोम|"
                + "कैमरा|गैलरी|सेटिंग|फोन|टॉर्च|अलार्म|टाइमर|गाना|"
                + "वीडियो|रील|रील्स|पोस्ट|स्टोरी|प्रोफाइल|कॉल|मैसेज|"
                + "सर्च|मौसम|समय|बैटरी|जोक|शायरी|स्क्रीनशॉट|"
                + "नोटिफिकेशन|स्क्रीन|खोलो|खोल|चलाओ|बंद|फॉलो|"
                + "अनफॉलो|लाइक|कमेंट|शेयर|सेव|सब्सक्राइब|बताओ|"
                + "दिखाओ|सुनाओ|लगाओ|भेजो|पढ़ो|लिखो|क्या|कौन|कब|"
                + "कहाँ|कैसे|क्यों|कितना|कितनी|कितने|मेरा|मेरी|आज|कल|"
                + "युट्युब|फेसबुक|इंस्टाग्राम|व्हाट्सएप|टेलिग्राम|क्रोम|"
                + "कैमरा|गैलरी|सेटिंग|फोन|टॉर्च|अलार्म|टाइमर|गाना|"
                + "विडियो|रिल|रिल्स|पोस्ट|स्टोरी|प्रोफाइल|कॉल|मैसेज|"
                + "सर्च|मोसम|समय|बैटरी|जोक|शायरी|स्क्रिनशॉट|"
                + "नोटिफिकेशन|स्क्रिन|खोलो|खोल|चलाओ|बंद|फॉलो|"
                + "अनफॉलो|लाइक|कमेंट|शेयर|सेव|सब्सक्राइब|बताओ|"
                + "दिखाओ|सुनाओ|लगाओ|भेजो|पढ़ो|लिखो|क्या|कोन|कब|"
                + "कहाँ|केसे|क्यों|कितना|कितनि|कितने|मेरा|मेरि|आज|कल");
    }

    /** Asal text me pehle `words` shabd (hyphen/viram se toote hue
     *  bhi) chhod kar baaki hissa. */
    private static String afterWords(String orig, int words) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("[\\p{L}\\p{M}\\p{N}]+").matcher(orig);
        int count = 0;
        while (m.find()) {
            count++;
            if (count == words) return orig.substring(m.end()).trim();
        }
        return "";
    }

    private static final java.util.Set<String> FILLERS =
            new java.util.HashSet<>(Arrays.asList(
                    "ji", "please", "plz", "sun", "suno", "suniye",
                    "listen", "जी", "सुनो", "सुनिए", "प्लीज"));

    /** Aage ke filler shabd hatao; sirf filler bacha ho to "". */
    private static String stripFillers(String cmd) {
        String c = cmd == null ? "" : cmd.trim();
        while (!c.isEmpty()) {
            String first = normalize(c).split("\\s+")[0];
            boolean alone = !c.contains(" ") && !c.contains("-");
            if (FILLERS.contains(first)
                    || (alone && (first.equals("boss")
                            || first.equals("बॉस")))) {
                String rest = afterWords(c, 1)
                        .replaceAll("^[.,!?।\\-]+\\s*", "").trim();
                if (rest.equals(c)) break;
                c = rest;
            } else {
                break;
            }
        }
        return c;
    }

    /** Normalized wake phrases, custom naam dono script me. Cached. */
    private List<String> wakePhrases() {
        String name = null;
        try {
            name = getSharedPreferences("shri", MODE_PRIVATE)
                    .getString("assistant_name", "Siri");
        } catch (Throwable ignored) {}
        if (name == null) name = "Siri";
        name = name.trim();
        if (cachedPhrases != null && name.equals(cachedName)) {
            return cachedPhrases;
        }
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String w : WAKE) set.add(normalize(w));
        if (!name.isEmpty()) {
            String latin, dev;
            if (containsDevanagari(name)) {
                dev = name;
                latin = devToLatin(name);
            } else {
                latin = name.toLowerCase(Locale.US);
                dev = latinToDevanagari(latin);
            }
            if (!latin.isEmpty()) {
                set.add(normalize("hey " + latin));
                set.add(normalize("hello " + latin));
                set.add(normalize("hi " + latin));
                // Devanagari naam se bana Latin "raajoo" ho sakta hai,
                // recognizer "raju" bhi likh sakta hai — dono rakho.
                String collapsed = latin.replace("aa", "a")
                        .replace("ee", "i").replace("oo", "u");
                if (!collapsed.equals(latin)) {
                    set.add(normalize("hey " + collapsed));
                    set.add(normalize("hello " + collapsed));
                    set.add(normalize("hi " + collapsed));
                }
            }
            if (!dev.isEmpty()) {
                set.add(normalize("हे " + dev));
                set.add(normalize("हैलो " + dev));
                set.add(normalize("हाय " + dev));
            }
            // Latin naam ka Devanagari roop: "Raju" ka 'a' recognizer
            // राजू (lamba aa) sun sakta hai — dono variant rakho.
            if (!containsDevanagari(name)) {
                String devLong = latinToDevanagari(
                        name.toLowerCase(Locale.US), true);
                if (!devLong.isEmpty() && !devLong.equals(dev)) {
                    set.add(normalize("हे " + devLong));
                    set.add(normalize("हैलो " + devLong));
                    set.add(normalize("हाय " + devLong));
                }
            }
        }
        List<String> list = new ArrayList<>(set);
        // Lambe phrase pehle, taaki command sahi kate.
        list.sort((a, b) -> b.length() - a.length());
        cachedName = name;
        cachedPhrases = list;
        return list;
    }

    /**
     * Match ke liye normalize: NFC, lowercase, viram-chinh hatao,
     * Devanagari lambai ke farak mitayo (सिरी=सीरी, राजू=राजु,
     * हैलो=हेलो, ँ=ं, nukta/ZWJ hatao). Dono taraf yahi lagta hai.
     */
    static String normalize(String s) {
        if (s == null) return "";
        String x = Normalizer.normalize(s, Normalizer.Form.NFC)
                .toLowerCase(Locale.US);
        x = x.replace('ँ', 'ं')
             .replace("\u093C", "")
             .replace("\u200C", "")
             .replace("\u200D", "")
             .replace('ी', 'ि').replace('ू', 'ु')
             .replace('ै', 'े').replace('ौ', 'ो')
             .replace('ई', 'इ').replace('ऊ', 'उ')
             .replace('ऐ', 'ए').replace('औ', 'ओ');
        x = x.replaceAll("[^\\p{L}\\p{M}\\p{N}\\s]", " ");
        return x.replaceAll("\\s+", " ").trim();
    }

    private static boolean containsDevanagari(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 'ऀ' && c <= 'ॿ') return true;
        }
        return false;
    }

    static String latinToDevanagari(String name) {
        return latinToDevanagari(name, false);
    }

    /**
     * Latin naam -> Devanagari. longA=true par 'a' ki matra ा banti
     * hai ("Raju" -> राजु, jo normalize me राजू ke barabar hai).
     */
    static String latinToDevanagari(String name, boolean longA) {
        if (name != null && name.trim().contains(" ")) {
            StringBuilder sb = new StringBuilder();
            for (String w : name.trim().split("\\s+")) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(latinToDevanagari(w, longA));
            }
            return sb.toString();
        }
        String s = name.toLowerCase(Locale.US).replaceAll("[^a-z]", "");
        switch (s) {
            case "siri": return "सिरी";
            case "shri": case "shree": return "श्री";
            case "max": return "मैक्स";
            default: break;
        }
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            String[] cons = consonantAt(s, i);
            if (cons != null) {
                out.append(cons[0]);
                i += Integer.parseInt(cons[1]);
                String[] vow = vowelAt(s, i);
                if (vow != null) {
                    // 'a' ki matra aam taur par khaali, longA variant me ा
                    out.append(longA && vow[1].isEmpty() ? "ा" : vow[1]);
                    i += Integer.parseInt(vow[2]);
                } else if (i < s.length()) {
                    out.append('्'); // aadha akshar
                }
            } else {
                String[] vow = vowelAt(s, i);
                if (vow != null) {
                    out.append(vow[0]); // swatantra swar
                    i += Integer.parseInt(vow[2]);
                } else {
                    i++;
                }
            }
        }
        return out.toString();
    }

    /** Devanagari naam -> Latin (श्री -> shri, राजू -> rajoo). */
    static String devToLatin(String name) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            String cons = devConsonant(c);
            if (cons != null) {
                out.append(cons).append('a');
                continue;
            }
            String matra = devMatra(c);
            if (matra != null) {
                if (out.length() > 0 && out.charAt(out.length() - 1) == 'a') {
                    out.setLength(out.length() - 1);
                }
                out.append(matra);
                continue;
            }
            if (c == '्') { // halant: inherent 'a' hatao
                if (out.length() > 0 && out.charAt(out.length() - 1) == 'a') {
                    out.setLength(out.length() - 1);
                }
                continue;
            }
            String vow = devVowel(c);
            if (vow != null) { out.append(vow); continue; }
            if (c == ' ') out.append(' ');
            else if (c == 'ं' || c == 'ँ') out.append('n');
            else if (c == 'ः') out.append('h');
            // nukta/ZWJ/space chhod do
        }
        return out.toString().trim();
    }

    private static String[] consonantAt(String s, int i) {
        String[][] digraphs = {
            {"sh", "श"}, {"ch", "च"}, {"kh", "ख"}, {"gh", "घ"},
            {"jh", "झ"}, {"th", "थ"}, {"dh", "ध"}, {"ph", "फ"},
            {"bh", "भ"}, {"ng", "ङ"}, {"ny", "ञ"}
        };
        for (String[] d : digraphs) {
            if (s.startsWith(d[0], i)) return new String[]{d[1], "2"};
        }
        char c = s.charAt(i);
        String dev;
        switch (c) {
            case 'b': dev = "ब"; break;
            case 'c': dev = "क"; break;
            case 'd': dev = "द"; break;
            case 'f': dev = "फ"; break;
            case 'g': dev = "ग"; break;
            case 'h': dev = "ह"; break;
            case 'j': dev = "ज"; break;
            case 'k': dev = "क"; break;
            case 'l': dev = "ल"; break;
            case 'm': dev = "म"; break;
            case 'n': dev = "न"; break;
            case 'p': dev = "प"; break;
            case 'q': dev = "क"; break;
            case 'r': dev = "र"; break;
            case 's': dev = "स"; break;
            case 't': dev = "त"; break;
            case 'v': case 'w': dev = "व"; break;
            case 'x': dev = "क्स"; break;
            case 'y': dev = "य"; break;
            case 'z': dev = "ज"; break;
            default: return null;
        }
        return new String[]{dev, "1"};
    }

    /** @return {swatantra swar, matra, lambai} ya null */
    private static String[] vowelAt(String s, int i) {
        if (i >= s.length()) return null;
        String[][] vowels = {
            {"aa", "आ", "ा"}, {"ee", "ई", "ी"}, {"oo", "ऊ", "ू"},
            {"ai", "ऐ", "ै"}, {"au", "औ", "ौ"}
        };
        for (String[] v : vowels) {
            if (s.startsWith(v[0], i)) return new String[]{v[1], v[2], "2"};
        }
        switch (s.charAt(i)) {
            case 'a': return new String[]{"अ", "", "1"};
            case 'e': return new String[]{"ए", "े", "1"};
            case 'i': return new String[]{"इ", "ि", "1"};
            case 'o': return new String[]{"ओ", "ो", "1"};
            case 'u': return new String[]{"उ", "ु", "1"};
            default: return null;
        }
    }

    private static String devConsonant(char c) {
        switch (c) {
            case 'क': return "k"; case 'ख': return "kh";
            case 'ग': return "g"; case 'घ': return "gh";
            case 'ङ': return "ng"; case 'च': return "ch";
            case 'छ': return "chh"; case 'ज': return "j";
            case 'झ': return "jh"; case 'ञ': return "ny";
            case 'ट': return "t"; case 'ठ': return "th";
            case 'ड': return "d"; case 'ढ': return "dh";
            case 'ण': return "n"; case 'त': return "t";
            case 'थ': return "th"; case 'द': return "d";
            case 'ध': return "dh"; case 'न': return "n";
            case 'प': return "p"; case 'फ': return "ph";
            case 'ब': return "b"; case 'भ': return "bh";
            case 'म': return "m"; case 'य': return "y";
            case 'र': return "r"; case 'ल': return "l";
            case 'व': return "v"; case 'श': return "sh";
            case 'ष': return "sh"; case 'स': return "s";
            case 'ह': return "h";
            default: return null;
        }
    }

    private static String devMatra(char c) {
        switch (c) {
            case 'ा': return "aa"; case 'ि': return "i";
            case 'ी': return "ee"; case 'ु': return "u";
            case 'ू': return "oo"; case 'े': return "e";
            case 'ै': return "ai"; case 'ो': return "o";
            case 'ौ': return "au"; case 'ॅ': return "e";
            default: return null;
        }
    }

    private static String devVowel(char c) {
        switch (c) {
            case 'अ': return "a"; case 'आ': return "aa";
            case 'इ': return "i"; case 'ई': return "ee";
            case 'उ': return "u"; case 'ऊ': return "oo";
            case 'ए': return "e"; case 'ऐ': return "ai";
            case 'ओ': return "o"; case 'औ': return "au";
            default: return null;
        }
    }

    // ---------- Wake par app kholo ----------

    private void wakeUp(String command) {
      try { wakeUpInner(command); }
      catch (Throwable t) {
          // Crash ke baad service ON dikhe par sunna band — aisa nahi.
          if (!MainActivity.foreground
                  && getSharedPreferences("shri", MODE_PRIVATE)
                      .getBoolean("wake_listener", true)) {
              running = true; stopping = false;
              scheduleRestart(800);
          }
      }
    }

    private void wakeUpInner(String command) {
        if (stopping) return;
        // App khula ho tab bhi wake kaam karegi (v6.8) — neeche
        // openAssistant Main ko hi jagayega.
        long now = System.currentTimeMillis();
        if (now - lastWakeOpenAt < 3000) {
            // Duplicate wake: session khatam ho chuka ho to dobara
            // sunna shuru karo, warna listener dead pada rehta tha.
            if (!listening) scheduleRestart(600);
            return;
        }
        lastWakeOpenAt = now;
        final int gen = ++generation;
        // v4.9: session ke dauran bhi service zinda (mic pause).
        // Orb/app band hote hi RESUME isi ko milega.
        stopping = false;
        paused = true;
        running = true;
        // Recognizer turant chhodo taaki MainActivity ka mic bina
        // BUSY error ke shuru ho sake.
        releaseRecognizer();
        // End-beep mute me guzar jaye, phir awaaz wapas karke kholo.
        ui.postDelayed(() -> {
            if (gen == generation) openAssistant(command);
        }, 150);
    }

    private void openAssistant(String command) {
      try { openAssistantInner(command); }
      catch (Throwable t) { try { stopSelf(); } catch (Throwable ignored) {} }
    }

    private void openAssistantInner(String command) {
        SilentMic.unmuteNow(this);
        if (MainActivity.foreground) {
            cancelOpenNotification();
            MainActivity main = MainActivity.instance;
            if (main != null) main.wakeFromForeground(command);
            pauseSelf();
            final int g = generation;
            final Runnable[] poll = new Runnable[1];
            poll[0] = () -> {
                if (g != generation || !running || stopping) return;
                MainActivity m2 = MainActivity.instance;
                if (m2 != null && m2.micBusy()) {
                    ui.postDelayed(poll[0], 1500);
                    return;
                }
                if (!getSharedPreferences("shri", MODE_PRIVATE)
                        .getBoolean("wake_listener", true)) return;
                paused = false;
                generation++;
                listenOnce();
            };
            ui.postDelayed(poll[0], 2500);
            return;
        }
        // Screen off ho to jagane ki koshish
        boolean screenOn = true;
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null) {
                screenOn = pm.isInteractive();
                if (!screenOn) {
                    PowerManager.WakeLock wl = pm.newWakeLock(
                            PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                                    | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                            "heyshri:wake");
                    wl.acquire(10000);
                }
            }
        } catch (Exception ignored) {}
        boolean locked = false;
        try {
            KeyguardManager km =
                    (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            locked = km != null && km.isKeyguardLocked();
        } catch (Throwable ignored) {}
        // v6.7 iPhone jaisa: screen band/lock ho tab bhi pehle orb
        // khulega aur wahi command sunega — koi tap nahi. Orb kisi
        // wajah se na chale to neeche full-screen app wala raasta
        // khud chalega (1.5s me jaanch).
        boolean orbTried = System.currentTimeMillis() - lastOrbTryAt < 5000;
        if (!orbTried && Settings.canDrawOverlays(this)) {
            lastOrbTryAt = System.currentTimeMillis();
            try {
                Intent orb = new Intent(this, OverlayService.class)
                        .setAction(OverlayService.ACTION_ORB_LISTEN);
                if (command != null && command.length() >= 3)
                    orb.putExtra("command", command);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(orb);
                else startService(orb);
                // Orb session khatm hone par OverlayService RESUME
                // bhejega isi zinda service ko (v4.9).
                pauseSelf();
                if (!screenOn || locked) {
                    // Lock par orb dikha/suna ya nahi, jaancho. Session
                    // chalu na ho to full-screen app kholo — wake
                    // kabhi khaali na jaye.
                    final String c2 = command;
                    final int g2 = generation;
                    ui.postDelayed(() -> {
                        if (OverlayService.orbBusy || MainActivity.foreground)
                            return;
                        if (g2 != generation) return;
                        generation++;
                        paused = true;
                        openAssistant(c2);
                    }, 1600);
                }
                return;
            } catch (Throwable ignored) {
                // Orb na chale to neeche app wala raasta chalega.
            }
        }
        Intent open = new Intent(this, MainActivity.class)
                .setAction("com.prabhu.heyshri.action.WAKE_LISTEN")
                .putExtra("listen", true)
                .putExtra("wake", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (command != null && command.length() >= 3) {
            open.putExtra("command", command);
        }
        // Screen capture sirf tab jab command hi screen ka sawal ho —
        // har wake par dusri app ki screen nahi padhenge. Baad me
        // screen poochhe to MainActivity peeche jaakar tab padhegi.
        try {
            String cmdAction = command == null ? ""
                    : CommandParser.parse(command).action;
            if ((cmdAction.equals("SCREEN_READ") || cmdAction.equals("SCREEN_ASK"))
                    && ShriAccessibilityService.instance != null) {
                String t = ShriAccessibilityService.instance.readScreen();
                if (t != null && !t.isEmpty()) open.putExtra("screen_text", t);
            }
        } catch (Throwable ignored) {}
        InternalToken.stamp(this, open);

        NotificationManager nm = (NotificationManager)
                getSystemService(NOTIFICATION_SERVICE);
        boolean canFullScreen = Build.VERSION.SDK_INT < 34
                || (nm != null && nm.canUseFullScreenIntent());
        // Background se app kholne ki chhoot: accessibility service
        // context ya overlay permission ho to direct startActivity
        // screen ON par bhi pakka chalta hai.
        boolean exempt = ShriAccessibilityService.instance != null
                || Settings.canDrawOverlays(this);
        boolean launched = false;
        if (exempt) {
            // Direct kholo; FSI notification nahi, warna wahi command
            // dobara chal sakta hai.
            launched = directStart(open);
        }
        if (!launched) {
            // Full-screen intent backup: lock/off screen par khulne
            // ka sabse pakka tareeka.
            postOpenNotification(nm, open, canFullScreen);
            if (screenOn && !locked || !canFullScreen) {
                // Screen ON: heads-up apne aap nahi khulta, isliye
                // direct bhi try karo — khul jaye to notification
                // turant cancel (duplicate command nahi).
                directStart(open);
            }
            // Khulne par notification cancel karo.
            ui.postDelayed(() -> {
                if (MainActivity.foreground) cancelOpenNotification();
            }, 700);
            ui.postDelayed(() -> {
                if (MainActivity.foreground) cancelOpenNotification();
            }, 2000);
            // Purani notification par tap karke purana command dobara
            // na chale.
            ui.postDelayed(this::cancelOpenNotification, 20000);
        }
        // App sach me khula ya nahi, 4 second me dekho. Khula to
        // onResume PAUSE bhejega (generation badal jayega). Na khula
        // to listener WAPAS sunna shuru kare.
        final int gen = generation;
        ui.postDelayed(() -> {
            if (gen != generation) return;
            if (MainActivity.foreground) {
                cancelOpenNotification();
                pauseSelf();
                return;
            }
            if (!getSharedPreferences("shri", MODE_PRIVATE)
                    .getBoolean("wake_listener", true)) {
                try { stopForeground(true); } catch (Throwable ignored) {}
                try { stopSelf(); } catch (Throwable ignored) {}
                return;
            }
            running = true;
            stopping = false;
            paused = false;
            generation++;
            lastError = "App nahi khula, phir sun rahi hoon — "
                    + "notification dabakar bhi khol sakte ho";
            saveStatus();
            listenOnce();
        }, 4000);
    }

    private boolean directStart(Intent open) {
        try {
            if (ShriAccessibilityService.instance != null) {
                ShriAccessibilityService.instance.startActivity(open);
            } else {
                startActivity(open);
            }
            return true;
        } catch (Throwable t) {
            try {
                startActivity(open);
                return true;
            } catch (Throwable t2) {
                return false;
            }
        }
    }

    private void postOpenNotification(NotificationManager nm, Intent open,
                                      boolean canFullScreen) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && nm != null
                    && nm.getNotificationChannel("wake_open") == null) {
                NotificationChannel ch = new NotificationChannel(
                        "wake_open", "Hey Shri Khule",
                        NotificationManager.IMPORTANCE_HIGH);
                ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            }
            PendingIntent pi = PendingIntent.getActivity(
                    this, REQ_FULLSCREEN, open,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, "wake_open")
                    : new Notification.Builder(this);
            b.setContentTitle("Hey Shri 👂")
                    .setContentText("Ji Boss, sun rahi hoon…")
                    .setSmallIcon(R.drawable.ic_launcher)
                    .setCategory(Notification.CATEGORY_CALL)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setTimeoutAfter(20000);
            if (canFullScreen) b.setFullScreenIntent(pi, true);
            if (nm != null) nm.notify(NOTIF_OPEN_ID, b.build());
        } catch (Throwable ignored) {}
    }

    private void cancelOpenNotification() {
        try {
            NotificationManager nm = (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIF_OPEN_ID);
        } catch (Throwable ignored) {}
    }

    private void scheduleRestart(long delayMs) {
        if (!running || stopping || paused) return;
        // Purana pending restart (purani generation ka bhi) naye ko
        // rokta tha: restarting=true atka rehta, purana timer gen
        // mismatch par bina restart ke khatam — listener behra dead.
        if (restartRunnable != null) {
            ui.removeCallbacks(restartRunnable);
            restartRunnable = null;
        }
        restarting = true;
        final int gen = generation;
        restartRunnable = () -> {
            restartRunnable = null;
            restarting = false;
            if (gen == generation) listenOnce();
        };
        ui.postDelayed(restartRunnable, delayMs);
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        // App recents se hataye to bhi listener wapas chale (toggle
        // ON + mic permission ho tabhi; warna FGS crash ki jagah
        // notification).
        if (getSharedPreferences("shri", MODE_PRIVATE)
                .getBoolean("wake_listener", true)
                && checkSelfPermission(
                        android.Manifest.permission.RECORD_AUDIO)
                        == PackageManager.PERMISSION_GRANTED) {
            try {
                Intent restart = new Intent(this, WakeListenerService.class)
                        .putExtra("notify_on_fail", true);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(restart);
                else startService(restart);
            } catch (Throwable t) {
                BootReceiver.notifyOpenApp(this);
            }
        } else if (getSharedPreferences("shri", MODE_PRIVATE)
                .getBoolean("wake_listener", true)) {
            BootReceiver.notifyOpenApp(this);
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override public void onDestroy() {
        running = false;
        paused = false;
        // Stale true rehta to RESUME background startService se
        // fail hota aur wake kabhi wapas nahi sunta tha.
        serviceAlive = false;
        listeningNow = false;
        generation++;
        cancelPartial();
        try { SilentMic.unmuteDelayed(this, 600); } catch (Throwable ignored) {}
        try { ui.removeCallbacksAndMessages(null); } catch (Throwable ignored) {}
        VoskMic.cancelWake();
        if (recognizer != null) {
            try { recognizer.destroy(); } catch (Throwable ignored) {}
            recognizer = null;
        }
        listening = false;
        super.onDestroy();
    }
}
