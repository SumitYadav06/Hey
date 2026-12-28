package com.prabhu.heyshri;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.SpeechService;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Vosk offline Hindi mic (v5.2) — open-source (Apache-2.0,
 * github.com/alphacep/vosk-android). Google SpeechRecognizer is
 * phone par turant fail ho raha tha ("phir se boliye" bina bole hi),
 * isliye asal sunna ab phone ke andar offline hoga: net nahi
 * chahiye, beep nahi, turant fail nahi.
 *
 * Hindi chhota model (vosk-model-small-hi-0.22, ~44 MB) pehli baar
 * app ke andar download hokar extract hota hai; uske baad hamesha
 * offline. Download ke dauran caller Google fallback chala sakta hai.
 *
 * Ek samay par EK hi session (wake ya command) — naya session purane
 * ko band kar deta hai, mic takraav kabhi nahi.
 */
final class VoskMic {
    private VoskMic() {}

    static final String MODEL_URL =
            "https://alphacephei.com/vosk/models/vosk-model-small-hi-0.22.zip";
    static final String MODEL_DIR = "vosk-model-small-hi-0.22";
    static final int MODEL_MB = 44;
    // Bada Hindi model (v5.6, Settings option): zyada sahi sunta hai
    // par ~1.5 GB download hai aur purane phone par slow pad sakta
    // hai — isliye default chhota hi hai, user chahe to ON kare.
    static final String BIG_MODEL_URL =
            "https://alphacephei.com/vosk/models/vosk-model-hi-0.22.zip";
    static final String BIG_MODEL_DIR = "vosk-model-hi-0.22";
    static final int BIG_MODEL_MB = 1500;

    /** Bada model download ho chuka hai kya (pref se alag).
     *  v6.3: graph file ka naam model ke hisaab se badal sakta hai
     *  (HCLr/HCLG) — ek naam par atke rehne se download ho chuka
     *  model bhi "nahi hai" lagta tha aur button baar-baar aata tha. */
    static boolean bigModelReady(Context ctx) {
        try {
            // Pakka nishan: ek baar model load/download ho gaya to
            // button phir kabhi na dikhe, file-naam kuch bhi ho.
            if (ctx.getSharedPreferences("shri", Context.MODE_PRIVATE)
                    .getBoolean("big_model_ready", false)) return true;
            File d = new File(ctx.getFilesDir(), BIG_MODEL_DIR);
            File mdl = new File(d, "am/final.mdl");
            boolean ok = mdl.isFile() && mdl.length() > 100_000_000L
                    && new File(d, "conf/model.conf").isFile();
            if (!ok) {
                File g = new File(d, "graph");
                String[] names = g.list();
                ok = mdl.isFile()
                        && new File(d, "conf/model.conf").isFile()
                        && names != null && names.length > 0;
            }
            if (ok) markBigModelReady(ctx);
            return ok;
        } catch (Throwable t) { return false; }
    }
    static void markBigModelReady(Context ctx) {
        try {
            ctx.getSharedPreferences("shri", Context.MODE_PRIVATE)
                    .edit().putBoolean("big_model_ready", true).apply();
        } catch (Throwable ignored) {}
    }

    static boolean bigModelOn(Context ctx) {
        try {
            return ctx.getSharedPreferences("shri", Context.MODE_PRIVATE)
                    .getBoolean("vosk_big_model", false);
        } catch (Throwable t) { return false; }
    }
    private static String modelKey(Context ctx) {
        return bigModelOn(ctx) ? BIG_MODEL_DIR : MODEL_DIR;
    }
    private static String modelUrl(Context ctx) {
        return bigModelOn(ctx) ? BIG_MODEL_URL : MODEL_URL;
    }
    private static int modelMb(Context ctx) {
        return bigModelOn(ctx) ? BIG_MODEL_MB : MODEL_MB;
    }

    interface Listener {
        void onPartial(String text);
        /** Command mode: bolna khatm, final text (khali ho sakta hai). */
        void onFinal(String text);
        void onError(String why);
        /** Download/status ki khabar, jaise "Hindi voice download: 40%". */
        void onStatus(String status);
        /** Alternatives ke saath final (v5.6): pehla asal suna,
         *  baaki dusre guess. Default purana onFinal hi chalega. */
        default void onFinalAlts(java.util.List<String> alts) {
            onFinal(alts == null || alts.isEmpty() ? "" : alts.get(0));
        }
        /** Awaaz ka level 0..1 — orb waveform isi se hilegi (v5.7). */
        default void onLevel(float level) {}
    }

