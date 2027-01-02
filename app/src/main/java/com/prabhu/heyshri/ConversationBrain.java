package com.prabhu.heyshri;

import java.util.*;
import java.util.Calendar;

/**
 * Multi-turn conversation brain (original code, pure Java, testable).
 *
 * Adhura command aaye to sawal poochta hai aur agla jawab usi kaam ko
 * poora karta hai:
 *   Boss: "YouTube open karo, song search karke koi sa bhi song play karo"
 *   Siri: "Hey Boss, kaun sa song sunna hai?"
 *   Boss: "koi bhi Hindi old song"
 *   Siri: -> song ka naam chun kar YouTube par wahi chalaye
 *
 * Pending intents: song, call, message (who/body), alarm, timer,
 * search, maps. Follow-ups: haan / nahi / dusra wala / wahi wala /
 * koi bhi / chhodo. Baatcheet wale sawalon ka natural Hindi jawab.
 */
public final class ConversationBrain {

    // v7.0 owner niyam — har raaste se yahi exact jawab.
    public static final String OWNER_REPLY =
            "Mere owner Sumit Yadav hain, unhone hi mujhe banaya hai.";
    public static final String OWNER_INFO_REPLY =
            "Mere owner Sumit Yadav hain — mehnati aur dil ke achhe "
            + "insaan hain, unhone hi mujhe sabke liye free banaya hai. "
            + "Boss ne bola hai main sirf unki link provide kar dun, "
            + "zyada kuch nahi bata sakti. Main unki profile khol dun, "
            + "aap unse khud baat kar lijiye.";
    public static final String BOSS_AGREE_REPLY =
            "Haan aap hi mere Boss hain.";
    public static final String OWNER_CONTACT_REPLY =
            "Unse Instagram par message karke hi baat kar lijiye.";
    public static final String OWNER_PROFILE_URL =
            "https://www.instagram.com/sumyadav477";
    public static final String OWNER_ID_REPLY =
            "Boss, Sumit Yadav ki Instagram ID: "
            + "https://www.instagram.com/sumyadav477";

    /** v7.34: jawab Accessibility permission mang raha hai kya?
     *  ON hone par aisa jawab dikhana/bolna band (screenshot:
     *  "बॉस, पहले एक्सेसिबिलिटी परमिशन ऑन कर दीजिए।").
     *  "Accessibility ON hai" wala sachha jawab isme nahi aata. */
    public static boolean isAccessibilityAsk(String text) {
        if (text == null) return false;
        String t = text.toLowerCase(Locale.US);
        boolean about = t.contains("accessibility")
                || t.contains("\u090f\u0915\u094d\u0938\u0947\u0938\u093f\u092c\u093f\u0932\u093f\u091f\u0940");
        if (!about) return false;
        return t.contains("on kar") || t.contains("on karein")
                || t.contains("on kijiye") || t.contains("on karo")
                || t.contains("\u0911\u0928 \u0915\u0930")
                || t.contains("permission") && (t.contains("pehle")
                        || t.contains("\u092a\u0939\u0932\u0947")
                        || t.contains("dijiye") || t.contains("do boss"))
                || t.contains("\u092a\u0930\u092e\u093f\u0936\u0928")
                        && (t.contains("\u092a\u0939\u0932\u0947")
                        || t.contains("\u0926\u0940\u091c\u093f\u090f"));
    }

    private String pending = "";        // SONG/CALL/MSG_WHO/MSG_BODY/ALARM/TIMER/SEARCH/MAPS/CONFIRM
    private String pendingWho = "";
    private String pendingChannel = ""; // whatsapp / sms / youtube / chrome
    private String pendingHeard = "";   // CONFIRM ke liye suna hua text
    private String lastSongQuery = "";
    private long pendingSince = 0;   // pending sawal kab poocha (60 second expiry)
    private int pendingAttempts = 0; // galat jawab kitni baar aaya
    public static final long PENDING_MS = 60L * 1000L;
    private long lastSongTime = 0;   // lastSong kab laga (15 min expiry)
    private int songVariant = 0;
    private String lastPickedName = "";   // curated list se chuna gaya song
    private String lastCategory = "";     // usi ki type (dusra wala ke liye)
    // v7.50 correction yaad: Boss mana kare to wahi galti is
    // baatcheet me dobara kabhi nahi ("YouTube par search nahi
    // karna hai" ke baad phir wahi search ho gaya tha).
    private boolean banYoutubeSearch = false;
    private boolean banGoogleSearch = false;
    public boolean youtubeSearchBanned() { return banYoutubeSearch; }
    private final Map<String, Integer> songIndex = new HashMap<>();
    private int chatTurn = 0;
    // ---- khuli app ka context (v5.7): jo app saamne hai, aage ka
    //      command usi ke andar ka samjho. MainActivity Accessibility
    //      se asal foreground app batata hai; na mile to pichhla
    //      khola gaya app (turns se) context banta hai. ----
    private String fgPkg = "", fgLabel = "";
    private long fgAt = 0;
    public void setForegroundApp(String pkg, String label) {
        if (pkg == null || pkg.isEmpty()
                || pkg.equals("com.prabhu.heyshri")
                || pkg.contains("launcher") || pkg.equals("com.android.systemui"))
            return;
        fgPkg = pkg;
        fgLabel = label == null || label.isEmpty() ? pkg : label;
        fgAt = now();
    }
    /** Context app {label, pkg} ya null. Foreground taaza ho to wahi,
     *  warna pichhle 10 minute me khola gaya app. */
    private String[] contextApp() {
        prune();
        if (!fgPkg.isEmpty() && now() - fgAt < 10L * 60L * 1000L)
            return new String[]{fgLabel, fgPkg};
        Iterator<Turn> it = turns.descendingIterator();
        while (it.hasNext()) {
            Turn tr = it.next();
            if (now() - tr.time > 10L * 60L * 1000L) break;
            switch (tr.action) {
                case "OPEN_APP":
                    if (!tr.label.isEmpty())
                        return new String[]{tr.label,
                                tr.arg.split(",")[0].trim()};
                    break;
                case "YOUTUBE_SEARCH": case "INAPP_SEARCH":
                    if (tr.action.equals("YOUTUBE_SEARCH")
                            || "youtube".equals(tr.arg))
                        return new String[]{"YouTube",
                                "com.google.android.youtube"};
                    if (!tr.label.isEmpty())
                        return new String[]{tr.label, tr.arg};
                    break;
                case "WHATSAPP_MESSAGE": case "WHATSAPP_CHAT":
                case "WHATSAPP_CALL":
                    return new String[]{"WhatsApp", "com.whatsapp"};
                case "TELEGRAM_OPEN":
                    return new String[]{"Telegram",
                            "org.telegram.messenger"};
                case "INSTAGRAM_PROFILE":
                    return new String[]{"Instagram",
                            "com.instagram.android"};
                case "FACEBOOK_PROFILE":
                    return new String[]{"Facebook",
                            "com.facebook.katana"};
                case "SCREEN_ACTION":
                    if ("instagram".equals(tr.arg2))
                        return new String[]{"Instagram",
                                "com.instagram.android"};
                    if ("youtube".equals(tr.arg2))
                        return new String[]{"YouTube",
                                "com.google.android.youtube"};
                    if ("facebook".equals(tr.arg2))
                        return new String[]{"Facebook",
                                "com.facebook.katana"};
                    if ("telegram".equals(tr.arg2))
                        return new String[]{"Telegram",
                                "org.telegram.messenger"};
                    break;
                case "YOUTUBE_UNSUBSCRIBE":
                    return new String[]{"YouTube",
                            "com.google.android.youtube"};
                case "CHROME_INCOGNITO":
                    return new String[]{"Chrome",
                            "com.android.chrome"};
                default: break;
            }
        }
        return null;
    }
    public String contextPkg() {
        String[] c = contextApp();
        return c == null ? "" : c[1];
    }
    // ---- reply-context (v7.22): swipe/long-press quote + aadha
    //      command. Quote ek turn ke liye, phir context me rahega
    //      taaki dimag dono milakar samjhe. ----
    private String replyQuote = "";
    private boolean replyQuoteFromUser = true;
    private String lastQuoteContext = "";
    private String incompleteFragment = "";
    private long incompleteAt = 0;
    public void setReplyQuote(String text, boolean fromUser) {
        replyQuote = text == null ? "" : text.trim();
        replyQuoteFromUser = fromUser;
    }
    public String peekReplyQuote() { return replyQuote; }
    public boolean peekReplyQuoteFromUser() { return replyQuoteFromUser; }
    public void clearReplyQuote() { replyQuote = ""; }
    /** Quote + ab wali baat jodkar poora matlab; quote kharch ho
     *  jata hai par uska context dimag ke liye bacha rehta hai. */
    public String combineReply(String raw) {
        String q = replyQuote;
        boolean fromUser = replyQuoteFromUser;
        replyQuote = "";
        if (q.isEmpty()) return raw;
        lastQuoteContext = ReplyContext.contextForBrain(q, fromUser);
        return ReplyContext.combine(q, raw);
    }

    /** Dimag (Gemini) ko context: khuli app + pichhle 2-3 command. */
    public String contextSummary() {
        prune();
        StringBuilder sb = new StringBuilder();
        if (!lastQuoteContext.isEmpty()) sb.append(lastQuoteContext);
        String[] c = contextApp();
        if (c != null) sb.append("Abhi khuli app: ").append(c[0])
                .append(" — Boss ka aage ka command isi app ke andar "
                        + "ka ho sakta hai (jaise 'search wala kholo', "
                        + "'bank of india ko tap karo', 'ye search karo'). ");
        int n = 0;
        Iterator<Turn> it = turns.descendingIterator();
        StringBuilder cmds = new StringBuilder();
        while (it.hasNext() && n < 5) {
            Turn tr = it.next();
            if (tr.user == null || tr.user.trim().isEmpty()) continue;
            if (cmds.length() > 0) cmds.insert(0, " | ");
            cmds.insert(0, tr.user.trim());
            n++;
        }
        if (cmds.length() > 0)
            sb.append("Pichhle command: ").append(cmds).append(".");
        if (banYoutubeSearch)
            sb.append(" Boss ne mana kiya hai: YouTube par search "
                    + "NAHI karna hai — app ka naam bola ho to wahi "
                    + "app kholo, search kabhi nahi.");
        if (banGoogleSearch)
            sb.append(" Boss ne mana kiya hai: Google search NAHI "
                    + "karna hai.");
        return sb.toString().trim();
    }

