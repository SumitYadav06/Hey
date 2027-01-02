package com.prabhu.heyshri;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Photo/screen samajhna (v7.39) — user ki apni free Gemini key
 * se image dimag ko jati hai, jawab kam shabdon me Hindi me.
 * Koi naya paid API nahi, koi teesra awaaz-pehchan nahi.
 * Photo sirf user ke bolne par jati hai, save nahi hoti.
 */
final class VisionBrain {
    private VisionBrain() {}

    interface Listener {
        void onAnswer(String text);
        void onError(String why);
    }

    // v7.45: 3.5-flash-lite pehle, 2.5 sabse aakhir (retire reported).
    private static final String[] MODELS = {
            "gemini-3.5-flash-lite", "gemini-3.1-flash-lite",
            "gemini-2.5-flash-lite", "gemini-2.5-flash"};

    /** Bitmap ko chhota JPEG banao (tez + kam data). */
    static byte[] toJpeg(Bitmap bmp) {
        if (bmp == null) return null;
        try {
            Bitmap b = bmp;
            int max = 1024;
            if (b.getWidth() > max || b.getHeight() > max) {
                float scale = Math.min((float) max / b.getWidth(),
                        (float) max / b.getHeight());
                b = Bitmap.createScaledBitmap(b,
                        Math.max(1, Math.round(b.getWidth() * scale)),
                        Math.max(1, Math.round(b.getHeight() * scale)), true);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG, 82, out);
            return out.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    static Bitmap decode(byte[] bytes) {
        if (bytes == null) return null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
            int sample = 1;
            while (o.outWidth / sample > 1280
                    || o.outHeight / sample > 1280) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o2);
        } catch (Throwable t) {
            return null;
        }
    }

    static String promptFor(boolean screen, String question) {
        String base = screen
                ? "Ye phone ki screen ki photo hai. Screen par jo "
                  + "hai use samjho: kaun si app hai, kya likha/dikh "
                  + "raha hai, koi message ho to kaun kya keh raha hai."
                : "Ye ek photo hai. Photo me jo hai use samjho: "
                  + "kya/koun dikh raha hai, jagah, rang, koi likha "
                  + "text ho to woh bhi padho.";
        String q = question == null || question.trim().isEmpty()
                ? "2-3 chhoti line me batao."
                : "Is sawal ka jawab do: " + question.trim();
        return base + " " + q + " Jawab Hinglish me, kam shabdon me, "
                + "Boss ko seedha batao. Chehra pehchankar naam mat "
                + "batao — sirf jo dikh raha hai wahi batao. "
                + "Samajh na aaye to saaf bolo samajh nahi aaya.";
    }

    /** Chhota screenshot agent ke liye (tez, kam data). */
    static byte[] toJpegSmall(Bitmap bmp) {
        if (bmp == null) return null;
        try {
            Bitmap b = bmp;
            int max = 768;
            if (b.getWidth() > max || b.getHeight() > max) {
                float scale = Math.min((float) max / b.getWidth(),
                        (float) max / b.getHeight());
                b = Bitmap.createScaledBitmap(b,
                        Math.max(1, Math.round(b.getWidth() * scale)),
                        Math.max(1, Math.round(b.getHeight() * scale)), true);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG, 68, out);
            return out.toByteArray();
        } catch (Throwable t) { return null; }
    }

    /** Apna prompt + screenshot (phone-agent kadam, v7.48).
     *  Background thread par chalao. */
    static void askPrompt(String apiKey, byte[] jpeg, String prompt,
                          Listener listener) {
        askInner(apiKey, jpeg, prompt, listener);
    }

    /** Background thread par chalao. */
    static void ask(String apiKey, byte[] jpeg, boolean screen,
                    String question, Listener listener) {
        askInner(apiKey, jpeg, promptFor(screen, question), listener);
    }

    private static void askInner(String apiKey, byte[] jpeg,
                                 String prompt, Listener listener) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            listener.onError("key");
            return;
        }
        if (jpeg == null || jpeg.length == 0) {
            listener.onError("photo");
            return;
        }
        String b64 = Base64.encodeToString(jpeg, Base64.NO_WRAP);
        long deadline = System.currentTimeMillis() + 18000;
        for (String model : MODELS) {
            long remain = deadline - System.currentTimeMillis();
            if (remain < 3000) break;
            HttpURLConnection c = null;
            try {
                JSONObject inline = new JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", b64);
                JSONArray parts = new JSONArray()
                        .put(new JSONObject().put("text", prompt))
                        .put(new JSONObject().put("inline_data", inline));
                JSONObject body = new JSONObject()
                        .put("contents", new JSONArray().put(
                                new JSONObject().put("parts", parts)))
                        .put("generationConfig", new JSONObject()
                                .put("maxOutputTokens", 300)
                                .put("temperature", 0.2));
                c = (HttpURLConnection) new URL(
                        "https://generativelanguage.googleapis.com/v1beta/models/"
                                + model + ":generateContent").openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(5000);
                c.setReadTimeout((int) Math.min(15000, Math.max(3000, remain)));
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
                        listener.onAnswer(text.trim()
                                .replaceAll("[*_`#]+", "").trim());
                        return;
                    }
                }
                if (code == 401 || code == 403) {
                    listener.onError("key");
                    return;
                }
                // 429/400: agla model try karo
            } catch (Throwable ignored) {
            } finally {
                if (c != null) try { c.disconnect(); }
                        catch (Throwable ignored) {}
            }
        }
        listener.onError("api");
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
