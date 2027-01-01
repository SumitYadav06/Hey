package com.prabhu.heyshri;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Voice samajhna enhance (v5.6) — pure Java, testable.
 *
 * Chhota offline Hindi model English app-naam aur tez/halki awaaz me
 * aksar galat type kar deta hai ("yutub kholo", "papa ko mesage").
 * Vosk grammar se shabd-list dene par sirf wahi shabd sunai denge,
 * free baatcheet/message text toot jayega — isliye shabd-list yahan
 * sudhaar ke liye hai:
 *  1. Suna text command-shabdon se mila kar halki galti sudhaaro.
 *  2. Recognizer ke kai alternatives me se sabse sahi command chuno.
 *  3. Text phir bhi ajeeb lage to looksGarbled() dimag (Gemini) ko
 *     bhejega, jo asal matlab guess karke sahi command chalata hai.
 */
public final class VoiceFix {
    private VoiceFix() {}

    /** Recording saaf karo (v7.39): peeche/aage ki khamoshi
     *  kaato, phir RMS hisaab se awaaz uthao — ek tez click
     *  peak ban kar poori awaaz dabaa deta tha, wahi galat
     *  type ki badi wajah thi. Tez hissa soft-clip, phatega nahi. */
    static byte[] normalizePcm(byte[] pcm) {
        if (pcm == null || pcm.length < 2) return pcm;
        byte[] trimmed = trimSilence(pcm);
        int n = trimmed.length / 2;
        int[] vals = new int[n];
        long sum = 0;
        for (int i = 0; i < n; i++) {
            int v = (trimmed[i*2] & 0xff) | (trimmed[i*2+1] << 8);
            if (v > 32767) v -= 65536;
            vals[i] = v; sum += v;
        }
        int dc = (int) (sum / Math.max(1, n));
        // Sirf bolne wale hisso ka RMS (10ms frame), khamoshi
        // gain ko bigaadti thi.
        int frame = 160;
        double loudSum = 0; int loudFrames = 0;
        for (int f = 0; f + frame <= n; f += frame) {
            double fs = 0;
            for (int i = f; i < f + frame; i++) {
                double d = vals[i] - dc;
                fs += d * d;
            }
            double rms = Math.sqrt(fs / frame);
            if (rms > 250) { loudSum += rms * rms; loudFrames++; }
        }
        double rms;
        if (loudFrames == 0) {
            double fs = 0;
            for (int i = 0; i < n; i++) {
                double d = vals[i] - dc;
                fs += d * d;
            }
            rms = Math.sqrt(fs / Math.max(1, n));
            if (rms < 120) return trimmed;
        } else rms = Math.sqrt(loudSum / loudFrames);
        double gain = Math.max(0.7, Math.min(10.0, 6500.0 / rms));
        byte[] out = new byte[trimmed.length];
        for (int i = 0; i < n; i++) {
            double v = (vals[i] - dc) * gain;
            // soft clip: tez awaaz phate nahi, shabd saaf rahe
            double c = v / 30000.0;
            double soft = c / (1.0 + Math.abs(c)) * 1.6;
            int sv = (int) Math.max(-32767, Math.min(32767,
                    Math.round(soft * 30000.0)));
            out[i*2] = (byte) (sv & 0xff);
            out[i*2+1] = (byte) ((sv >> 8) & 0xff);
        }
        return out;
    }

    /** Aage/peeche ki lambi khamoshi kaato, 150ms rakho taaki
     *  pehla/aakhri shabd na kate (16kHz mono 16-bit). */
    static byte[] trimSilence(byte[] pcm) {
        if (pcm == null || pcm.length < 640) return pcm;
        int n = pcm.length / 2;
        int frame = 160; // 10ms
        int frames = n / frame;
        double[] rms = new double[frames];
        double max = 0;
        for (int f = 0; f < frames; f++) {
            double fs = 0;
            for (int i = f * frame; i < (f + 1) * frame; i++) {
                int v = (pcm[i*2] & 0xff) | (pcm[i*2+1] << 8);
                if (v > 32767) v -= 65536;
                fs += (double) v * v;
            }
            rms[f] = Math.sqrt(fs / frame);
            if (rms[f] > max) max = rms[f];
        }
        if (max < 250) return pcm;
        double th = Math.max(180, max * 0.06);
        int first = 0, last = frames - 1;
        while (first < frames && rms[first] < th) first++;
        while (last > first && rms[last] < th) last--;
        int pad = 15; // 150ms
        int start = Math.max(0, first - pad) * frame;
        int end = Math.min(n, (last + 1 + pad) * frame);
        if (end - start < frame * 10) return pcm;
        byte[] out = new byte[(end - start) * 2];
        System.arraycopy(pcm, start * 2, out, 0, out.length);
        return out;
    }