    // ---- kai din ki baatcheet yaad (v7.38: 30 din, ek hi chat) ----
    public static final long MEMORY_MS = 30L * 24L * 60L * 60L * 1000L;
    public static final int MEMORY_MAX_TURNS = 400;
    // Kaam wala context (follow/subscribe wahi wala) sirf taaza:
    // kai din purana action aaj ke "wahi karo" par na chale.
    public static final long ACTION_CONTEXT_MS = 2L * 60L * 60L * 1000L;
    static final class Turn {
        long time; String user, action, arg, arg2, label, reply; boolean failed;
        Turn(long time, String user, CommandParser.Result r, String reply, boolean failed) {
            this.time = time; this.user = user == null ? "" : user;
            this.action = r == null ? "" : r.action; this.arg = r == null ? "" : r.arg;
            this.arg2 = r == null ? "" : r.arg2; this.label = r == null ? "" : r.label;
            this.reply = reply == null ? "" : reply; this.failed = failed;
        }
    }
    private final ArrayDeque<Turn> turns = new ArrayDeque<>();
    private long nowOverride = -1;
    void setNowForTest(long now) { nowOverride = now; }
    long now() { return nowOverride >= 0 ? nowOverride : System.currentTimeMillis(); }
    private void prune() {
        // Pending sawal 60 second me jawab na aaye to apne aap khatm —
        // purana state naye command ko kabhi na fasaye.
        if (!pending.isEmpty() && pendingSince > 0 && now() - pendingSince > PENDING_MS)
            clearPending();
        if (!lastSongQuery.isEmpty() && lastSongTime > 0
                && now() - lastSongTime > 15L * 60L * 1000L) {
            lastSongQuery = ""; songVariant = 0; lastPickedName = ""; lastCategory = "";
        }
        long cut = now() - MEMORY_MS;
        while (!turns.isEmpty() && turns.peekFirst().time < cut) turns.pollFirst();
        while (turns.size() > MEMORY_MAX_TURNS) turns.pollFirst();
    }
    public int memoryTurns() { prune(); return turns.size(); }
    private void remember(String user, CommandParser.Result r) {
        prune();
        String reply = r == null ? "" : (!r.label.isEmpty() ? r.label
                : (r.action.equals("CHAT") ? r.arg : ""));
        turns.addLast(new Turn(now(), user, r, reply, false));
        prune();
    }
    /** MainActivity asal natija bataye: kaam hua ya fail, jawab kya diya. */
    public void noteOutcome(String user, CommandParser.Result r, String reply) {
        prune();
        boolean failed = reply != null && (reply.contains("nahi mili") || reply.contains("nahi mila")
                || reply.contains("nahi khula") || reply.contains("nahi khuli")
                || reply.contains("samajh nahi") || reply.contains("dikkat aayi")
                || reply.contains("nahi ho paya"));
        Turn last = turns.peekLast();
        if (last != null && last.user.equals(user == null ? "" : user)) {
            last.reply = reply == null ? "" : reply; last.failed = failed;
            if (r != null) { last.action = r.action; last.arg = r.arg; last.arg2 = r.arg2; last.label = r.label; }
        } else {
            turns.addLast(new Turn(now(), user, r, reply, failed)); prune();
        }
    }
    private Turn lastTurn() { prune(); return turns.peekLast(); }
    private Turn lastMatching(String... actions) {
        prune();
        Iterator<Turn> it = turns.descendingIterator();
        while (it.hasNext()) { Turn tr = it.next();
            if (now() - tr.time > ACTION_CONTEXT_MS) break;
            for (String a : actions) if (tr.action.equals(a)) return tr; }
        return null;
    }
    /** Gemini ko bhejne ke liye haal ki baatcheet (aakhri 20 turn). */
    public String recentContext() {
        prune();
        StringBuilder sb = new StringBuilder();
        int skip = Math.max(0, turns.size() - 20), i = 0;
        for (Turn tr : turns) {
            if (i++ < skip) continue;
            sb.append("Boss: ").append(tr.user).append("\n");
            if (!tr.reply.isEmpty()) sb.append("Siri: ").append(tr.reply).append("\n");
        }
        return sb.toString().trim();
    }
    // SharedPreferences me save/load (timestamp ke saath, 30 din tak yaad)
    public String serializeMemory() {
        prune();
        StringBuilder sb = new StringBuilder();
        if (!lastPickedName.isEmpty())
            sb.append("#song\t").append(esc(lastPickedName)).append('\t')
              .append(esc(lastCategory)).append('\t').append(lastSongTime).append('\n');
        for (Turn tr : turns) {
            sb.append(tr.time).append('\t').append(esc(tr.user)).append('\t')
              .append(esc(tr.action)).append('\t').append(esc(tr.arg)).append('\t')
              .append(esc(tr.arg2)).append('\t').append(esc(tr.label)).append('\t')
              .append(esc(tr.reply)).append('\t').append(tr.failed ? "1" : "0").append('\n');
        }
        return sb.toString();
    }
    public void loadMemory(String data) {
        turns.clear();
        if (data == null || data.isEmpty()) return;
        for (String line : data.split("\n")) {
            String[] f = line.split("\t", -1);
            if (f.length >= 4 && f[0].equals("#song")) {
                lastPickedName = unesc(f[1]); lastCategory = unesc(f[2]);
                try { lastSongTime = Long.parseLong(f[3]); } catch (Exception ignored) {}
                lastSongQuery = lastPickedName.toLowerCase(Locale.ROOT) + " song";
                continue;
            }
            if (f.length < 8) continue;
            try {
                long time = Long.parseLong(f[0]);
                CommandParser.Result r = new CommandParser.Result(unesc(f[2]), unesc(f[3]), unesc(f[4]), unesc(f[5]));
                turns.addLast(new Turn(time, unesc(f[1]), r, unesc(f[6]), f[7].equals("1")));
            } catch (Exception ignored) {}
        }
        if (lastPickedName.isEmpty()) {
            Turn prev = lastMatching("YOUTUBE_SEARCH");
            if (prev != null && !prev.arg.isEmpty()) {
                lastSongQuery = prev.arg; lastSongTime = prev.time;
            }
        }
        prune();
    }
    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ");
    }
    private static String unesc(String s) { return s == null ? "" : s.replace("\\\\", "\\"); }

    public boolean awaitingAnswer() { prune(); return !pending.isEmpty(); }
    /** "Sab bhool jao" — pichli baatcheet ki yaad saaf. */
    public void clearMemory() {
        try { turns.clear(); } catch (Throwable ignored) {}
        clearPending();
        lastSongQuery = ""; lastPickedName = ""; lastCategory = ""; lastSongTime = 0; songVariant = 0;
        replyQuote = ""; lastQuoteContext = ""; incompleteFragment = "";
        banYoutubeSearch = false; banGoogleSearch = false;
    }
    public String pendingKind() { prune(); return pending; }
    public void clearPending() {
        pending = ""; pendingWho = ""; pendingChannel = ""; pendingHeard = ""; pendingSince = 0;
        pendingAttempts = 0;
    }
    private void setPending(String kind) { pending = kind; pendingSince = now(); pendingAttempts = 0; }
    private void setLastSong(String q) { lastSongQuery = q; lastSongTime = now(); songVariant = 0; }

    private static CommandParser.Result r(String a, String arg, String arg2, String label) {
        return new CommandParser.Result(a, arg, arg2, label);
    }
    private CommandParser.Result ask(String kind, String question) {
        setPending(kind);
        return r("ASK", kind, "", question);
    }
    private CommandParser.Result chat(String reply) {
        return r("CHAT", reply, "", "");
    }

    // ---- canned jawab ghumao: har baar wahi ek line robot jaisi hai ----
    private static final String[] NEGATION_POOL = {
        "Theek hai Boss, nahi karungi. Aur kuch karun?",
        "Samajh gayi Boss, nahi karungi. Kuch aur boliye.",
        "Theek hai Boss, bilkul nahi karungi. Aur koi kaam?",
        "Ok Boss, nahi karungi. Phir kya karun?"};
    private static final String[] CANCEL_POOL = {
        "Theek hai Boss, chhod diya. Aur kuch karun?",
        "Samajh gayi Boss, chhod diya. Kuch aur boliye.",
        "Theek hai Boss, woh kaam chhod diya. Aur koi kaam?",
        "Ok Boss, chhod diya. Phir kya karun?"};
    private String rotate(String[] pool) {
        return pool[Math.abs(chatTurn++) % pool.length];
    }
    /** Pending sawal dobara poochho, lekin garbage jawab 2 baar ke
     *  baad pending chhod do — hamesha atka na rahe. */
    private CommandParser.Result reaskOrGiveUp(String kind, String question,
                                               String giveUp) {
        if (++pendingAttempts >= 2) {
            clearPending();
            return chat(giveUp);
        }
        pending = kind; pendingSince = now(); // attempts/who/channel bache rahein
        return r("ASK", kind, "", question);
    }
    /** "__self__" bolne me "aap" hai, sawal me waisa hi dikhe. */
    private static String displayWho(String who) {
        return "__self__".equals(who) ? "Aap" : cap(who);
    }
    /** Search jawab se wake word/filler hatao, baaki jaisa bola waisa. */
    private static String cleanRawQuery(String raw) {
        if (raw == null) return "";
        return raw.trim()
                .replaceAll("(?i)^(hey|hello|hi|namaste)\\s+(siri|shri|shree|max)\\b\\s*", "")
                .replaceAll("(?i)\\b(koi sa bhi|koi bhi|kuch bhi)\\b", " ")
                .replaceAll("\\s+", " ").trim();
    }

    private static String norm(String raw) {
        return CommandParser.stripWake(CommandParser.normalize(raw == null ? "" : raw));
    }
    /** Sirf poora shabd/phrase: "nahi karo" me "karo" alag se confirm nahi. */
    private static boolean has(String s, String... keys) {
        String padded = " " + s + " ";
        for (String k : keys) if (padded.contains(" " + k + " ")) return true;
        return false;
    }
    private static boolean hasWord(String s, String... keys) { return has(s, keys); }

    /** Song query saaf banao: "koi bhi Hindi old song" -> "hindi old songs",
     *  "romantic song" -> "romantic hindi songs". Vague ho to "" (naam nahi). */
    static String songQuery(String raw) {
        String s = norm(raw);
        String[] drop = {"play karo", "play kar do", "chalao", "chala do", "lagao", "laga", "chala",
                "search karke", "search karo", "search", "youtube", "par", "mein", "me",
                "karo", "kar do", "sunna hai", "sunao", "bajao", "wala", "wali"};
        String q = " " + s + " ";
        for (String d : drop) q = q.replace(" " + d + " ", " ");
        q = CommandParser.stripVague(q.replaceAll("\\s+", " ").trim());
        if (CommandParser.isVagueQuery(q)) return "";
        return CommandParser.smartSongQuery(q);
    }
    /** Jawab bhi vague ho to khud achha chunav, samay ke hisaab se
     *  (asal path: SongPicker.categoryForHour -> pickSong). */
    private CommandParser.Result autoSong() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return pickSong(SongPicker.categoryForHour(hour));
    }
    /** Curated list se ek song ka NAAM chuno (pichla wala dobara nahi),
     *  naam bolkar wahi chalao — pehli video andhe ki tarah nahi. */
    /** YouTube chalane par bola jaane wala jawab. Song ka naam bolo,
     *  video-number wali baat kabhi nahi (user ko pasand nahi). */
    public static String youtubeReply(String q, boolean play,
                                      boolean canAutoPlay, String announce) {
        if (announce != null && !announce.isEmpty()) return announce;
        if (play && canAutoPlay) return "Boss, \"" + q + "\" laga rahi hoon.";
        // v7.0: user ko tap karne kabhi nahi bolna — khud chalao.
        if (play) return "Boss, \"" + q + "\" laga rahi hoon.";
        return "YouTube par '" + q + "' search kar diya Boss.";
    }

    private CommandParser.Result pickSong(String category) {
        if (SongPicker.TRENDING.equals(category)) {
            lastCategory = category;
            setLastSong("trending hindi songs");
            return r("YOUTUBE_SEARCH", "trending hindi songs", "play",
                    "Boss, trending Hindi song laga rahi hoon.");
        }
        if (!SongPicker.isCategory(category)) category = SongPicker.NEW;
        String[] list = SongPicker.list(category);
        Calendar cal = Calendar.getInstance();
        int idx = songIndex.containsKey(category) ? songIndex.get(category)
                : (cal.get(Calendar.DAY_OF_YEAR) + cal.get(Calendar.HOUR_OF_DAY)) % list.length;
        String name = list[idx % list.length];
        if (name.equals(lastPickedName)) { idx++; name = list[idx % list.length]; }
        songIndex.put(category, idx + 1);
        lastPickedName = name; lastCategory = category;
        String q = name.toLowerCase(Locale.ROOT) + " song";
        setLastSong(q);
        return r("YOUTUBE_SEARCH", q, "play",
                "Boss, \"" + name + "\" laga rahi hoon.");
    }
    /** Type-only jawab ("romantic song", "hindi old song") par usi type
     *  ki list se naam chuno; khaas naam ho to null (wahi chalega). */
    private CommandParser.Result typeSong(String raw) {
        String s = norm(raw);
        if (!SongPicker.isTypeOnly(s)) return null;
        String cat = SongPicker.categoryFromText(s);
        if (cat.isEmpty()) return autoSong(); // sirf "hindi song" jaisa generic
        return pickSong(cat);
    }
    /** Voice alternatives me se sabse kaam wala chuno (sirf pehla nahi). */
    /** Voice alternatives: recognizer ka top result hi sabse bharosemand hai.
     *  Dusra candidate tabhi chuno jab top UNKNOWN ho aur dusra saaf command. */
    public String chooseAlternative(List<String> cands) {
        if (cands == null || cands.isEmpty()) return "";
        String top = null;
        for (String c : cands) if (c != null && !c.trim().isEmpty()) { top = c; break; }
        if (top == null) return "";
        if (!CommandParser.parse(top).action.equals("UNKNOWN")) return top;
        for (String c : cands) {
            if (c == null || c.trim().isEmpty() || c.equals(top)) continue;
            if (isStrongCommand(CommandParser.parse(c))) return c;
        }
        return top;
    }
    /** Suna hua samajh na aaye to dikha kar poocho. */
    public CommandParser.Result confirmHeard(String heard) {
        setPending("CONFIRM"); pendingHeard = heard == null ? "" : heard.trim();
        CommandParser.Result res = r("ASK", "CONFIRM", "",
                "Boss, aapne ye bola tha: \"" + pendingHeard + "\"? Haan boliye to kar dun, "
                + "nahi to dobara bol dijiye.");
        remember(heard, res);
        return res;
    }

    /** Contact na mile to chup mat raho: number poochho, jawab par
     *  wahi message usi number par bhej do. */
    public CommandParser.Result askNumber(String who, String body, String channel) {
        setPending("MSG_NUMBER");
        pendingWho = who == null ? "" : who;
        pendingHeard = body == null ? "" : body;
        pendingChannel = channel == null || channel.isEmpty() ? "whatsapp" : channel;
        CommandParser.Result res = r("ASK", "MSG_NUMBER", "",
                "Boss, " + cap(pendingWho) + " ka number contacts mein nahi mila. "
                + "Unka 10 ank ka number boliye, main message bhej dungi.");
        remember("", res);
        return res;
    }

    private boolean contextIsWhatsApp() {
        String[] c = contextApp();
        return c != null && (c[1].startsWith("com.whatsapp")
                || c[0].equalsIgnoreCase("whatsapp"));
    }

    /** Garbled suna / placeholder aaya: Google garbage ki jagah
     *  saaf sawal, mic khud on hoga (ASK routing). WhatsApp context
     *  me sawal bhi WhatsApp ke andar ka hi hoga. */
    public CommandParser.Result askWhoseChat() {
        pendingChannel = contextIsWhatsApp() ? "whatsapp" : pendingChannel;
        CommandParser.Result res = ask("CHAT_WHO",
                "Phir se boliye Boss?");
        remember("", res);
        return res;
    }
    public CommandParser.Result askRepeatCommand() {
        CommandParser.Result res = ask("REPEAT_CMD",
                "Phir se boliye Boss?");
        remember("", res);
        return res;
    }

    public CommandParser.Result process(String raw, String assistantName) {
        // Aadha command pehle, baaki ab (v7.22): "instagram par
        // modi ko" ke baad "follow kar do" — dono jodkar samjho.
        // Poora naya command aaye to purana tukda chhod do.
        String effective = raw;
        if (!incompleteFragment.isEmpty()
                && now() - incompleteAt < 2L * 60L * 1000L
                && ReplyContext.isFragment(raw)) {
            effective = ReplyContext.combine(incompleteFragment, raw);
            incompleteFragment = "";
        } else if (!ReplyContext.isFragment(raw)) {
            incompleteFragment = "";
        }
        CommandParser.Result res = processInner(effective, assistantName);
        if (ReplyContext.isIncomplete(effective)
                && (res.action.equals("UNKNOWN")
                    || res.action.equals("ASK"))) {
            incompleteFragment = effective.trim();
            incompleteAt = now();
        }
        remember(effective, res);
        return res;
    }
    private CommandParser.Result processInner(String raw, String assistantName) {
        prune();
        String s = norm(raw);
        String name = (assistantName == null || assistantName.trim().isEmpty())
                ? "Siri" : assistantName.trim();

        // ---- baat band karna ----
        if ((has(s, "bas itna hi", "bas itna", "bye bye", "alvida", "baat band karo",
                "ab chup karo", "so jao") || s.equals("bye"))
                && !has(s, "alarm", "timer", "reminder", "yaad dilana")) {
            clearPending(); lastSongQuery = ""; lastSongTime = 0; songVariant = 0;
            lastPickedName = ""; lastCategory = "";
            return r("END_CHAT", "", "", "Theek hai Boss, jab chahiye \"Hey " + name
                    + "\" bol dijiyega. Bye Boss!");
        }

        // ---- correction yaad (v7.50): "YouTube par search nahi
        // karna hai" — mana yaad rakho, wahi galti dobara nahi.
        // Saath me asal command ho to woh bhi chalega.
        if (has(s, "search nahi", "search mat", "search na karo",
                "search nahi karna", "search mat karo")
                || (hasWord(s, "search")
                    && has(s, "nahi karna hai", "mat karna",
                            "nahi karna", "mat karo"))) {
            boolean yt = hasWord(s, "youtube");
            boolean gg = hasWord(s, "google", "chrome");
            if (yt || gg || has(s, "par search", "pe search")) {
                if (yt || !gg) banYoutubeSearch = true;
                if (gg) banGoogleSearch = true;
                clearPending();
                // "search mat karo, DigiLocker kholo" — dusra kaam
                // saath ho to wahi chalega, sirf mana nahi.
                CommandParser.Result freshC = CommandParser.parse(raw);
                if (isStrongCommand(freshC)
                        && !freshC.action.equals("YOUTUBE_SEARCH")
                        && !freshC.action.equals("WEB_SEARCH"))
                    return decorate(freshC, raw, name);
                return chat("Samajh gayi Boss, "
                        + (yt ? "YouTube par " : gg ? "Google par " : "")
                        + "search nahi karungi. App ka naam boliye, "
                        + "wahi khol dungi.");
            }
        }
        // Boss khud saaf bole "YouTube par X search karo" to naya
        // order hai — purana mana wahi par khatm.
        if (hasWord(s, "youtube") && has(s, "search karo",
                "search kar do", "search karke"))
            banYoutubeSearch = false;
        if (hasWord(s, "google") && has(s, "search karo",
                "search kar do"))
            banGoogleSearch = false;

        // ---- pichli baat wala follow-up (v6.9): "nahi, maine
        // unfollow kar diya hai, phir se follow kar do" / "use
        // follow karo" / "wahi karo" — naam dobara mat poochho,
        // pichla wala hi kaam hai. Pending sawal par bhi yahi jeetega.
        CommandParser.Result followUp = resolveFollowUp(s);
        if (followUp != null) { clearPending(); return followUp; }

        // ---- pending sawal ka jawab ----
        if (!pending.isEmpty()) {
            // "search mat karo mera profile open karo" (v7.14):
            // "mat karo" search ke liye hai, profile kholna asal
            // command hai — pending cancel use na khaye.
            CommandParser.Result freshFirst = CommandParser.parse(raw);
            if (("__own__".equals(freshFirst.arg)
                    || (pending.equals("PROFILE_WHO")
                        && isStrongCommand(freshFirst)
                        && has(s, "open karo", "kholo", "khol do")))
                    && !s.matches("band karo|band kar do|chhodo|"
                            + "chhod do|rehne do|cancel karo|stop karo")) {
                clearPending();
                return decorate(freshFirst, raw, name);
            }
            // "nahi" akela / band / chhodo = pending cancel (CONFIRM bhi)
            if (has(s, "chhodo", "chhod do", "rehne do", "cancel karo", "nahi chahiye",
                    "mat karo", "nahi karo", "band karo", "band kar do", "nahi karna",
                    "ruk jao", "stop karo")
                    || s.equals("cancel") || s.equals("nahi") || s.equals("na")
                    || s.equals("no") || s.equals("band") || s.equals("stop")) {
                clearPending();
                return chat(rotate(CANCEL_POOL));
            }
            // ROOT FIX: naya saaf strong command pending ko kha nahi sakta —
            // chahe pending CONFIRM/SONG/CALL kuch bhi ho, wahi command jeetega.
            // Sirf tab jawab maano jab woh pending ka seedha jawab ho
            // (SEARCH/MAPS me bina verb wala topic, CONFIRM me haan).
            CommandParser.Result fresh = CommandParser.parse(raw);
            if (isStrongCommand(fresh) && !isPendingAnswer(s, fresh)) {
                clearPending();
                return decorate(fresh, raw, name);
            }
            // Number wale sawal par atke mat raho: jawab number jaisa hi
            // na lage (ank nahi, command wale shabd hain) to pending khatm
            // karke naya command samjho. Samajh na aaye to UNKNOWN jayega,
            // jahan Gemini dimag (key lagi ho to) use samajh lega —
            // "number samajh nahi aaya" naye command par kabhi nahi aayega.
            if (pending.equals("MSG_NUMBER") && !looksLikeNumber(s)
                    && has(s, "kholo", "khol", "open", "chalao", "karo", "bajao",
                            "sunao", "lagao", "search", "play", "bhejo", "band",
                            "खोलो", "चलाओ", "करो", "बजाओ", "सुनाओ", "लगाओ")) {
                clearPending();
                // UNKNOWN seedha wapas — MainActivity Gemini dimag se
                // samajhne ki koshish karega, warna saaf jawab dega.
                if (fresh.action.equals("UNKNOWN")) return fresh;
                return decorate(fresh, raw, name);
            }
            // Baatcheet pending ka jawab kabhi na bane: "gana chalao"
            // ke baad "namaste" gana nahi, "call karo" ke baad
            // "kaise ho" call nahi — pending chhod kar baatcheet ka
            // jawab do. Sirf MSG_BODY alag hai, wahan "namaste" asal
            // message-text ho sakta hai.
            if (!pending.equals("MSG_BODY") && isChatPhrase(s, fresh)) {
                clearPending();
                if (fresh.action.equals("UNKNOWN")) return fresh; // dimag jawab dega
                CommandParser.Result chatR = smallTalk(s, name);
                if (chatR != null) return chatR;
                return decorate(fresh, raw, name);
            }
            return resolvePending(raw, s, name);
        }

        // WhatsApp khula hai aur sirf naam bola ("Kanha") to wahi
        // chat hai — garbled samajh kar sawal nahi poochhegi.
        if (contextIsWhatsApp()
                && s.matches("[a-z]{3,20}")
                && CommandParser.parse(raw).action.equals("UNKNOWN"))
            return r("WHATSAPP_CHAT", s, "", "");

        // ---- owner ID/profile (v7.28 screenshot): "profile",
        //      "id do", "id bhejo" par dimag mana karke galat
        //      @sumityadav bana raha tha. Pakki ID seedha do. ----
        {
            boolean idAsk = s.matches("(id|profile)( do| bhejo| bhej do| batao| dikhao)?")
                    || has(s, "id do", "id bhejo", "id bhej do",
                            "id batao", "profile do", "profile bhejo",
                            "unki id", "uski id", "owner ki id",
                            "sumit yadav ki id", "sumit ki id");
            Turn lastT = lastTurn();
            String prev = lastT == null ? ""
                    : (lastT.user + " " + lastT.reply + " "
                            + lastT.action).toLowerCase(Locale.ROOT);
            boolean ownerCtx = prev.contains("sumit") || prev.contains("owner")
                    || prev.contains("profile") || prev.contains("id do")
                    || prev.contains("instagram");
            if (idAsk && (ownerCtx || has(s, "owner", "sumit", "unki", "uski")
                    || s.matches("id( do| bhejo| bhej do| batao| dikhao)")))
                return r("OWNER_ID", OWNER_PROFILE_URL, "", OWNER_ID_REPLY);
            if (s.equals("profile") && !ownerCtx)
                return r("INSTAGRAM_PROFILE", "__own__", "own", "");
        }

        // ---- garbled suna (v6.0 screenshot): "बॉश कुरूप उपनगरों",
        //      "का नाम" par Google search garbage kabhi nahi —
        //      saaf sawal poochho, mic khud on hoga, jawab ka
        //      intezaar karo. WhatsApp khula ho to andar ki baat. ----
        if (VoiceFix.isGarbledFragment(raw)) {
            if (contextIsWhatsApp()) {
                pendingChannel = "whatsapp";
                return ask("CHAT_WHO", "Phir se boliye Boss?");
            }
            return ask("REPEAT_CMD", "Phir se boliye Boss?");
        }

        // ---- bina pending ke follow-up ----
        if (has(s, "dusra wala", "dusra gana", "dusra song", "aur ek gana",
                "ek aur gana", "nahi ye wala nahi", "ye wala nahi", "change karo gana")
                && !lastSongQuery.isEmpty()) {
            if (!lastCategory.isEmpty()) return pickSong(lastCategory);
            songVariant++;
            String[] suffix = {" hits", " jukebox", " best collection", " superhit"};
            String q = lastSongQuery + suffix[(songVariant - 1) % suffix.length];
            return r("YOUTUBE_SEARCH", q, "play", "Boss, dusra laga rahi hoon.");
        }
        // "koi bhi" akela, gana chal raha tha: khud dusra chuno.
        if ((s.equals("koi bhi") || s.equals("kuch bhi")
                || s.equals("koi sa bhi"))
                && !lastSongQuery.isEmpty())
            return !lastCategory.isEmpty()
                    ? pickSong(lastCategory) : autoSong();
        if ((has(s, "wahi wala", "wahi gana", "wahi song", "phir se wahi"))
                && !lastSongQuery.isEmpty()) {
            return r("YOUTUBE_SEARCH", lastSongQuery, "play", "");
        }
        // akela "haan" purana gana replay NAHI karega — woh sirf
        // pending sawal / offer ka jawab hai, warna smallTalk sambhalega

        // ---- khuli app ke andar ka command (v5.7 context) ----
        CommandParser.Result ctx = resolveContext(raw, s);
        if (ctx != null) return decorate(ctx, raw, name);

        // ---- pichli baat se hint/reference samjho ----
        CommandParser.Result hinted = resolveHint(raw, s, name);
        if (hinted != null) return hinted;

        // ---- "ha/haan" par pichla kaam (v7.22 screenshot):
        // gana offer kiya tha, Boss ne "ha" bola, jawab
        // "Ji Boss kya karun" aaya — galat. Haan matlab wahi
        // kaam karo jo abhi bola/offer kiya tha. ----
        if (s.matches("ha|haan|han|yes|ji|ok|okay|kar do|"
                + "chala do|laga do|theek hai|हाँ|हां|जी")) {
            Turn last = lastTurn();
            String lastReply = last == null ? ""
                    : last.reply.toLowerCase(Locale.ROOT);
            if (lastReply.contains("gana") || lastReply.contains("song")
                    || lastReply.contains("गाना"))
                return pickSong(SongPicker.LOFI);
            if (lastReply.contains("joke"))
                return r("JOKE", "", "", "");
            if (lastReply.contains("shayari"))
                return r("SHAYARI", "", "", "");
            if (lastReply.contains("profile khol"))
                return r("OWNER_PROFILE_OPEN", OWNER_PROFILE_URL,
                        "", "");
            // Pichla asal command adhura/fail tha to wahi dohrao.
            if (last != null && !last.user.trim().isEmpty()
                    && !last.user.trim().equalsIgnoreCase(raw.trim())
                    && (last.failed || lastReply.contains("?")
                        || lastReply.contains("kar dun")
                        || lastReply.contains("chala dun"))
                    && isStrongCommand(
                            CommandParser.parse(last.user)))
                return decorate(CommandParser.parse(last.user),
                        last.user, name);
        }

        // ---- baatcheet ----
        CommandParser.Result chatReply = smallTalk(s, name);
        if (chatReply != null) return chatReply;

        CommandParser.Result parsed = CommandParser.parse(raw);
        return decorate(parsed, raw, name);
    }

    /** Parser result ko conversation me badlo: adhura ho to sawal. */
    private CommandParser.Result decorate(CommandParser.Result p, String raw, String name) {
        // Mana wala raasta kabhi dobara nahi (v7.50): app kholna
        // tha aur search ban gaya ho to asal command phir samjho.
        if (banYoutubeSearch && p.action.equals("YOUTUBE_SEARCH")) {
            CommandParser.Result again = CommandParser.parse(raw);
            if (!again.action.equals("YOUTUBE_SEARCH")
                    && isStrongCommand(again))
                return decorate(again, raw, name);
            return chat("Boss, aapne YouTube search mana kiya tha, "
                    + "isliye search nahi kiya. App ka naam boliye, "
                    + "wahi khol dungi.");
        }
        if (banGoogleSearch && p.action.equals("WEB_SEARCH"))
            return chat("Boss, aapne Google search mana kiya tha, "
                    + "isliye search nahi kiya.");
        switch (p.action) {
            case "SONG_AUTO":
                // arg me category ho ("best/hit song" -> new) to wahi list,
                // warna samay ke hisaab se (categoryForHour)
                return SongPicker.isCategory(p.arg) ? pickSong(p.arg) : autoSong();
            case "SUBSCRIBE_ASK": {
                // "ye channel ... subscribe kar do": naam pichli baat
                // me hai (jo channel/profile abhi khola tha) — wahi
                // naam lekar subscribe karo, dobara mat poochho.
                Turn prev = lastMatching("TELEGRAM_OPEN",
                        "INSTAGRAM_PROFILE", "FACEBOOK_PROFILE",
                        "YOUTUBE_SEARCH", "YOUTUBE_SUBSCRIBE",
                        "YOUTUBE_CHANNEL");
                if (prev != null && prev.arg != null
                        && !prev.arg.trim().isEmpty()
                        && !prev.arg.trim().matches(
                                "us|is|ye|yeh|wo|woh|wahi"))
                    return r("YOUTUBE_SUBSCRIBE",
                            CommandParser.cleanInnerName(prev.arg), "", "");
                return ask("SUBSCRIBE",
                        "Boss, kis channel ko subscribe karun? Channel ka naam boliye.");
            }
            case "YOUTUBE_UNSUBSCRIBE": {
                // Sirf "unsubscribe karo": pichla channel hi hai.
                if (p.arg == null || p.arg.trim().isEmpty()) {
                    Turn prev = lastMatching("YOUTUBE_SUBSCRIBE",
                            "YOUTUBE_UNSUBSCRIBE", "YOUTUBE_SEARCH");
                    if (prev != null && prev.arg != null
                            && !prev.arg.trim().isEmpty())
                        return r("YOUTUBE_UNSUBSCRIBE",
                                prev.arg.trim(),
                                p.arg2 == null ? "" : p.arg2, "");
                    return ask("UNSUBSCRIBE",
                            "Boss, kis channel ko unsubscribe karun? "
                                    + "Channel ka naam boliye.");
                }
                return p;
            }
            case "SCREEN_ACTION": {
                // Comment me likhna kya hai, pehle poochho — khali
                // comment kabhi post nahi hoga.
                if (p.arg.endsWith("comment")) {
                    String[] parts = p.label.split("\n", 2);
                    String text = parts.length > 1 ? parts[1].trim() : "";
                    if (text.isEmpty()) {
                        pendingChannel = p.arg2;
                        pendingWho = parts[0].trim();
                        pendingHeard = p.arg;
                        return ask("COMMENT_TEXT",
                                "Boss, kya comment likhun? Boliye.");
                    }
                }
                // Share sheet khulegi, saath me "kisko" ka jawab
                // bhi yaad rakho — agla naam wahi bhejega.
                if ((p.arg.endsWith("share"))
                        && (p.label == null || p.label.trim().isEmpty())) {
                    setPending("SHARE_WHO");
                    pendingChannel = p.arg2;
                }
                return p;
            }
            case "OWNER_INFO":
                // Offer ke baad haan bole to asal profile khulegi.
                return ask("OWNER_PROFILE", OWNER_INFO_REPLY);
            case "OWNER_CONTACT":
                // Personal number kabhi nahi — sirf Instagram.
                return ask("OWNER_PROFILE", OWNER_CONTACT_REPLY
                        + " Main unki profile khol dun?");
            case "SONG_ASK":
                return ask("SONG", "Hey Boss, kaun sa song sunna hai? "
                        + "Naam boliye, ya boliye \"koi bhi Hindi old song\".");
            case "CALL_ASK":
                return ask("CALL", "Boss, kisko call karun? Naam ya number boliye.");
            case "OPEN_CHAT":
                // "Kanha ka message open karo": WhatsApp khula ho to
                // contact fuzzy se wahi chat; naam hi na ho to sawal.
                if (p.arg == null || p.arg.trim().isEmpty()) {
                    pendingChannel = contextIsWhatsApp()
                            ? "whatsapp" : pendingChannel;
                    return ask("CHAT_WHO", "Phir se boliye Boss?");
                }
                if (contextIsWhatsApp())
                    return r("WHATSAPP_CHAT", p.arg.trim(), "", "");
                return p;
            case "INSTAGRAM_PROFILE":
            case "FACEBOOK_PROFILE":
                // v6.4: naam khali ho to pending set karo — pehle
                // sawal poochhti thi par agla jawab "modi" UNKNOWN
                // ho jata tha, follow bhi gayab.
                if (p.arg == null || p.arg.trim().isEmpty()) {
                    // Naam jumle me nahi par pichli baat me hai to
                    // wahi naam — dobara mat poochho (v6.9).
                    Turn prevP = lastMatching("INSTAGRAM_PROFILE",
                            "FACEBOOK_PROFILE");
                    if (prevP != null && prevP.arg != null
                            && !CommandParser.cleanInnerName(prevP.arg)
                                    .isEmpty()
                            && ("follow".equals(p.arg2)
                                || "unfollow".equals(p.arg2)))
                        return r(p.action,
                                CommandParser.cleanInnerName(prevP.arg),
                                p.arg2, "");
                    pendingChannel = p.action.equals("INSTAGRAM_PROFILE")
                            ? "instagram" : "facebook";
                    pendingHeard = p.arg2 == null ? "" : p.arg2;
                    return ask("PROFILE_WHO", "Boss, "
                            + ("instagram".equals(pendingChannel)
                                    ? "Instagram" : "Facebook")
                            + " par kisko "
                            + ("unfollow".equals(p.arg2) ? "unfollow"
                                    : "follow".equals(p.arg2) ? "follow"
                                    : "search")
                            + " karun? Naam boliye.");
                }
                return p;
            case "MESSAGE_ASK":
                pendingChannel = p.arg.isEmpty() ? "sms" : p.arg;
                pendingHeard = p.arg2 == null ? "" : p.arg2; // "hi message karo" ka "hi"
                return ask("MSG_WHO", "Boss, kisko message karna hai? Naam boliye.");
            case "ALARM_ASK":
                return ask("ALARM", "Boss, kitne baje ka alarm lagau? Jaise boliye: subah 7 baje.");
            case "TIMER_ASK":
                return ask("TIMER", "Boss, kitne minute ka timer lagau?");
            case "INAPP_SEARCH":
                // Search khul gaya: agla bola naam usi app me search
                // hoga ("search wala kholo" -> "kesariya search karo").
                setPending("SEARCH");
                pendingChannel = p.arg == null || p.arg.isEmpty()
                        ? "youtube" : p.arg;
                return p;
            case "SEARCH_ASK":
                pendingChannel = p.arg; // "youtube" ho to jawab wahi search hoga
                return ask("SEARCH", "youtube".equals(p.arg)
                        ? "Boss, YouTube par kya search karun? Naam boliye."
                        : "Boss, kya search karun? Boliye.");
            case "MAPS_ASK":
                return ask("MAPS", "Boss, kahan ka rasta dikhau? Jagah ka naam boliye.");
            case "SPOTIFY_ASK":
                pendingChannel = "spotify";
                return ask("SEARCH", "Boss, Spotify par kya chalau? Naam boliye.");
            case "PLAYSTORE_ASK":
                pendingChannel = "playstore";
                return ask("SEARCH", "Boss, Play Store me kya search karun? App ka naam boliye.");
            case "REMINDER_ASK":
                pendingWho = p.arg;
                return ask("REMINDER", "Boss, kitne baje yaad dilau? Jaise boliye: subah 7 baje.");
            case "WHATSAPP_MESSAGE":
                if (p.label.equals("chat")) return p; // sirf chat kholni hai
                if (p.arg2.isEmpty()) {
                    pendingWho = p.arg; pendingChannel = "whatsapp";
                    return ask("MSG_BODY", "Boss, " + displayWho(p.arg)
                            + " ko WhatsApp par kya likhna hai? Boliye.");
                }
                return p;
            case "SMS_TO":
                if (p.arg2.isEmpty()) {
                    pendingWho = p.arg; pendingChannel = "sms";
                    return ask("MSG_BODY", "Boss, " + displayWho(p.arg)
                            + " ko message me kya likhna hai? Boliye.");
                }
                return p;
            case "YOUTUBE_SEARCH":
                if (p.arg2.equals("play")) {
                    CommandParser.Result picked = typeSong(p.arg);
                    if (picked != null) return picked;
                    lastPickedName = ""; lastCategory = "";
                    setLastSong(p.arg);
                }
                return p;
            case "CHROME_INCOGNITO":
                // Chrome incognito me gana (v7.11): type-only ho
                // ("bhajan") to curated list se ek bhajan ka naam
                // chuno, wahi incognito me chalega — YouTube app
                // par poora jumla search kabhi nahi hoga.
                if ("play".equals(p.arg2)) {
                    if (p.arg == null || p.arg.trim().isEmpty()) {
                        CommandParser.Result auto = autoSong();
                        return r("CHROME_INCOGNITO", auto.arg,
                                "play", auto.label);
                    }
                    CommandParser.Result picked = typeSong(p.arg);
                    if (picked != null)
                        return r("CHROME_INCOGNITO", picked.arg,
                                "play", picked.label);
                    lastPickedName = ""; lastCategory = "";
                    setLastSong(p.arg);
                }
                return p;
            case "STOP_CONTEXT":
                lastSongQuery = ""; lastSongTime = 0; songVariant = 0;
                lastPickedName = ""; lastCategory = "";
                return p;
            case "UNKNOWN":
                // Canned "samajh nahi aaya" yahi bol dena dimag ka
                // raasta band kar deta hai: "kya tum gana chala sakti
                // ho" / "papa ko paise bhejo" ka jawab dimag dega.
                // UNKNOWN seedha wapas, asal jumla arg me saath.
                return p;
            case "CHAT":
                // negation canned jawab bhi ghume, har baar wahi line nahi
                if (p.arg.contains("nahi karungi")) return chat(rotate(NEGATION_POOL));
                return p;
            default:
                return p;
        }
    }

    private CommandParser.Result resolvePending(String raw, String s, String name) {
        String kind = pending;
        switch (kind) {
            case "CHAT_WHO": {
                // Jawab pura command bhi ho sakta hai ("Kanha ka
                // message open karo") ya sirf naam ("Kanha").
                CommandParser.Result p = CommandParser.parse(raw);
                if ((p.action.equals("OPEN_CHAT")
                        || p.action.equals("WHATSAPP_CHAT"))
                        && !p.arg.trim().isEmpty()) {
                    String chan = pendingChannel;
                    clearPending();
                    if (p.action.equals("WHATSAPP_CHAT")
                            || "whatsapp".equals(chan) || contextIsWhatsApp())
                        return r("WHATSAPP_CHAT", p.arg.trim(), "", "");
                    return p;
                }
                String who = s.replaceAll("\\b(ka|ki|ke|ko|message|chat|"
                        + "kholo|khol|open|karo|kar|do|dikhao|whatsapp|"
                        + "par|mein|pe)\\b", " ")
                        .replaceAll("\\s+", " ").trim();
                if (who.isEmpty() || VoiceFix.isGarbledFragment(raw)
                        || who.matches("haan|ha|yes|ok|okay|theek"))
                    return reaskOrGiveUp("CHAT_WHO",
                            "Phir se boliye Boss?",
                            "Boss, message wala kaam chhod diya. Naam "
                                    + "yaad aaye to bol dijiyega: Kanha ka "
                                    + "message open karo.");
                String chan2 = pendingChannel;
                clearPending();
                if ("whatsapp".equals(chan2) || contextIsWhatsApp())
                    return r("WHATSAPP_CHAT", who, "", "");
                return r("OPEN_CHAT", who, "", "");
            }
            case "REPEAT_CMD": {
                if (VoiceFix.isGarbledFragment(raw))
                    return reaskOrGiveUp("REPEAT_CMD",
                            "Phir se boliye Boss?",
                            "Boss, woh kaam chhod diya. Saaf bolkar "
                                    + "dobara try karein, jaise: WhatsApp kholo.");
                clearPending();
                return processInner(raw, name);
            }
            case "SONG": {
                // v6.4: garbled jawab ("बॉश कुरूप") gana bankar play
                // ho jata tha — dobara poochho, garbage kabhi nahi.
                if ((VoiceFix.isGarbledFragment(raw)
                        || VoiceFix.isPlaceholder(raw))
                        && SongPicker.matchKnownSong(s).isEmpty()
                        && typeSong(raw) == null)
                    return reaskOrGiveUp("SONG",
                            "Boss, sahi suna nahi. Kaun sa gana chalau? Naam boliye.",
                            "Boss, gana wala kaam chhod diya. Naam yaad aaye to bol dijiyega.");
                clearPending();
                if (s.equals("haan") || s.equals("ha") || s.equals("yes"))
                    return autoSong();
                if (CommandParser.isDelegation(s)) return autoSong();
                // "tum hi ho" / "kesariya" jawab hai to wahi naam chale:
                // vague "tum hi" samajh kar samay wala gana kabhi nahi.
                String knownSong = SongPicker.matchKnownSong(s);
                if (!knownSong.isEmpty()) {
                    lastPickedName = ""; lastCategory = "";
                    setLastSong(knownSong + " song");
                    return r("YOUTUBE_SEARCH", knownSong + " song", "play", "");
                }
                CommandParser.Result picked = typeSong(raw);
                if (picked != null) return picked;
                String q = songQuery(raw);
                if (q.isEmpty()) return autoSong(); // "koi bhi" / "tum hi laga do"
                lastPickedName = ""; lastCategory = "";
                setLastSong(q);
                return r("YOUTUBE_SEARCH", q, "play", "");
            }
            case "CONFIRM": {
                String heard = pendingHeard;
                clearPending();
                // "nahi karo" / "achha confirm nahi" kabhi haan nahi hai
                boolean yes = (hasWord(s, "haan", "ha", "yes") || s.equals("kar do")
                        || s.equals("sahi hai") || s.equals("theek hai"))
                        && !hasWord(s, "nahi", "na", "no");
                if (yes) {
                    CommandParser.Result hp = CommandParser.parse(heard);
                    if (!hp.action.equals("UNKNOWN")) return decorate(hp, heard, name);
                    return r("WEB_SEARCH", cleanRawQuery(heard), "", "");
                }
                return chat("Theek hai Boss, dobara bol dijiye, dhyaan se sunungi.");
            }
            case "SUBSCRIBE": {
                String q = CommandParser.stripVague(s.replaceAll(
                        "\\b(subscribe|channel|youtube|search|karke|phir|uske|baad|"
                        + "karo|kar|do|ko|use|usko|par|mein|pe|kholo|khol|open|ka|ki|ke)\\b", " ")
                        .replaceAll("\\s+", " ").trim())
                        .replaceAll("^some\\b", "sms").trim();
                // "us channel" jawab naam nahi hai: "us" subscribe-search
                // karne ki jagah dobara naam poochho.
                if (q.isEmpty() || q.matches("us|is|usi|isi|mere|meri|mera|apna|apni|"
                        + "wahi|woh|wo|ye|yeh|use|usko|isko|uski|iski|naam|name|"
                        + "channel naam|koi|koi sa|kisi|khud")
                        || VoiceFix.isPlaceholder(raw)
                        || VoiceFix.isGarbledFragment(raw)
                        || s.equals("haan") || s.equals("ha") || s.equals("yes"))
                    return reaskOrGiveUp("SUBSCRIBE",
                            "Boss, channel ka naam boliye, kis ko subscribe karun?",
                            "Boss, subscribe wala kaam chhod diya. Channel ka naam yaad aaye to bol dijiyega.");
                clearPending();
                return r("YOUTUBE_SUBSCRIBE", q, "", "");
            }
            case "CALL": {
                // "haan" / "ko" naam nahi hai: dobara poochho, lekin
                // 2 baar aisa jawab aaye to pending chhod do (loop nahi)
                if (s.equals("haan") || s.equals("ha") || s.equals("yes")
                        || s.equals("ok") || s.equals("okay")
                        || s.matches("koi|kisi|naam|name|kuch")
                        || VoiceFix.isGarbledFragment(raw)
                        || s.replaceAll("\\b(ko|par|mein|pe|ka|ki|ke)\\b", " ")
                                .replaceAll("\\s+", " ").trim().isEmpty())
                    return reaskOrGiveUp("CALL",
                            "Boss, kisko call karun? Naam ya number boliye.",
                            "Boss, call wala kaam chhod diya. Naam yaad aaye to bol dijiyega: mummy ko call karo.");
                // jawab me bhi "khud ko" = khud ka number, contact "khud" nahi
                if (has(s, "khud ko", "apne aap ko", "mere number par",
                        "mere hi number par", "apne number par", "mere number pe")
                        || s.matches("khud|mujhe|main|me|apne aap")) {
                    clearPending();
                    return r("CALL_NAME", "__self__", "", "");
                }
                // ank shabdon me: "nau aath saat ..." -> 9876543210,
                // "double nau ..." bhi. 11+ ank ho to kaat kar galat
                // number nahi, dobara poochho (limit ke saath).
                String spoken = CommandParser.spokenNumber(s);
                if (spoken.length() >= 7) {
                    clearPending();
                    return r("CALL_NUMBER", spoken, "", "");
                }
                if (CommandParser.hasDigitWord(s) && CommandParser.spokenDigitCount(s) >= 2)
                    return reaskOrGiveUp("CALL",
                            "Boss, number samajh nahi aaya. 10 ank ka number boliye, ya naam boliye.",
                            "Boss, call wala kaam chhod diya. Number yaad aaye to bol dijiyega.");
                CommandParser.Result p = CommandParser.parse(raw + " ko call karo");
                if (p.action.equals("CALL_NAME") || p.action.equals("CALL_NUMBER")) {
                    clearPending();
                    return p;
                }
                String num = s.replaceAll("[^0-9+]", "");
                if (num.length() >= 10) {
                    clearPending();
                    return r("CALL_NUMBER", num, "", "");
                }
                clearPending();
                return r("CALL_NAME", s, "", "");
            }
            case "MSG_WHO": {
                String who = s.replaceAll("\\b(ko|bhai|ji)\\b", " ")
                        .replaceAll("\\s+", " ").trim();
                // jawab me bhi "khud ko" / "mere number par" = __self__
                if (has(s, "khud ko", "apne aap ko", "mere number par",
                        "mere hi number par", "apne number par", "mere number pe")
                        || who.matches("khud|mujhe|main|me|apne aap|mere number|apne number"))
                    who = "__self__";
                // "ko" / "haan" naam nahi hai: dobara poochho, 2 baar
                // aisa jawab aaye to pending chhod do (loop nahi).
                // reaskOrGiveUp body/channel bachaye rakhta hai.
                if (who.isEmpty() || who.matches("haan|ha|yes|ok|okay|theek|"
                        + "koi|kisi|naam|name|kuch|khud")
                        || VoiceFix.isGarbledFragment(raw)
                        || who.split(" ").length > 7)
                    return reaskOrGiveUp("MSG_WHO",
                            "Boss, naam boliye, kisko message karna hai?",
                            "Boss, message wala kaam chhod diya. Naam yaad aaye to bol dijiyega: papa ko message karo hi.");
                String body = pendingHeard, channel = pendingChannel;
                if (body != null && !body.isEmpty()) {
                    clearPending();
                    return r(channel.equals("whatsapp") ? "WHATSAPP_MESSAGE" : "SMS_TO",
                            who, body,
                            CommandParser.composeTopic(body).isEmpty() ? "" : "compose");
                }
                pendingWho = who;
                return ask("MSG_BODY", "Boss, " + displayWho(who) + " ko kya likhna hai? Boliye.");
            }
            case "MSG_NUMBER": {
                String num = s.replaceAll("[^0-9]", "");
                if (num.length() == 12 && num.startsWith("91")) num = num.substring(2);
                else if (num.length() == 11 && num.startsWith("0")) num = num.substring(1);
                // ank shabdon me bhi: "nau aath saat ..." -> 9876543210,
                // "double nau ..." bhi. 11+ ank kaat kar galat number
                // kabhi nahi — num galat length ka ho to dobara poochho.
                if (num.length() != 10) {
                    String spoken = CommandParser.spokenNumber(s);
                    if (spoken.length() == 10) num = spoken;
                }
                if (num.length() == 10) {
                    String body = pendingHeard, channel = pendingChannel;
                    clearPending();
                    return r(channel.equals("sms") ? "SMS_NUMBER" : "WHATSAPP_NUMBER",
                            num, body, "");
                }
                // Do baar number na samajh aaye to atka state chhod do,
                // baar-baar wahi sawal nahi.
                if (++pendingAttempts >= 2) {
                    String body2 = pendingHeard, channel2 = pendingChannel;
                    CommandParser.Result q = ask("MSG_WHO",
                            "Boss, number wala kaam chhod diya. Kisko message karna hai, naam boliye?");
                    pendingHeard = body2; pendingChannel = channel2;
                    return q;
                }
                String whoN = pendingWho, bodyN = pendingHeard, chanN = pendingChannel;
                int att = pendingAttempts;
                CommandParser.Result q2 = ask("MSG_NUMBER",
                        "Boss, number samajh nahi aaya. 10 ank ka number boliye.");
                pendingWho = whoN; pendingHeard = bodyN; pendingChannel = chanN;
                pendingAttempts = att;
                return q2;
            }
            case "MSG_BODY": {
                String who = pendingWho, channel = pendingChannel;
                // Jawab me bhi kaam-shabd ("hi message bhejo") text nahi hai.
                String body = CommandParser.cleanBody(raw == null ? "" : raw.trim());
                if (body.isEmpty())
                    return reaskOrGiveUp("MSG_BODY",
                            "Boss, " + displayWho(who) + " ko kya likhna hai? Boliye.",
                            "Boss, message wala kaam chhod diya. Bolna ho to bol dijiyega: papa ko message karo hi.");
                clearPending();
                return r(channel.equals("whatsapp") ? "WHATSAPP_MESSAGE" : "SMS_TO",
                        who, body,
                        CommandParser.composeTopic(body).isEmpty() ? "" : "compose");
            }
            case "ALARM": {
                CommandParser.Result p = CommandParser.parse("alarm lagao " + raw);
                if (p.action.equals("ALARM")) { clearPending(); return p; }
                return reaskOrGiveUp("ALARM",
                        "Boss, time samajh nahi aaya. Boliye jaise: subah 7 baje.",
                        "Boss, alarm wala kaam chhod diya. Time yaad aaye to bol dijiyega: subah 7 baje alarm lagao.");
            }
            case "TIMER": {
                CommandParser.Result p = CommandParser.parse("timer lagao " + raw);
                if (p.action.equals("TIMER")) { clearPending(); return p; }
                return reaskOrGiveUp("TIMER",
                        "Boss, kitne minute? Sirf number boliye, jaise 5.",
                        "Boss, timer wala kaam chhod diya. Bolna ho to bol dijiyega: 5 minute timer lagao.");
            }
            case "SEARCH": {
                String channel = pendingChannel;
                String q = cleanRawQuery(raw);
                // Jawab me "search karo" bhi bola ho to woh query nahi.
                q = CommandParser.stripVague(q.replaceAll(
                        "\\b(search|dhundho|khojo|karo|kar|do|ye|yeh)\\b", " ")
                        .replaceAll("\\s+", " ").trim());
                if (channel.equals("youtube")) q = CommandParser.stripVague(q);
                if (CommandParser.isVagueQuery(q)
                        || q.matches("naam|name|channel naam|koi|kisi|kuch")
                        || VoiceFix.isPlaceholder(raw)
                        || VoiceFix.isGarbledFragment(raw)
                        || s.equals("haan") || s.equals("ha") || s.equals("yes"))
                    return reaskOrGiveUp("SEARCH",
                            "Boss, kya search karun? Koi topic ya naam boliye.",
                            "Boss, search wala kaam chhod diya. Topic yaad aaye to bol dijiyega.");
                clearPending();
                if (channel.equals("youtube")) {
                    String knownQ = SongPicker.matchKnownSong(s);
                    if (!knownQ.isEmpty()) q = knownQ + " song";
                    else if (has(s, "gana", "song", "music"))
                        q = CommandParser.smartSongQuery(q);
                    return r("YOUTUBE_SEARCH", q, "play", "");
                }
                if (channel.equals("spotify"))
                    return r("SPOTIFY_SEARCH", CommandParser.stripVague(s), "", "");
                if (channel.equals("playstore"))
                    return r("PLAYSTORE_SEARCH", CommandParser.stripVague(s), "", "");
                if (!channel.isEmpty() && !channel.equals("chrome")
                        && !channel.equals("google"))
                    // Khuli app ke andar search (whatsapp/telegram/…)
                    return r("INAPP_SEARCH_TYPE", channel, q, "");
                return r("WEB_SEARCH", q, "", "");
            }
            case "MAPS": {
                if (s.isEmpty() || s.equals("haan") || s.equals("ha") || s.equals("yes"))
                    return reaskOrGiveUp("MAPS",
                            "Boss, kahan ka rasta dikhau? Jagah ka naam boliye.",
                            "Boss, rasta wala kaam chhod diya. Jagah yaad aaye to bol dijiyega.");
                clearPending();
                return r("MAPS_SEARCH", s, "", "");
            }
            case "REMINDER": {
                String task = pendingWho;
                CommandParser.Result p = CommandParser.parse(
                        "yaad dilana " + raw + " " + task);
                if (p.action.equals("REMINDER")) { clearPending(); return p; }
                return reaskOrGiveUp("REMINDER",
                        "Boss, time samajh nahi aaya. Boliye jaise: subah 7 baje.",
                        "Boss, reminder wala kaam chhod diya. Time yaad aaye to dobara bol dijiyega.");
            }
            case "UNSUBSCRIBE": {
                String nm = CommandParser.cleanInnerName(s);
                if (nm.isEmpty() || VoiceFix.isGarbledFragment(raw))
                    return reaskOrGiveUp("UNSUBSCRIBE",
                            "Boss, kis channel ko unsubscribe karun? Naam boliye.",
                            "Boss, unsubscribe wala kaam chhod diya.");
                clearPending();
                return r("YOUTUBE_UNSUBSCRIBE", nm, "", "");
            }
            case "COMMENT_TEXT": {
                String text = raw == null ? "" : raw.trim();
                if (text.isEmpty() || VoiceFix.isGarbledFragment(raw))
                    return reaskOrGiveUp("COMMENT_TEXT",
                            "Boss, kya comment likhun? Boliye.",
                            "Boss, comment wala kaam chhod diya.");
                String act = pendingHeard, app = pendingChannel,
                        who = pendingWho;
                clearPending();
                return r("SCREEN_ACTION",
                        act.isEmpty() ? "comment" : act, app,
                        who + "\n" + text);
            }
            case "SHARE_WHO": {
                String nm = CommandParser.cleanInnerName(s);
                if (nm.isEmpty() || VoiceFix.isGarbledFragment(raw))
                    return reaskOrGiveUp("SHARE_WHO",
                            "Boss, kisko share karun? Naam boliye.",
                            "Boss, share wala kaam chhod diya.");
                String app = pendingChannel;
                clearPending();
                return r("SCREEN_ACTION", "share_person", app, nm);
            }
            case "PROFILE_WHO": {
                // "modi ji ka aur follow bhi kar dena" -> sirf modi
                String nm = CommandParser.cleanInnerName(s);
                if (nm.isEmpty() || nm.matches("kisi|khud|koi|naam|name|"
                        + "haan|ha|yes")
                        || VoiceFix.isGarbledFragment(raw))
                    return reaskOrGiveUp("PROFILE_WHO",
                            "Boss, naam boliye, kiska profile kholun?",
                            "Boss, profile wala kaam chhod diya. Naam yaad aaye to bol dijiyega.");
                String chan = pendingChannel, fol = pendingHeard;
                clearPending();
                return r("facebook".equals(chan)
                        ? "FACEBOOK_PROFILE" : "INSTAGRAM_PROFILE",
                        nm, fol == null ? "" : fol, "");
            }
            case "OWNER_PROFILE": {
                clearPending();
                if (hasWord(s, "haan", "ha", "yes", "ok", "okay")
                        || has(s, "khol do", "kholo", "profile khol",
                                "kar do", "theek hai"))
                    return r("OWNER_PROFILE_OPEN", OWNER_PROFILE_URL, "", "");
                return chat("Theek hai Boss. Kuch aur karna ho to bol dijiye.");
            }
            case "SONG_OFFER": {
                clearPending();
                if (has(s, "joke")) return r("JOKE", "", "", "");
                if (has(s, "shayari")) return r("SHAYARI", "", "", "");
                if (has(s, "haan", "ha", "han", "yes", "ok", "ji",
                        "gana", "song", "chalao", "sunao",
                        "chala do", "laga do", "kar do")) {
                    if (has(s, "sukoon") || s.equals("haan")
                            || s.equals("ha") || s.equals("han")
                            || s.equals("yes") || s.equals("ji"))
                        return pickSong(SongPicker.LOFI);
                    CommandParser.Result picked = typeSong(raw);
                    if (picked != null) return picked;
                    String q = songQuery(raw);
                    if (q.isEmpty()) return autoSong();
                    lastPickedName = ""; lastCategory = "";
                    setLastSong(q);
                    return r("YOUTUBE_SEARCH", q, "play", "");
                }
                return chat("Theek hai Boss. Kuch aur karna ho to bol dijiye.");
            }
            default:
                clearPending();
                return decorate(CommandParser.parse(raw), raw, name);
        }
    }


    /** Pichla follow/subscribe kaam dobara: naam jumle me na ho
     *  to 1 ghante ki yaad se wahi naam/app. Naam saaf bola ho to
     *  null (aam parser chalega). */
    private CommandParser.Result resolveFollowUp(String s) {
        // v7.5: sirf "unfollow kar do / use unfollow karo" bole to
        // pichla wala naam hi hai, dobara mat poochho.
        if (s.matches("^(phir se |dobara )?(use |usko |ise |isko )?"
                + "unfollow (kar do|karo|kar)$")) {
            Turn prevU = lastMatching("INSTAGRAM_PROFILE",
                    "FACEBOOK_PROFILE");
            if (prevU != null && prevU.arg != null
                    && !CommandParser.cleanInnerName(prevU.arg).isEmpty())
                return r(prevU.action,
                        CommandParser.cleanInnerName(prevU.arg),
                        "unfollow", "");
            return null; // naam hi nahi, parser sawal karwayega
        }
        boolean followWord = hasWord(s, "follow") || s.contains("फॉलो");
        boolean again = has(s, "phir se", "dobara", "wapas", "unfollow",
                "follow back", "use follow", "usko follow", "ise follow",
                "isko follow", "wahi follow", "फिर से", "दोबारा");
        boolean bareFollow = s.matches(
                "^(follow|फॉलो) (kar do|karo|kar|do)$");
        if (followWord && (again || bareFollow)) {
            CommandParser.Result fresh = CommandParser.parse(s);
            String nm = fresh.arg == null ? ""
                    : CommandParser.cleanInnerName(fresh.arg);
            // Saaf naya naam bola hai to wahi, warna pichla wala.
            if ((fresh.action.equals("INSTAGRAM_PROFILE")
                    || fresh.action.equals("FACEBOOK_PROFILE"))
                    && !nm.isEmpty() && !again)
                return null;
            Turn prev = lastMatching("INSTAGRAM_PROFILE",
                    "FACEBOOK_PROFILE");
            if (prev != null && prev.arg != null
                    && !CommandParser.cleanInnerName(prev.arg).isEmpty())
                return r(prev.action,
                        CommandParser.cleanInnerName(prev.arg),
                        "follow", "");
            if (bareFollow) return null; // naam hi nahi, sawal hoga
        }
        if (s.matches("^(wahi karo|wahi kar do|dobara karo|"
                + "phir se karo|phir se kar do|wahi phir karo)$")) {
            Turn prev = lastMatching("INSTAGRAM_PROFILE",
                    "FACEBOOK_PROFILE", "YOUTUBE_SUBSCRIBE",
                    "TELEGRAM_OPEN", "OPEN_APP", "YOUTUBE_SEARCH");
            if (prev != null && prev.arg != null
                    && !prev.arg.trim().isEmpty())
                return r(prev.action, prev.arg, prev.arg2, prev.label);
        }
        return null;
    }

    /** Khuli app ke andar ka command samjho (v5.7):
     *  WhatsApp khula hai + "bank of india ko tap karo" = wahi chat;
     *  YouTube khula hai + "search wala kholo" phir "kesariya search
     *  karo" = YouTube ke andar search; "papa kholo" WhatsApp me =
     *  papa ki chat (nayi app dhundhne kabhi nahi jayegi). */
    private CommandParser.Result resolveContext(String raw, String s) {
        String[] ctx = contextApp();
        String label = ctx == null ? "" : ctx[0];
        String pkg = ctx == null ? "" : ctx[1];
        String low = label.toLowerCase(Locale.ROOT);
        CommandParser.Result fresh = CommandParser.parse(raw);
        // Parser ke context action par khuli app chipka do, taaki
        // execute sahi app saamne laakar wahi tap/search kare.
        switch (fresh.action) {
            case "INSTAGRAM_PROFILE":
                // Facebook khula hai aur app-naam nahi bola:
                // "papa ki profile kholo / modi ko follow karo"
                // wahi app ka kaam hai (v7.7).
                if (low.equals("facebook")
                        && !hasWord(s, "instagram"))
                    return r("FACEBOOK_PROFILE", fresh.arg,
                            fresh.arg2, fresh.label);
                return null;
            case "CLICK_TEXT": case "FIRST_ITEM": case "SCROLL":
                return r(fresh.action, fresh.arg,
                        fresh.arg2.isEmpty() ? pkg : fresh.arg2,
                        fresh.label.isEmpty() ? label : fresh.label);
            case "INAPP_SEARCH":
                return r("INAPP_SEARCH",
                        fresh.arg.isEmpty()
                                ? (low.isEmpty() ? pkg : low) : fresh.arg,
                        pkg, label);
            case "SCREEN_ACTION":
                // App ka naam na bola ho to khuli app hi hai:
                // Instagram khula + "like karo" = wahi like.
                if (fresh.arg2.isEmpty()
                        && low.matches("instagram|facebook|youtube|"
                                + "telegram|whatsapp"))
                    return r("SCREEN_ACTION", fresh.arg, low,
                            fresh.label);
                return null;
            default: break;
        }
        if (ctx == null) return null;
        // Parser ne naam saaf nikaal liya ho to context use na
        // bigade — dusri baar wahi command par naam poochhti thi.
        if ((fresh.action.equals("INSTAGRAM_PROFILE")
                || fresh.action.equals("FACEBOOK_PROFILE")
                || fresh.action.equals("TELEGRAM_OPEN"))
                && fresh.arg != null && !fresh.arg.trim().isEmpty())
            return null;
        // v6.4: Instagram khula + "modi ko follow karo", Telegram
        // khula + "g18 join karo" UNKNOWN ho jata tha.
        if (low.equals("instagram")
                && hasWord(s, "follow", "unfollow")) {
            String verb = hasWord(s, "unfollow")
                    && !has(s, "phir se follow", "dobara follow")
                    ? "unfollow" : "follow";
            String nm = CommandParser.cleanInnerName(s.replaceAll(
                    "\\b(ko|follow|unfollow|karo|kar|do|"
                    + "instagram|par|mein|pe|id|profile)\\b", " "));
            if (!nm.isEmpty() && nm.split(" ").length <= 4
                    && !nm.matches("kisi|khud|koi|naam|name"))
                return r("INSTAGRAM_PROFILE", nm, verb, "");
            return null; // naam pichli baat se decorate lega
        }
        if (low.equals("telegram") && hasWord(s, "join")) {
            String nm = s.replaceAll("\\b(ko|join|karo|kar|do|"
                    + "telegram|par|mein|pe|channel|group)\\b", " ")
                    .replaceAll("\\s+", " ").trim();
            if (!nm.isEmpty() && nm.split(" ").length <= 4)
                return r("TELEGRAM_OPEN", nm, "channel", "");
        }
        // "ye wala chalao/kholo" khuli app me = pehla item/video
        if (s.matches("^(ye|yeh|wo|woh) (wala|wali) "
                + "(chalao|kholo|khol do|dabao|play karo)$"))
            return r("FIRST_ITEM",
                    has(s, "chalao", "play") ? "play" : "open", pkg, label);
        // "isme modi ji ..." (v7.28 screenshot): Instagram khula
        // hai, naam bola hai, aakhri shabd galat suna gaya —
        // "sahi suna nahi" ki jagah wahi profile search karo.
        if ((low.equals("instagram") || low.equals("facebook"))
                && (s.startsWith("isme ") || s.startsWith("usme ")
                    || s.startsWith("ab isme ") || s.startsWith("ab usme "))) {
            String nm = CommandParser.knownProfileName(s);
            if (!nm.isEmpty())
                return r(low.equals("facebook")
                        ? "FACEBOOK_PROFILE" : "INSTAGRAM_PROFILE",
                        nm, "", "");
        }
        // "kesariya search karo" — app ka naam na bola ho to khuli
        // app ke andar hi search hai, Google par kabhi nahi.
        if (has(s, "search", "dhundho", "khojo")
                && !hasWord(s, "youtube", "google", "chrome", "whatsapp",
                        "telegram", "instagram", "facebook")
                && !has(s, "message", "call", "subscribe")) {
            String q = CommandParser.stripVague(s.replaceAll(
                    "\\b(search|dhundho|khojo|karo|kar|do|isme|usme|"
                            + "ismein|usmein|ye|yeh|wo|woh)\\b", " ")
                    .replaceAll("\\s+", " ").trim());
            if (!q.isEmpty() && !CommandParser.isVagueQuery(q)) {
                if (low.equals("youtube")) {
                    boolean song = has(s, "gana", "song", "music");
                    String sq = song ? CommandParser.smartSongQuery(q) : q;
                    if (song) { lastPickedName = ""; lastCategory = "";
                        setLastSong(sq); }
                    return r("YOUTUBE_SEARCH", sq, song ? "play" : "", "");
                }
                return r("INAPP_SEARCH_TYPE", low, q, label);
            }
            // Bina naam "search karo" aam search hai — khuli app ke
            // andar wala matlab sirf "search wala kholo" ke baad hai
            // (pending SEARCH) ya naam ke saath ("kesariya search karo").
            return null;
        }
        // "papa kholo" / "bank of india kholo" khuli app ke andar:
        // naam mashhoor app ka na ho to andar wala item/chat hai.
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "^(.+?)(?: ki chat| ka channel| ki profile| channel| group)? "
                        + "(?:kholo|khol do|open karo)$").matcher(s);
        if (m.matches()
                && fresh.action.matches(
                        "OPEN_APP_BY_NAME|UNKNOWN|YOUTUBE_CHANNEL")) {
            String nm = m.group(1).trim()
                    .replaceAll("\\s+(ko|ka|ki|ke|channel|group)$", "").trim();
            if (!nm.isEmpty() && nm.split(" ").length <= 5
                    && !CommandParser.isKnownAppName(nm)
                    && !has(nm, "message", "call", "gana", "song",
                            "torch", "alarm", "search", "wahi", "phir",
                            "usko", "use", "wo", "woh", "ye", "yeh")) {
                switch (low) {
                    case "whatsapp":
                        return r("CLICK_TEXT", nm, pkg, label);
                    case "telegram":
                        return r("TELEGRAM_OPEN", nm, "channel", "");
                    case "instagram":
                        return r("INSTAGRAM_PROFILE", nm, "", "");
                    case "facebook":
                        return r("FACEBOOK_PROFILE", nm, "", "");
                    case "youtube":
                        return r("YOUTUBE_SEARCH", nm, "", "");
                    default:
                        return r("CLICK_TEXT", nm, pkg, label);
                }
            }
        }
        return null;
    }

    /** Pichli 15 minute ki baat se chhota hint/reference samjho:
     *  "video wala app", "neele wala icon", "usko band karo",
     *  "wahi phir kholo", "usme arijit search karo". */
    private CommandParser.Result resolveHint(String raw, String s, String name) {
        Turn last = lastTurn();
        boolean shortUtterance = s.split(" ").length <= 7;
        // "usko band karo" — jo chal raha tha wahi band
        if (has(s, "usko band", "use band", "woh band", "wo band", "isko band")
                || (s.equals("band karo") && last != null)) {
            if (last != null && last.action.equals("TORCH")) return r("TORCH", "off", "", "");
            if (last != null && last.action.equals("OPEN_APP")) return r("HOME", "", "", "");
            return r("STOP_CONTEXT", "", "", "");
        }
        // "wahi phir kholo" — pichla app/search dobara
        if (has(s, "wahi phir kholo", "wahi kholo", "usko phir kholo", "use phir kholo",
                "wo phir kholo", "wahi wala kholo")) {
            Turn prev = lastMatching("OPEN_APP", "YOUTUBE_SEARCH", "WEB_SEARCH", "CAMERA");
            if (prev != null)
                return r(prev.action, prev.arg, prev.arg2, prev.label);
            return r("REPEAT", "", "", "");
        }
        // "ab isme ye karo" (v7.18): baar-baar poora command
        // nahi — jo screen khuli hai usi me karna hai. App ka
        // naam dobara liye bina screen dekhkar karegi.
        if ((has(s, "ab isme", "ab usme", "isme ye", "usme ye",
                "yahi par", "isi me", "isi par", "ab ye karo",
                "ab isko", "ab usko")
                || s.startsWith("ab isme ") || s.startsWith("isme "))
                && has(s, "karo", "kar do", "lagao", "dabao",
                        "tap", "kholo", "chalao", "likho", "bhejo",
                        "chuno", "select", "on karo", "off karo",
                        "follow", "like", "share", "save", "scroll", "note",
                        "story", "comment", "subscribe", "unfollow",
                        "dislike", "profile", "reel", "photo", "video")
                && !has(s, "search karo", "dhundho")
                && !s.contains("?")) {
            return r("SCREEN_AGENT", raw.trim(), "", "");
        }
        // "usme search karo" — pichle app ke andar search
        if (has(s, "usme", "isme") && has(s, "search", "dhundho", "likho")
                && !has(s, "youtube", "chrome", "google")) {
            Turn prev = lastMatching("OPEN_APP", "YOUTUBE_SEARCH", "WEB_SEARCH");
            if (prev == null) return null; // bina pichli baat ke parser hi samjhe
            String appLabel = prev == null ? "" : (prev.label + " " + prev.arg).toLowerCase(Locale.ROOT);
            String q = CommandParser.stripVague(s.replaceAll(
                    "\\b(usme|isme|search|karo|kar|do|dhundho|likho|youtube|chrome|google)\\b", " ")
                    .replaceAll("\\s+", " ").trim());
            boolean yt = appLabel.contains("youtube") || (prev != null && prev.action.equals("YOUTUBE_SEARCH"));
            if (CommandParser.isVagueQuery(q)) {
                pendingChannel = yt ? "youtube" : "chrome";
                return ask("SEARCH", yt ? "Boss, YouTube par kya search karun? Naam boliye."
                        : "Boss, kya search karun? Boliye.");
            }
            if (yt) {
                if (has(s, "gana", "song")) {
                    CommandParser.Result picked = typeSong(q);
                    if (picked != null) return picked;
                }
                String sq = has(s, "gana", "song") ? CommandParser.smartSongQuery(q) : q;
                if (has(s, "gana", "song")) { lastPickedName = ""; lastCategory = ""; setLastSong(sq); }
                return r("YOUTUBE_SEARCH", sq, "play", "");
            }
            return r("WEB_SEARCH", q, "", "");
        }
        // App khulne ke baad andar ka naam: "telegram kholo" ke baad
        // "g18 channel kholo" / "g18 kholo", "youtube kholo" ke baad
        // "tseries channel kholo" — app-naam dhundhne na jaye.
        {
            Turn prevApp = lastMatching("OPEN_APP");
            java.util.regex.Matcher cm = java.util.regex.Pattern.compile(
                    "^(.+?)(?: (channel|group))? (?:kholo|khol do|open karo|join karo)$")
                    .matcher(s);
            if (prevApp != null && cm.matches()
                    && (CommandParser.parse(s).action.matches("OPEN_APP_BY_NAME|UNKNOWN")
                        || cm.group(2) != null)) {
                String nm = cm.group(1).trim()
                        .replaceAll("\\s+(ka|ki|ke)$", "").trim();
                String kind = cm.group(2);
                if ("Telegram".equals(prevApp.label) && !nm.isEmpty()
                        && (kind != null || !nm.contains(" ")))
                    return r("TELEGRAM_OPEN", nm,
                            "group".equals(kind) ? "group" : "channel", "");
                if ("YouTube".equals(prevApp.label) && "channel".equals(kind)
                        && !nm.isEmpty())
                    return r("YOUTUBE_SEARCH", nm, "", "");
            }
        }
        // Descriptive hint: rang wala hint sirf pichla kaam fail/context par
        // ("neele wala gana chalao" kabhi Telegram na khole).
        boolean prevFailed = last != null && (last.failed
                || last.action.equals("OPEN_APP_BY_NAME") || last.action.equals("UNKNOWN"));
        boolean colourHint = has(s, "neela", "neele", "hara", "hare", "lal",
                "gulabi", "peela", "peele");
        if (shortUtterance && !isStrongCommand(CommandParser.parse(s))
                && (prevFailed || (has(s, "wala", "wali", "icon") && !colourHint))) {
            String alias = null;
            if (has(s, "video wala", "video wali")) alias = "youtube";
            else if (has(s, "gana wala", "music wala")) return ask("SONG",
                    "Hey Boss, kaun sa song sunna hai? Naam boliye, ya boliye \"koi bhi Hindi old song\".");
            else if (has(s, "photo wala", "tasveer wala")) alias = "gallery";
            else if (has(s, "camera wala")) return r("CAMERA", "", "", "");
            else if (has(s, "message wala", "chat wala")) alias = "whatsapp";
            else if (has(s, "neela", "neele")) alias = "telegram";
            else if (has(s, "hara", "hare")) alias = "whatsapp";
            else if (has(s, "lal")) alias = "youtube";
            else if (has(s, "gulabi")) alias = "instagram";
            else if (has(s, "peela", "peele")) alias = "snapchat";
            else if (has(s, "shopping wala", "kharidari wala")) alias = "amazon";
            else if (has(s, "call wala", "phone wala")) alias = "phone";
            if (alias != null) {
                CommandParser.Result p = CommandParser.parse(alias + " kholo");
                if (p.action.equals("OPEN_APP")) return p;
            }
            if (prevFailed && has(s, "wo wala", "wahi wala", "woh wala")
                    && last != null && !last.arg.isEmpty()) {
                CommandParser.Result p = CommandParser.parse(last.arg + " kholo");
                if (p.action.equals("OPEN_APP")) return p;
            }
        }
        return null;
    }

    /** Pending ka seedha jawab hai ya naya command? SEARCH/MAPS me bina
     *  command-verb wala topic jawab hai ("Delhi ka mausam"); CONFIRM me
     *  haan jawab hai. Baaki strong command hamesha jeetega. */
    private boolean isPendingAnswer(String s, CommandParser.Result fresh) {
        boolean verb = has(s, "kholo", "khol", "open", "chalao", "lagao", "karo",
                "bajao", "sunao", "band", "pause", "search", "play", "bhejo", "likho");
        // MSG_NUMBER: sirf ank wala jawab pending ka hai; naya saaf command
        // ("haay message karo") hamesha jeetega, number nahi mangega.
        if (pending.equals("MSG_NUMBER"))
            return s.replaceAll("[^0-9]", "").length() >= 7
                    || CommandParser.spokenNumber(s).length() >= 10;
        // SUBSCRIBE: channel ka naam jawab hai ("sms sumit 06" parser ko
        // SMS jaisa lag sakta hai, lekin pending ka jawab wahi hai);
        // saaf command-verb aaye to naya command jeetega
        if (pending.equals("SUBSCRIBE")) return !verb;
        // MSG_BODY: message ka text aam taur par command nahi hota
        // ("kal youtube kholo" = message). Lekin ekdam saaf chhota command
        // ("torch chalao") aaye to wahi jeetega, pending hat jayega.
        if (pending.equals("MSG_BODY")) {
            // "hi/namaste message karo" ya "message karo hi" jawab me
            // greeting hi asal text hai — naya "kisko message" sawal
            // poochh kar papa aur text dono kabhi na khoyein.
            if (s.matches("^(good morning|good night|hi|hello|haay|hay|namaste|"
                    + "dhanyavaad) (message|sms) (karo|bhejo|likho)$")
                    || s.matches("^(message|sms) (karo|bhejo|likho) "
                    + "(good morning|good night|hi|hello|haay|hay|namaste|dhanyavaad)$"))
                return true;
            return !isPureCommand(s);
        }
        // v6.4: sirf "chalao" jawab nahi hai — "bore" ke baad
        // "torch chalao" gana ban jata tha. Naya command jeetega.
        if (pending.equals("SONG_OFFER")
                && (has(s, "haan", "gana", "song", "joke", "shayari", "sukoon")
                    || s.equals("chalao") || s.equals("sunao")
                    || s.equals("gana chalao") || s.equals("shayari sunao")))
            return true;
        if (pending.equals("CONFIRM"))
            return hasWord(s, "haan", "ha", "yes") && !verb;
        if ((pending.equals("SEARCH") || pending.equals("MAPS")) && !verb) return true;
        // Search khula hai aur jawab "kesariya search karo" hai: ye
        // usi app ke search ka jawab hai, naya web-search command nahi.
        if (pending.equals("SEARCH")
                && has(s, "search", "dhundho", "khojo")
                && !has(s, "kholo", "khol", "open", "call", "message",
                        "torch", "alarm", "band", "subscribe"))
            return true;
        return false;
    }
    /** Ekdam saaf chhota command phrase, bina extra shabd ke. */
    private boolean isPureCommand(String s) {
        if (s.split(" ").length > 5) return false;
        return s.matches("^(torch|youtube|whatsapp|instagram|chrome|camera|gana|song|"
                + "alarm|timer|volume|brightness|flashlight)\\b.*"
                + "\\b(chalao|kholo|khol do|band karo|lagao|bajao|sunao|open karo)$")
                || s.matches("^.*\\b(message karo|call karo|message bhejo)\\b.*$");
    }
    /** Jawab number jaisa lagta hai? Ank, ya ank wale shabd (nau aath saat…). */
    private boolean looksLikeNumber(String s) {
        if (s.replaceAll("[^0-9]", "").length() >= 4) return true;
        return has(s, "shunya", "ek do", "do teen", "nau", "aath", "saat",
                "chhe", "paanch", "chaar", "teen", "double", "triple",
                "शून्य", "नौ", "आठ", "सात", "छह", "पाँच", "पांच", "चार", "तीन");
    }

    /** Pehchana hua koi bhi command: pending ke beech aaye to wahi
     *  execute ho, purana sawal turant khatm. Sirf baatcheet wale
     *  jawab (CHAT/GREETING waghera) pending ko nahi todte. */
    /** Pending ke beech aayi baatcheet: greeting, haal-chaal, shukriya,
     *  pehchan, bore/mood wali baat, mana karna, capability-sawal.
     *  Akela "haan"/"nahi" isme nahi — woh pending ka jawab/cancel hai. */
    private boolean isChatPhrase(String s, CommandParser.Result fresh) {
        // "kya tum gana chala sakti ho" sawal hai, gana ka naam nahi:
        // verb saath ho tab bhi pending use na khaye, dimag jawab de.
        if (has(s, "sakti ho", "sakte ho", "sakta hai", "sakti hai")
                && hasWord(s, "kya", "tum", "aap")) return true;
        // Greeting ke saath asal command ho ("tum hi laga do",
        // "namaste gana chalao") to woh baatcheet nahi, pending ka
        // jawab/command hai — chat route use na khaye.
        if (!has(s, "kuch sunao")
                && has(s, "chalao", "kholo", "lagao", "bajao", "sunao",
                        "bhejo", "call karo", "message karo", "band karo"))
            return false;
        switch (fresh.action) {
            case "GREETING": case "HOW_ARE_YOU": case "THANKS":
            case "IDENTITY": case "CREATOR": case "OWNER_INFO": case "GOOD_MORNING":
            case "GOOD_NIGHT": case "HELP": case "NAME_QUERY":
                return true;
            case "CHAT":
                return fresh.arg.contains("nahi karungi");
            case "UNKNOWN":
                return has(s, "sakti ho", "sakte ho");
            default:
                break;
        }
        if (s.equals("haan") || s.equals("ha") || s.equals("yes")
                || s.equals("nahi") || s.equals("na") || s.equals("no"))
            return false;
        return has(s, "kya kar rahi ho", "kya kar rahe ho", "bore ho raha",
                "bore ho rahi", "boriyat", "mood kharab", "udaas hoon",
                "udas hoon", "thak gaya", "thak gayi", "tum bahut achhi",
                "tum achhi ho", "tum best ho", "tumse baat karni hai",
                "baat karo", "baat karte hain", "kuch sunao",
                "tumhari umar", "kahan rehti ho", "bhookh lagi",
                "samajh gaya", "samajh gayi", "okay", "ok theek hai");
    }

    private boolean isStrongCommand(CommandParser.Result p) {
        switch (p.action) {
            case "UNKNOWN": case "CHAT": case "GREETING": case "THANKS":
            case "HOW_ARE_YOU": case "IDENTITY": case "NAME_QUERY":
            case "CREATOR": case "OWNER_INFO": case "GOOD_MORNING": case "GOOD_NIGHT":
                return false;
            default:
                return true;
        }
    }

    private CommandParser.Result smallTalk(String s, String name) {
        // Message command saath ho to baatcheet wala jawab use na khaye:
        // "bore ho raha hai papa ko message karo hi" message hi hai.
        if (has(s, "message karo", "message bhejo", "message likho",
                "sms karo", "sms bhejo", "whatsapp karo")) return null;
        // chatTurn sirf canned-variant rotation ke liye hai (rotate())
        if (has(s, "kya kar rahi ho", "kya kar rahe ho", "kya ho raha hai"))
            return chat("Boss, aapke command ka wait kar rahi thi. Boliye, kya karun — "
                    + "gana chalau, call karun, ya kuch search karun?");
        if (has(s, "bore ho raha", "bore ho rahi", "boriyat", "mann nahi lag raha")) {
            setPending("SONG_OFFER");
            return chat("Arre Boss, bore mat hoiye! Ek achha sa gana chalau, joke sunau, "
                    + "ya shayari? Bas bol dijiye.");
        }
        if (has(s, "mood kharab", "udaas hoon", "udas hoon", "thak gaya", "thak gayi")) {
            setPending("SONG_OFFER");
            return chat("Boss, aaram kijiye. Main ek sukoon wala gana chala dun? "
                    + "Boliye \"haan\" to chala deti hoon.");
        }
        if (has(s, "tum bahut achhi", "tum achhi ho", "tum best ho", "bahut badhiya ho"))
            return chat("Shukriya Boss! Aur kuch karun?");
        // v7.50 aam baat: "bahut achha hai" par "Phir se boliye"
        // nahi — pyaar se jawab, baat-cheet samjho.
        if (has(s, "bahut achha hai", "bahut accha hai",
                "bahut achhi hai", "bahut badhiya hai",
                "achha hai", "accha hai", "badhiya hai",
                "mast hai", "super hai", "wah", "kya baat hai",
                "bahut khoob", "shabash", "great", "awesome",
                "nice", "very good", "bahut sundar"))
            return chat(rotate(new String[]{
                    "Shukriya Boss! Aapko achha laga, bas yahi "
                            + "meri khushi hai. Aur kuch karun?",
                    "Hehe, dhanyavaad Boss! Boliye, aage kya "
                            + "karun aapke liye?",
                    "Aap khush to main khush Boss! Kuch aur "
                            + "boliye, sun rahi hoon."}));
        if (has(s, "theek ho", "thik ho", "sab theek hai",
                "sab thik hai", "main theek hoon",
                "main thik hoon", "badheya", "badhiya hoon"))
            return chat("Achha laga sunkar Boss! Boliye, "
                    + "kya karun aapke liye?");
        if (has(s, "haha", "hahaha", "hehe", "lol", "mazedaar",
                "funny hai", "hasi aa gayi"))
            return chat("Hehe Boss, aap has diye to mera din "
                    + "ban gaya! Aur kuch sunau?");
        if (has(s, "tumse baat karni hai", "baat karo", "baat karte hain"))
            return chat("Haan Boss, main sun rahi hoon. Boliye, kya baat hai?");
        if (has(s, "hasao", "hasa do", "hasi aa"))
            return r("JOKE", "", "", "");
        if (has(s, "kuch sunao", "kuch achha sunao")) {
            setPending("SONG_OFFER");
            return chat("Boss, gana sunau ya shayari? Boliye — \"gana chalao\" ya \"shayari sunao\".");
        }
        if (has(s, "tumhari umar", "kitne saal ki ho"))
            return chat("Boss, main to hamesha young hoon, aapki " + name + "!");
        if (has(s, "kahan rehti ho", "kahan ho tum"))
            return chat("Boss, main aapke phone me hi rehti hoon, hamesha aapke saath.");
        if (has(s, "bhookh lagi", "khana khaya"))
            return chat("Boss, pehle khana kha lijiye, sehat sabse pehle. "
                    + "Chaaho to paas ke restaurant ka rasta dikha dun?");
        if (s.equals("haan") || s.equals("ha") || s.equals("yes"))
            return chat("Ji Boss, boliye, kya karun?");
        if (s.equals("nahi") || s.equals("na") || s.equals("no"))
            return chat(rotate(CANCEL_POOL));
        if (has(s, "samajh gaya", "samajh gayi", "okay", "ok theek hai")
                || s.equals("theek hai") || s.equals("ok")
                || s.equals("thik hai"))
            return chat("Theek hai Boss. Aur kuch?");
        return null;
    }

    private static String cap(String s) {
        return s == null || s.isEmpty() ? "" :
                Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    @Override public String toString() {
        return "Brain[pending=" + pending + ", lastSong=" + lastSongQuery + "]";
    }
}
