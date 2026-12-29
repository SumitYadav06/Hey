package com.prabhu.heyshri;

import java.util.*;
import java.util.regex.*;

/**
 * Lambi yaad (v7.38, original code): ek hi chalti chat me kai
 * din ki baat yaad rahe. Important baat (naam, pasand, gaon,
 * birthday, kaam, plan...) Boss bole bina bhi khud save ho jaye,
 * aur purani chat me se sawal se milti baat khojkar dimag ko
 * di jaye — poori chat har baar bhejne ki zaroorat nahi.
 * OTP/password/pin jaisi cheez kabhi save nahi hoti.
 */
final class LongMemory {
    private LongMemory() {}

    static final int MAX_FACTS = 120;

    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
            "hai", "hain", "tha", "thi", "kya", "mera", "meri", "mere",
            "mujhe", "main", "aap", "tum", "ye", "wo", "woh", "aur",
            "bhi", "nahi", "karo", "kar", "do", "batao", "bata", "yaad",
            "kab", "kahan", "kaun", "kaise", "kyun", "boss", "please",
            "the", "is", "are", "was", "what", "my", "me", "i", "you",
            "है", "हैं", "था", "क्या", "मेरा", "मेरी", "मुझे", "मैं",
            "और", "भी", "नहीं", "करो", "बताओ", "याद", "कब", "कहाँ"));

    private static boolean sensitive(String s) {
        String t = s.toLowerCase(Locale.ROOT);
        return t.contains("otp") || t.contains("password")
                || t.contains("passcode") || t.contains("pin code")
                || t.contains("upi pin") || t.contains("atm pin")
                || t.contains("bank account") || t.contains("account number")
                || t.contains("cvv") || t.contains("पासवर्ड")
                || t.contains("ओटीपी");
    }

    /** Boss ki baat se important fact nikalo: har fact "key\tbaat". */
    static List<String> extractFacts(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        String text = raw.trim().replaceAll("\\s+", " ");
        if (text.length() < 6 || text.length() > 220 || sensitive(text))
            return out;
        String n = CommandParser.normalize(text);
        // Sawal fact nahi hai ("mera naam kya hai" save na ho).
        boolean question = n.matches(".*\\b(kya|kab|kahan|kaun|kaise|kyun)\\b.*")
                && !n.contains("yaad rakho");
        if (question) return out;

        Matcher m;
        m = Pattern.compile("(?:yaad rakho|note kar lo|note karo)\\s+(?:ki\\s+)?(.+)")
                .matcher(n);
        if (m.find()) add(out, "note:" + keyOf(m.group(1)),
                "Boss ne kaha: " + clean(m.group(1)));
        m = Pattern.compile("mera naam\\s+(.+?)\\s+hai\\b").matcher(n);
        if (m.find()) add(out, "naam", "Boss ka naam " + clean(m.group(1)) + " hai");
        m = Pattern.compile("mujhe\\s+(.+?)\\s+(?:bahut\\s+)?pasand hai\\b").matcher(n);
        if (m.find()) add(out, "pasand:" + keyOf(m.group(1)),
                "Boss ko " + clean(m.group(1)) + " pasand hai");
        m = Pattern.compile("mujhe\\s+(.+?)\\s+(?:pasand nahi|bilkul pasand nahi|nafrat hai)\\b")
                .matcher(n);
        if (m.find()) add(out, "napasand:" + keyOf(m.group(1)),
                "Boss ko " + clean(m.group(1)) + " pasand nahi hai");
        m = Pattern.compile("main\\s+(.+?)\\s+(?:me|mein)\\s+(?:rehta|rehti|rahta|rahti)\\s+(?:hoon|hu|hun)\\b")
                .matcher(n);
        if (m.find()) add(out, "jagah", "Boss " + clean(m.group(1)) + " me rehte hain");
        m = Pattern.compile("mera\\s+(gaon|sheher|shahar|birthday|janmdin|kaam|job|school|college|dost|favourite|favorite|rang|khana|gana|film|team)\\s+(.+?)\\s+hai\\b")
                .matcher(n);
        if (m.find()) add(out, "mera:" + m.group(1),
                "Boss ka " + m.group(1) + " " + clean(m.group(2)) + " hai");
        m = Pattern.compile("meri\\s+(umar|job|pasand|naukri|padhai|class)\\s+(.+?)\\s+hai\\b")
                .matcher(n);
        if (m.find()) add(out, "meri:" + m.group(1),
                "Boss ki " + m.group(1) + " " + clean(m.group(2)) + " hai");
        m = Pattern.compile("main\\s+(\\d{1,3})\\s+saal\\s+ka\\b").matcher(n);
        if (m.find()) add(out, "meri:umar", "Boss ki umar " + m.group(1) + " saal hai");
        m = Pattern.compile("mere\\s+(papa|mummy|mummy ji|bhai|behen|dost)\\s+ka naam\\s+(.+?)\\s+hai\\b")
                .matcher(n);
        if (m.find()) add(out, "rishta:" + m.group(1),
                "Boss ke " + m.group(1) + " ka naam " + clean(m.group(2)) + " hai");
        m = Pattern.compile("main\\s+(.+?)\\s+(?:kaam karta|kaam karti|padhta|padhti)\\s+(?:hoon|hu|hun)\\b")
                .matcher(n);
        if (m.find() && m.group(1).length() <= 40)
            add(out, "kaam", "Boss " + clean(m.group(1)) + " kaam karte/padhte hain");
        // Aane wala plan: "kal mujhe delhi jana hai", "parson exam hai"
        m = Pattern.compile("\\b(kal|parson|agle hafte|agle mahine)\\b\\s+(.+)").matcher(n);
        if (m.find() && n.matches(".*\\b(jana hai|aana hai|exam hai|interview hai|shaadi hai|kaam hai|milna hai)\\b.*"))
            add(out, "plan:" + keyOf(m.group(2)),
                    "Plan (" + m.group(1) + "): " + clean(m.group(2)));
        return out;
    }

    private static void add(List<String> out, String key, String fact) {
        fact = fact.trim();
        if (fact.length() < 8 || fact.length() > 160) return;
        String line = key + "\t" + fact;
        if (!out.contains(line)) out.add(line);
    }
    private static String clean(String s) {
        return s == null ? "" : s.trim()
                .replaceAll("[.।!?]+$", "").replaceAll("\\s+", " ");
    }
    private static String keyOf(String s) {
        String k = clean(s).toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N} ]", " ").trim();
        String[] w = k.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(3, w.length); i++) {
            if (sb.length() > 0) sb.append('-');
            sb.append(w[i]);
        }
        return sb.toString();
    }

    /** Purani saved yaad + nayi baat ke fact = nayi saved yaad.
     *  Wahi key dobara aaye to nayi baat purani ki jagah legi
     *  (naam/gaon badla to purana galat yaad na rahe). */
    static String merge(String saved, String userText, long now) {
        LinkedHashMap<String, String[]> map = parse(saved);
        for (String f : extractFacts(userText)) {
            String[] p = f.split("\t", 2);
            if (p.length == 2) map.put(p[0], new String[]{p[1], String.valueOf(now)});
        }
        while (map.size() > MAX_FACTS) {
            String first = map.keySet().iterator().next();
            map.remove(first);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String[]> e : map.entrySet())
            sb.append(e.getKey()).append('\t')
              .append(e.getValue()[0].replace('\t', ' ').replace('\n', ' '))
              .append('\t').append(e.getValue()[1]).append('\n');
        return sb.toString();
    }

    private static LinkedHashMap<String, String[]> parse(String saved) {
        LinkedHashMap<String, String[]> map = new LinkedHashMap<>();
        if (saved == null) return map;
        for (String line : saved.split("\n")) {
            String[] p = line.split("\t", -1);
            if (p.length >= 2 && !p[0].isEmpty() && !p[1].isEmpty())
                map.put(p[0], new String[]{p[1], p.length > 2 ? p[2] : "0"});
        }
        return map;
    }

    static String factsText(String saved) {
        StringBuilder sb = new StringBuilder();
        for (String[] v : parse(saved).values())
            sb.append("• ").append(v[0]).append('\n');
        return sb.toString().trim();
    }
    static int factCount(String saved) { return parse(saved).size(); }

    private static Set<String> tokens(String s) {
        Set<String> out = new HashSet<>();
        if (s == null) return out;
        String n = CommandParser.normalize(s);
        for (String w : n.split("[^\\p{L}\\p{N}]+"))
            if (w.length() >= 3 && !STOP.contains(w)) out.add(w);
        return out;
    }

    /**
     * Dimag ke liye yaad: saare important fact + purani chat me se
     * sawal se milti-julti baatein (kai din purani bhi). History
     * har entry {u/a, text, timeMs?}. Haal ki baat alag se jaati
     * hai, isliye yahan purani khoj par zor hai.
     */
    static String contextFor(String saved, List<String[]> history,
                             String query, long now) {
        StringBuilder sb = new StringBuilder();
        String facts = factsText(saved);
        if (!facts.isEmpty())
            sb.append("Boss ke baare me yaad rakhi baatein:\n")
              .append(facts).append('\n');
        Set<String> q = tokens(query);
        if (history != null && !q.isEmpty()) {
            // Score: kitne shabd mile; naya purane se thoda upar.
            List<Object[]> scored = new ArrayList<>();
            for (int i = 0; i < history.size(); i++) {
                String[] h = history.get(i);
                if (h == null || h.length < 2) continue;
                Set<String> t = tokens(h[1]);
                int hit = 0;
                for (String w : q) if (t.contains(w)) hit++;
                if (hit == 0) continue;
                long time = 0;
                if (h.length > 2) try { time = Long.parseLong(h[2]); }
                        catch (Exception ignored) {}
                scored.add(new Object[]{hit, time, i, h});
            }
            scored.sort((a, b) -> {
                int c = Integer.compare((Integer) b[0], (Integer) a[0]);
                if (c != 0) return c;
                return Long.compare((Long) b[1], (Long) a[1]);
            });
            StringBuilder old = new StringBuilder();
            int taken = 0;
            for (Object[] s : scored) {
                if (taken >= 6) break;
                String[] h = (String[]) s[3];
                String line = ("u".equals(h[0]) ? "Boss: " : "Siri: ")
                        + h[1].trim();
                if (line.length() > 180) line = line.substring(0, 180);
                if (old.toString().contains(line)) continue;
                long time = (Long) s[1];
                String when = "";
                if (time > 0) {
                    long days = (now - time) / 86400000L;
                    when = days <= 0 ? " (aaj)" : days == 1 ? " (kal)"
                            : " (" + days + " din pehle)";
                }
                old.append(line).append(when).append('\n');
                taken++;
            }
            if (old.length() > 0)
                sb.append("Purani baatcheet me se mili baat:\n").append(old);
        }
        String out = sb.toString().trim();
        return out.length() > 1600 ? out.substring(0, 1600) : out;
    }
}
