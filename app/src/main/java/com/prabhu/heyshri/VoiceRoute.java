package com.prabhu.heyshri;

/**
 * Kaun sunega — ek jagah faisla.
 *
 * v7.45: TinyASR (Telegram ka open-source offline model, Hindi
 * ~30 MB pack) sabse pehle/default — Sumit ne Gemini try kiya,
 * achha nahi suna, har baar galat type hota tha. Naam/ID wala
 * command bhi pehle TinyASR se hi try hoga (screen ke naam
 * context-bias me jate hain).
 * Order: TinyASR -> Google -> Vosk offline -> Gemini sabse
 * aakhri backup (setting se band bhi ho sakta hai).
 * TinyASR pack taiyaar na ho (pehli baar download chal raha ho)
 * to us baar Google/Vosk sunega, mic band nahi hoga.
 * Wake shabd ab bhi Vosk se (background me halka hai).
 * Purane pref: "google" = Google pehle, "app"/"offline"/"vosk"
 * = Vosk pehle, "gemini"/"best"/khali = TinyASR pehle.
 */
final class VoiceRoute {
    static final String TINY = "tinyasr";
    static final String GEMINI = "gemini";
    static final String GOOGLE = "google";
    static final String VOSK = "vosk";

    private VoiceRoute() {}

    static boolean isGemini(String method) {
        return "gemini".equals(method);
    }

    /** Online sunna chuna hai — wake settle time ke liye.
     *  TinyASR offline hai, use settle nahi chahiye. */
    static boolean isBest(String method) {
        return "google".equals(method);
    }

    static String decide(String method, boolean online,
                         boolean googleAvailable, boolean voskReady) {
        return decide(method, online, googleAvailable, voskReady,
                false, false);
    }

    static String decide(String method, boolean online,
                         boolean googleAvailable, boolean voskReady,
                         boolean geminiReady) {
        return decide(method, online, googleAvailable, voskReady,
                geminiReady, false);
    }

    static String decide(String method, boolean online,
                         boolean googleAvailable, boolean voskReady,
                         boolean geminiReady, boolean tinyReady) {
        String m = method == null ? "" : method.trim().toLowerCase();
        // User ki chuni setting ka samman (v7.44).
        if (m.equals("app") || m.equals("offline") || m.equals("vosk"))
            return VOSK;
        if (m.equals("google"))
            return (online && googleAvailable) ? GOOGLE
                    : (tinyReady ? TINY : VOSK);
        // Default (tinyasr/gemini/best/khali): TinyASR pehle.
        if (tinyReady) return TINY;
        if (online && googleAvailable) return GOOGLE;
        return VOSK;
    }

    /** Kaun sun raha hai saaf dikhe, fallback chhupa na rahe. */
    static String label(String route) {
        if (TINY.equals(route)) return "TinyASR se sun rahi hoon";
        if (GOOGLE.equals(route)) return "Google se sun rahi hoon";
        if (GEMINI.equals(route)) return "Dimag se sun rahi hoon";
        if (VOSK.equals(route)) return "Offline sun rahi hoon";
        return "";
    }

    /** Hindi pehle, English dusra — Hinglish naam/ID ke liye. */
    static String[] additionalLanguages(String lang) {
        String l = (lang == null || lang.isEmpty()) ? "hi-IN" : lang;
        return l.equals("en-IN") ? new String[]{l}
                : new String[]{l, "en-IN"};
    }

    /** Ek raasta fail ho to dusra — mic band kabhi nahi.
     *  TinyASR -> Google -> Vosk -> Gemini (sabse aakhir). */
    static String afterFailure(String failedRoute) {
        if (TINY.equals(failedRoute)) return GOOGLE;
        if (GOOGLE.equals(failedRoute)) return VOSK;
        if (VOSK.equals(failedRoute)) return GEMINI;
        return TINY;
    }
}