    /** Wake mode: partial/final dono aate rahenge, session chalta rahega. */
    interface WakeListener {
        void onHeard(String text, boolean isFinal);
        void onError(String why);
        default void onLevel(float level) {}
    }

    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static Model model;
    private static volatile String loadedModelKey = "";
    private static boolean modelLoading = false;
    private static boolean downloading = false;
    private static volatile int downloadPct = -1;
    private static final List<Object[]> modelWaiters = new ArrayList<>(); // {onReady,onFail}

    private static SpeechService service;
    private static Recognizer recognizer;
    private static volatile int sessionGen = 0;
    private static volatile String commandOwner = "";
    private static volatile long lastDownloadFailAt = 0;
    // Session ka malik: wake ya command. Wake ka PAUSE der se aakar
    // command session ko chup-chaap cancel kar deta tha — orb/home
    // mic "sun rahi hoon" animation par atka rehta, command kabhi
    // nahi chalta tha. Ab wake sirf apna session band karega.
    private static final int MODE_NONE = 0, MODE_WAKE = 1, MODE_COMMAND = 2;
    private static volatile int mode = MODE_NONE;
    private static Runnable maxTimer;

    static File modelDir(Context ctx) {
        return new File(ctx.getFilesDir(), modelKey(ctx));
    }

    private static volatile String modelFilesOkKey = "";
    static boolean modelReady(Context ctx) {
        String key = modelKey(ctx);
        if (key.equals(modelFilesOkKey)) return true;
        File d = modelDir(ctx);
        // v6.4: bade model me graph/HCLG.fst hota hai, chhote me
        // HCLr.fst — sirf HCLr maangne se download ho chuka bada
        // model bhi "adhoora" lagta tha, 1.5 GB baar-baar download
        // hota tha aur wake Google loop par atka rehta tha.
        File graph = new File(d, "graph");
        String[] gnames = graph.list();
        boolean ok = new File(d, "am/final.mdl").isFile()
                && new File(d, "conf/model.conf").isFile()
                && gnames != null && gnames.length > 0;
        if (ok) modelFilesOkKey = key;
        return ok;
    }

    /** Settings se model badla: purana unload, naya taiyaar karo. */
    static void switchModel(Context ctx, Listener status,
                            Runnable onReady,
                            java.util.function.Consumer<String> onFail) {
        cancel();
        synchronized (VoskMic.class) {
            if (model != null) {
                try { model.close(); } catch (Throwable ignored) {}
                model = null;
            }
            loadedModelKey = "";
            lastDownloadFailAt = 0;
        }
        ensureModel(ctx, status, onReady, onFail);
    }
    static boolean isLoaded() { return model != null; }

    static boolean isDownloading() { return downloading; }
    static int downloadPct() { return downloadPct; }