    /** Recognizer ko pehle se diye naam/app shabd (bias) —
     *  bolne par wahi sahi type ho, galat na bane (v7.39). */
    static final String[] BIAS_WORDS = {
            "Hey Siri", "Hey Shri", "Hey Max", "YouTube", "WhatsApp",
            "Telegram", "Facebook", "Instagram", "Chrome", "Google",
            "subscribe", "unsubscribe", "follow", "unfollow", "reel",
            "story", "highlight", "profile", "search karo", "kholo",
            "chalao", "bhejo", "band karo", "scroll karo", "like karo",
            "message bhejo", "call karo", "gana chalao", "Papa", "Mummy",
            "Kanha", "Modi ji", "BJP", "Sumit Yadav",
            "Bank of India", "Bank of Baroda", "incognito", "screenshot",
            "notification", "mausam", "alarm", "reminder", "torch",
            "volume", "brightness", "settings", "camera", "gallery"
    };

    /** Command shabd-list: app naam + kaam ke shabd + aam contact. */
    static final String[] VOCAB = {
            "youtube", "whatsapp", "telegram", "facebook", "instagram",
            "chrome", "camera", "gallery", "settings", "gmail", "maps",
            "spotify", "snapchat", "netflix", "amazon", "flipkart",
            "paytm", "phonepe", "calculator", "calendar", "contacts",
            "message", "call", "gana", "song", "video", "music",
            "subscribe", "channel", "search", "google", "torch",
            "alarm", "timer", "reminder", "mausam", "photo",
            "screenshot", "notification", "battery", "volume",
            "brightness", "wifi", "bluetooth", "hotspot", "screen",
            "kholo", "chalao", "bhejo", "band", "karo", "batao",
            "padho", "likho", "sunao", "lagao", "bajao", "dikhao",
            "papa", "mummy", "bhai", "didi", "behen", "dost",
            "chacha", "mama", "dada", "dadi", "nana", "nani",
            "hindi", "romantic", "punjabi", "bhajan", "lofi",
            "incognito", "mode",
            "siri", "shri", "boss", "namaste", "dhanyavaad",
            "samay", "tarikh", "khabar", "joke", "shayari",
            "hospital", "number", "profile", "chat", "sms",
            "modi", "bjp", "id", "follow", "unfollow", "reel",
            "like", "story", "highlight", "owner", "sumit",
    };

