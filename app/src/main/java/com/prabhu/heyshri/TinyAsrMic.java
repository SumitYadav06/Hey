package com.prabhu.heyshri;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.GZIPInputStream;

/**
 * TinyASR offline sunna (v7.45) — Telegram ka open-source model
 * (Apache-2.0, github.com/dkaraush/tinyasr), Hindi pack ~30 MB.
 * Sumit ko Gemini/Google sunna galat type karta tha; ye pehla/
 * default raasta hai, bina net, phone par hi.
 *
 * Suraksha: native lib (.so) build me na bani ho ya load fail ho
 * to available() false — app Google/Vosk se chalegi, crash nahi.
 * Model pack pehli baar app me download hota hai (progress ke
 * saath), phir hamesha offline. Wake shabd Vosk se hi hai.
 */
final class TinyAsrMic {
    interface Listener {
        void onLevel(float level);
        void onPartial(String text);
        void onFinal(String text);
        void onError(String why);
        void onStatus(String status);
    }

    private static final String MODEL_URL =
            "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/hi-mr-ur.tzf.gz";
    private static final String VAD_URL =
            "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/silero_vad.onnx.gz";
    private static final String LANG = "hi-Deva";

    private static final boolean LIB_OK;
    static {
        boolean ok = false;
        try {
            System.loadLibrary("heyshrijni");
            ok = nativeVersion() > 0;
        } catch (Throwable ignored) {}
        LIB_OK = ok;
    }

    private static native int nativeVersion();
    private static native long nativeLoad(String modelPath, String vadPath,
                                          String[] errOut);
    private static native void nativeFreeModels(long handle);
    private static native long nativeSessionNew(long handle, String lang,
                                                String context);
    private static native String nativePush(long session, float[] pcm, int n);
    private static native String nativeFinish(long session);
    private static native void nativeSessionFree(long session);

    private TinyAsrMic() {}

    static boolean libAvailable() { return LIB_OK; }

    private static File dir(Context ctx) {
        File d = new File(ctx.getFilesDir(), "tinyasr");
        if (!d.exists()) d.mkdirs();
        return d;
    }
    private static File modelFile(Context ctx) {
        return new File(dir(ctx), "hi-mr-ur.tzf");
    }
    private static File vadFile(Context ctx) {
        return new File(dir(ctx), "silero_vad.onnx");
    }

