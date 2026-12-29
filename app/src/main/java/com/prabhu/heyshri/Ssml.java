package com.prabhu.heyshri;

import java.util.Locale;

/**
 * SSML awaaz (v7.17): Settings me ON karne par awaaz me
 * thahraav aur andaaz aayega — sawal par awaaz upar, khushi
 * par tez, aam jumle par halka thahraav. Cartesia ko asal
 * SSML-jaise tag (<break>, <speed>, <emotion>) jayenge;
 * phone ki offline awaaz par wahi asar pitch/pause se hoga.
 * Tag kabhi bolkar nahi padhe jayenge (stripTags).
 */
final class Ssml {
    private Ssml() {}

    /** SSML tag hatao — TTS tag na padhe. */
    static String stripTags(String text) {
        if (text == null) return "";
        return text.replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ").trim();
    }

    /** Cartesia ke liye SSML wala transcript. */
    static String wrapCartesia(String text) {
        String clean = stripTags(text);
        if (clean.isEmpty()) return clean;
        String emotion = clean.endsWith("?")
                ? "curiosity" : clean.endsWith("!")
                ? "positivity" : "calm";
        // Jumlon ke beech chhota thahraav, jaise asal bolna.
        String body = clean.replaceAll("([.!?।])\\s+",
                "$1 <break time=\"250ms\"/> ");
        return "<emotion value=\"" + emotion + "\"/>"
                + "<speed ratio=\"0.98\"/>" + body;
    }

    /** Offline awaaz: jumle ke hisaab se pitch ka farq. */
    static float pitchDelta(String sentence) {
        if (sentence == null) return 0f;
        String s = sentence.trim();
        if (s.endsWith("?")) return 0.08f;
        if (s.endsWith("!")) return 0.05f;
        String low = s.toLowerCase(Locale.ROOT);
        if (low.contains("ho gaya") || low.contains("badhaai")
                || low.contains("badhai")) return 0.04f;
        return 0f;
    }

    /** Offline awaaz: jumle ke hisaab se raftaar ka farq (v7.38
     *  natural): sawal halka dheere, khushi halki tez. */
    static float rateDelta(String sentence) {
        if (sentence == null) return 0f;
        String t = sentence.trim();
        if (t.endsWith("?")) return -0.03f;
        if (t.endsWith("!")) return 0.04f;
        if (t.length() > 90) return 0.02f;
        return 0f;
    }

    /** Offline awaaz: jumle ke baad thahraav (ms). */
    static long pauseMs(String sentence) {
        if (sentence == null) return 180;
        String s = sentence.trim();
        if (s.endsWith("?") || s.endsWith("!")) return 340;
        if (s.endsWith("।") || s.endsWith(".")) return 300;
        if (s.endsWith(",")) return 220;
        return 180;
    }
}