    /**
     * Model taiyaar karo: download (pehli baar) + load. onReady main
     * thread par chalega; fail ho to onFail wajah ke saath.
     * Progress status listener ko jata hai (null chalega).
     */
    static void ensureModel(Context ctx, Listener status,
                            Runnable onReady, java.util.function.Consumer<String> onFail) {
        Context app = ctx.getApplicationContext();
        if (model == null && !modelReady(app)
                && System.currentTimeMillis() - lastDownloadFailAt < 60_000L) {
            // Download abhi fail hua tha: har tap/restart par 44MB
            // dobara try karke battery/net mat khao.
            UI.post(() -> { if (onFail != null)
                onFail.accept("Hindi voice download fail hua tha, thodi der baad try hoga"); });
            return;
        }
        synchronized (VoskMic.class) {
            if (model != null && !modelKey(app).equals(loadedModelKey)) {
                try { model.close(); } catch (Throwable ignored) {}
                model = null;
                loadedModelKey = "";
            }
            if (model != null) { UI.post(onReady); return; }
            modelWaiters.add(new Object[]{onReady, onFail});
            if (modelLoading) return;
            modelLoading = true;
        }
        new Thread(() -> {
            String err = null;
            try {
                // v7.15: chhota Hindi model app ke andar hi
                // hai — download ka intezaar nahi. Bada model
                // (1.5 GB) hi bahar se aayega.
                if (!modelReady(app) && !bigModelOn(app))
                    extractBundledModel(app, status);
                if (!modelReady(app)) downloadModel(app, status);
                if (!modelReady(app)) throw new Exception("model adhoora hai");
                LibVosk.setLogLevel(LogLevel.WARNINGS);
                Model m;
                try {
                    m = new Model(modelDir(app).getAbsolutePath());
                } catch (Throwable loadFail) {
                    // Corrupt/adhoora model: saaf karke ek baar
                    // dobara download, warna wake hamesha dead rehta.
                    deleteTree(modelDir(app));
                    downloadModel(app, status);
                    m = new Model(modelDir(app).getAbsolutePath());
                }
                synchronized (VoskMic.class) {
                    model = m;
                    loadedModelKey = modelKey(app);
                }
                if (bigModelOn(app)) markBigModelReady(app);
            } catch (Throwable t) {
                err = t.getMessage() == null ? "download fail" : t.getMessage();
                lastDownloadFailAt = System.currentTimeMillis();
            }
            final String ferr = err;
            List<Object[]> waiters;
            synchronized (VoskMic.class) {
                modelLoading = false;
                waiters = new ArrayList<>(modelWaiters);
                modelWaiters.clear();
            }
            UI.post(() -> {
                for (Object[] w : waiters) {
                    try {
                        if (ferr == null) {
                            if (w[0] != null) ((Runnable) w[0]).run();
                        } else if (w[1] != null) {
                            ((java.util.function.Consumer<String>) w[1]).accept(ferr);
                        }
                    } catch (Throwable ignored) {}
                }
            });
        }, "vosk-model").start();
    }

    /** App ke andar wala model zip kholo (net nahi chahiye). */
    private static void extractBundledModel(Context app,
                                            Listener status) {
        File tmpDir = new File(app.getFilesDir(),
                modelKey(app) + ".tmp");
        try {
            if (status != null) UI.post(() -> status.onStatus(
                    "Hindi voice taiyaar kar rahi hoon Boss…"));
            deleteTree(tmpDir);
            tmpDir.mkdirs();
            try (ZipInputStream zin = new ZipInputStream(
                    app.getAssets().open(MODEL_DIR + ".zip"))) {
                ZipEntry e;
                byte[] buf = new byte[65536];
                while ((e = zin.getNextEntry()) != null) {
                    String name = e.getName();
                    int slash = name.indexOf('/');
                    if (slash >= 0) name = name.substring(slash + 1);
                    if (name.isEmpty()) continue;
                    File f = new File(tmpDir, name);
                    if (!f.getCanonicalPath().startsWith(
                            tmpDir.getCanonicalPath())) continue;
                    if (e.isDirectory()) { f.mkdirs(); continue; }
                    File parent = f.getParentFile();
                    if (parent != null) parent.mkdirs();
                    try (FileOutputStream out =
                                 new FileOutputStream(f)) {
                        int n;
                        while ((n = zin.read(buf)) > 0)
                            out.write(buf, 0, n);
                    }
                }
            }
            File dest = modelDir(app);
            deleteTree(dest);
            tmpDir.renameTo(dest);
        } catch (Throwable ignored) {
            // Asset na mile to purana download raasta chalega.
        } finally {
            deleteTree(tmpDir);
        }
    }