    /** Devanagari galat-sune roop jo parser map me nahi hain. */
    private static final Map<String, String> DEV_FIX = new LinkedHashMap<>();
    static {
        String[][] p = {
                {"वोट्सएप", "whatsapp"}, {"वाटसएप", "whatsapp"},
                {"वट्सएप", "whatsapp"}, {"व्हाट्सअप", "whatsapp"},
                {"यू ट्यूब", "youtube"}, {"यु ट्यूब", "youtube"},
                {"यूटूब", "youtube"}, {"युट्यूब", "youtube"},
                {"टेलिग्राम", "telegram"}, {"टेलीग्राम", "telegram"},
                {"फेस बुक", "facebook"}, {"फेसबुक", "facebook"},
                {"इन्स्टाग्राम", "instagram"}, {"इंस्टाग्राम", "instagram"},
                {"मैसेज", "message"}, {"मेसेज", "message"},
                {"मसेज", "message"}, {"मैसैज", "message"},
                {"सब्सक्राइब", "subscribe"}, {"सबस्क्राइब", "subscribe"},
                {"चैनल", "channel"}, {"गाना", "gana"}, {"गाने", "gana"},
                {"खोलो", "kholo"}, {"चलाओ", "chalao"}, {"भेजो", "bhejo"},
                {"पापा", "papa"}, {"मम्मी", "mummy"},
                {"बीजेपी", "bjp"}, {"सर्च", "search"},
                {"आईडी", "id"}, {"प्रोफाइल", "profile"},
                {"इंस्टा", "instagram"}, {"इन्स्टा", "instagram"},
                {"लाइक", "like"}, {"रील", "reel"}, {"ओपन", "open"},
                // v7.45 TinyASR Devanagari me sunega — aam command
                // shabd Roman me badlo taaki parser pakka samjhe.
                {"करो", "karo"}, {"और", "aur"}, {"पर", "par"},
                {"देखो", "dekho"}, {"लगाओ", "lagao"}, {"चालू", "chalu"},
                {"बंद", "band"}, {"स्क्रीन", "screen"}, {"वीडियो", "video"},
                {"फॉलो करो", "follow karo"}, {"सब्सक्राइब करो", "subscribe karo"},
                {"फॉलो", "follow"}, {"स्टेटस", "status"},
                {"instagaram", "instagram"}, {"instgram", "instagram"},
                {"insta gram", "instagram"}, {"watsapp", "whatsapp"},
                {"whats aap", "whatsapp"}, {"yutub", "youtube"},
        };
        for (String[] x : p) DEV_FIX.put(x[0], x[1]);
    }

