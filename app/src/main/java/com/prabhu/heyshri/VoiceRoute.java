package com.prabhu.heyshri;

/**
 * Kaun sunega — ek jagah faisla (v6.0).
 *
 * User ke phone par Vosk offline (bada model) sabse best sun
 * raha hai (v6.9) — bas yahi model rakho. Gemini/Google sunna
 * peeche hai, sirf model taiyaar na ho/fail ho tab fallback.
 *  - "Hey Siri" wake hamesha Vosk se (background me server nahi
 *    sun sakta); wake ke baad command isi route se sunega.
 * Purane pref: "google" = best, "app" = offline.
 */
final class VoiceRoute {
    static final String GEMINI = "gemini";
    static final String GOOGLE = "google";
    static final String VOSK = "vosk";

    private VoiceRoute() {}

    static boolean isGemini(String method) {
        return "gemini".equals(method);
    }

    /** Online sunna chuna hai (Gemini ya Google) — wake settle time
     *  aur status ke liye. */
    static boolean isBest(String method) {
        return method == null || method.isEmpty()
                || "gemini".equals(method)
                || "best".equals(method) || "google".equals(method);
    }

    static String decide(String method, boolean online,
                         boolean googleAvailable, boolean voskReady) {
        return decide(method, online, googleAvailable, voskReady, false);
    }

    static String decide(String method, boolean online,
                         boolean googleAvailable, boolean voskReady,
                         boolean geminiReady) {
        // v7.26: chhota Vosk galat sunta tha, bada 1.5 GB model
        // nahi chahiye. Net ho to sabse sahi sunna pehle:
        // Gemini audio (key ho to), phir Google Hindi.
        // Net na ho tabhi Vosk offline. Wake shabd Vosk se hi.
        // v7.44: user ki chuni setting ka samman — pehle method
        // ignore hota tha, offline chuna ho tab bhi Gemini/Google
        // chalta tha aur fail par user ko pata hi nahi chalta tha.
        String m = method == null ? "" : method.trim().toLowerCase();
        if (m.equals("app") || m.equals("offline") || m.equals("vosk"))
            return VOSK;
        if (m.equals("google"))
            return (online && googleAvailable) ? GOOGLE : VOSK;
        if (online && geminiReady) return GEMINI;
        if (online && googleAvailable) return GOOGLE;
        return VOSK;
    }

    /** Screen par model ka naam nahi dikhega (v6.9) — saaf rakho. */
    static String label(String route) {
        // v7.44: kaun sun raha hai saaf dikhe, fallback chhupa na rahe.
        if (GOOGLE.equals(route)) return "Google se sun rahi hoon";
        if (GEMINI.equals(route)) return "Dimag se sun rahi hoon";
        if (VOSK.equals(route)) return "Offline sun rahi hoon";
        return "";
    }

    /** Hindi pehle, English dusra — ulta order tha to Google kabhi
     *  English me type kar deta tha, wahi galat type ki ek wajah. */
    static String[] additionalLanguages(String lang) {
        String l = (lang == null || lang.isEmpty()) ? "hi-IN" : lang;
        // v7.44: Hindi pehle, English dusra — "instagram open karo
        // aur <id> ko reel like karo" jaise Hinglish naam/ID sirf
        // Hindi me Devanagari ban kar bigad jate the.
        return l.equals("en-IN") ? new String[]{l}
                : new String[]{l, "en-IN"};
    }

    /** Ek raasta fail ho to dusra — mic band kabhi nahi.
     *  Gemini -> Google -> Vosk. */
    static String afterFailure(String failedRoute) {
        if (GEMINI.equals(failedRoute)) return GOOGLE;
        return GOOGLE.equals(failedRoute) ? VOSK : GOOGLE;
    }
}