    private static void downloadModel(Context app, Listener status) throws Exception {
        downloading = true;
        downloadPct = 0;
        File tmpZip = new File(app.getCacheDir(), modelKey(app) + ".zip");
        File tmpDir = new File(app.getFilesDir(), modelKey(app) + ".tmp");
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(modelUrl(app)).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "HeyShri/5.2");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300)
                throw new Exception("download fail (" + code + ")");
            long total = c.getContentLengthLong();
            if (total <= 0) total = bigModelOn(app) ? 1560000000L : 44458845L;
            long done = 0;
            int lastPct = -1;
            try (InputStream in = c.getInputStream();
                 FileOutputStream out = new FileOutputStream(tmpZip)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    done += n;
                    int pct = (int) Math.min(99, done * 100 / total);
                    downloadPct = pct;
                    if (status != null && pct >= lastPct + 5) {
                        lastPct = pct;
                        final int p = pct;
                        UI.post(() -> status.onStatus(
                                "Hindi voice download ho raha hai Boss: " + p
                                        + "% (ek hi baar, " + modelMb(app) + " MB)"));
                    }
                }
            }
            if (status != null) UI.post(() -> status.onStatus(
                    "Hindi voice taiyaar kar rahi hoon Boss…"));
            deleteTree(tmpDir);
            tmpDir.mkdirs();
            try (ZipInputStream zin = new ZipInputStream(
                    new java.io.FileInputStream(tmpZip))) {
                ZipEntry e;
                byte[] buf = new byte[65536];
                while ((e = zin.getNextEntry()) != null) {
                    String name = e.getName();
                    // Upar wala folder (vosk-model-small-hi-0.22/) hatao
                    int slash = name.indexOf('/');
                    if (slash >= 0) name = name.substring(slash + 1);
                    if (name.isEmpty()) continue;
                    File f = new File(tmpDir, name);
                    // Zip-slip rok: bahar ki file kabhi nahi
                    if (!f.getCanonicalPath().startsWith(
                            tmpDir.getCanonicalPath())) continue;
                    if (e.isDirectory()) { f.mkdirs(); continue; }
                    File parent = f.getParentFile();
                    if (parent != null) parent.mkdirs();
                    try (FileOutputStream out = new FileOutputStream(f)) {
                        int n;
                        while ((n = zin.read(buf)) > 0) out.write(buf, 0, n);
                    }
                }
            }
            File dest = modelDir(app);
            deleteTree(dest);
            if (!tmpDir.renameTo(dest)) throw new Exception("model rakh nahi payi");
            downloadPct = 100;
        } finally {
            downloading = false;
            try { tmpZip.delete(); } catch (Throwable ignored) {}
            deleteTree(tmpDir);
        }
    }

    private static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        try { f.delete(); } catch (Throwable ignored) {}
    }

    // ---------- command session ----------

    /**
     * Ek command suno. Model na ho to pehle download (status aayega),
     * phir sunna shuru. Bolna khatm (silence) par onFinal.
     */
    static void startCommand(Context ctx, String owner, Listener listener) {
        final int gen = ++sessionGen;
        cancelService();
        mode = MODE_COMMAND;
        commandOwner = owner == null ? "" : owner;
        ensureModel(ctx, listener, () -> {
            if (gen != sessionGen) return;
            startService(gen, new org.vosk.android.RecognitionListener() {
                String lastPartial = "";
                boolean delivered = false;
                void deliver(String text) {
                    deliverAlts(text == null || text.trim().isEmpty()
                            ? java.util.Collections.emptyList()
                            : java.util.Collections.singletonList(text.trim()));
                }
                void deliverAlts(java.util.List<String> alts) {
                    if (delivered || gen != sessionGen) return;
                    delivered = true;
                    cancelService();
                    final java.util.List<String> fa = alts;
                    UI.post(() -> { if (gen == sessionGen) listener.onFinalAlts(fa); });
                }
                public void onPartialResult(String h) {
                    if (gen != sessionGen) return;
                    String p = jsonText(h, "partial");
                    if (!p.isEmpty()) {
                        lastPartial = p;
                        UI.post(() -> listener.onPartial(p));
                    }
                }
                public void onResult(String h) {
                    // Silence par endpoint: text ho to command pakka,
                    // khali ho to sunna jaari (abhi bola hi nahi).
                    java.util.List<String> alts = jsonAlts(h);
                    if (!alts.isEmpty()) deliverAlts(alts);
                }
                public void onFinalResult(String h) {
                    java.util.List<String> alts = jsonAlts(h);
                    if (alts.isEmpty()) deliver(lastPartial);
                    else deliverAlts(alts);
                }
                public void onError(Exception e) {
                    if (gen != sessionGen || delivered) return;
                    delivered = true;
                    cancelService();
                    UI.post(() -> listener.onError("mic error"));
                }
                public void onTimeout() { deliver(lastPartial); }
            }, 30000, listener, listener::onLevel); // lambi baat 30s
        }, why -> {
            if (gen == sessionGen) listener.onError("model download fail: " + why);
        });
    }

    // ---------- wake session (lagatar sunna) ----------

    static void startWake(Context ctx, WakeListener listener) {
        final int gen = ++sessionGen;
        cancelService();
        mode = MODE_WAKE;
        ensureModel(ctx, null, () -> {
            if (gen != sessionGen) return;
            startService(gen, new org.vosk.android.RecognitionListener() {
                public void onPartialResult(String h) {
                    if (gen != sessionGen) return;
                    String p = jsonText(h, "partial");
                    if (!p.isEmpty()) UI.post(() -> listener.onHeard(p, false));
                }
                public void onResult(String h) {
                    if (gen != sessionGen) return;
                    String t = jsonText(h, "text");
                    if (!t.isEmpty()) UI.post(() -> listener.onHeard(t, true));
                }
                public void onFinalResult(String h) {
                    if (gen != sessionGen) return;
                    String t = jsonText(h, "text");
                    if (!t.isEmpty()) UI.post(() -> listener.onHeard(t, true));
                }
                public void onError(Exception e) {
                    if (gen == sessionGen) UI.post(() -> listener.onError("mic error"));
                }
                public void onTimeout() {}
            }, 0, new Listener() {
                public void onPartial(String t) {}
                public void onFinal(String t) {}
                public void onStatus(String t) {}
                public void onError(String why) {
                    if (gen == sessionGen) listener.onError(why);
                }
            }, listener::onLevel);
        }, why -> {
            if (gen == sessionGen) listener.onError("model download fail");
        });
    }

    // ---------- apna audio loop: halki awaaz bhi sune (v5.7) ----------
    // User ko chillakar bolna pad raha tha tab sahi sunta tha.
    // SpeechService raw mic deta tha, gain hamare haath me nahi tha.
    // Ab apna AudioRecord loop hai: VOICE_RECOGNITION source, phone
    // ka AGC/noise-suppressor, aur adaptive gain — halki awaaz
    // (RMS kam) khud badh jayegi, tez awaaz clip nahi hogi.
    // AudioRecord na chale to purana SpeechService fallback hai.
    private static android.media.AudioRecord recorder;
    private static Thread audioThread;
    private static volatile boolean audioRunning = false;
    private static volatile boolean stopRequested = false;

    private interface LevelSink { void onLevel(float level); }

    private static void startService(int gen,
            org.vosk.android.RecognitionListener rl, int timeoutMs,
            Listener status, LevelSink levelSink) {
        try {
            Recognizer rec;
            synchronized (VoskMic.class) {
                if (model == null) throw new Exception("model nahi hai");
                rec = new Recognizer(model, 16000.0f);
                // Command mode me 5 guess: galat-suna pehla guess ho
                // to dusra sahi wala VoiceFix chun lega (v5.6).
                if (timeoutMs > 0) {
                    try { rec.setMaxAlternatives(5); }
                    catch (Throwable ignored) {}
                }
                recognizer = rec;
            }
            if (!startAudioLoop(gen, rec, rl, timeoutMs, levelSink)) {
                // Apna loop na chale to purana raasta — mic band nahi.
                synchronized (VoskMic.class) {
                    service = new SpeechService(rec, 16000.0f);
                    boolean ok = timeoutMs > 0
                            ? service.startListening(rl, timeoutMs)
                            : service.startListening(rl);
                    if (!ok) throw new Exception("mic start nahi hua");
                }
            }
            if (timeoutMs > 0) {
                // Pakka cap: 25 second se zyada mic khula nahi rahega.
                if (maxTimer != null) UI.removeCallbacks(maxTimer);
                maxTimer = () -> { if (gen == sessionGen) stop(); };
                UI.postDelayed(maxTimer, 25000);
            }
        } catch (Throwable t) {
            cancelService();
            if (status != null) UI.post(() -> status.onError(
                    t.getMessage() == null ? "mic start fail" : t.getMessage()));
        }
    }

    /** AudioRecord kholo; chal gaya to true. */
    private static boolean startAudioLoop(int gen, Recognizer rec,
            org.vosk.android.RecognitionListener rl, int timeoutMs,
            LevelSink levelSink) {
        try {
            int minBuf = android.media.AudioRecord.getMinBufferSize(
                    16000, android.media.AudioFormat.CHANNEL_IN_MONO,
                    android.media.AudioFormat.ENCODING_PCM_16BIT);
            if (minBuf <= 0) return false;
            int bufSize = Math.max(minBuf * 2, 16000);
            android.media.AudioRecord ar = null;
            int[] sources = {
                    android.media.MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    android.media.MediaRecorder.AudioSource.MIC};
            for (int src : sources) {
                try {
                    ar = new android.media.AudioRecord(src, 16000,
                            android.media.AudioFormat.CHANNEL_IN_MONO,
                            android.media.AudioFormat.ENCODING_PCM_16BIT,
                            bufSize);
                    if (ar.getState()
                            == android.media.AudioRecord.STATE_INITIALIZED)
                        break;
                    try { ar.release(); } catch (Throwable ignored) {}
                    ar = null;
                } catch (Throwable ignored) { ar = null; }
            }
            if (ar == null) return false;
            // Phone ke apne sudhaar: AGC halki awaaz badhata hai,
            // noise-suppressor shor kaat-ta hai. Na hon to bhi chalega.
            try {
                int sid = ar.getAudioSessionId();
                if (android.media.audiofx.AutomaticGainControl
                        .isAvailable()) {
                    android.media.audiofx.AutomaticGainControl agc =
                            android.media.audiofx.AutomaticGainControl
                                    .create(sid);
                    if (agc != null) agc.setEnabled(true);
                }
                if (android.media.audiofx.NoiseSuppressor.isAvailable()) {
                    android.media.audiofx.NoiseSuppressor ns =
                            android.media.audiofx.NoiseSuppressor.create(sid);
                    if (ns != null) ns.setEnabled(true);
                }
                if (android.media.audiofx.AcousticEchoCanceler
                        .isAvailable()) {
                    android.media.audiofx.AcousticEchoCanceler aec =
                            android.media.audiofx.AcousticEchoCanceler
                                    .create(sid);
                    if (aec != null) aec.setEnabled(true);
                }
            } catch (Throwable ignored) {}
            recorder = ar;
            audioRunning = true;
            stopRequested = false;
            ar.startRecording();
            if (ar.getRecordingState()
                    != android.media.AudioRecord.RECORDSTATE_RECORDING) {
                audioRunning = false;
                try { ar.release(); } catch (Throwable ignored) {}
                recorder = null;
                return false;
            }
            final android.media.AudioRecord far = ar;
            Thread th = new Thread(
                    () -> audioLoop(gen, rec, far, rl, timeoutMs, levelSink),
                    "vosk-audio");
            th.setDaemon(true);
            audioThread = th;
            th.start();
            return true;
        } catch (Throwable t) {
            audioRunning = false;
            return false;
        }
    }

    private static void audioLoop(int gen, Recognizer rec,
            android.media.AudioRecord ar,
            org.vosk.android.RecognitionListener rl, int timeoutMs,
            LevelSink levelSink) {
        short[] buf = new short[800]; // 50 ms ke tukde
        double gain = 2.0;            // halki awaaz se shuru
        long deadline = timeoutMs > 0
                ? System.currentTimeMillis() + timeoutMs : 0;
        String lastPartial = "";
        String heardSoFar = "";
        long lastPartialAt = 0, lastLevelAt = 0;
        boolean timedOut = false;
        // v6.7 battery: wake mode me khamoshi par recognizer band.
        // Mic sirf awaaz naapta hai (halka kaam); awaaz aate hi
        // pichle 300ms samet recognizer chalu — "Hey" nahi katega.
        boolean wakeMode = timeoutMs == 0;
        boolean speechActive = false;
        long quietMs = 0;
        java.util.ArrayDeque<short[]> preRoll = new java.util.ArrayDeque<>();
        try {
            while (audioRunning && gen == sessionGen) {
                if (stopRequested) break;
                if (deadline > 0
                        && System.currentTimeMillis() > deadline) {
                    timedOut = true;
                    break;
                }
                int n = ar.read(buf, 0, buf.length);
                if (n <= 0) {
                    if (n == android.media.AudioRecord.ERROR_INVALID_OPERATION
                            || n == android.media.AudioRecord.ERROR_BAD_VALUE)
                        break;
                    continue;
                }
                // RMS naapo, gain ghatao-badhao: lakshya RMS ~3500.
                double sum = 0;
                int peak = 0;
                for (int i = 0; i < n; i++) {
                    sum += (double) buf[i] * buf[i];
                    int a = Math.abs(buf[i]);
                    if (a > peak) peak = a;
                }
                double rms = Math.sqrt(sum / n);
                if (rms > 90) { // khamoshi ka shor gain na badhaye
                    double want = Math.max(0.6, Math.min(6.0, 3500.0 / rms));
                    gain += (want - gain) * 0.35;
                } else {
                    gain += (2.0 - gain) * 0.02;
                }
                if (gain < 0.98 || gain > 1.02) {
                    for (int i = 0; i < n; i++) {
                        double v = buf[i] * gain;
                        // Soft clip: tez awaaz phate nahi, wrong type na ho
                        if (v > 30000) v = 30000 + (v - 30000) * 0.1;
                        else if (v < -30000) v = -30000 + (v + 30000) * 0.1;
                        buf[i] = (short) Math.max(-32767,
                                Math.min(32767, Math.round(v)));
                    }
                }
                if (wakeMode) {
                    if (!speechActive && rms < 55 && peak < 350) {
                        preRoll.addLast(java.util.Arrays.copyOf(buf, n));
                        while (preRoll.size() > 6) preRoll.pollFirst();
                        continue; // khamoshi: recognizer CPU band
                    }
                    if (!speechActive) {
                        speechActive = true;
                        quietMs = 0;
                        for (short[] pre : preRoll)
                            rec.acceptWaveForm(pre, pre.length);
                        preRoll.clear();
                    } else if (rms < 55 && peak < 350) {
                        quietMs += 50;
                        if (quietMs > 1000) {
                            // Baat khatm: recognizer saaf, phir khamoshi
                            // gate. Partial pehle hi ja chuka hota hai.
                            try { rec.reset(); } catch (Throwable ignored) {}
                            speechActive = false;
                            preRoll.clear();
                            lastPartial = "";
                            continue;
                        }
                    } else {
                        quietMs = 0;
                    }
                }
                long nowMs = System.currentTimeMillis();
                if (!wakeMode && levelSink != null && nowMs - lastLevelAt > 60) {
                    lastLevelAt = nowMs;
                    float lvl = (float) Math.max(0,
                            Math.min(1, rms * gain / 9000.0));
                    UI.post(() -> { if (gen == sessionGen)
                        levelSink.onLevel(lvl); });
                }
                boolean endpoint = rec.acceptWaveForm(buf, n);
                if (endpoint) {
                    String res = rec.getResult();
                    String txt = jsonText(res, "text");
                    if (gen == sessionGen && txt.length() > 0) {
                        if (timeoutMs > 0) {
                            // v7.27: aadhi baat par command nahi.
                            // Endpoint ko partial bana kar bhejo,
                            // sunna jaari — aage bole to jumla
                            // judta rahega, lambi khamoshi par hi
                            // upar wala deliver chalega.
                            String joined = (heardSoFar + " " + txt)
                                    .trim();
                            heardSoFar = joined;
                            String part = "{\"partial\":\""
                                    + joined.replace("\\", "")
                                            .replace("\"", "") + "\"}";
                            UI.post(() -> { if (gen == sessionGen)
                                rl.onPartialResult(part); });
                        } else {
                            UI.post(() -> { if (gen == sessionGen)
                                rl.onResult(res); });
                        }
                    }
                    lastPartial = "";
                } else if (nowMs - lastPartialAt > 80) {
                    lastPartialAt = nowMs;
                    String part = rec.getPartialResult();
                    String p = jsonText(part, "partial");
                    if (!p.isEmpty() && !p.equals(lastPartial)) {
                        lastPartial = p;
                        if (timeoutMs > 0 && !heardSoFar.isEmpty()) {
                            // Pehle wala hissa + naya hissa jodo.
                            String joined = (heardSoFar + " " + p).trim();
                            String jp = "{\"partial\":\""
                                    + joined.replace("\\", "")
                                            .replace("\"", "") + "\"}";
                            UI.post(() -> { if (gen == sessionGen)
                                rl.onPartialResult(jp); });
                        } else {
                            UI.post(() -> { if (gen == sessionGen)
                                rl.onPartialResult(part); });
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            boolean mine = gen == sessionGen;
            try { ar.stop(); } catch (Throwable ignored) {}
            try { ar.release(); } catch (Throwable ignored) {}
            if (recorder == ar) recorder = null;
            if (mine && timedOut) {
                UI.post(() -> { if (gen == sessionGen) rl.onTimeout(); });
            } else if (mine && stopRequested && timeoutMs > 0) {
                String fin = "";
                try { fin = rec.getFinalResult(); } catch (Throwable ignored) {}
                final String ffin = fin;
                UI.post(() -> { if (gen == sessionGen)
                    rl.onFinalResult(ffin); });
            }
            // Recognizer loop ka hai — yahin band karo, cancelService
            // use pehle band karke loop ko crash na kare.
            try { rec.close(); } catch (Throwable ignored) {}
            synchronized (VoskMic.class) {
                if (recognizer == rec) recognizer = null;
            }
            if (audioThread == Thread.currentThread()) audioThread = null;
        }
    }

    /** Sunna band karo, final result aayega (command mode). */
    static void stop() {
        if (audioRunning) { stopRequested = true; return; }
        try { if (service != null) service.stop(); } catch (Throwable ignored) {}
    }

    /** Session poora band, koi result nahi. */
    static void cancel() {
        sessionGen++;
        cancelService();
    }

    /** Sirf wake session band karo — command chal raha ho to haath
     *  mat lagao (der se aaya PAUSE command ko na mare). */
    static void cancelWake() {
        if (mode != MODE_WAKE) return;
        sessionGen++;
        cancelService();
    }

    /** Sirf command session band karo — wake sun raha ho to use
     *  band mat karo. */
    static void cancelCommand() { cancelCommand(""); }
    /** Sirf apna command session band karo — dusre (orb/home) ka
     *  command galti se na mare. owner khali = koi bhi. */
    static void cancelCommand(String owner) {
        if (mode != MODE_COMMAND) return;
        if (owner != null && !owner.isEmpty()
                && !commandOwner.isEmpty() && !owner.equals(commandOwner))
            return;
        sessionGen++;
        cancelService();
    }

    static boolean commandActive() { return mode == MODE_COMMAND; }

    private static void cancelService() {
        mode = MODE_NONE;
        commandOwner = "";
        if (maxTimer != null) { UI.removeCallbacks(maxTimer); maxTimer = null; }
        // Apna audio loop: flag band + recorder stop se read khulega,
        // loop khud recognizer band karega (use-after-close nahi).
        audioRunning = false;
        stopRequested = false;
        android.media.AudioRecord ar = recorder;
        recorder = null;
        if (ar != null) {
            try { ar.stop(); } catch (Throwable ignored) {}
        }
        SpeechService s = service;
        service = null;
        if (s != null) {
            Recognizer r = recognizer;
            recognizer = null;
            try { s.cancel(); } catch (Throwable ignored) {}
            try { s.shutdown(); } catch (Throwable ignored) {}
            if (r != null) try { r.close(); } catch (Throwable ignored) {}
        }
        // audio loop chal raha ho to recognizer usi ka hai; loop ke
        // finally me band hoga. Loop na ho to yahin band karo.
        if (audioThread == null && recognizer != null) {
            try { recognizer.close(); } catch (Throwable ignored) {}
            recognizer = null;
        }
    }

    static boolean isListening() {
        return service != null || audioRunning;
    }

    /** Result JSON se saare guess: pehla "text", phir alternatives. */
    private static java.util.List<String> jsonAlts(String json) {
        java.util.List<String> out = new ArrayList<>();
        try {
            if (json == null) return out;
            JSONObject o = new JSONObject(json);
            String t = o.optString("text", "").trim();
            if (!t.isEmpty()) out.add(t);
            org.json.JSONArray alts = o.optJSONArray("alternatives");
            if (alts != null) for (int i = 0; i < alts.length(); i++) {
                String a = alts.optJSONObject(i) == null ? ""
                        : alts.optJSONObject(i).optString("text", "").trim();
                if (!a.isEmpty() && !out.contains(a)) out.add(a);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static String jsonText(String json, String key) {
        try {
            if (json == null) return "";
            String t = new JSONObject(json).optString(key, "");
            return t == null ? "" : t.trim();
        } catch (Throwable t) {
            return "";
        }
    }
}