    /** Pack taiyaar hai aur native lib chalti hai. */
    static boolean ready(Context ctx) {
        try {
            return LIB_OK
                    && modelFile(ctx).length() > 10_000_000L
                    && vadFile(ctx).length() > 100_000L;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------- model download (pehli baar, progress ke saath) ----------
    private static final AtomicBoolean DOWNLOADING = new AtomicBoolean(false);
    private static volatile Listener downloadListener;

    static void ensureModel(Context ctx, Listener status) {
        if (status != null) downloadListener = status;
        if (ready(ctx)) return;
        if (!LIB_OK) {
            // v7.46: chup nahi — .so na bani ho to sach dikhao,
            // warna user sochta hai download ho raha hai.
            postStatus("TinyASR nahi bana Boss, Google/Vosk chalega");
            return;
        }
        if (!DOWNLOADING.compareAndSet(false, true)) return;
        postStatus("TinyASR Hindi pack download shuru Boss… (~30 MB, ek hi baar)");
        final Context app = ctx.getApplicationContext();
        new Thread(() -> {
            try {
                downloadOne(app, VAD_URL, vadFile(app), "chhota pack", 100_000L);
                downloadOne(app, MODEL_URL, modelFile(app), "Hindi pack", 10_000_000L);
                postStatus(ready(app)
                        ? "TinyASR taiyaar Boss ✅ ab offline sahi sunegi"
                        : "TinyASR pack adhoora hai Boss, net par dobara hoga");
            } catch (Throwable t) {
                postStatus("TinyASR pack nahi aaya Boss, Google/Vosk chalega");
            } finally {
                DOWNLOADING.set(false);
            }
        }, "tinyasr-download").start();
    }

    private static void postStatus(String s) {
        Listener l = downloadListener;
        if (l == null) return;
        new Handler(Looper.getMainLooper()).post(() -> {
            try { l.onStatus(s); } catch (Throwable ignored) {}
        });
    }

    private static void downloadOne(Context ctx, String url, File dest,
                                    String label, long minBytes) throws Exception {
        // Sirf poora pack ho tabhi skip — adhoora (100KB se bada
        // par 10MB se chhota) pack dobara aayega, atka nahi rahega.
        if (dest.length() > minBytes) return;
        File tmp = new File(dest.getParentFile(), dest.getName() + ".tmp");
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        int http = c.getResponseCode();
        if (http < 200 || http >= 300) {
            c.disconnect();
            throw new Exception("download HTTP " + http);
        }
        c.setReadTimeout(60000);
        c.setInstanceFollowRedirects(true);
        long total = c.getContentLengthLong();
        long done = 0;
        int lastPct = -1;
        try (InputStream in = new GZIPInputStream(c.getInputStream());
             FileOutputStream out = new FileOutputStream(tmp)) {
            byte[] buf = new byte[65536];
            int n;
            // total gz size hai, unpacked bada hoga — pct andaza hi hai,
            // isliye 99 par roko, jhootha 100 mat dikhao.
            long gzDone = 0;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                done += n;
                if (total > 0) {
                    gzDone = Math.min(total, done * 3 / 4);
                    int pct = (int) Math.min(99, gzDone * 100 / total);
                    if (pct != lastPct && pct % 5 == 0) {
                        lastPct = pct;
                        postStatus("TinyASR " + label + " aa raha hai Boss… "
                                + pct + "% (ek hi baar, ~30 MB)");
                    }
                }
            }
        } finally {
            c.disconnect();
        }
        if (tmp.length() < minBytes) {
            tmp.delete();
            throw new Exception("download adhoora");
        }
        if (dest.exists()) dest.delete();
        if (!tmp.renameTo(dest)) throw new Exception("save fail");
    }

    // ---------- sunna ----------
    private static long modelsHandle = 0;
    private static volatile String activeOwner = "";
    private static volatile boolean cancelFlag = false;
    private static volatile boolean finishFlag = false;

    static void cancelCommand(String owner) {
        if (owner != null && owner.equals(activeOwner)) cancelFlag = true;
    }

    /** Dobara tap = bolna khatm, suna hua turant final karo. */
    static boolean finishNow(String owner) {
        if (owner != null && owner.equals(activeOwner)) {
            finishFlag = true;
            return true;
        }
        return false;
    }

    private static synchronized long loadModels(Context ctx) {
        if (modelsHandle != 0) return modelsHandle;
        String[] err = new String[1];
        modelsHandle = nativeLoad(modelFile(ctx).getAbsolutePath(),
                vadFile(ctx).getAbsolutePath(), err);
        return modelsHandle;
    }

    /**
     * Mic se suno: bolna khatm (1.2s khamoshi) ya 20s par final.
     * contextHint = screen ke naam/ID — naam sahi pakadne ke liye
     * TinyASR context-bias me jata hai.
     */
    static void startCommand(Context ctx, String owner, String contextHint,
                             Listener listener) {
        final Context app = ctx.getApplicationContext();
        final Handler main = new Handler(Looper.getMainLooper());
        activeOwner = owner == null ? "" : owner;
        cancelFlag = false;
        finishFlag = false;
        new Thread(() -> {
            AudioRecord rec = null;
            long session = 0;
            try {
                if (!ready(app)) {
                    ensureModel(app, listener);
                    main.post(() -> listener.onError("not_ready"));
                    return;
                }
                main.post(() -> listener.onStatus(
                        "TinyASR khul raha hai Boss… 🎤"));
                long handle = loadModels(app);
                if (handle == 0) {
                    // Pack kharab ho sakta hai — hata kar dobara lao,
                    // is baar dusra raasta sunega.
                    modelFile(app).delete();
                    ensureModel(app, listener);
                    main.post(() -> listener.onError("load_fail"));
                    return;
                }
                session = nativeSessionNew(handle, LANG,
                        contextHint == null ? "" : contextHint);
                if (session == 0) {
                    main.post(() -> listener.onError("session_fail"));
                    return;
                }
                int minBuf = AudioRecord.getMinBufferSize(16000,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT);
                rec = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                        16000, AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        Math.max(minBuf, 16000));
                if (rec.getState() != AudioRecord.STATE_INITIALIZED) {
                    main.post(() -> listener.onError("mic_fail"));
                    return;
                }
                rec.startRecording();
                short[] pcm = new short[1600]; // 100ms
                float[] fpcm = new float[1600];
                StringBuilder committed = new StringBuilder();
                String partial = "";
                boolean speech = false;
                long startAt = System.currentTimeMillis();
                long lastSpeechAt = startAt;
                String lastLive = "";
                long lastStatusAt = 0;
                int readFails = 0;
                while (!cancelFlag && !finishFlag) {
                    int n = rec.read(pcm, 0, pcm.length);
                    if (n <= 0) {
                        // Mic atka ho to hamesha loop nahi —
                        // wajah bolkar dusra raasta chalega.
                        if (++readFails > 30
                                || System.currentTimeMillis() - startAt > 20000) {
                            main.post(() -> listener.onError("mic_fail"));
                            return;
                        }
                        try { Thread.sleep(50); }
                        catch (InterruptedException ignored) {}
                        continue;
                    }
                    readFails = 0;
                    double sum = 0;
                    for (int i = 0; i < n; i++) {
                        fpcm[i] = pcm[i] / 32768f;
                        sum += (double) pcm[i] * pcm[i];
                    }
                    double rms = Math.sqrt(sum / n);
                    final float level = (float) Math.min(1.0, rms / 6000.0);
                    main.post(() -> listener.onLevel(level));
                    String json = nativePush(session, fpcm, n);
                    String[] out = applyEvents(json, committed);
                    if (out[1] != null) partial = out[1];
                    String live = (committed.toString() + " " + partial).trim();
                    // v7.48 asal bug: live text khali na ho to har
                    // 100ms lastSpeechAt aage badhta tha, khamoshi
                    // kabhi aati hi nahi thi — command 20s atka
                    // rehta tha. Ab sirf asal awaaz ya NAYE shabd
                    // hi ghadi aage badhayenge.
                    if (rms > 350 || !live.equals(lastLive)) {
                        if (rms > 350 || !live.isEmpty()) {
                            speech = true;
                            lastSpeechAt = System.currentTimeMillis();
                        }
                        lastLive = live;
                    }
                    if (!live.isEmpty()) {
                        final String show = live;
                        main.post(() -> listener.onPartial(show));
                    }
                    long now = System.currentTimeMillis();
                    // Bolte time saaf dikhe: sun rahi hoon, chup
                    // hote hi ~1.2s me command chalega (v7.48).
                    if (speech && now - lastStatusAt > 400) {
                        lastStatusAt = now;
                        long quiet = now - lastSpeechAt;
                        final String st = quiet > 600
                                ? "Bas Boss, chala rahi hoon… ⚡"
                                : "Sun rahi hoon Boss 🎤 chup hote hi chalega";
                        if (live.isEmpty())
                            main.post(() -> listener.onStatus(st));
                    }
                    if (speech && now - lastSpeechAt > 1200) break;
                    if (now - startAt > 20000) break;
                    if (!speech && now - startAt > 8000) break;
                }
                if (cancelFlag) return;
                String json = nativeFinish(session);
                String[] out = applyEvents(json, committed);
                if (out[1] != null && !out[1].isEmpty()) partial = out[1];
                String text = committed.toString().trim();
                if (text.isEmpty()) text = partial.trim();
                // Aakhri "..." kata hua nishan hatao.
                if (text.endsWith("..."))
                    text = text.substring(0, text.length() - 3).trim();
                final String fin = text;
                main.post(() -> {
                    if (fin.isEmpty()) listener.onError("no_speech");
                    else listener.onFinal(fin);
                });
            } catch (Throwable t) {
                if (!cancelFlag)
                    main.post(() -> listener.onError("tiny_fail"));
            } finally {
                try { if (rec != null) { rec.stop(); rec.release(); } }
                catch (Throwable ignored) {}
                if (session != 0) {
                    try { nativeSessionFree(session); }
                    catch (Throwable ignored) {}
                }
            }
        }, "tinyasr-mic").start();
    }

