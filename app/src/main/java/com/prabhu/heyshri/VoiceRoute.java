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
        // Vosk taiyaar ho to hamesha wahi sunega (v6.9).
        if (voskReady) return VOSK;
        // Model download ho raha ho tab tak mic atke nahi:
        // Google/Gemini peeche se fallback.
        if (online && googleAvailable) return GOOGLE;
        if (online && geminiReady) return GEMINI;
        return VOSK;
    }

    /** Screen par model ka naam nahi dikhega (v6.9) — saaf rakho. */
    static String label(String route) {
        return "";
    }

    /** Hindi pehle, English dusra — ulta order tha to Google kabhi
     *  English me type kar deta tha, wahi galat type ki ek wajah. */
    static String[] additionalLanguages(String lang) {
        String l = (lang == null || lang.isEmpty()) ? "hi-IN" : lang;
        return new String[]{l, "hi-IN".equals(l) ? "en-IN" : "hi-IN"};
    }

    /** Ek raasta fail ho to dusra — mic band kabhi nahi.
     *  Gemini -> Google -> Vosk. */
    static String afterFailure(String failedRoute) {
        if (GEMINI.equals(failedRoute)) return GOOGLE;
        return GOOGLE.equals(failedRoute) ? VOSK : GOOGLE;
    }
}
