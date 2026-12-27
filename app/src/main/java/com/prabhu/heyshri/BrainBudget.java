package com.prabhu.heyshri;

import java.util.Locale;

/**
 * Free dimag der tak chale (v7.12): Gemini free key ki roz ki
 * limit (~500) aam baat par kharch na ho. Offline pehle, dimag
 * sirf mushkil sawal/command par. Chat ke liye 300 tak, uske
 * baad bachi limit sirf asal kaam (command/screen) ke liye.
 */
final class BrainBudget {
    static final int CHAT_DAILY_CAP = 300;
    static final int WORK_DAILY_CAP = 450;

    private BrainBudget() {}

    /** Ye action offline hi jawab dega — dimag kharch nahi. */
    static boolean offlineChat(String action) {
        if (action == null) return false;
        switch (action) {
            case "GREETING": case "HOW_ARE_YOU": case "IDENTITY":
            case "GOOD_MORNING": case "GOOD_NIGHT": case "THANKS":
            case "JOKE": case "SHAYARI":
                return true;
            default:
                return false;
        }
    }

    /** Aaj itni baar dimag chala — aur chal sakta hai kya.
     *  work=true matlab asal kaam (command/screen), chat nahi. */
    static boolean allow(int usedToday, boolean work) {
        return usedToday < (work ? WORK_DAILY_CAP : CHAT_DAILY_CAP);
    }

    /** Jawab cache karne layak sawal? Samay ke saath badalne
     *  wali baat (aaj/abhi/mausam/news/daam) cache kabhi nahi. */
    static boolean cacheable(String question) {
        if (question == null) return false;
        String q = question.toLowerCase(Locale.ROOT).trim();
        if (q.length() < 8 || q.length() > 160) return false;
        return !q.matches(".*\\b(aaj|abhi|kal|mausam|weather|news|"
                + "khabar|price|daam|rate|score|match|time|samay|"
                + "tareekh|date|battery|charging|location|kahan hoon|"
                + "mera naam|meri umar|yaad hai)\\b.*")
                && !q.contains("आज") && !q.contains("अभी")
                && !q.contains("मौसम") && !q.contains("खबर");
    }

    static String cacheKey(String question) {
        return question == null ? "" : question.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\s+", " ").trim();
    }

    /** Context chhota rakho: aakhri lines, zyada se zyada
     *  maxChars — har call par data/token kam kharch ho,
     *  par pichli baat ka matlab bacha rahe. */
    static String trimContext(String context, int maxChars) {
        if (context == null) return "";
        String c = context.trim();
        if (c.length() <= maxChars) return c;
        String[] lines = c.split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i = lines.length - 1; i >= 0; i--) {
            if (sb.length() + lines[i].length() + 1 > maxChars) break;
            sb.insert(0, lines[i] + "\n");
        }
        return sb.toString().trim();
    }

    /** Screen goal seedha ek tap wala hai ya uljha hua.
     *  Seedha ho to offline tap hi kaafi, dimag nahi lagega. */
    static boolean simpleScreenGoal(String goal) {
        if (goal == null) return false;
        String g = goal.toLowerCase(Locale.ROOT);
        return !g.matches(".*\\b(type|likho|likh|search|aur|phir|"
                + "uske baad|jaakar|jakar|settings me|bhejo|send|"
                + "comment|message|call)\\b.*");
    }

    /** Offline tap chalega kya — type/search/message wale
     *  goal me naam tap karna galat ho sakta hai, wahan dimag. */
    static boolean offlineTapOk(String goal) {
        if (goal == null) return false;
        String g = goal.toLowerCase(Locale.ROOT);
        return !g.matches(".*\\b(type|likho|likh|search|comment|"
                + "message|bhejo|send|call)\\b.*");
    }

    /** Screen goal se tap wala asal naam nikalo (filler hata kar). */
    static String screenTarget(String goal) {
        if (goal == null) return "";
        return goal.toLowerCase(Locale.ROOT)
                .replaceAll("\\b(scroll|karke|karkar|neeche|upar|"
                        + "jaakar|jakar|dhundh|dhundho|khoj|dabao|"
                        + "tap|click|kholo|khol|chuno|select|karo|"
                        + "kar do|kar|wala|wali|wale|option|button|"
                        + "par|ko|me|mein|screen|app|jao|chalao)\\b", " ")
                .replaceAll("\\s+", " ").trim();
    }
}
