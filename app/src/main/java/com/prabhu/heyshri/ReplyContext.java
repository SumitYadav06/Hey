package com.prabhu.heyshri;

import java.util.Locale;

/**
 * Reply-context (v7.22, original code, pure Java, testable).
 *
 * WhatsApp swipe-reply jaisa: Boss kisi purane message ko quote
 * karke bole to app samjhe usi ki baat ho rahi hai. Aadha command
 * pehle diya, baaki reply me diya — dono jodkar poora matlab.
 *   Quote: "reel play karo"      Reply: "aur like karo"
 *     -> "reel play karo aur like karo"
 *   Quote: "Modi ka instagram"   Reply: "usko follow kar do"
 *     -> "modi ko follow kar do"
 *   Quote: "instagram par modi ko" Reply: "follow kar do"
 *     -> "instagram par modi ko follow kar do"
 * Naya poora command ho to quote use zabardasti nahi jodega —
 * quote sirf dimag ke context me jayega.
 */
public final class ReplyContext {

    private ReplyContext() {}

    static String clean(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ");
    }

    private static String low(String s) {
        return " " + clean(s).toLowerCase(Locale.ROOT)
                .replaceAll("[।.!?]+$", "") + " ";
    }

    /** Baat adhuri chhodi gayi hai kya ("modi ko", "papa ko message"). */
    public static boolean isIncomplete(String text) {
        String t = clean(text).toLowerCase(Locale.ROOT)
                .replaceAll("[।.!?]+$", "").trim();
        if (t.isEmpty()) return false;
        if (t.endsWith("...") || t.endsWith("..")) return true;
        String[] ends = {" aur", " phir", " fir", " ko", " ka", " ki",
                " ke", " me", " mein", " par", " wala", " wali",
                " wale", " se", " bhi", " to", " matlab",
                " message", " call", " search", " open", " kholo",
                " और", " फिर", " को", " का", " की", " के", " में",
                " पर", " वाला", " वाली", " से", " भी"};
        for (String e : ends) if (t.endsWith(e)) return true;
        // Sirf naam/app bola, kaam bola hi nahi: "modi ka instagram"
        String l = low(t);
        boolean hasVerb = l.matches(".*\\b(karo|kar do|kholo|khol|open|"
                + "chalao|chala|lagao|bhejo|bhej|follow|unfollow|like|"
                + "subscribe|call|search|play|band|sunao|batao|dikhao|"
                + "करो|खोलो|चलाओ|लगाओ|भेजो|बताओ|दिखाओ)\\b.*");
        return !hasVerb && t.split("\\s+").length <= 5
                && (l.contains(" instagram ") || l.contains(" youtube ")
                    || l.contains(" whatsapp ") || l.contains(" telegram ")
                    || l.contains(" channel ") || l.contains(" profile ")
                    || l.contains(" reel ") || l.contains(" post "));
    }

    /** Reply akela adhura hai kya — quote ke bina matlab na bane. */
    public static boolean isFragment(String text) {
        String t = clean(text).toLowerCase(Locale.ROOT)
                .replaceAll("[।.!?]+$", "").trim();
        if (t.isEmpty()) return false;
        String l = low(t);
        String[] starts = {"aur ", "phir ", "fir ", "uske baad ",
                "isko ", "usko ", "ise ", "use ", "ye wala ", "yeh wala ",
                "wahi ", "wahi wala ", "iska ", "uska ", "isme ",
                "usme ", "is par ", "us par ", "aur bhi ",
                "और ", "फिर ", "उसको ", "इसको ", "वही ", "इसमें "};
        for (String s : starts) if (t.startsWith(s)) return true;
        // Chhota kaam-wala tukda: "like kar do", "follow karo",
        // "bhej do", "save kar lo" — kisko/kya, quote se milega.
        if (t.split("\\s+").length <= 4 && l.matches(
                ".*\\b(like|follow|unfollow|subscribe|unsubscribe|save|"
                + "share|comment|bhej|bhejo|kholo|khol|chalao|lagao|"
                + "band|delete|hatao|dabao|tap|click|kar do|karo|kar lo|"
                + "लाइक|फॉलो|भेज|खोलो|चलाओ|करो|कर दो)\\b.*")
                && !l.matches(".*\\b(youtube|whatsapp|instagram|"
                + "telegram|chrome|torch|alarm|timer|gana|song|"
                + "यूट्यूब|व्हाट्सएप|इंस्टाग्राम|टॉर्च|गाना)\\b.*"))
            return true;
        return false;
    }

