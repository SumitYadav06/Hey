package com.prabhu.heyshri;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Sabse best sunna (v6.0): user ki apni Gemini key se audio bhejkar
 * dimag se sunna/samajhna.
 *
 * Mic dabao -> 16 kHz mono PCM record -> bolna khatm (silence) hote
 * hi WAV bankar Gemini generateContent ko inline audio jata hai ->
 * wahi sahi text nikaal kar deta hai. Chhota offline model galat
 * type karta tha; bada server model awaaz + matlab dono samajhta
 * hai, isliye halki/ajeeb awaaz me bhi naam/command sahi pakadta
 * hai. Net/key na ho ya API fail ho to caller Google, phir Vosk
 * fallback chalata hai — mic kabhi band nahi.
 *
 * Ek samay par EK hi session (main ya orb). Audio phone par save
 * nahi hota, sirf usi request me user ki apni key se jata hai.
 */
final class GeminiAudioMic {
    private GeminiAudioMic() {}

    interface Listener {
        void onLevel(float level);
        void onStatus(String status);
        /** Sahi suna hua text (command jaisa bola tha). */
        void onTranscript(String text);
        /**
         * Fail: why = no_speech / unclear / api / mic.
         * no_speech par fallback bekaar hai (bola hi nahi),
         * baaki par caller Google/Vosk chalayega.
         */
        void onError(String why);
    }

    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final int RATE = 16000;
    private static volatile int sessionGen = 0;
    private static volatile String owner = "";
    private static volatile boolean recording = false;
    private static volatile boolean stopAndSend = false;
    /** Record kyun fail hua: mic / unclear (awaaz thi, pakdi nahi)
     *  / null (sach me khamoshi). unclear/mic par caller Google
     *  fallback chalayega, khamoshi par nahi. */
    private static volatile String lastRecordError = null;
    private static AudioRecord recorder;
    private static HttpURLConnection conn;

    static boolean isRecording(String who) {
        return recording && (who == null || who.isEmpty()
                || who.equals(owner));
    }

    /** Mic dobara dabaye to bolna yahin khatm, audio turant bhejo. */
    static boolean finishNow(String who) {
        if (!isRecording(who)) return false;
        stopAndSend = true;
        return true;
    }

    static void cancel(String who) {
        if (who != null && !who.isEmpty() && !owner.isEmpty()
                && !who.equals(owner)) return;
        sessionGen++;
        recording = false;
        stopAndSend = false;
        owner = "";
        AudioRecord ar = recorder;
        recorder = null;
        if (ar != null) try { ar.stop(); } catch (Throwable ignored) {}
        HttpURLConnection c = conn;
        conn = null;
        if (c != null) try { c.disconnect(); } catch (Throwable ignored) {}
    }

    static void start(Context ctx, String who, String apiKey,
                      String contextHint, Listener listener) {
        final int gen = ++sessionGen;
        owner = who == null ? "" : who;
        recording = true;
        stopAndSend = false;
        Context app = ctx.getApplicationContext();
        Thread th = new Thread(() -> {
            byte[] wav = null;
            String err = null;
            try {
                wav = record(gen, listener);
            } catch (Throwable t) {
                err = "mic";
            }
            if (gen != sessionGen) return;
            recording = false;
            if (wav == null) {
                final String e = err != null ? err
                        : lastRecordError != null ? lastRecordError
                        : "no_speech";
                UI.post(() -> { if (gen == sessionGen) listener.onError(e); });
                return;
            }
            UI.post(() -> { if (gen == sessionGen)
                listener.onStatus("Samajh rahi hoon Boss… 🧠"); });
            String text = null;
            String apiErr = "api";
            try {
                text = transcribe(app, gen, apiKey, contextHint, wav);
            } catch (Throwable t) {
                apiErr = "api";
            }
            if (gen != sessionGen) return;
            final String ft = text;
            UI.post(() -> {
                if (gen != sessionGen) return;
                if (ft == null || ft.trim().isEmpty()
                        || ft.contains("[UNCLEAR]"))
                    listener.onError("unclear");
                else listener.onTranscript(ft.trim());
            });
        }, "gemini-audio-mic");
        th.setDaemon(true);
        th.start();
    }