    /**
     * JSON events lagao: commit = pakke shabd jodo, partial =
     * abhi wala hissa. Return [null, partialTextOrNull].
     */
    private static String[] applyEvents(String json, StringBuilder committed) {
        String partial = null;
        try {
            JSONArray events = new JSONArray(json == null ? "[]" : json);
            for (int i = 0; i < events.length(); i++) {
                JSONObject e = events.getJSONObject(i);
                String type = e.optString("type", "");
                if ("commit".equals(type) || "replace".equals(type)) {
                    String words = joinWords(e.optJSONArray("words"));
                    if ("replace".equals(type)) committed.setLength(0);
                    if (!words.isEmpty()) {
                        if (committed.length() > 0) committed.append(' ');
                        committed.append(words);
                    }
                    partial = "";
                } else if ("partial".equals(type)) {
                    String open = joinWords(e.optJSONArray("open"));
                    String tail = joinWords(e.optJSONArray("tail"));
                    partial = (open + " " + tail).trim();
                }
            }
        } catch (Throwable ignored) {}
        return new String[]{null, partial};
    }

    private static String joinWords(JSONArray words) {
        if (words == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length(); i++) {
            JSONObject w = words.optJSONObject(i);
            if (w == null) continue;
            String t = w.optString("text", "");
            if (t.isEmpty()) continue;
            if (sb.length() > 0 && !w.optBoolean("join", false))
                sb.append(' ');
            sb.append(t);
        }
        return sb.toString().trim();
    }
}