    /** Quote se asal naam nikalo: "Modi ka instagram" -> "modi". */
    static String coreTarget(String quoted) {
        String t = clean(quoted).toLowerCase(Locale.ROOT)
                .replaceAll("[।.!?]+$", "").trim();
        t = t.replaceAll("\\b(instagram|youtube|whatsapp|telegram|"
                + "facebook|channel|profile|account|id|page|reel|post|"
                + "video|chat|number|ka|ki|ke|par|me|mein|wala|wali|"
                + "wale|इंस्टाग्राम|यूट्यूब|व्हाट्सएप|चैनल|प्रोफाइल|का|की|के|पर)\\b",
                " ").replaceAll("\\s+", " ").trim();
        return t;
    }

    /** Quote + reply jodkar poora command. Naya poora command ho
     *  to reply waisa hi wapas (quote context me alag jayega). */
    public static String combine(String quoted, String reply) {
        String q = clean(quoted);
        String r = clean(reply);
        if (q.isEmpty()) return r;
        if (r.isEmpty()) return q;
        String rl = r.toLowerCase(Locale.ROOT);

        // Assistant ne sawal poocha tha, Boss ne chhota jawab diya:
        // "Kaun sa gana sunna hai?" + "kesariya" -> gana chalao.
        String ql = q.toLowerCase(Locale.ROOT);
        if ((q.contains("?") || ql.contains("kaun sa")
                || ql.contains("kaunsi") || ql.contains("kiska")
                || ql.contains("kisko") || ql.contains("कौन"))
                && r.split("\\s+").length <= 5 && !isFragment(r)) {
            if (ql.contains("gana") || ql.contains("song")
                    || ql.contains("गाना"))
                return r + " gana chalao";
            if (ql.contains("message") || ql.contains("मैसेज"))
                return r + " ko message karo";
            if (ql.contains("call") || ql.contains("कॉल"))
                return r + " ko call karo";
            if (ql.contains("search"))
                return r + " search karo";
            // Baaki sawal: jawab hi asal baat hai, quote context me.
            return r;
        }

        // "usko/isko follow kar do" — pronoun ki jagah quote ka naam.
        if (rl.matches("^(usko|isko|use|ise|उसको|इसको)\\b.*")) {
            String core = coreTarget(q);
            if (!core.isEmpty())
                return core + " ko " + r.replaceFirst(
                        "(?i)^(usko|isko|use|ise|उसको|इसको)\\s+", "");
            return q + " " + r;
        }
        // "isme like kar do" / "is par comment karo" — quote hi jagah.
        if (rl.matches("^(isme|usme|is par|us par|इसमें)\\b.*"))
            return q + " " + r.replaceFirst(
                    "(?i)^(isme|usme|is par|us par|इसमें)\\s+", "");

        // Aadha + aadha, ya quote par chhota kaam jodna.
        if (isIncomplete(q) || isFragment(r)) return q + " " + r;

        // Poora naya command/sawal — quote zabardasti mat jodo.
        return r;
    }

    /** Dimag (Gemini/Groq) ko dene wala saaf context. */
    public static String contextForBrain(String quoted,
                                         boolean quotedFromUser) {
        String q = clean(quoted);
        if (q.isEmpty()) return "";
        return "Boss ne is purane message ko reply karke bola hai ("
                + (quotedFromUser ? "Boss ka message" : "tumhara message")
                + "): \"" + q + "\" — Boss ki ab wali baat isi ke "
                + "baare me hai, dono milakar samjho. ";
    }

    /** Bubble me dikhane ke liye chhota quote. */
    public static String shortQuote(String quoted) {
        String q = clean(quoted).replaceAll("\\s+", " ");
        return q.length() <= 60 ? q : q.substring(0, 57) + "…";
    }
}