    /**
     * Bolna record karo: awaaz shuru hone ke baad ~850 ms khamoshi
     * = bolna khatm, turant bhejo (intezaar kam). Kuch bola hi na
     * ho to 7 second me no_speech. Zyada se zyada 15 second.
     */
    private static byte[] record(int gen, Listener listener) {
        lastRecordError = null;
        int minBuf = AudioRecord.getMinBufferSize(RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
        if (minBuf <= 0) { lastRecordError = "mic"; return null; }
        int bufSize = Math.max(minBuf * 2, RATE);
        AudioRecord ar = null;
        int[] sources = {MediaRecorder.AudioSource.VOICE_RECOGNITION,
                MediaRecorder.AudioSource.MIC};
        for (int src : sources) {
            try {
                ar = new AudioRecord(src, RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT, bufSize);
                if (ar.getState() == AudioRecord.STATE_INITIALIZED) break;
                try { ar.release(); } catch (Throwable ignored) {}
                ar = null;
            } catch (Throwable ignored) { ar = null; }
        }
        if (ar == null) { lastRecordError = "mic"; return null; }
        // Phone ke apne sudhaar: AGC halki awaaz badhaye, shor kate.
        try {
            int sid = ar.getAudioSessionId();
            if (android.media.audiofx.AutomaticGainControl.isAvailable()) {
                android.media.audiofx.AutomaticGainControl agc =
                        android.media.audiofx.AutomaticGainControl.create(sid);
                if (agc != null) agc.setEnabled(true); // v7.39 halki awaaz upar, shabd saaf
            }
            if (android.media.audiofx.NoiseSuppressor.isAvailable()) {
                android.media.audiofx.NoiseSuppressor ns =
                        android.media.audiofx.NoiseSuppressor.create(sid);
                if (ns != null) ns.setEnabled(true); // v7.39 shor kate, awaaz saaf sune
            }
            // AEC nahi: halki awaaz ke shabd kaat deta tha (v7.30).
        } catch (Throwable ignored) {}
        recorder = ar;
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        // Bolne se pehle ka 300 ms bhi rakho — pehla shabd na kate.
        java.util.ArrayDeque<byte[]> preRoll = new java.util.ArrayDeque<>();
        short[] buf = new short[800]; // 50 ms
        double gain = 1.0; // raw, aakhir me normalize hoga
        // v6.2: noise 220 se shuru tha to pehli threshold 660 ho
        // jati thi — halki awaaz "bola hi nahi" ban jati thi aur
        // fallback bhi nahi chalta tha. Ab neeche se shuru, jaldi
        // asli shor ke hisaab se set hota hai.
        double noise = 120;
        double maxRms = 0;
        boolean speech = false;
        long speechMs = 0, silenceMs = 0, totalMs = 0, lastLevelAt = 0;
        try {
            ar.startRecording();
            if (ar.getRecordingState()
                    != AudioRecord.RECORDSTATE_RECORDING) {
                lastRecordError = "mic";
                return null;
            }
            while (gen == sessionGen && recording) {
                if (stopAndSend) break;
                int n = ar.read(buf, 0, buf.length);
                if (n <= 0) {
                    if (n == AudioRecord.ERROR_INVALID_OPERATION
                            || n == AudioRecord.ERROR_BAD_VALUE) break;
                    continue;
                }
                long frameMs = n * 1000L / RATE;
                totalMs += frameMs;
                double sum = 0;
                for (int i = 0; i < n; i++)
                    sum += (double) buf[i] * buf[i];
                double rms = Math.sqrt(sum / n);
                if (rms > maxRms) maxRms = rms;
                if (!speech && rms < noise * 2.2)
                    noise = noise * 0.88 + rms * 0.12;
                // Halki awaaz bhi speech hai: pehle 420/3x tha,
                // aam-dheere bolne par pakadta hi nahi tha.
                boolean loud = rms > Math.max(135, noise * 2.1);
                // Bolna shuru ho jaye to halke shabd bhi bolna
                // hi hain — beech me kaat kar aadha command nahi.
                boolean softSpeech = speech
                        && rms > Math.max(80, noise * 1.4);
                if (loud || softSpeech) {
                    speech = true;
                    speechMs += frameMs;
                    silenceMs = 0;
                } else if (speech) {
                    silenceMs += frameMs;
                }
                // Halki awaaz khud badhe, tez phate nahi.
                if (rms > 90) {
                    // Phone ka AGC bhi chalta hai; dohra tez gain
                    // awaaz phad deta tha. Halka, dheere badlo.
                    // v7.28: AGC ke upar tez gain awaaz phad
                    // deta tha, shabd galat bante the. Halka gain.
gain = 1.0; // beech me gain badalna awaaz phadta tha
                }
                byte[] frame = new byte[n * 2];
                for (int i = 0; i < n; i++) {
                    double v = buf[i] * gain;
                    if (v > 30000) v = 30000 + (v - 30000) * 0.1;
                    else if (v < -30000) v = -30000 + (v + 30000) * 0.1;
                    short s = (short) Math.max(-32767,
                            Math.min(32767, Math.round(v)));
                    frame[i * 2] = (byte) (s & 0xff);
                    frame[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
                }
                if (!speech) {
                    preRoll.addLast(frame);
                    while (preRoll.size() > 14) preRoll.pollFirst(); // 700ms pehla shabd
                } else {
                    while (!preRoll.isEmpty()) {
                        byte[] p = preRoll.pollFirst();
                        pcm.write(p, 0, p.length);
                    }
                    pcm.write(frame, 0, frame.length);
                }
                long nowMs = System.currentTimeMillis();
                if (nowMs - lastLevelAt > 60) {
                    lastLevelAt = nowMs;
                    float lvl = (float) Math.max(0,
                            Math.min(1, rms * gain / 10000.0));
                    UI.post(() -> { if (gen == sessionGen)
                        listener.onLevel(lvl); });
                }
                // Chhota jawab ("haan", "nahi") 300 ms se kam hota
                // hai — purani shart par woh 15 second atka rehta tha.
                if (speech && speechMs >= 100 && silenceMs >= (speechMs < 700 ? 1400 : 1800)) break; // poori baat, aadha nahi
                if (!speech && totalMs >= 7000) break;
                if (totalMs >= 45000) break; // lambi command
            }
        } catch (Throwable ignored) {
        } finally {
            try { ar.stop(); } catch (Throwable ignored) {}
            try { ar.release(); } catch (Throwable ignored) {}
            if (recorder == ar) recorder = null;
        }
        if (gen != sessionGen) return null;
        if (!speech || pcm.size() < RATE / 5) {
            // Awaaz thi par pakdi nahi gayi (bahut halki) to ye
            // khamoshi nahi hai — caller Google se dobara sunega.
            if (maxRms > Math.max(170, noise * 2.0))
                lastRecordError = "unclear";
            return null;
        }
        return wav(VoiceFix.normalizePcm(pcm.toByteArray()));
    }

    /** 16 kHz mono 16-bit PCM -> WAV (Gemini audio/wav). */
    static byte[] wav(byte[] pcm) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int dataLen = pcm == null ? 0 : pcm.length;
        writeAscii(out, "RIFF");
        writeIntLE(out, 36 + dataLen);
        writeAscii(out, "WAVEfmt ");
        writeIntLE(out, 16);
        writeShortLE(out, 1);          // PCM
        writeShortLE(out, 1);          // mono
        writeIntLE(out, RATE);
        writeIntLE(out, RATE * 2);     // byte rate
        writeShortLE(out, 2);          // block align
        writeShortLE(out, 16);         // bits
        writeAscii(out, "data");
        writeIntLE(out, dataLen);
        if (pcm != null) out.write(pcm, 0, pcm.length);
        return out.toByteArray();
    }
    private static void writeAscii(ByteArrayOutputStream o, String s) {
        byte[] b = s.getBytes(StandardCharsets.US_ASCII);
        o.write(b, 0, b.length);
    }
    private static void writeIntLE(ByteArrayOutputStream o, int v) {
        o.write(v & 0xff); o.write((v >> 8) & 0xff);
        o.write((v >> 16) & 0xff); o.write((v >> 24) & 0xff);
    }
    private static void writeShortLE(ByteArrayOutputStream o, int v) {
        o.write(v & 0xff); o.write((v >> 8) & 0xff);
    }

    /** Placeholder/garbled transcript kabhi command nahi banega. */
    static boolean isPlaceholder(String text) {
        return VoiceFix.isPlaceholder(text);
    }

    private static String todayKey() {
        return new java.text.SimpleDateFormat("yyyyMMdd",
                java.util.Locale.US).format(new java.util.Date());
    }
    private static String[] models(Context app) {
        // v7.30 sunna sabse pehle: bada flash model hamesha
        // pehle. Purana "jo chala wahi pehle" lite ko pehle
        // le aata tha aur wahi galat type karta tha. Flash ki
        // roz-limit lage to us din lite pehle, kal phir flash.
        String[] all = {"gemini-2.5-flash", "gemini-3.5-flash-lite",
                "gemini-3.1-flash-lite", "gemini-2.5-flash-lite"};
        try {
            SharedPreferences p = app.getSharedPreferences(
                    "shri", Context.MODE_PRIVATE);
            if (todayKey().equals(p.getString(
                    "gemini_flash_limit_day", "")))
                return new String[]{all[1], all[2], all[3], all[0]};
        } catch (Throwable ignored) {}
        return all;
    }

    private static String transcribe(Context app, int gen, String apiKey,
                                     String contextHint, byte[] wav)
            throws Exception {
        if (apiKey == null || apiKey.trim().isEmpty()) return null;
        String prompt = "Ye ek Hindi voice assistant ko bola gaya chhota "
                + "command/sawal hai. Audio ko dhyaan se sunkar sirf wahi "
                + "text likho jo asal me bola gaya hai. Hindi/Hinglish "
                + "ko Roman Hinglish me likho (jaise 'youtube kholo', "
                + "'papa ko message bhejo') — Devanagari mat likho, "
                + "app/naam English spelling me rakho. Naam (jaise Kanha, Papa, "
                + "Bank of India) aur app naam (WhatsApp, YouTube, "
                + "Telegram) sahi pehchano. Halki, tez ya ajeeb awaaz ho "
                + "tab bhi asal shabd pakdo. Apni taraf se koi shabd, "
                + "jawab ya explanation mat jodo. Sirf transcript do. "
                + "Aam command shabd sahi pehchano: search karo, "
                + "profile, id, follow, reel, story, Modi ji, BJP, "
                + "Instagram. 'search' ko kharch/rohini jaisa kabhi "
                + "mat likho. Naam, @handle, number aur app naam "
                + "bilkul exact rakho, apne se badlo mat. Context me "
                + "screen par dikhe naam diye hon to awaaz unse "
                + "milti ho wahi naam likho. "
                + "Aadhi baat kategi nahi — poora jumla suno. "
                + "'haan', 'nahi', 'band karo', 'scroll karte raho' "
                + "jaise chhote shabd bhi exact likho. Aam naam: "
                + "a1mau, Sumit Yadav, sumyadav477, SMSumit06, "
                + "Bank of India, Bank of Baroda. "
                + "Agar kuch samajh hi na aaye to sirf [UNCLEAR] likho."
                + (contextHint == null || contextHint.trim().isEmpty()
                        ? "" : "\nContext (matlab samajhne ke liye, "
                                + "transcript me mat jodo): "
                                + contextHint.trim());
        String b64 = Base64.encodeToString(wav, Base64.NO_WRAP);
        // Kul 10 second: der lage to caller usi baar Google par
        // switch karega. Pehle 16 second tak atka rehta tha, phir
        // bhi dobara bolna padta tha.
        long deadline = System.currentTimeMillis() + 28000; // model fail ho to agla bhi try ho, aadha na ruke
        for (String model : models(app)) {
            if (gen != sessionGen) return null;
            long remain = deadline - System.currentTimeMillis();
            if (remain < 3000) break;
            HttpURLConnection c = null;
            try {
                JSONObject inline = new JSONObject()
                        .put("mime_type", "audio/wav")
                        .put("data", b64);
                JSONArray parts = new JSONArray()
                        .put(new JSONObject().put("text", prompt))
                        .put(new JSONObject().put("inline_data", inline));
                JSONObject body = new JSONObject()
                        .put("contents", new JSONArray().put(
                                new JSONObject().put("parts", parts)))
                        .put("generationConfig", new JSONObject()
                                .put("maxOutputTokens", 320)
                                .put("temperature", 0));
                c = (HttpURLConnection) new URL(
                        "https://generativelanguage.googleapis.com/v1beta/models/"
                                + model + ":generateContent").openConnection();
                conn = c;
                c.setRequestMethod("POST");
                c.setConnectTimeout((int) Math.min(4000,
                        Math.max(1000, remain / 3)));
                c.setReadTimeout((int) Math.min(14000,
                        Math.max(1000, remain)));
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("x-goog-api-key", apiKey.trim());
                try (OutputStream os = c.getOutputStream()) {
                    os.write(body.toString()
                            .getBytes(StandardCharsets.UTF_8));
                }
                int code = c.getResponseCode();
                InputStream in = code >= 200 && code < 300
                        ? c.getInputStream() : c.getErrorStream();
                String resp = in == null ? "" : readAll(in);
                if (code >= 200 && code < 300) {
                    String text = parseText(resp);
                    if (text != null && !text.trim().isEmpty()) {
                        try {
                            app.getSharedPreferences("shri",
                                    Context.MODE_PRIVATE).edit()
                                    .putString("gemini_audio_model_ok", model)
                                    .remove("gemini_key_bad")
                                    .putBoolean("gemini_key_ok", true)
                                    .apply();
                        } catch (Throwable ignored) {}
                        String clean = text.trim()
                                .replaceAll("(?i)^(transcript|text|suna)\\s*:\\s*", "")
                                .replaceAll("^[\"'“”]+|[\"'“”]+$", "")
                                .replaceAll("[*_`#]+", "").trim();
                        return isPlaceholder(clean) ? "[UNCLEAR]" : clean;
                    }
                }
                if (code == 401 || code == 403) {
                    try {
                        app.getSharedPreferences("shri",
                                Context.MODE_PRIVATE).edit()
                                .putBoolean("gemini_key_bad", true)
                                .putBoolean("gemini_key_ok", false).apply();
                    } catch (Throwable ignored) {}
                    return null;
                }
                if (code == 429 && model.equals("gemini-2.5-flash")) {
                    try {
                        app.getSharedPreferences("shri",
                                Context.MODE_PRIVATE).edit()
                                .putString("gemini_flash_limit_day",
                                        todayKey()).apply();
                    } catch (Throwable ignored) {}
                }
                // 429 = is model ki limit khatm; 400 = model audio na
                // le — agla model try karo, user atka na rahe.
            } catch (Throwable ignored) {
            } finally {
                if (conn == c) conn = null;
                if (c != null) try { c.disconnect(); }
                        catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static String parseText(String resp) {
        try {
            JSONArray cand = new JSONObject(resp).optJSONArray("candidates");
            if (cand == null || cand.length() == 0) return null;
            JSONObject content = cand.getJSONObject(0)
                    .optJSONObject("content");
            if (content == null) return null;
            JSONArray parts = content.optJSONArray("parts");
            if (parts == null) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length(); i++)
                sb.append(parts.optJSONObject(i) == null ? ""
                        : parts.optJSONObject(i).optString("text", ""));
            return sb.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return out.toString("UTF-8");
    }
}
