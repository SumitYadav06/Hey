package com.prabhu.heyshri;

import java.util.List;
import java.util.Locale;

/**
 * Screen-agent ka dimag (v7.22, original code, pure Java).
 *
 * Tareeka OpenPhoneUse (github.com/joungminsung/OpenPhoneUse,
 * MIT License) ke public README se prerit hai — code copy nahi:
 * screen padho, ek kadam chuno, chhoone se pehle live screen
 * dobara padho, payment/delete/send par pehle poochho, password
 * Boss khud type kare, har kadam ke baad natija verify karo,
 * atke to ruk kar sach bolo.
 */
public final class ScreenAgentBrain {

    private ScreenAgentBrain() {}

    public static final int SAFE = 0;   // seedha karo
    public static final int ASK = 1;    // pehle Boss se poochho
    public static final int BLOCK = 2;  // kabhi khud mat karo

    private static String low(String s) {
        return " " + (s == null ? "" : s.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ").trim()) + " ";
    }

    private static boolean has(String s, String... keys) {
        for (String k : keys) if (s.contains(k)) return true;
        return false;
    }

    /** Button dabana kitna khatarnak hai. Goal me bola ho tab bhi
     *  payment/delete/send par pehle poochhna hi niyam hai. */
    public static int risk(String label, String goal) {
        String l = low(label);
        if (has(l, "password", "otp", "pin code", "upi pin",
                "cvv", "card number", "पासवर्ड"))
            return BLOCK;
        if (has(l, "pay ", "pay now", "payment", "buy now",
                "place order", "purchase", "checkout", "delete",
                "uninstall", "erase", "factory reset", "format",
                "send money", "transfer", "allow", "grant",
                "हटाएं", "मिटाएं", "भुगतान"))
            return ASK;
        // "Send" akela ho to poochho; "Send message" goal me saaf
        // bola ho aur naam+text dono diye hon to bhi confirmation
        // message-flow alag se leta hai — yahan ASK hi safe hai.
        String t = l.trim();
        if (t.equals("send") || t.equals("send message")
                || t.equals("भेजें"))
            return ASK;
        return SAFE;
    }

    /** Type karna safe hai kya — password/OTP/PIN kabhi type nahi. */
    public static int typeRisk(String text, String goal) {
        String t = low(text) + low(goal);
        if (has(t, "password", "otp", "upi pin", "cvv",
                "card number", "पासवर्ड"))
            return BLOCK;
        return SAFE;
    }

    /** Screen ki pehchan — badli ya wahi atki hai, ye jaanne ke liye. */
    public static String signature(String pkg, List<String> elements) {
        StringBuilder sb = new StringBuilder();
        sb.append(pkg == null ? "" : pkg).append('|');
        if (elements != null)
            for (String e : elements) sb.append(e).append(';');
        return Integer.toHexString(sb.toString().hashCode())
                + ":" + (elements == null ? 0 : elements.size());
    }

    /** Goal pura hua screen par dikh raha hai kya — "ho gaya"
     *  bolne se pehle yahi sach hai. Check na ho sake to false
     *  (jhootha confirm nahi, dimag/agle kadam par chhodo). */
    /** Element line se asal label: "3. [button] Liked" -> "liked".
     *  v7.45: "Liked by Rahul" jaisi line saboot NAHI hai — wahi
     *  jhootha "pehle se like hai" banata tha (v7.44 wala bug
     *  screen-agent me bhi tha). Sirf chhota exact button label. */
    static String labelOf(String element) {
        if (element == null) return "";
        String t = element.replaceFirst("^\\s*\\d+\\.\\s*", "")
                .replaceFirst("^\\[[^]]+]\\s*", "").trim()
                .toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return t;
    }

    private static boolean anyLabel(List<String> elements,
                                    String... exact) {
        if (elements == null) return false;
        for (String e : elements) {
            String l = labelOf(e);
            for (String x : exact) if (l.equals(x)) return true;
        }
        return false;
    }

    public static boolean verifyDone(String goal,
                                     List<String> elements) {
        String g = low(goal);
        if (elements == null || elements.isEmpty()) return false;
        if (has(g, "unsubscribe"))
            return anyLabel(elements, "subscribe")
                    && !anyLabel(elements, "subscribed");
        if (has(g, "subscribe"))
            return anyLabel(elements, "subscribed");
        if (has(g, "unfollow"))
            return anyLabel(elements, "follow", "follow back")
                    && !anyLabel(elements, "following");
        if (has(g, "follow"))
            return anyLabel(elements, "following");
        if (has(g, "like") && !has(g, "dislike", "unlike"))
            return anyLabel(elements, "liked", "unlike",
                    "remove like", "like button selected");
        if (has(g, "save"))
            return anyLabel(elements, "saved", "remove from saved");
        return false;
    }

    /** Goal check ho sakta hai kya (verifyDone lagu hai ya nahi). */
    public static boolean verifiable(String goal) {
        String g = low(goal);
        return has(g, "subscribe", "unsubscribe", "follow",
                "unfollow", "like", "save");
    }

    /** Ek hi screen par baar-baar atke ho kya — loop todne ke liye. */
    public static boolean stuck(List<String> recentSignatures) {
        if (recentSignatures == null || recentSignatures.size() < 3)
            return false;
        int n = recentSignatures.size();
        String last = recentSignatures.get(n - 1);
        return last.equals(recentSignatures.get(n - 2))
                && last.equals(recentSignatures.get(n - 3));
    }

    /** Dimag ke jawab ki ek line saaf karo aur jaancho.
     *  Format: TAP n / SCROLL / TYPE text / BACK / OPEN app /
     *  DONE msg / FAIL wajah / ASK sawal. Galat ho to "". */
    public static String cleanStep(String answer) {
        if (answer == null) return "";
        for (String line : answer.split("\\n")) {
            String t = line.trim().replaceAll("[*_`#]+", "").trim();
            String up = t.toUpperCase(Locale.ROOT);
            if (up.startsWith("TAP ") || up.equals("SCROLL")
                    || up.startsWith("TYPE ") || up.equals("BACK")
                    || up.startsWith("OPEN ") || up.startsWith("DONE")
                    || up.startsWith("FAIL") || up.startsWith("ASK "))
                return t;
        }
        return "";
    }
}