    /**
     * Suna text halka sudhaaro: har shabd ko shabd-list se milao,
     * ek-do akshar ki galti ho to sahi shabd rakho. Asal naam/text
     * (message body, gaane ka naam) bigadne se bachane ke liye niyam
     * sakht hain: chhota shabd (<4) kabhi nahi, pehla akshar wahi,
     * doori lambai ke hisaab se.
     */
    public static String correct(String heard) {
        if (heard == null) return "";
        String t = heard.trim();
        if (t.isEmpty()) return t;
        for (Map.Entry<String, String> e : DEV_FIX.entrySet())
            t = t.replace(e.getKey(), e.getValue());
        String[] words = t.split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String w : words) {
            String lw = w.toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9]", "");
            String fixed = lw.isEmpty() ? w : fixWord(lw);
            if (out.length() > 0) out.append(' ');
            // Sirf tab badlo jab sudhaar asal me hua ho; warna asal
            // shabd jaisa tha waisa (Devanagari text na toote).
            out.append(fixed.equals(lw) ? w : fixed);
        }
        return out.toString().trim();
    }

    /** Asal shabd jo shabd-list ke paas hain par badle nahi jayenge:
     *  "bank" -> "band", "nahi" -> "nani", "time" -> "timer" ban
     *  jata tha, sahi suna command bhi bigad jata tha (v6.2). */
    private static final java.util.Set<String> PROTECTED =
            new java.util.HashSet<>(java.util.Arrays.asList(
                    "bank", "time", "date", "play", "open", "good",
                    "morning", "night", "sorry", "thank", "thanks",
                    "hello", "india", "kanha", "nahi", "haan", "aana",
                    "mera", "meri", "mere", "kaun", "kaisa", "kaisi",
                    "abhi", "phir", "theek", "accha", "sahi", "galat",
                    "ghar", "khana", "paani", "sona", "jaana",
                    // v6.4: ye asal shabd hain, sudhaar inhe bigaad
                    // deta tha — baad->band (reminder cancel!), gaya->
                    // gana, guna->gana (calc toota), mami->mama aur
                    // chachi->chacha (galat contact ko call!).
                    "baad", "gaya", "gayi", "guna", "mami", "chachi",
                    "chal", "raha", "rahi", "hu", "hoon", "bazaar",
                    "bazar", "dawai", "minute", "ghanta", "kal", "aaj",
                    "dost", "khud", "kisi", "koi", "naam", "follow",
                    // v7.11: "incognito mood" me mood = mode hai,
                    // sudhaar use kisi aur shabd me na badle.
                    "mood", "mode", "incognito", "search", "profile",
                    "modi", "bjp", "instagram", "follow", "reel"));

    private static String fixWord(String w) {
        // ID/username wala token (ank, @, _, .) kabhi mat badlo —
        // user har baar alag ID test karta hai, naam bigadna hi
        // "galat profile" ki jad hai (v7.44).
        if (w.matches(".*[0-9@_.].*")) return w;
        if (PROTECTED.contains(w)) return w;
        for (String v : VOCAB) if (v.equals(w)) return w;
        // Jude hue shabd: "youtubekholo" -> "youtube kholo"
        for (String v : VOCAB) {
            if (w.length() > v.length() + 3 && w.startsWith(v)) {
                String rest = w.substring(v.length());
                for (String v2 : VOCAB)
                    if (v2.equals(rest)) return v + " " + v2;
            }
        }
        if (w.length() < 4) return w;
        String best = null;
        int bestD = 3;
        for (String v : VOCAB) {
            if (v.charAt(0) != w.charAt(0)) continue;
            // Lamba shabd (youtube/whatsapp) do akshar kat kar bhi
            // wahi hota hai: "yutub", "watsap".
            int maxDist = (w.length() >= 7 || (v.length() >= 7 && w.length() >= 5))
                    ? 2 : 1;
            if (Math.abs(v.length() - w.length()) > maxDist) continue;
            int d = distance(w, v);
            if (d <= maxDist && d < bestD) { bestD = d; best = v; }
        }
        return best == null ? w : best;
    }

    static int distance(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost);
            }
            int[] tmp = prev; prev = cur; cur = tmp;
        }
        return prev[b.length()];
    }

    /** Ek alternative kitna "sahi command" lagta hai. */
    public static int score(String text) {
        if (text == null || text.trim().isEmpty()) return -100;
        String c = correct(text);
        CommandParser.Result r = CommandParser.parse(c);
        int s = 0;
        switch (r.action) {
            case "UNKNOWN": s -= 30; break;
            case "CHAT": s -= 10; break;
            case "OPEN_APP_BY_NAME": s += 5; break;
            case "WEB_SEARCH": s += 8; break;
            default: s += 40; break;
        }
        String n = " " + CommandParser.normalize(c) + " ";
        for (String v : VOCAB) if (n.contains(" " + v + " ")) s += 3;
        return s;
    }

    /**
     * Recognizer ke alternatives me se sabse sahi chuno (sudhaar ke
     * saath). Pehla wala saaf command ho to wahi — intezaar nahi.
     */
    public static String bestOf(List<String> alts) {
        if (alts == null || alts.isEmpty()) return "";
        String best = "";
        int bestS = Integer.MIN_VALUE;
        for (String a : alts) {
            if (a == null || a.trim().isEmpty()) continue;
            int s = score(a);
            if (s > bestS) { bestS = s; best = correct(a); }
        }
        return best;
    }

    /**
     * Sudhaar ke baad bhi text ajeeb lage to dimag se matlab
     * guess karwana chahiye. Saaf command par false — turant chalao.
     */
    public static boolean looksGarbled(String raw, CommandParser.Result r) {
        if (raw == null || raw.trim().isEmpty() || r == null) return false;
        if (r.action.equals("UNKNOWN")) return true;
        String c = correct(raw);
        // Sudhaar se matlab badal gaya aur ab bhi saaf command nahi:
        // asal matlab dimag guess kare.
        boolean nearMiss = !CommandParser.normalize(c)
                .equals(CommandParser.normalize(raw));
        if (r.action.equals("CHAT") && nearMiss) return true;
        if (r.action.equals("WEB_SEARCH") && nearMiss) return true;
        if (r.action.equals("OPEN_APP_BY_NAME")) {
            String arg = r.arg == null ? "" : r.arg.trim();
            // App-naam command-shabd ke paas ho par exact na ho
            // ("yutub" jaisa) to guess; asal installed app ka naam
            // ho to seedha kholo, dimag ka intezaar nahi.
            for (String w : arg.toLowerCase(Locale.ROOT).split("\\s+")) {
                if (w.length() < 4) continue;
                for (String v : VOCAB) {
                    if (v.equals(w)) continue;
                    if (v.charAt(0) == w.charAt(0)
                            && distance(w, v) <= ((w.length() >= 7
                                    || (v.length() >= 7 && w.length() >= 5)) ? 2 : 1))
                        return true;
                }
            }
        }
        return false;
    }

    /**
     * Placeholder kabhi execute/search nahi hoga (v6.0 screenshot):
     * dimag ne "WhatsApp par <naam> search karo" likh diya tha aur
     * app ne Google par '<naam>' search kar diya. Aisa command aaye
     * to rok kar saaf sawal poochho.
     */
    public static boolean isPlaceholder(String text) {
        if (text == null) return true;
        String t = text.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty() || t.contains("<") || t.contains(">")
                || t.contains("[unclear]") || t.contains("{")
                || t.contains("}")) return true;
        // Bina bracket ke bhi: "whatsapp par naam search karo" jaisa
        // adhoora command asal naam nahi hai.
        // v6.4: "youtube par channel naam subscribe karo" (6 shabd)
        // lambai ki shart se nikal jata tha aur "naam" search hota tha.
        if ((t.contains("search") || t.contains("kholo")
                || t.contains("open") || t.contains("subscribe")
                || t.contains("follow"))
                && t.matches(".*\\b(channel naam|naam|name)\\b.*"))
            return true;
        return t.matches(".*\\b(kuch|koi)\\b.*")
                && t.split("\\s+").length <= 5
                && (t.contains("search") || t.contains("kholo")
                        || t.contains("open") || t.contains("subscribe"));
    }

    /**
     * Suna hua sach me garbled/fragment hai (v6.0 screenshot):
     * "बॉश कुरूप उपनगरों", "का नाम" — inpar Google search garbage
     * kabhi nahi, saaf sawal poochho aur mic khud on karo.
     * Asal sawal/baatcheet ("kahani sunao", "kya tum gana chala
     * sakti ho") garbled NAHI hai — woh dimag ko jayegi.
     */
    public static boolean isGarbledFragment(String raw) {
        if (raw == null || raw.trim().isEmpty()) return false;
        String s = CommandParser.stripWake(
                CommandParser.normalize(raw));
        if (s.isEmpty()) return true;
        // Adhoora tukda: sirf jodne wale shabd bache hain.
        if (s.matches("ka naam|ki naam|ke naam|ka|ki|ke|ko|par|mein|"
                + "naam|wala|wali|ye|yeh|wo|woh|us|is|aur|bhi"))
            return true;
        CommandParser.Result r = CommandParser.parse(raw);
        if (!r.action.equals("UNKNOWN")) return false;
        // Normalize ke baad bhi Devanagari bacha hai aur koi pehchana
        // command/sawal shabd nahi — recognizer ne kuch aur hi suna.
        boolean devanagari = s.matches(".*[\\u0900-\\u097F].*");
        String padded = " " + s + " ";
        boolean known = false;
        for (String v : VOCAB)
            if (padded.contains(" " + v + " ")) { known = true; break; }
        boolean question = padded.contains(" kya ")
                || padded.contains(" kaun ") || padded.contains(" kab ")
                || padded.contains(" kaise") || padded.contains(" kyun")
                || padded.contains(" kahani ") || padded.contains(" sunao ")
                || padded.contains(" batao ") || padded.contains(" sakti ")
                || padded.contains(" sakte ");
        if (devanagari && !known && !question) return true;
        // Chhota Latin naam/jawab ("Kanha", "dusra wala", "haan",
        // "arijit singh") garbled nahi hai — woh context/pending ka
        // jawab ya dimag ka sawal ho sakta hai. Placeholder rok
        // alag se hai, isliye Google garbage phir bhi nahi hoga.
        return false;
    }

    /** "Suna/samjha" kabhi nahi dikhega (v7.14, irritating hai)
     *  — status sirf chhota sa. */
    public static String sunaLabel(String heard, String understood) {
        return "Soch rahi hoon…";
    }


    static List<String> altsOf(String... a) {
        List<String> out = new ArrayList<>();
        for (String x : a) if (x != null && !x.trim().isEmpty()) out.add(x);
        return out;
    }
}
