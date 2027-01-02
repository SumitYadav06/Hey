package com.prabhu.heyshri;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Accessibility actions (back/home/click text/screen read) — sirf tab
 * jab user Settings se khud ON kare.
 *
 * Safai: instance volatile + onDestroy/onUnbind par clear, har
 * AccessibilityNodeInfo recycle (warna Binder node pool leak hota
 * hai), BFS khoj bade cap ke saath (purana 300 cap Send/Subscribe
 * miss kar deta tha), findAccessibilityNodeInfosByText/view-id pehle,
 * sirf visible node par click/read/type, password field hamesha skip.
 */
public class ShriAccessibilityService extends AccessibilityService {
    public static volatile ShriAccessibilityService instance;
    /** Sachha status: service zinda hai, aakhri event kab aaya,
     *  abhi kis app par hai. Settings me yahi dikhta hai (v4.8). */
    public static volatile long lastEventAt = 0;
    private volatile String currentPkg = "";
    public String currentPackage() { return currentPkg == null ? "" : currentPkg; }

    private static final int MAX_DEPTH = 40;
    private static final int MAX_NODES = 4000;
    private static final int MAX_CLICKABLE = 500;
    private static final String YOUTUBE = "com.google.android.youtube";

    /** Channel card ek baar click ho gaya to dobara click nahi —
     *  dusri koshish channel page par kisi video ko daba sakti thi. */
    private static volatile String channelClickedQuery = "";
    private static volatile long channelClickedAt = 0;
    /** Subscribe ek baar dab gaya to dobara nahi (unsubscribe risk).
     *  Guard channel-query se bandha hai: dusre channel par purana
     *  guard jhootha success nahi dega. */
    private static volatile long subscribeClickedAt = 0;
    private static volatile String subscribeClickedQuery = "";
    /** Follow ek baar dab gaya to dobara nahi (unfollow risk). */
    private static volatile long followClickedAt = 0;
    private static volatile String followClickedName = "";

    /** Settings me asal me ON hai ya nahi — exact component match.
     *  instance null hona permission band hona NAHI hai: OEM service
     *  ko maar de / process restart ho to instance der se judta hai,
     *  par permission ON rehti hai. Galat "permission nahi hai"
     *  kabhi mat bolo (v6.8). */
    public static boolean enabledInSettings(android.content.Context ctx) {
        try {
            String s = android.provider.Settings.Secure.getString(
                    ctx.getContentResolver(),
                    android.provider.Settings.Secure
                            .ENABLED_ACCESSIBILITY_SERVICES);
            return parseEnabledServices(s, ctx.getPackageName());
        } catch (Throwable t) { return false; }
    }

    /** ENABLED_ACCESSIBILITY_SERVICES ke har roop ko pehchano
     *  (v6.9): lamba naam, chhota naam, user-prefix wala — permission
     *  ON dikh rahi ho to app kabhi "nahi hai" na bole. */
    static boolean parseEnabledServices(String s, String pkg) {
        if (s == null || pkg == null) return false;
        for (String part : s.split(":")) {
            String x = part.trim();
            // Hamari package ki ek hi accessibility service hai;
            // naam ka roop phone par badle to bhi ON hi mano (v7.34).
            if (x.contains(pkg))
                return true;
        }
        return false;
    }
    @Override public void onServiceConnected() {
        instance = this;
        lastEventAt = System.currentTimeMillis();
        // v7.1 "Not working" fix: serviceInfo khud pakka set karo,
        // taaki OEM/config ki gadbad se service band na pade.
        try {
            android.accessibilityservice.AccessibilityServiceInfo info =
                    getServiceInfo();
            if (info != null) {
                info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                        | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
                info.feedbackType = android.accessibilityservice
                        .AccessibilityServiceInfo.FEEDBACK_GENERIC;
                info.notificationTimeout = 100;
                info.packageNames = null; // har app par kaam kare
                info.flags |= android.accessibilityservice
                        .AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                        | android.accessibilityservice
                        .AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
                        | android.accessibilityservice
                        .AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
                setServiceInfo(info);
            }
        } catch (Throwable ignored) {}
    }
    @Override public void onRebind(android.content.Intent i) {
        instance = this;
        lastEventAt = System.currentTimeMillis();
        super.onRebind(i);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        // instance kabhi stale na rahe: event aaya matlab service zinda.
        instance = this;
        lastEventAt = System.currentTimeMillis();
        try {
            if (e != null && e.getPackageName() != null) {
                String pkg = e.getPackageName().toString();
                if (!pkg.equals("com.prabhu.heyshri")) currentPkg = pkg;
            }
        } catch (Throwable ignored) {}
    }
    @Override public void onInterrupt() {}

    @Override public boolean onUnbind(android.content.Intent i) {
        if (instance == this) instance = null;
        return true; // dobara judne par onRebind milega
    }

    @Override public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    public boolean back() { return performGlobalAction(GLOBAL_ACTION_BACK); }
    public boolean home() { return performGlobalAction(GLOBAL_ACTION_HOME); }
    public boolean recents() { return performGlobalAction(GLOBAL_ACTION_RECENTS); }
    public boolean notifications() {
        return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
    }
    public boolean screenshot() {
        return Build.VERSION.SDK_INT >= 28
                && performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT);
    }

    public interface BitmapCallback {
        void onBitmap(android.graphics.Bitmap bmp);
    }

    /** Screen ki photo dimag ko samajhne ke liye (v7.39) —
     *  sirf user ke "screen dekho" bolne par, save nahi hoti. */
    public void captureBitmap(BitmapCallback cb) {
        if (Build.VERSION.SDK_INT < 30) { cb.onBitmap(null); return; }
        try {
            takeScreenshot(android.view.Display.DEFAULT_DISPLAY,
                    getMainExecutor(),
                    new TakeScreenshotCallback() {
                        @Override public void onSuccess(
                                ScreenshotResult result) {
                            android.graphics.Bitmap bmp = null;
                            try {
                                android.hardware.HardwareBuffer hb =
                                        result.getHardwareBuffer();
                                android.graphics.Bitmap hw =
                                        android.graphics.Bitmap
                                                .wrapHardwareBuffer(hb,
                                                        result.getColorSpace());
                                if (hw != null) {
                                    bmp = hw.copy(
                                            android.graphics.Bitmap.Config
                                                    .ARGB_8888, false);
                                    hw.recycle();
                                }
                                hb.close();
                            } catch (Throwable ignored) {}
                            cb.onBitmap(bmp);
                        }
                        @Override public void onFailure(int errorCode) {
                            cb.onBitmap(null);
                        }
                    });
        } catch (Throwable t) {
            cb.onBitmap(null);
        }
    }
    public boolean lock() {
        return Build.VERSION.SDK_INT >= 28
                && performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }

    public boolean swipe(boolean up) {
        try { return swipeInner(up); } catch (Throwable t) { return false; }
    }
    private boolean swipeInner(boolean up) {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        Path path = new Path();
        path.moveTo(w / 2f, up ? h * 0.75f : h * 0.3f);
        path.lineTo(w / 2f, up ? h * 0.3f : h * 0.75f);
        GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 350))
                .build();
        return dispatchGesture(g, null, null);
    }

    // ---------- madadgaar ----------

    /** Node ownership: jo node bag me gaya, aakhir me recycle hoga. */
    private static final class Bag {
        final Set<AccessibilityNodeInfo> set =
                Collections.newSetFromMap(new IdentityHashMap<>());
        AccessibilityNodeInfo add(AccessibilityNodeInfo n) {
            if (n != null) set.add(n);
            return n;
        }
        void addAll(List<AccessibilityNodeInfo> l) {
            if (l != null) for (AccessibilityNodeInfo n : l) add(n);
        }
        void recycleAll() {
            for (AccessibilityNodeInfo n : set) recycle(n);
            set.clear();
        }
    }

    private static boolean usable(AccessibilityNodeInfo n) {
        // Sirf dikhai dene wala, password nahi.
        return n != null && n.isVisibleToUser() && !n.isPassword();
    }

    private static String label(AccessibilityNodeInfo n) {
        CharSequence d = n.getContentDescription();
        CharSequence t = n.getText();
        CharSequence h = null;
        try { h = n.getHintText(); } catch (Throwable ignored) {}
        return ((d == null ? "" : d.toString()) + " "
                + (t == null ? "" : t.toString()) + " "
                + (h == null ? "" : h.toString()))
                .trim().toLowerCase(Locale.US);
    }

    private static String pkgOf(AccessibilityNodeInfo root) {
        CharSequence p = root == null ? null : root.getPackageName();
        return p == null ? "" : p.toString();
    }

    /** Node ya uske parent chain me pehla visible clickable dabao.
     *  Parent node bag me jate hain — leak nahi. */
    // v7.15 loop guard: ek hi jagah jaldi-jaldi tap band.
    // Wahi button 1.8s ke andar dobara aaye to "dab gaya"
    // maan kar intezaar karo, asal tap mat karo.
    private static String lastTapKey = "";
    private static long lastTapAt = 0;
    private boolean tapGuard(String key) {
        long now = System.currentTimeMillis();
        if (key.equals(lastTapKey) && now - lastTapAt < 1800)
            return true; // roko
        lastTapKey = key; lastTapAt = now;
        return false;
    }

    private boolean clickSelfOrParent(AccessibilityNodeInfo n, Bag bag) {
        AccessibilityNodeInfo cur = n;
        int hops = 0;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        Rect r = new Rect();
        while (cur != null && hops++ < 12) {
            if (usable(cur) && cur.isClickable()) {
                // Disabled button ke parent (card/row) ko dabana galat
                // click hai — yahin ruk jao.
                if (!cur.isEnabled()) return false;
                cur.getBoundsInScreen(r);
                // Poori screen wala container asal button nahi hai.
                if (hops > 1 && r.width() > sw * 0.95
                        && r.height() > sh * 0.8) return false;
                String key = label(cur) + "@" + r.centerX()
                        + "," + r.centerY();
                if (tapGuard(key)) return true;
                return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            }
            cur = bag.add(cur.getParent());
        }
        return false;
    }

    /** BFS: upar ke level pehle, isliye Send/Subscribe jaisa button
     *  gehri tree me bhi cap se pehle mil jata hai. */
    private List<AccessibilityNodeInfo> bfs(AccessibilityNodeInfo root, Bag bag,
                                            boolean clickableOnly,
                                            boolean editableOnly) {
        List<AccessibilityNodeInfo> out = new ArrayList<>();
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        q.add(root); depths.add(0);
        int seen = 0;
        while (!q.isEmpty() && seen < MAX_NODES) {
            AccessibilityNodeInfo n = q.poll();
            int depth = depths.poll();
            seen++;
            if (usable(n)
                    && (!clickableOnly || n.isClickable())
                    && (!editableOnly || n.isEditable())
                    && out.size() < ((clickableOnly || editableOnly)
                            ? MAX_CLICKABLE : MAX_NODES)) {
                out.add(n);
            }
            // Cap bhar gaya to aur tree ghumna bekaar (speed).
            if ((clickableOnly || editableOnly)
                    && out.size() >= MAX_CLICKABLE) break;
            if (depth >= MAX_DEPTH) continue;
            for (int i = 0; i < n.getChildCount(); i++) {
                AccessibilityNodeInfo child = null;
                try { child = n.getChild(i); } catch (Throwable ignored) {}
                if (child != null) {
                    bag.add(child);
                    q.add(child);
                    depths.add(depth + 1);
                }
            }
        }
        return out;
    }

    /** Text se khojo (system ki apni khoj, cap ka asar nahi). */
    private List<AccessibilityNodeInfo> byText(AccessibilityNodeInfo root,
                                               Bag bag, String text) {
        List<AccessibilityNodeInfo> l = null;
        try { l = root.findAccessibilityNodeInfosByText(text); }
        catch (Throwable ignored) {}
        bag.addAll(l);
        return l == null ? new ArrayList<>() : l;
    }

    private List<AccessibilityNodeInfo> byViewId(AccessibilityNodeInfo root,
                                                 Bag bag, String id) {
        List<AccessibilityNodeInfo> l = null;
        try { l = root.findAccessibilityNodeInfosByViewId(id); }
        catch (Throwable ignored) {}
        bag.addAll(l);
        return l == null ? new ArrayList<>() : l;
    }

    /** Shabd-seema match: "raj" ka "rajasthan" se match nahi. */
    private static boolean wordMatch(String label, String token) {
        // "@smsumit06" handle screen par "smsumit06" shabd hai —
        // @ hata kar milao, warna Subscribe kabhi nahi dabega.
        String tok = token == null ? "" : token.replaceFirst("^@+", "");
        for (String w : label.split("[^\\p{L}\\p{M}\\p{N}]+")) {
            if (w.equals(tok)) return true;
        }
        // "SM Sumit" naam vs "smsumit06" handle: joda hua roop
        // bhi milao (lamba token hi, galat match na ho).
        String flatTok = tok.replaceAll("[^\\p{L}\\p{N}]", "");
        if (flatTok.length() >= 6) {
            String flat = label.replaceAll("[^\\p{L}\\p{N}]", "");
            if (flat.contains(flatTok)) return true;
        }
        return false;
    }

    /** Tez screen jaanch (v7.1): poori screen padhe bina sirf
     *  username/naam/not-found dhundho — system ki apni khoj,
     *  BFS se kahin tez. 1 = naam dikha, -1 = not-found page,
     *  0 = abhi nahi / galat app. */
    public int screenCheck(String[] pkgs, String name, String username) {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return 0;
            String pkg = pkgOf(root);
            boolean inApp = false;
            if (pkgs != null) for (String pk : pkgs)
                if (pk.equals(pkg)) inApp = true;
            if (!inApp) return 0;
            for (String nf : new String[]{"User not found",
                    "Page not found", "Channel not found",
                    "doesn't exist", "does not exist",
                    "उपयोगकर्ता नहीं मिला", "पेज नहीं मिला"}) {
                for (AccessibilityNodeInfo n : byText(root, bag, nf))
                    if (usable(n)) return -1;
            }
            if (username != null && username.trim().length() > 1) {
                for (AccessibilityNodeInfo n : byText(root, bag,
                        username.trim()))
                    if (usable(n)) return 1;
            }
            if (name != null) {
                for (String tok : name.trim().toLowerCase(Locale.US)
                        .split("\\s+")) {
                    if (tok.length() < 3) continue;
                    for (AccessibilityNodeInfo n : byText(root, bag, tok))
                        if (usable(n)) return 1;
                }
            }
            return 0;
        } catch (Throwable t) { return 0; }
        finally { bag.recycleAll(); }
    }

    /** Search result ka score (v7.1): asal account/channel row
     *  upar, reel/video card neeche. Instagram search me pehle
     *  reels grid aata hai — wahi dabana galat tha. */
    static int resultScore(String label, String wantFlat, String nameLower) {
        if (label == null || wantFlat == null || wantFlat.isEmpty())
            return -1000;
        String l = label.toLowerCase(Locale.US);
        String flat = l.replaceAll("[^\\p{L}\\p{N}]", "");
        int score = -1000;
        if (flat.equals(wantFlat)) score = 100;
        else if (flat.startsWith(wantFlat)) score = 70;
        else {
            for (String tok : l.split("[^\\p{L}\\p{N}]+")) {
                String tf = tok.replaceAll("[^\\p{L}\\p{N}]", "");
                if (tf.equals(wantFlat)) { score = Math.max(score, 90); break; }
                if (tf.startsWith(wantFlat)
                        || (nameLower != null && tok.startsWith(nameLower)))
                    score = Math.max(score, 50);
            }
        }
        if (score < 0) return score;
        // Account/channel row ki pehchan
        if (l.contains("follower") || l.contains("following")
                || l.contains("posts") || l.contains("subscriber")
                || l.contains("सदस्य") || l.contains("फ़ॉलोअर"))
            score += 40;
        // Reel/video card ki pehchan — profile nahi hai
        if (l.contains("reel") || l.contains("views")
                || l.contains("video by") || l.contains("liked by"))
            score -= 80;
        return score;
    }

    /** Kai Follow button hon to chauda wala asal profile button
     *  hai (suggested wale chhote hote hain). -1 = koi chauda nahi. */
    static int pickFollowIndex(int[] widths, int screenW) {
        int best = -1, bestW = 0;
        if (widths == null) return -1;
        for (int i = 0; i < widths.length; i++) {
            if (widths[i] >= screenW * 0.25f && widths[i] > bestW) {
                bestW = widths[i]; best = i;
            }
        }
        return best;
    }

    /** Subscribe button ke asal label (v7.4): sirf "Subscribe"
     *  nahi, "Subscribe to SMSumit06" wala bhi. Subscribed/
     *  Unsubscribe kabhi nahi. */
    static boolean isSubscribeLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        if (p.equals("subscribe") || p.equals("सदस्यता लें")) return true;
        if (p.startsWith("subscribe to ")) return true;
        return wordBoundaryContains(p, "subscribe")
                && !p.contains("subscribed")
                && !p.contains("unsubscribe");
    }
    static boolean isSubscribedLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        return p.equals("subscribed") || p.equals("सदस्यता ली गई")
                || p.startsWith("subscribed to ")
                || p.contains("unsubscribe from");
    }
    /** Click laga nahi to guard kholo, dobara tap ho sake. */
    public void resetSubscribeGuard(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        if (q.equals(subscribeClickedQuery)) {
            subscribeClickedAt = 0;
            subscribeClickedQuery = "";
        }
    }

    /** Subscribe state ka faisla: Subscribed dikhe tabhi 2. */
    static int decideSubscribeState(boolean subscribedBtn,
                                    boolean subscribeBtn) {
        if (subscribedBtn) return 2;
        if (subscribeBtn) return 1;
        return 0;
    }

    // ---------- click text ----------

    /** Label ke alag hisse (contentDescription, text) — mila hua
     *  label exact match ko bigaad sakta hai. */
    private static List<String> labelParts(AccessibilityNodeInfo n) {
        List<String> out = new ArrayList<>();
        CharSequence d = n.getContentDescription();
        CharSequence t = n.getText();
        if (d != null && d.length() > 0) out.add(d.toString().trim().toLowerCase(Locale.US));
        if (t != null && t.length() > 0) out.add(t.toString().trim().toLowerCase(Locale.US));
        return out;
    }

    /** Shabd-seema par contains: "subscribe" ka "subscribed" /
     *  "unsubscribe" se match kabhi nahi. */
    private static boolean wordBoundaryContains(String label, String want) {
        if (want.isEmpty()) return false;
        int idx = label.indexOf(want);
        while (idx >= 0) {
            boolean beforeOk = idx == 0
                    || !Character.isLetterOrDigit(label.charAt(idx - 1));
            int end = idx + want.length();
            boolean afterOk = end >= label.length()
                    || !Character.isLetterOrDigit(label.charAt(end));
            if (beforeOk && afterOk) return true;
            idx = label.indexOf(want, idx + 1);
        }
        return false;
    }

    public boolean clickText(String text) {
        if (text == null || text.trim().isEmpty()) return false;
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return false;
            String want = text.trim().toLowerCase(Locale.US);
            List<AccessibilityNodeInfo> nodes = byText(root, bag, text.trim());
            // Exact label pehle, phir shabd-seema wala. Contains wala
            // andha match nahi: Subscribed/Unsubscribe kabhi nahi dabega.
            for (int pass = 0; pass < 2; pass++) {
                for (AccessibilityNodeInfo n : nodes) {
                    if (!usable(n)) continue;
                    boolean match = false;
                    for (String part : labelParts(n)) {
                        if (pass == 0 ? part.equals(want)
                                : wordBoundaryContains(part, want)) {
                            match = true; break;
                        }
                    }
                    if (match && clickSelfOrParent(n, bag)) return true;
                }
            }
            // byText sirf text khojta hai; contentDescription wale
            // button (chat list, icon) BFS se milenge.
            List<AccessibilityNodeInfo> all = bfs(root, bag, false, false);
            for (int pass = 0; pass < 2; pass++) {
                for (AccessibilityNodeInfo n : all) {
                    if (!usable(n) || n.isEditable()) continue;
                    for (String part : labelParts(n)) {
                        if (pass == 0 ? part.equals(want)
                                : wordBoundaryContains(part, want)) {
                            if (clickSelfOrParent(n, bag)) return true;
                            break;
                        }
                    }
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    /** Kai sambhav label me se jo pehle mile wahi dabao
     *  (v7.41 status/story flow: app ke label badalte rehte
     *  hain — Updates/Status, pencil/Text status). Har label
     *  clickText ke exact/word-boundary niyam se hi dabega,
     *  andha contains kabhi nahi. */
    public boolean clickAny(String... labels) {
        if (labels == null) return false;
        for (String l : labels)
            if (l != null && !l.isEmpty() && clickText(l))
                return true;
        return false;
    }

    /** Screen par inme se koi label hai kya (dabana nahi,
     *  sirf jaanch — "ho gaya" sach bolne ke liye). */
    public boolean screenHasAny(String... labels) {
        if (labels == null) return false;
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return false;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n)) continue;
                for (String part : labelParts(n))
                    for (String l : labels)
                        if (l != null && (part.equals(l)
                                || wordBoundaryContains(part, l)))
                            return true;
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    // ---------- generic screen agent (v7.11) ----------
    // List-fit nahi: screen par jo bhi dikhe, use padhkar goal
    // se fuzzy match karke tap/scroll karo. Naam badal jaye,
    // spelling thodi alag sune, cheez neeche ho — phir bhi mile.
    private static final String[] DANGEROUS = {
            "delete", "uninstall", "erase", "format", "pay now",
            "buy now", "purchase", "place order", "allow",
            "grant", "factory reset", "हटाएं", "मिटाएं"};

    private static boolean isDangerousLabel(String label, String goal) {
        String g = goal == null ? "" : goal.toLowerCase(Locale.US);
        for (String d : DANGEROUS)
            if (label.contains(d) && !g.contains(d)) return true;
        return false;
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1,
                        prev[j] + 1), prev[j - 1] + cost);
            }
            prev = cur;
        }
        return prev[b.length()];
    }

    /** Goal ke shabd vs screen label ka score (0-100). */
    static int fuzzyScore(String target, String label) {
        if (target == null || label == null) return 0;
        String t = target.trim().toLowerCase(Locale.US);
        String l = label.trim().toLowerCase(Locale.US);
        if (t.isEmpty() || l.isEmpty()) return 0;
        if (l.equals(t)) return 100;
        if (wordBoundaryContains(l, t)) return 88;
        String[] tw = t.split("[^\\p{L}\\p{M}\\p{N}]+");
        String[] lw = l.split("[^\\p{L}\\p{M}\\p{N}]+");
        int matched = 0, total = 0;
        for (String w : tw) {
            if (w.length() < 2) continue;
            total++;
            boolean hit = false;
            for (String x : lw) {
                if (x.equals(w)) { hit = true; break; }
                // Thodi galat suni spelling bhi chale.
                if (w.length() >= 4 && x.length() >= 4
                        && Math.abs(w.length() - x.length()) <= 2
                        && levenshtein(w, x) <= 1) { hit = true; break; }
                if (w.length() >= 5 && x.startsWith(w.substring(0, 4))) {
                    hit = true; break;
                }
            }
            if (hit) matched++;
        }
        if (total == 0 || matched == 0) return 0;
        int score = (int) (70.0 * matched / total);
        // Chhota label (button) bade paragraph se zyada bharosa.
        if (lw.length <= tw.length + 2) score += 10;
        return Math.min(score, 85);
    }

    // Browser-jaisa snapshot (v7.30): screen ke tap/likhne/
    // scroll/text hisse number + jagah (@x,y percent) ke saath.
    // Row ke andar ka naam, bina-naam icon button, hint aur
    // on/chuna/band state bhi — dimag screen dekhkar sochega,
    // andha tap kabhi nahi.
    private static final class Snap {
        AccessibilityNodeInfo node; String kind; String label;
        int cx, cy;
    }
    private String nodeOwnLabel(AccessibilityNodeInfo n) {
        String lab = "";
        for (String part : labelParts(n))
            if (part.length() > lab.length()) lab = part;
        if (lab.isEmpty()) {
            try {
                CharSequence h = n.getHintText();
                if (h != null) lab = h.toString().trim()
                        .toLowerCase(Locale.US);
            } catch (Throwable ignored) {}
        }
        return lab.replaceAll("\\s+", " ").trim();
    }
    private String childLabel(AccessibilityNodeInfo n, Bag bag) {
        // Clickable row ka naam aksar andar ke text me hota hai.
        java.util.LinkedHashSet<String> parts =
                new java.util.LinkedHashSet<>();
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        q.add(n); depths.add(0);
        int seen = 0;
        while (!q.isEmpty() && seen++ < 60 && parts.size() < 3) {
            AccessibilityNodeInfo cur = q.poll();
            int depth = depths.poll();
            if (cur != n && usable(cur)) {
                String lab = nodeOwnLabel(cur);
                if (lab.length() >= 2 && lab.length() <= 80)
                    parts.add(lab);
            }
            if (depth >= 4) continue;
            for (int i = 0; i < cur.getChildCount(); i++) {
                AccessibilityNodeInfo child = null;
                try { child = cur.getChild(i); }
                catch (Throwable ignored) {}
                if (child != null) {
                    bag.add(child); q.add(child);
                    depths.add(depth + 1);
                }
            }
        }
        return String.join(" · ", parts);
    }
    private String viewIdLabel(AccessibilityNodeInfo n) {
        try {
            String id = n.getViewIdResourceName();
            if (id == null) return "";
            int slash = id.lastIndexOf('/');
            if (slash >= 0) id = id.substring(slash + 1);
            id = id.replace('_', ' ').trim().toLowerCase(Locale.US);
            if (id.matches(".*\\b(container|root|layout|content|"
                    + "view|group|holder|parent|main)\\b.*")
                    && id.split(" ").length <= 2)
                return "";
            return id.length() >= 3 ? id : "";
        } catch (Throwable t) { return ""; }
    }
    private java.util.List<Snap> snapshot(Bag bag) {
        java.util.List<Snap> actionable = new ArrayList<>();
        java.util.List<Snap> texts = new ArrayList<>();
        AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
        if (root == null) return actionable;
        int sw = Math.max(1,
                getResources().getDisplayMetrics().widthPixels);
        int sh = Math.max(1,
                getResources().getDisplayMetrics().heightPixels);
        java.util.LinkedHashSet<String> seen =
                new java.util.LinkedHashSet<>();
        Rect r = new Rect();
        for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
            if (!usable(n)) continue;
            boolean act = n.isEditable() || n.isClickable()
                    || n.isScrollable();
            String lab = nodeOwnLabel(n);
            if (lab.isEmpty() && act) lab = childLabel(n, bag);
            if (lab.isEmpty() && act) lab = viewIdLabel(n);
            if (lab.isEmpty() && act) {
                String cls = n.getClassName() == null ? ""
                        : n.getClassName().toString();
                lab = n.isEditable() ? "bina-naam likhne wala box"
                        : cls.toLowerCase(Locale.US).contains("image")
                            ? "bina-naam icon button"
                            : "bina-naam button";
            }
            if (lab.isEmpty()) continue;
            if (lab.length() > 140) lab = lab.substring(0, 140).trim();
            String kind = n.isEditable() ? "likho"
                    : n.isClickable() ? "tap"
                    : n.isScrollable() ? "scroll" : "text";
            if (kind.equals("text") && lab.length() < 3) continue;
            n.getBoundsInScreen(r);
            if (r.width() <= 0 || r.height() <= 0) continue;
            int cx = Math.max(0, Math.min(100,
                    Math.round(r.centerX() * 100f / sw)));
            int cy = Math.max(0, Math.min(100,
                    Math.round(r.centerY() * 100f / sh)));
            String state = (n.isChecked() ? " [on]" : "")
                    + (n.isSelected() ? " [chuna]" : "")
                    + (n.isFocused() ? " [focus]" : "")
                    + (!n.isEnabled() ? " [band]" : "");
            // Ek hi naam ke kai button (Follow wale) sab rahenge,
            // jagah alag hai to pehchan alag hai.
            if (!seen.add(kind + "|" + lab + "|" + cx / 4
                    + "|" + cy / 4)) continue;
            Snap sn = new Snap();
            sn.node = n; sn.kind = kind; sn.label = lab + state;
            sn.cx = cx; sn.cy = cy;
            if (act) actionable.add(sn); else texts.add(sn);
        }
        java.util.Comparator<Snap> byPos = (a, b) ->
                a.cy != b.cy ? a.cy - b.cy : a.cx - b.cx;
        actionable.sort(byPos);
        texts.sort(byPos);
        java.util.List<Snap> out = new ArrayList<>();
        out.addAll(actionable.subList(0,
                Math.min(80, actionable.size())));
        out.addAll(texts.subList(0, Math.min(35, texts.size())));
        out.sort(byPos);
        if (out.size() > 110) out = new ArrayList<>(out.subList(0, 110));
        return out;
    }

    public java.util.List<String> screenElements() {
        java.util.List<String> out = new ArrayList<>();
        Bag bag = new Bag();
        try {
            for (Snap sn : snapshot(bag))
                out.add((out.size() + 1) + ". [" + sn.kind + " @"
                        + sn.cx + "," + sn.cy + "] " + sn.label);
        } catch (Throwable ignored) {
        } finally { bag.recycleAll(); }
        return out;
    }

    /** Snapshot ke number wala hissa tap karo. Screen badal
     *  gayi ho to naam+jagah se wahi hissa dhundho; na mile
     *  ya shak ho to tap mat karo. */
    public boolean tapElementByIndex(int index, String expectLabel,
                                     String goal) {
        return tapElementByIndex(index, expectLabel, goal, -1, -1);
    }
    public boolean tapElementByIndex(int index, String expectLabel,
                                     String goal, int expectX,
                                     int expectY) {
        if (index < 1) return false;
        Bag bag = new Bag();
        try {
            java.util.List<Snap> snaps = snapshot(bag);
            if (snaps.isEmpty()) return false;
            Snap chosen = null;
            if (index <= snaps.size()) {
                Snap sn = snaps.get(index - 1);
                String lab = sn.label.replaceAll(
                        " \\[(on|chuna|focus|band)]", "");
                if (expectLabel == null || expectLabel.isEmpty()
                        || fuzzyScore(expectLabel, lab) >= 70)
                    chosen = sn;
            }
            if (chosen == null && expectLabel != null
                    && !expectLabel.isEmpty()) {
                int bestScore = -1;
                for (int i = 0; i < snaps.size(); i++) {
                    Snap sn = snaps.get(i);
                    if (sn.kind.equals("text")) continue;
                    String lab = sn.label.replaceAll(
                            " \\[(on|chuna|focus|band)]", "");
                    int score = fuzzyScore(expectLabel, lab);
                    if (score < 70) continue;
                    if (expectX >= 0 && expectY >= 0)
                        score -= (Math.abs(sn.cx - expectX)
                                + Math.abs(sn.cy - expectY)) / 4;
                    score -= Math.abs(i + 1 - index) / 8;
                    if (score > bestScore) {
                        bestScore = score; chosen = sn;
                    }
                }
            }
            if (chosen == null) return false;
            String lab = chosen.label.replaceAll(
                    " \\[(on|chuna|focus|band)]", "");
            if (isDangerousLabel(lab, goal)) return false;
            if (chosen.kind.equals("likho")) {
                try { chosen.node.performAction(
                        AccessibilityNodeInfo.ACTION_FOCUS); }
                catch (Throwable ignored) {}
            }
            return clickSelfOrParent(chosen.node, bag)
                    || tapNode(chosen.node);
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    // ---------- v7.27 lambi scroll command ----------
    // "Reel khatm ho to scroll karte raho ghanton tak" —
    // screen dekhte raho, wahi reel der tak atki dikhe to
    // agli par scroll, band bolne par hi ruke (max 6 ghante).
    private static volatile boolean longScrollOn = false;
    private static android.os.Handler longScrollHandler;
    private static Runnable longScrollTick;
    public static boolean longScrollRunning() { return longScrollOn; }
    public boolean startLongScroll() {
        stopLongScroll();
        longScrollOn = true;
        final long startedAt = System.currentTimeMillis();
        final String[] lastSig = {""};
        final long[] sameSince = {System.currentTimeMillis()};
        if (longScrollHandler == null)
            longScrollHandler = new android.os.Handler(
                    android.os.Looper.getMainLooper());
        longScrollTick = new Runnable() {
            @Override public void run() {
                if (!longScrollOn) return;
                if (System.currentTimeMillis() - startedAt
                        > 6L * 3600_000L) { stopLongScroll(); return; }
                try {
                    String sig = currentPackage() + "|"
                            + screenElements().toString().hashCode();
                    long now = System.currentTimeMillis();
                    if (!sig.equals(lastSig[0])) {
                        lastSig[0] = sig; sameSince[0] = now;
                    } else if (now - sameSince[0] > 12000) {
                        // Reel khatm/atki — agli par scroll.
                        swipe(true);
                        sameSince[0] = now;
                        lastSig[0] = "";
                    }
                } catch (Throwable ignored) {}
                if (longScrollOn)
                    longScrollHandler.postDelayed(this, 2000);
            }
        };
        longScrollHandler.postDelayed(longScrollTick, 2000);
        return true;
    }
    public static void stopLongScroll() {
        longScrollOn = false;
        try {
            if (longScrollHandler != null && longScrollTick != null)
                longScrollHandler.removeCallbacks(longScrollTick);
        } catch (Throwable ignored) {}
    }

    /** Naam se fuzzy tap: exact na mile to sabse milta-julta
     *  button/row. Return score, -1 = nahi mila / khatarnak. */
    public int tapFuzzy(String target, String goal) {
        if (target == null || target.trim().isEmpty()) return -1;
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return -1;
            AccessibilityNodeInfo best = null;
            int bestScore = 0;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable()) continue;
                for (String part : labelParts(n)) {
                    if (isDangerousLabel(part, goal)) continue;
                    int sc = fuzzyScore(target, part);
                    // Clickable ko thoda zyada bharosa.
                    if (n.isClickable()) sc += 5;
                    if (sc > bestScore) { bestScore = sc; best = n; }
                }
            }
            if (best == null || bestScore < 55) return -1;
            return (clickSelfOrParent(best, bag) || tapNode(best))
                    ? bestScore : -1;
        } catch (Throwable t) { return -1; }
        finally { bag.recycleAll(); }
    }

    /** Screen scroll: scrollable hisse par asal scroll action,
     *  na mile to swipe. Neeche dhundhne ke liye. */
    public boolean scrollScreen(boolean down) {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root != null) {
                for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                    if (!usable(n) || !n.isScrollable()) continue;
                    int action = down
                            ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                            : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;
                    if (n.performAction(action)) return true;
                }
            }
        } catch (Throwable ignored) {
        } finally { bag.recycleAll(); }
        return swipe(down);
    }

    // ---------- Send button ----------

    private static boolean isChatPkg(String p) {
        return p.equals("com.whatsapp") || p.equals("com.whatsapp.w4b")
                || p.equals("com.google.android.apps.messaging")
                || p.equals("org.telegram.messenger")
                || p.equals("org.telegram.messenger.web")
                || p.equals("com.instagram.android")
                || p.equals("com.facebook.orca") || p.equals("com.facebook.katana")
                || p.equals("com.facebook.lite")
                || p.contains("messaging") || p.contains(".mms");
    }

    /** Exact send label hi dabega — "Send location/money/voice
     *  message" wala button kabhi nahi. */
    private static boolean isSendLabel(String l) {
        String s = l.trim().replaceAll("[.!।]+$", "").trim();
        return s.equals("send") || s.equals("भेजें") || s.equals("bhejein")
                || s.equals("send message") || s.equals("send sms");
    }

    /** desc aur text dono "Send" hon to mila label "send send"
     *  banta tha aur button miss ho jata tha — hisse alag dekho. */
    private static boolean isSendNode(AccessibilityNodeInfo n) {
        for (String part : labelParts(n)) if (isSendLabel(part)) return true;
        return false;
    }

    private boolean clickSendInner(boolean whatsAppOnly) {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return false;
            String p = pkgOf(root);
            if (whatsAppOnly) {
                if (!p.equals("com.whatsapp") && !p.equals("com.whatsapp.w4b"))
                    return false;
            } else if (!isChatPkg(p)) {
                return false;
            }
            // 1) View-id se (WhatsApp: com.whatsapp:id/send)
            for (AccessibilityNodeInfo n : byViewId(root, bag, p + ":id/send")) {
                if (usable(n) && clickSelfOrParent(n, bag)) return true;
            }
            // 2) Text khoj se exact label
            for (String t : new String[]{"Send", "भेजें"}) {
                for (AccessibilityNodeInfo n : byText(root, bag, t)) {
                    if (usable(n) && isSendNode(n)
                            && clickSelfOrParent(n, bag)) return true;
                }
            }
            // 3) BFS fallback
            for (AccessibilityNodeInfo n : bfs(root, bag, true, false)) {
                if (isSendNode(n)
                        && n.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                    return true;
            }
            return false;
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    /** WhatsApp (Business bhi) chat khuli ho to Send dabao. */
    public boolean clickWhatsAppSend() { return clickSendInner(true); }

    /** Kisi bhi chat app me Send dabao — sirf chat packages par. */
    public boolean clickSendButton() { return clickSendInner(false); }

    // ---------- YouTube channel / subscribe ----------

    /** Search results me channel card click. Saare query shabd
     *  shabd-seema se match + subscriber nishan — tabhi click,
     *  galat channel kabhi nahi. Ek query par ek hi click. */
    public boolean clickYouTubeChannel(String query) {
        if (query == null || query.trim().isEmpty()) return false;
        String q = query.trim().toLowerCase(Locale.US);
        long now = System.currentTimeMillis();
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !YOUTUBE.equals(pkgOf(root))) return false;
            if (q.equals(channelClickedQuery) && now - channelClickedAt < 20000
                    && isChannelPage(root, bag)) {
                return true; // channel page par hi hain, dobara nahi
            }
            String[] toks = q.split("\\s+");
            List<String> need = new ArrayList<>();
            for (String t : toks) if (t.length() > 1) need.add(t);
            if (need.isEmpty()) return false;
            AccessibilityNodeInfo best = null;
            int bestScore = -1;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                String l = label(n);
                if (l.isEmpty()) continue;
                boolean subscriber = l.contains("subscriber")
                        || l.contains("सदस्य");
                if (!subscriber) continue; // channel card ki pehchan
                int matched = 0;
                for (String tok : need) if (wordMatch(l, tok)) matched++;
                if (matched < need.size()) continue; // saare shabd chahiye
                // Ek aam shabd wala naam: card ki shuruaat wahi
                // shabd ho, warna galat channel ka risk (v7.47).
                if (need.size() == 1 && !need.get(0).startsWith("@")
                        && !l.startsWith(need.get(0))) continue;
                int score = matched * 10 - l.length() / 50;
                if (score > bestScore) { bestScore = score; best = n; }
            }
            if (best == null) {
                // Fallback (v7.4): subscriber nishan ek hi label me
                // na ho to naam/handle wala node dabao — wahi
                // channel card khulta hai. Video title/subscribe
                // button kabhi nahi.
                int fbScore = -1;
                for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                    if (!usable(n)) continue;
                    String l = label(n);
                    if (l.isEmpty() || isSubscribeLabel(l)
                            || isSubscribedLabel(l)
                            || l.contains("views")
                            || l.contains("watch")) continue;
                    boolean all = true;
                    for (String tok : need)
                        if (!wordMatch(l, tok)) { all = false; break; }
                    if (!all) continue;
                    if (need.size() == 1 && !need.get(0).startsWith("@")
                            && !l.startsWith(need.get(0))) continue;
                    int score = 100 - Math.min(90, l.length() / 2);
                    if (l.contains("subscriber") || l.contains("सदस्य"))
                        score += 50;
                    if (score > fbScore) { fbScore = score; best = n; }
                }
            }
            if (best != null && (clickSelfOrParent(best, bag)
                    || tapNode(best))) {
                channelClickedQuery = q;
                channelClickedAt = now;
                if (!q.equals(subscribeClickedQuery)) {
                    subscribeClickedAt = 0; // naya channel, subscribe taaza
                    subscribeClickedQuery = "";
                }
                return true;
            }
            return false;
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    /** Subscribe state (v7.1): 2 = Subscribed confirm,
     *  1 = Subscribe button dikha, 0 = kuch nahi, -1 = galat app.
     *  Jawab screen se: Subscribed dikhe tabhi "subscribe kar
     *  diya", click lagne ka andaza sach nahi. */
    public int subscribeState(String query) {
        if (query == null || query.trim().isEmpty()) return -1;
        String q = query.trim().toLowerCase(Locale.US);
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !YOUTUBE.equals(pkgOf(root))) return -1;
            boolean subbed = false, sub = false;
            // Tez raasta: system khoj pehle (poori screen BFS
            // har 250ms me service ko thaka deta tha).
            for (String t : new String[]{"Subscribe", "Subscribed",
                    "सदस्यता लें", "सदस्यता ली गई"}) {
                for (AccessibilityNodeInfo n : byText(root, bag, t)) {
                    if (!usable(n)) continue;
                    for (String part : labelParts(n)) {
                        if (isSubscribedLabel(part)) subbed = true;
                        if (isSubscribeLabel(part)) sub = true;
                    }
                }
            }
            if (!sub && !subbed) {
                for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                    if (!usable(n)) continue;
                    for (String part : labelParts(n)) {
                        if (isSubscribedLabel(part)) subbed = true;
                        if (isSubscribeLabel(part)) sub = true;
                    }
                }
            }
            // Subscribed kisi aur channel ka bhi ho sakta hai —
            // query shabd page par hon tabhi apna mano.
            if (subbed && !pageHasQueryWords(root, bag, q)) subbed = false;
            return decideSubscribeState(subbed, sub);
        } catch (Throwable t) { return 0; }
        finally { bag.recycleAll(); }
    }

    /** Subscribe dabao (v7.1 tez): channel page par, ya search
     *  results me usi card par jiske label me query ke saare shabd
     *  + subscriber nishan hon. "Subscribed" kabhi nahi dabega,
     *  galat channel kabhi nahi. */
    public boolean clickYouTubeSubscribe(String query) {
        if (query == null || query.trim().isEmpty()) return false;
        String q = query.trim().toLowerCase(Locale.US);
        long now = System.currentTimeMillis();
        if (q.equals(subscribeClickedQuery)
                && now - subscribeClickedAt < 20000 && subscribeClickedAt != 0) {
            return true; // isi channel par pehle dab chuka, dobara nahi
        }
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !YOUTUBE.equals(pkgOf(root))) return false;
            boolean queryOnPage = pageHasQueryWords(root, bag, q);
            boolean channelPage = queryOnPage
                    && (isChannelPage(root, bag)
                        || !byText(root, bag, "subscriber").isEmpty()
                        || !byText(root, bag, "सदस्य").isEmpty());
            List<String> need = new ArrayList<>();
            for (String t : q.split("\\s+")) if (t.length() > 1) need.add(t);
            // Query wala node kahan hai (search card ki pehchan
            // ke liye): Subscribe button usi ke paas ho tabhi dabao.
            List<Rect> queryRects = new ArrayList<>();
            int screenH = getResources().getDisplayMetrics().heightPixels;
            List<AccessibilityNodeInfo> allNodes = bfs(root, bag, false, false);
            for (AccessibilityNodeInfo n : allNodes) {
                if (!usable(n)) continue;
                String l = label(n);
                if (l.isEmpty() || isSubscribeLabel(l)
                        || isSubscribedLabel(l)) continue;
                boolean all = !need.isEmpty();
                for (String tok : need)
                    if (!wordMatch(l, tok)) { all = false; break; }
                if (all) {
                    Rect qr = new Rect();
                    n.getBoundsInScreen(qr);
                    if (qr.width() > 0 && qr.height() > 0)
                        queryRects.add(qr);
                }
            }
            for (AccessibilityNodeInfo n : allNodes) {
                if (!usable(n) || !n.isEnabled()) continue;
                boolean exact = false;
                for (String part : labelParts(n))
                    if (isSubscribeLabel(part)) exact = true;
                if (!exact) continue;
                boolean ok = channelPage;
                if (!ok && !queryRects.isEmpty()) {
                    // Search card: button query wale naam ke paas
                    // (usi card me) ho to wahi channel hai. Parent
                    // label khali hone se pehle kabhi dabta hi nahi tha.
                    Rect br = new Rect();
                    n.getBoundsInScreen(br);
                    for (Rect qr : queryRects) {
                        if (Math.abs(br.centerY() - qr.centerY())
                                < screenH * 0.28f) { ok = true; break; }
                    }
                }
                if (!ok) {
                    // Search card: upar ke parent label me query ke
                    // saare shabd + subscriber — tabhi ye wahi channel.
                    AccessibilityNodeInfo cur = n;
                    for (int hop = 0; hop < 7 && cur != null && !ok; hop++) {
                        String l = label(cur);
                        boolean all = !need.isEmpty()
                                && (l.contains("subscriber")
                                    || l.contains("सदस्य"));
                        if (all) for (String tok : need)
                            if (!wordMatch(l, tok)) { all = false; break; }
                        if (all) ok = true;
                        cur = bag.add(cur.getParent());
                    }
                }
                if (ok && (clickSelfOrParent(n, bag) || tapNode(n))) {
                    subscribeClickedAt = now;
                    subscribeClickedQuery = q;
                    channelClickedQuery = "";
                    channelClickedAt = 0;
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    /** Follow state (v6.8): 2 = pehle se Following/Requested,
     *  1 = Follow button dikha, 0 = kuch nahi mila,
     *  -1 = galat app / page par naam nahi. */
    public int followState(String name) {
        if (name == null || name.trim().isEmpty()) return -1;
        String want = name.trim().toLowerCase(Locale.US);
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return 0;
            String pkg = pkgOf(root);
            if (!pkg.equals("com.instagram.android")
                    && !pkg.startsWith("com.facebook")) return -1;
            if (!nameOnPage(root, bag, want)) return -1;
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int screenW = getResources().getDisplayMetrics().widthPixels;
            boolean followBtn = false, followingBtn = false;
            Rect r = new Rect();
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n)) continue;
                n.getBoundsInScreen(r);
                // Profile ka asal button upar wale hisse me hota hai;
                // neeche ke suggested account/count label sach nahi.
                if (r.top > screenH * 0.65f) continue;
                for (String part : labelParts(n)) {
                    if (isFollowLabel(part)) followBtn = true;
                    // "following" sirf chauda button ho tabhi asal
                    // state hai — profile par following COUNT ka
                    // chhota label hamesha dikhta hai, usi se app
                    // jhootha "pehle se follow hai" bolti thi (v6.9).
                    if ((part.equals("following")
                            || part.equals("requested")
                            || part.equals("फॉलो कर रहे हैं")
                            || part.equals("अनुरोध किया गया"))
                            && r.width() >= screenW * 0.22f)
                        followingBtn = true;
                }
            }
            return decideFollowState(followBtn, followingBtn);
        } catch (Throwable t) {
            return 0;
        } finally {
            bag.recycleAll();
        }
    }

    /** Screen hi sach hai (v6.9): "Follow" button dikhe to dabao
     *  (1), chahe purani yaad/count kuch bhi bole. Sirf chauda
     *  "Following" button ho aur Follow na ho tabhi 2. */
    static int decideFollowState(boolean followBtn,
                                 boolean followingBtn) {
        if (followBtn) return 1;
        if (followingBtn) return 2;
        return 0;
    }

    private boolean nameOnPage(AccessibilityNodeInfo root, Bag bag,
                               String want) {
        for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
            String l = label(n).replaceAll("[^\\p{L}\\p{N}]", "");
            for (String tok : want.split("\\s+"))
                if (tok.length() > 1 && l.contains(tok)) return true;
        }
        return false;
    }

    /** "Follow", "Follow back", "Follow narendramodi", "फॉलो करें" —
     *  Following/Followers/Requested kabhi nahi. */
    private static boolean isFollowLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        if (p.equals("follow") || p.equals("follow back")
                || p.equals("फॉलो करें") || p.equals("फॉलो")
                || p.equals("वापस फॉलो करें")) return true;
        // ContentDescription wala: "follow narendramodi" — shabd-seema
        // par follow, lekin following/followers se match nahi.
        return p.startsWith("follow ")
                && !p.startsWith("following")
                && !p.startsWith("followers");
    }

    /** Node par asal ungli jaisa tap (gesture). Kuch button
     *  ACTION_CLICK ignore karte hain, gesture pakka dabta hai. */
    private boolean tapNode(AccessibilityNodeInfo n) {
        try {
            Rect r = new Rect();
            n.getBoundsInScreen(r);
            if (r.width() <= 0 || r.height() <= 0) return false;
            if (tapGuard(label(n) + "@" + r.centerX() + ","
                    + r.centerY())) return true;
            Path path = new Path();
            path.moveTo(r.centerX(), r.centerY());
            GestureDescription g = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(
                            path, 0, 80))
                    .build();
            return dispatchGesture(g, null, null);
        } catch (Throwable t) { return false; }
    }

    /** Instagram/Facebook profile par Follow dabao (v7.1 ek hi
     *  screen-jaanch me state + click — pehle do baar poori screen
     *  ghumti thi, dheema tha). Return: 2 pehle se following,
     *  1 dabाया, 0 nahi mila, -1 galat page. Kai Follow hon to
     *  naam wali row, warna chauda asal profile button — galat
     *  profile kabhi nahi. */
    public int clickFollowButton(String name) {
        if (name == null || name.trim().isEmpty()) return -1;
        String want = name.trim().toLowerCase(Locale.US);
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return 0;
            String pkg = pkgOf(root);
            if (!pkg.equals("com.instagram.android")
                    && !pkg.startsWith("com.facebook")) return -1;
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int screenW = getResources().getDisplayMetrics().widthPixels;
            List<AccessibilityNodeInfo> follows = new ArrayList<>();
            List<Integer> widths = new ArrayList<>();
            boolean followingBtn = false, nameSeen = false;
            Rect r = new Rect();
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n)) continue;
                String flat = label(n).replaceAll("[^\\p{L}\\p{N}]", "");
                if (!nameSeen) for (String tok : want.split("\\s+"))
                    if (tok.length() > 1 && flat.contains(tok))
                        nameSeen = true;
                n.getBoundsInScreen(r);
                if (r.top > screenH * 0.65f) continue;
                for (String part : labelParts(n)) {
                    if (isFollowLabel(part) && n.isEnabled()) {
                        follows.add(n); widths.add(r.width()); break;
                    }
                    if ((part.equals("following")
                            || part.equals("requested")
                            || part.equals("फॉलो कर रहे हैं")
                            || part.equals("अनुरोध किया गया"))
                            && r.width() >= screenW * 0.22f)
                        followingBtn = true;
                }
            }
            if (!nameSeen) return -1;
            int state = decideFollowState(!follows.isEmpty(), followingBtn);
            if (state != 1) return state;
            AccessibilityNodeInfo target = null;
            if (follows.size() == 1) {
                target = follows.get(0);
            } else {
                // Naam wali row ka Follow pehle (search list).
                for (AccessibilityNodeInfo f : follows) {
                    AccessibilityNodeInfo cur = f;
                    for (int hop = 0; hop < 6 && cur != null; hop++) {
                        String l = label(cur)
                                .replaceAll("[^\\p{L}\\p{N}]", "");
                        boolean hit = false;
                        for (String tok : want.split("\\s+"))
                            if (tok.length() > 1 && l.contains(tok))
                                hit = true;
                        if (hit) { target = f; break; }
                        cur = bag.add(cur.getParent());
                    }
                    if (target != null) break;
                }
                // Profile page: chauda wala asal button hai,
                // suggested ke chhote Follow nahi dabenge.
                if (target == null) {
                    int[] w = new int[widths.size()];
                    for (int i = 0; i < w.length; i++) w[i] = widths.get(i);
                    int idx = pickFollowIndex(w, screenW);
                    if (idx >= 0) target = follows.get(idx);
                }
                if (target == null) return 0;
            }
            boolean clicked = clickSelfOrParent(target, bag)
                    || tapNode(target);
            if (clicked) {
                followClickedAt = System.currentTimeMillis();
                followClickedName = want;
                return 1;
            }
            return 0;
        } catch (Throwable t) {
            return 0;
        } finally {
            bag.recycleAll();
        }
    }

    // ---------- v7.5 screen kaam: unfollow / like / save /
    //            share / comment / reel / unsubscribe ----------

    static boolean isUnfollowLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        return p.equals("unfollow") || p.startsWith("unfollow ")
                || p.equals("अनफ़ॉलो करें") || p.equals("अनफॉलो करें")
                || p.equals("फ़ॉलो करना बंद करें");
    }
    static boolean isFollowingLabel(String part, int width, int screenW) {
        if (part == null) return false;
        String p = part.trim();
        return (p.equals("following") || p.equals("requested")
                || p.equals("फॉलो कर रहे हैं")
                || p.equals("अनुरोध किया गया"))
                && width >= screenW * 0.22f;
    }
    static boolean isLikeLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        if (isUnlikeLabel(p)) return false;
        return p.equals("like") || p.startsWith("like ")
                || p.equals("पसंद करें") || p.equals("लाइक करें")
                || p.startsWith("like this");
    }
    static boolean isUnlikeLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        return p.equals("unlike") || p.startsWith("unlike ")
                || p.startsWith("remove like")
                || p.equals("liked")
                || p.equals("पसंद हटाएं") || p.equals("लाइक हटाएं");
    }
    static boolean isDislikeLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        if (isUndislikeLabel(p)) return false;
        return p.equals("dislike") || p.startsWith("dislike ")
                || p.startsWith("dislike this")
                || p.equals("नापसंद करें") || p.equals("डिसलाइक करें");
    }
    static boolean isUndislikeLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        return p.equals("undislike") || p.startsWith("undislike ")
                || p.startsWith("remove dislike")
                || p.equals("disliked");
    }
    static boolean isSaveLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        if (isSavedLabel(p)) return false;
        return p.equals("save") || p.startsWith("save ")
                || p.equals("bookmark") || p.startsWith("bookmark ")
                || p.equals("सेव करें") || p.equals("सहेजें");
    }
    static boolean isSavedLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        return p.equals("saved")
                || p.startsWith("remove from saved")
                || p.startsWith("unsave")
                || p.equals("सेव किया गया");
    }
    static boolean isShareLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        return p.equals("share") || p.equals("share video")
                || p.equals("share reel") || p.equals("share post")
                || p.equals("साझा करें") || p.equals("शेयर करें");
    }
    static boolean isCommentLabel(String part) {
        if (part == null) return false;
        String p = part.trim();
        return p.equals("comment") || p.equals("comments")
                || p.startsWith("comment ") || p.startsWith("comments ")
                || p.startsWith("view all comment")
                || p.startsWith("add a comment")
                || p.equals("टिप्पणी") || p.startsWith("टिप्पणी ");
    }
    /** Screen button ka faisla: ho chuka (2) pehle, dabana hai
     *  (1) baad me — pehle se like hai to dobara dabakar unlike
     *  kabhi nahi hoga. */
    static int decideScreenState(boolean doneBtn, boolean doBtn) {
        // v7.44: dabane wala button dikh raha hai to wahi sach hai.
        // Feed me ek post liked + dusra unliked ho to purana
        // done-pehle wala niyam "pehle se like hai" jhooth bolta tha.
        if (doBtn) return 1;
        if (doneBtn) return 2;
        return 0;
    }
    /** Like-state ka saboot sirf asal button se: clickable/checkable
     *  node, ya chhota exact label wala chhota node. "Liked by X"
     *  jaisa lamba text kabhi saboot nahi (v7.44 screenshot). */
    private boolean stateNodeOk(AccessibilityNodeInfo n, String part) {
        if (n.isClickable() || n.isCheckable()) return true;
        if (part.length() > 8) return false;
        Rect r = new Rect(); n.getBoundsInScreen(r);
        int w = getResources().getDisplayMetrics().widthPixels;
        return r.width() > 0 && r.width() <= w / 4
                && r.height() > 0 && r.height() <= w / 4;
    }

    /** Profile par chauda Following/Requested button dabao
     *  (unfollow ka pehla kadam). Naam page par ho tabhi. */
    public int clickFollowingButton(String name) {
        if (name == null || name.trim().isEmpty()) return -1;
        String want = name.trim().toLowerCase(Locale.US);
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return 0;
            String pkg = pkgOf(root);
            if (!pkg.equals("com.instagram.android")
                    && !pkg.startsWith("com.facebook")) return -1;
            if (!nameOnPage(root, bag, want)) return -1;
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int screenW = getResources().getDisplayMetrics().widthPixels;
            AccessibilityNodeInfo best = null;
            int bestW = 0;
            boolean followBtn = false;
            Rect r = new Rect();
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n)) continue;
                n.getBoundsInScreen(r);
                if (r.top > screenH * 0.65f) continue;
                for (String part : labelParts(n)) {
                    if (isFollowLabel(part)) followBtn = true;
                    if (isFollowingLabel(part, r.width(), screenW)
                            && n.isEnabled() && r.width() > bestW) {
                        best = n; bestW = r.width();
                    }
                }
            }
            if (followBtn && best == null) return 2; // pehle se unfollow
            if (best == null) return 0;
            return (clickSelfOrParent(best, bag) || tapNode(best))
                    ? 1 : 0;
        } catch (Throwable t) { return 0; }
        finally { bag.recycleAll(); }
    }

    /** Following dabane ke baad khuli sheet/dialog me Unfollow
     *  confirm dabao. Sirf Instagram/Facebook par. */
    public boolean clickUnfollowConfirm() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return false;
            String pkg = pkgOf(root);
            if (!pkg.equals("com.instagram.android")
                    && !pkg.startsWith("com.facebook")) return false;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || !n.isEnabled()) continue;
                for (String part : labelParts(n))
                    if (isUnfollowLabel(part)
                            && (clickSelfOrParent(n, bag)
                                || tapNode(n)))
                        return true;
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Like/Save ki haalat screen se: 2 ho chuka, 1 button hai,
     *  0 nahi mila. Checked/selected node bhi ho chuka hai. */
    public int screenButtonState(String kind) {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return 0;
            boolean done = false, todo = false;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable()) continue;
                for (String part : labelParts(n)) {
                    if (!stateNodeOk(n, part)) continue;
                    if (kind.equals("like")) {
                        if (isUnlikeLabel(part)) done = true;
                        else if (isLikeLabel(part)) {
                            todo = true;
                            if (n.isCheckable() && n.isChecked())
                                done = true;
                        }
                    } else if (kind.equals("dislike")) {
                        if (isUndislikeLabel(part)) done = true;
                        else if (isDislikeLabel(part)) {
                            todo = true;
                            if (n.isCheckable() && n.isChecked())
                                done = true;
                        }
                    } else if (kind.equals("save")) {
                        if (isSavedLabel(part)) done = true;
                        else if (isSaveLabel(part)) {
                            todo = true;
                            if (n.isCheckable() && n.isChecked())
                                done = true;
                        }
                    }
                }
            }
            return decideScreenState(done, todo);
        } catch (Throwable t) { return 0; }
        finally { bag.recycleAll(); }
    }

    /** Screen ka button dabao: like/save/share/comment.
     *  Return 2 = pehle se ho chuka (dobara nahi dabega),
     *  1 = dabाया, 0 = nahi mila. Apni app/launcher par kabhi nahi. */
    public int clickScreenButton(String kind) {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return 0;
            String pkg = pkgOf(root);
            if (pkg.equals("com.prabhu.heyshri")
                    || pkg.contains("launcher")
                    || pkg.equals("com.android.systemui")) return 0;
            if (kind.equals("like") || kind.equals("save")
                    || kind.equals("dislike")) {
                int st = screenButtonState(kind);
                if (st == 2) return 2;
                if (st == 0) return 0;
            }
            AccessibilityNodeInfo best = null;
            int bestScore = -1;
            Rect r = new Rect();
            int screenH = getResources().getDisplayMetrics().heightPixels;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable() || !n.isEnabled())
                    continue;
                boolean match = false;
                int score = 0;
                for (String part : labelParts(n)) {
                    boolean m = kind.equals("like") ? isLikeLabel(part)
                            : kind.equals("unlike")
                                    ? (isUnlikeLabel(part)
                                            || isLikeLabel(part))
                            : kind.equals("dislike")
                                    ? isDislikeLabel(part)
                            : kind.equals("save") ? isSaveLabel(part)
                            : kind.equals("share") ? isShareLabel(part)
                            : kind.equals("comment")
                                    && isCommentLabel(part);
                    if (m) {
                        match = true;
                        // Exact chhota label asal button hai, lamba
                        // label wala card/container nahi.
                        score = Math.max(score,
                                100 - Math.min(80, part.length()));
                    }
                }
                if (!match) continue;
                n.getBoundsInScreen(r);
                if (r.width() <= 0 || r.height() <= 0) continue;
                if (n.isClickable()) score += 30;
                // Reel/video ke button aam taur par beech-neeche
                // hote hain; upar wala menu wala share/comment
                // baad me aaye.
                if (r.top > screenH * 0.25f) score += 10;
                if (score > bestScore) { bestScore = score; best = n; }
            }
            if (best == null) return 0;
            return (clickSelfOrParent(best, bag) || tapNode(best))
                    ? 1 : 0;
        } catch (Throwable t) { return 0; }
        finally { bag.recycleAll(); }
    }

    /** Comment post/send dabao (Instagram/YouTube/Facebook). */
    public boolean clickCommentPost() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return false;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable() || !n.isEnabled())
                    continue;
                for (String part : labelParts(n)) {
                    String p = part.trim();
                    if ((p.equals("post") || p.equals("send")
                            || p.equals("भेजें") || p.equals("पोस्ट करें"))
                            && (clickSelfOrParent(n, bag)
                                || tapNode(n)))
                        return true;
                }
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Share sheet me naam dabane ke baad Send dabao. */
    public boolean clickShareSend() {
        return clickCommentPost();
    }

    /** Reel player khula hai kya: daayein kinare Like/Comment/
     *  Share ki khadi patti. Profile grid ke post-button aade
     *  hote hain, unse alag pehchan yahi hai (v7.33). */
    public boolean reelPlayerOpen() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return false;
            String pkg = pkgOf(root);
            if (!pkg.equals("com.instagram.android")
                    && !pkg.startsWith("com.facebook")) return false;
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int screenW = getResources().getDisplayMetrics().widthPixels;
            boolean like = false, comment = false, share = false;
            Rect r = new Rect();
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable()) continue;
                n.getBoundsInScreen(r);
                if (r.left < screenW * 0.68f
                        || r.top < screenH * 0.3f
                        || r.top > screenH * 0.95f) continue;
                for (String part : labelParts(n)) {
                    if (isLikeLabel(part) || isUnlikeLabel(part)) like = true;
                    if (isCommentLabel(part)) comment = true;
                    if (isShareLabel(part)) share = true;
                }
            }
            int hits = (like ? 1 : 0) + (comment ? 1 : 0)
                    + (share ? 1 : 0);
            return like && hits >= 2;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Reel kholo: profile par Reels tab (2 = tab khula, grid
     *  load hone do), phir grid ki pehli reel (1). Neeche nav
     *  wala Reels tab bhi. Facebook grid Instagram se badi/
     *  chaudi hoti hai — wahi purani seema reel miss karti thi. */
    public int clickReelItem(boolean profileGrid) {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return 0;
            String pkg = pkgOf(root);
            if (!pkg.equals("com.instagram.android")
                    && !pkg.startsWith("com.facebook"))
                return 0;
            boolean fb = pkg.startsWith("com.facebook");
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int screenW = getResources().getDisplayMetrics().widthPixels;
            // Profile par Reels tab ho to pehle wahi kholo, taaki
            // post/photo ki jagah asal reel hi khule.
            if (profileGrid) {
                for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                    if (!usable(n) || n.isSelected()) continue;
                    Rect r = new Rect(); n.getBoundsInScreen(r);
                    if (r.top < screenH * 0.12f
                            || r.top > screenH * 0.75f) continue;
                    for (String part : labelParts(n)) {
                        if ((part.equals("reels") || part.equals("reel")
                                || part.equals("रील्स")
                                || part.equals("videos")
                                || part.equals("वीडियो"))
                                && r.width() < screenW * 0.6f
                                && (clickSelfOrParent(n, bag)
                                    || tapNode(n)))
                            return 2;
                    }
                }
            } else {
                // Neeche nav wala Reels tab pehle.
                for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                    if (!usable(n)) continue;
                    Rect r = new Rect(); n.getBoundsInScreen(r);
                    if (r.top < screenH * 0.8f) continue;
                    for (String part : labelParts(n))
                        if ((part.equals("reels") || part.equals("reel")
                                || part.equals("रील्स"))
                                && (clickSelfOrParent(n, bag)
                                    || tapNode(n)))
                            return 1;
                }
            }
            // Grid: reel/video label wala item sabse upar, phir
            // bada chaukor item. Facebook par chauda item bhi.
            AccessibilityNodeInfo best = null;
            int bestScore = -1, bestTop = Integer.MAX_VALUE;
            Rect r = new Rect();
            for (AccessibilityNodeInfo n : bfs(root, bag, true, false)) {
                if (!usable(n) || n.isEditable() || !n.isEnabled())
                    continue;
                n.getBoundsInScreen(r);
                float maxW = fb ? 0.98f : 0.55f;
                float maxH = fb ? 0.7f : 0.45f;
                if (r.top < screenH * (fb ? 0.22f : 0.3f)
                        || r.width() < screenW * 0.22f
                        || r.width() > screenW * maxW
                        || r.height() < screenH * 0.08f
                        || r.height() > screenH * maxH) continue;
                String l = label(n);
                if (isFollowLabel(l) || isFollowingLabel(l, r.width(), screenW)
                        || l.equals("message") || l.equals("share profile")
                        || l.contains("edit profile")
                        || l.equals("like") || l.equals("comment")
                        || l.equals("share")) continue;
                int score = 0;
                if (l.contains("reel") || l.contains("रील")) score += 50;
                if (l.contains("video") || l.contains("वीडियो")) score += 30;
                if (l.contains("views") || l.contains("play")) score += 20;
                if (r.height() > r.width()) score += 10;
                if (score > bestScore
                        || (score == bestScore && r.top < bestTop)) {
                    best = n; bestScore = score; bestTop = r.top;
                }
            }
            if (best != null
                    && (clickSelfOrParent(best, bag) || tapNode(best)))
                return 1;
            return 0;
        } catch (Throwable t) { return 0; }
        finally { bag.recycleAll(); }
    }

    /** Channel ke Shorts grid se pehla short kholo (v7.9):
     *  sirf YouTube me, beech wala bada thumbnail card.
     *  Shorts player pehle se khula ho (Like button dikhe)
     *  to kuch mat dabao. */
    public boolean clickFirstShorts() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !YOUTUBE.equals(pkgOf(root)))
                return false;
            if (screenButtonState("like") != 0) return true;
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int screenW = getResources().getDisplayMetrics().widthPixels;
            AccessibilityNodeInfo best = null;
            int bestTop = Integer.MAX_VALUE, bestLeft = Integer.MAX_VALUE;
            Rect r = new Rect();
            for (AccessibilityNodeInfo n : bfs(root, bag, true, false)) {
                if (!usable(n) || n.isEditable() || !n.isEnabled())
                    continue;
                n.getBoundsInScreen(r);
                if (r.top < screenH * 0.22f
                        || r.width() < screenW * 0.2f
                        || r.width() > screenW * 0.6f
                        || r.height() < screenH * 0.12f
                        || r.height() > screenH * 0.55f) continue;
                String l = label(n);
                if (isSubscribeLabel(l) || isSubscribedLabel(l)
                        || l.equals("shorts") || l.equals("home")
                        || l.equals("videos") || l.equals("playlists"))
                    continue;
                if (r.top < bestTop
                        || (r.top == bestTop && r.left < bestLeft)) {
                    best = n; bestTop = r.top; bestLeft = r.left;
                }
            }
            return best != null
                    && (clickSelfOrParent(best, bag) || tapNode(best));
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** YouTube Subscribed button dabao (unsubscribe ka pehla
     *  kadam) — query page par ho tabhi, galat channel kabhi nahi. */
    public boolean clickSubscribedButton(String query) {
        if (query == null || query.trim().isEmpty()) return false;
        String q = query.trim().toLowerCase(Locale.US);
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !YOUTUBE.equals(pkgOf(root)))
                return false;
            if (!pageHasQueryWords(root, bag, q)) return false;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || !n.isEnabled()) continue;
                for (String part : labelParts(n))
                    if (isSubscribedLabel(part)
                            && (clickSelfOrParent(n, bag)
                                || tapNode(n)))
                        return true;
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Subscribed dabane ke baad sheet/dialog me Unsubscribe
     *  confirm dabao. Sirf YouTube par. */
    public boolean clickUnsubscribeConfirm() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !YOUTUBE.equals(pkgOf(root)))
                return false;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || !n.isEnabled()) continue;
                for (String part : labelParts(n)) {
                    String p = part.trim();
                    if ((p.equals("unsubscribe")
                            || p.startsWith("unsubscribe from ")
                            || p.equals("सदस्यता समाप्त करें"))
                            && (clickSelfOrParent(n, bag)
                                || tapNode(n)))
                        return true;
                }
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Query ke saare bade shabd EK hi label (channel title) me
     *  hon. Poore page me bikhre shabd (video titles) dusre channel
     *  par bhi mil jate the — galat subscribe ka risk tha. */
    private boolean pageHasQueryWords(AccessibilityNodeInfo root, Bag bag,
                                      String q) {
        List<String> need = new ArrayList<>();
        for (String t : q.split("\\s+")) if (t.length() > 1) need.add(t);
        if (need.isEmpty()) return false;
        for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
            String l = label(n);
            if (l.isEmpty()) continue;
            boolean all = true;
            for (String tok : need) if (!wordMatch(l, tok)) { all = false; break; }
            if (all) return true;
        }
        return false;
    }

    /** Channel page ki pehchan: Home/Videos/Shorts/Playlists tabs me
     *  se kam se kam 2 exact visible text + subscriber jankari. */
    private boolean isChannelPage(AccessibilityNodeInfo root, Bag bag) {
        int tabs = 0;
        for (String t : new String[]{"Home", "Videos", "Shorts",
                "Playlists", "Live", "Community",
                "होम", "वीडियो", "शॉर्ट्स", "प्लेलिस्ट", "लाइव", "समुदाय"}) {
            for (AccessibilityNodeInfo n : byText(root, bag, t)) {
                if (!usable(n)) continue;
                boolean exact = false;
                for (String part : labelParts(n))
                    if (part.equals(t.toLowerCase(Locale.US))) exact = true;
                if (exact) { tabs++; break; }
            }
        }
        if (tabs < 1) return false; // v7.1: naya UI, 1 tab + subscriber kaafi
        for (AccessibilityNodeInfo n : byText(root, bag, "subscriber")) {
            if (usable(n)) return true;
        }
        for (AccessibilityNodeInfo n : byText(root, bag, "सदस्य")) {
            if (usable(n)) return true;
        }
        return false;
    }

    /** YouTube search results me pehla bada video card — sirf
     *  YouTube app ke andar hi, dusri app me kabhi click nahi. */
    public boolean clickFirstVideo(String query) {
        if (query == null || query.trim().isEmpty()) return false;
        // Query ke asal shabd; aam shabd (song/hindi/best) saboot nahi.
        java.util.Set<String> generic = new java.util.HashSet<>(
                java.util.Arrays.asList("song", "songs", "hindi", "best", "hit",
                        "video", "videos", "full", "official", "lyrics", "lyrical",
                        "music", "new", "latest", "chalao", "play", "gana",
                        "superhit", "jukebox", "collection", "hits"));
        List<String> need = new ArrayList<>();
        for (String t : query.toLowerCase(Locale.US)
                .split("[^\\p{L}\\p{M}\\p{N}]+")) {
            if (t.length() >= 3 && !generic.contains(t)) need.add(t);
        }
        // need khali = generic query ("hindi songs", "comedy video"):
        // user ne PLAY bola hai aur search humne khud ki hai, to
        // pehla asal (ad/shorts nahi) bada video card hi matlab hai.
        // Pehle yahin ruk jata tha — search hota tha, play nahi (v4.7).
        boolean genericQuery = need.isEmpty();
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !YOUTUBE.equals(pkgOf(root))) return false;
            int h = getResources().getDisplayMetrics().heightPixels;
            int w = getResources().getDisplayMetrics().widthPixels;
            Rect r = new Rect();
            java.util.List<Object[]> cands = new java.util.ArrayList<>();
            for (AccessibilityNodeInfo n : bfs(root, bag, true, false)) {
                n.getBoundsInScreen(r);
                CharSequence d = n.getContentDescription();
                if (d == null || d.length() <= 8) continue;
                if (r.top <= h * 0.18 || r.height() <= h * 0.08
                        || r.width() <= w * 0.5) continue;   // bada video card hi
                String desc = d.toString().toLowerCase(Locale.US);
                // Ad / Shorts par kabhi nahi.
                if (wordMatch(desc, "sponsored") || wordMatch(desc, "shorts")
                        || desc.contains("#shorts")) continue;
                // Substring nahi ("ram" ka "program" se match) aur
                // lambe query me kam se kam 2 shabd — ek aam shabd
                // ("singh") par galat video nahi chalega.
                if (genericQuery) {
                    cands.add(new Object[]{0, n});
                    continue;
                }
                int matched = 0;
                for (String tok : need) {
                    // "songs" ka title me "song" mile tab bhi match.
                    // "sing" bola, title me "singh" hai — wahi naam
                    // hai, match karo (v7.6 pawan sing screenshot:
                    // ek shabd kam padne se video play hi nahi hua).
                    String stem = tok.endsWith("s") && tok.length() > 3
                            ? tok.substring(0, tok.length() - 1) : tok;
                    if (wordMatch(desc, tok) || wordMatch(desc, stem)
                            || (tok.equals("sing") && wordMatch(desc, "singh"))
                            || (tok.equals("singh") && wordMatch(desc, "sing"))
                            || prefixWordMatch(desc, tok))
                        matched++;
                }
                if (matched >= Math.min(2, need.size()))
                    cands.add(new Object[]{matched, n});
            }
            // Sabse zyada shabd milne wala pehle; click fail ho to agla.
            cands.sort((a, b) -> Integer.compare((int) b[0], (int) a[0]));
            for (Object[] c : cands)
                if (clickSelfOrParent((AccessibilityNodeInfo) c[1], bag))
                    return true;
            return false;
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    /** Screen ka pehla asal item dabao ("pehla wala chalao/kholo").
     *  YouTube par pehla video; dusri app me upar wala pehla bada
     *  clickable card/row. Search/back/menu jaise button kabhi nahi,
     *  editable box kabhi nahi, ad/shorts kabhi nahi. */
    public boolean clickFirstItem() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return false;
            if (YOUTUBE.equals(pkgOf(root)))
                return clickFirstVideo("hindi songs");
            int h = getResources().getDisplayMetrics().heightPixels;
            int w = getResources().getDisplayMetrics().widthPixels;
            Rect r = new Rect();
            AccessibilityNodeInfo best = null;
            int bestTop = Integer.MAX_VALUE;
            for (AccessibilityNodeInfo n : bfs(root, bag, true, false)) {
                if (n.isEditable() || !n.isEnabled()) continue;
                n.getBoundsInScreen(r);
                if (r.top < h * 0.12 || r.width() < w * 0.45
                        || r.height() < h * 0.035
                        || r.height() > h * 0.45) continue;
                String l = label(n);
                if (l.isEmpty()) continue;
                if (wordMatch(l, "search") || wordMatch(l, "back")
                        || wordMatch(l, "menu") || wordMatch(l, "sponsored")
                        || wordMatch(l, "shorts")
                        || l.contains("खोज")) continue;
                if (r.top < bestTop) { bestTop = r.top; best = n; }
            }
            return best != null && clickSelfOrParent(best, bag);
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    /** Title ka shabd query shabd se shuru ho (sing->singh,
     *  kesari->kesariya) to wahi naam samjho. Chhota shabd nahi,
     *  galat video na chale isliye kam se kam 4 akshar. */
    static boolean prefixWordMatch(String label, String token) {
        if (label == null || token == null || token.length() < 4)
            return false;
        for (String w : label.split("[^\\p{L}\\p{M}\\p{N}]+")) {
            if (w.length() > token.length() && w.startsWith(token))
                return true;
            if (token.length() > w.length() && w.length() >= 4
                    && token.startsWith(w)) return true;
        }
        return false;
    }

    // ---------- app ke andar search (Telegram channel / Instagram) ----------

    private static boolean pkgStartsWith(String pkg, String[] prefixes) {
        for (String pre : prefixes) if (pkg.startsWith(pre)) return true;
        return false;
    }

    /** App ke andar search wala button dabao (upar wala magnifier).
     *  Sirf diye gaye app ke andar hi, dusri app me kabhi nahi. */
    public boolean openInAppSearch(String[] pkgPrefixes) {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !pkgStartsWith(pkgOf(root), pkgPrefixes))
                return false;
            // Pehle se search box khula hai to wahi kaafi hai —
            // par sirf search wala box. Upar dikha koi bhi
            // editable (comment/post box) search nahi hai, usme
            // naam likh dena hi purana bug tha (v7.33).
            for (AccessibilityNodeInfo n : bfs(root, bag, false, true)) {
                Rect r = new Rect(); n.getBoundsInScreen(r);
                int h = getResources().getDisplayMetrics().heightPixels;
                String l = label(n);
                if (r.top < h * 0.3 && (n.isFocused()
                        || l.contains("search") || l.contains("खोज")
                        || l.contains("dhundho"))) return true;
            }
            int h = getResources().getDisplayMetrics().heightPixels;
            boolean insta = pkgOf(root).equals("com.instagram.android");
            for (AccessibilityNodeInfo n : bfs(root, bag, true, false)) {
                Rect r = new Rect(); n.getBoundsInScreen(r);
                // Search upar hota hai; Instagram ka neeche nav me hai.
                if (r.top > h * 0.28 && !(insta && r.top > h * 0.8)) continue;
                String l = label(n);
                if (l.equals("search") || l.startsWith("search ")
                        || l.contains("search facebook")
                        || l.contains("search instagram")
                        || l.contains("खोज") || l.contains("dhundho")) {
                    if (clickSelfOrParent(n, bag) || tapNode(n)) return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    /** Khule search box me naam likho (purana text saaf karke). */
    public boolean typeInAppSearch(String[] pkgPrefixes, String text) {
        if (text == null || text.trim().isEmpty()) return false;
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !pkgStartsWith(pkgOf(root), pkgPrefixes))
                return false;
            int h = getResources().getDisplayMetrics().heightPixels;
            AccessibilityNodeInfo target = null;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, true)) {
                Rect r = new Rect(); n.getBoundsInScreen(r);
                if (r.top > h * 0.3 || n.isPassword()) continue;
                String l = label(n);
                boolean searchBox = l.contains("search")
                        || l.contains("खोज") || l.contains("dhundho");
                if (searchBox) { target = n; break; }
                if (n.isFocused() && target == null) target = n;
            }
            // Search wala box hi nahi mila to kisi aur box me
            // naam kabhi mat likho — upar direct-search chalega.
            if (target != null && !target.isFocused()
                    && !label(target).contains("search")
                    && !label(target).contains("खोज")
                    && !label(target).contains("dhundho")) target = null;
            if (target == null) return false;
            try { target.performAction(
                    AccessibilityNodeInfo.ACTION_FOCUS); } catch (Throwable ignored) {}
            Bundle b = new Bundle();
            b.putCharSequence(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    text.trim());
            boolean set = target.performAction(
                    AccessibilityNodeInfo.ACTION_SET_TEXT, b);
            if (!set) return false;
            // Sachha jawab (v6.3): naam box me asal me aaya tabhi
            // true — warna upar wala "search kar diya" jhooth hoga.
            try {
                // v6.4: SET_TEXT ke baad purana node text nahi deta
                // tha — naam likh jaye tab bhi false, search ruk jata
                // tha. Refresh karke padho.
                try { target.refresh(); } catch (Throwable ignored) {}
                CharSequence now = target.getText();
                if (now != null && now.toString().toLowerCase(Locale.US)
                        .contains(text.trim().toLowerCase(Locale.US)))
                    return true;
                // Kuch app text turant refresh nahi karte; ek baar
                // phir padho, phir bhi na mile to false.
                Thread.sleep(250);
                try { target.refresh(); } catch (Throwable ignored) {}
                now = target.getText();
                return now != null && now.toString()
                        .toLowerCase(Locale.US)
                        .contains(text.trim().toLowerCase(Locale.US));
            } catch (Throwable t) { return false; }
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    /** Search results me sahi result dabao (v7.1 score se):
     *  account/channel row upar, reel/video card kabhi nahi.
     *  Instagram par sirf reels dikhein to Accounts tab dabakar
     *  false do — upar wala polling dobara try karega, phir
     *  profile row milegi. Search box kabhi click nahi hoga. */
    public boolean clickInAppResult(String[] pkgPrefixes, String name) {
        if (name == null || name.trim().isEmpty()) return false;
        String nameLower = name.trim().toLowerCase(Locale.US);
        String want = nameLower.replaceAll("[^\\p{L}\\p{N}]", "");
        if (want.isEmpty()) return false;
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !pkgStartsWith(pkgOf(root), pkgPrefixes))
                return false;
            int h = getResources().getDisplayMetrics().heightPixels;
            AccessibilityNodeInfo best = null;
            int bestScore = 0, bestTop = Integer.MAX_VALUE;
            AccessibilityNodeInfo accountsTab = null;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (n.isEditable()) continue;
                String l = label(n);
                if (l.isEmpty()) continue;
                Rect r = new Rect(); n.getBoundsInScreen(r);
                if (r.top < h * 0.08) continue;
                for (String part : labelParts(n)) {
                    if ((part.equals("accounts") || part.equals("खाते")
                            || part.equals("account"))
                            && !n.isSelected())
                        accountsTab = n;
                }
                int score = resultScore(l, want, nameLower);
                if (score <= 0) continue;
                if (score > bestScore
                        || (score == bestScore && r.top < bestTop)) {
                    bestScore = score; bestTop = r.top; best = n;
                }
            }
            // Pakka account row (score 90+) hi dabao; kamzor match
            // reel bhi ho sakta hai — pehle Accounts tab kholo.
            if (best != null && bestScore >= 90)
                return clickSelfOrParent(best, bag) || tapNode(best);
            if (accountsTab != null
                    && pkgOf(root).equals("com.instagram.android")) {
                clickSelfOrParent(accountsTab, bag);
                return false; // tab khula, polling phir result dhundhega
            }
            return best != null
                    && (clickSelfOrParent(best, bag) || tapNode(best));
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    // ---------- Chrome incognito (v7.11 screenshot) ----------
    // Bahar wali app ka incognito intent Chrome ignore kar deta
    // hai (sirf Chrome ke apne shortcut se khulta hai), isliye
    // screen dekhkar menu se "New Incognito tab" dabana hi pakka
    // raasta hai. Saare click sirf Chrome ke andar hi honge.
    private static final String CHROME = "com.android.chrome";

    private boolean tapAt(float x, float y) {
        try {
            Path path = new Path();
            path.moveTo(x, y);
            GestureDescription g = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(
                            path, 0, 80))
                    .build();
            return dispatchGesture(g, null, null);
        } catch (Throwable t) { return false; }
    }

    public boolean chromeForeground() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            return root != null && CHROME.equals(pkgOf(root));
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** 1 = incognito page khula hai, 0 = Chrome hai par pakka
     *  nahi (menu khula ho sakta hai), -1 = Chrome saamne nahi. */
    public int chromeIncognitoState() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !CHROME.equals(pkgOf(root))) return -1;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n)) continue;
                String vid = n.getViewIdResourceName();
                if (vid != null && vid.toLowerCase(Locale.US)
                        .contains("incognito")
                        && !vid.toLowerCase(Locale.US)
                                .contains("menu"))
                    return 1;
                for (String part : labelParts(n)) {
                    // Menu wala "New Incognito tab" abhi incognito
                    // NAHI hai — use state mat samjho.
                    if (part.contains("new incognito")
                            || part.contains("नया गुप्त")
                            || part.contains("नया इनकॉग्निटो")) continue;
                    if (part.contains("gone incognito")
                            || part.contains("incognito mode")
                            || part.contains("incognito tab")
                            || part.equals("incognito")
                            || part.contains("गुप्त मोड")
                            || part.contains("गुप्त टैब"))
                        return 1;
                }
            }
            return 0;
        } catch (Throwable t) { return -1; }
        finally { bag.recycleAll(); }
    }

    /** Chrome ka ⋮ menu dabao (upar daayein). */
    public boolean clickChromeMenu() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !CHROME.equals(pkgOf(root)))
                return false;
            for (String id : new String[]{CHROME + ":id/menu_button",
                    CHROME + ":id/menu_badge"}) {
                for (AccessibilityNodeInfo n : byViewId(root, bag, id)) {
                    if (usable(n) && (clickSelfOrParent(n, bag)
                            || tapNode(n))) return true;
                }
            }
            int h = getResources().getDisplayMetrics().heightPixels;
            for (AccessibilityNodeInfo n : bfs(root, bag, true, false)) {
                Rect r = new Rect(); n.getBoundsInScreen(r);
                if (r.top > h * 0.2) continue;
                for (String part : labelParts(n)) {
                    if (part.equals("more options")
                            || part.contains("customize and control")
                            || part.contains("और विकल्प")
                            || part.contains("अधिक विकल्प")) {
                        if (clickSelfOrParent(n, bag) || tapNode(n))
                            return true;
                    }
                }
            }
            // Label na mile to upar-daayein kone par tap — Chrome
            // ka menu wahi hota hai. Sirf Chrome saamne ho tabhi.
            int w = getResources().getDisplayMetrics().widthPixels;
            return tapAt(w * 0.945f, h * 0.055f);
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Khule Chrome menu me "New Incognito tab" dabao. */
    public boolean clickChromeNewIncognitoTab() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !CHROME.equals(pkgOf(root)))
                return false;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable()) continue;
                for (String part : labelParts(n)) {
                    if (part.contains("new incognito tab")
                            || part.contains("नया गुप्त टैब")
                            || part.contains("नया इनकॉग्निटो टैब")
                            || part.equals("incognito tab")
                            || part.equals("गुप्त टैब")) {
                        if (clickSelfOrParent(n, bag) || tapNode(n))
                            return true;
                    }
                }
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Chrome ke address/search box me URL likhkar Enter dabao.
     *  Box band ho to pehle use kholo aur false do — upar wala
     *  polling dobara aakar likhega. Sirf Chrome ke andar. */
    public boolean navigateChrome(String url) {
        if (url == null || url.trim().isEmpty()) return false;
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !CHROME.equals(pkgOf(root)))
                return false;
            int h = getResources().getDisplayMetrics().heightPixels;
            AccessibilityNodeInfo target = null;
            for (String id : new String[]{CHROME + ":id/url_bar",
                    CHROME + ":id/search_box_text"}) {
                for (AccessibilityNodeInfo n : byViewId(root, bag, id)) {
                    if (!usable(n)) continue;
                    if (n.isEditable()) { target = n; break; }
                    // NTP wala nakli search box: dabane se asal
                    // address box khulega, phir polling likhegi.
                    if (clickSelfOrParent(n, bag) || tapNode(n))
                        return false;
                }
                if (target != null) break;
            }
            if (target == null) {
                for (AccessibilityNodeInfo n
                        : bfs(root, bag, false, true)) {
                    Rect r = new Rect(); n.getBoundsInScreen(r);
                    if (r.top > h * 0.35 || n.isPassword()) continue;
                    if (n.isFocused()) { target = n; break; }
                    if (target == null) target = n;
                }
            }
            if (target == null) {
                // Address box band hai — upar wali patti dabao.
                for (AccessibilityNodeInfo n : bfs(root, bag, true, false)) {
                    Rect r = new Rect(); n.getBoundsInScreen(r);
                    if (r.top > h * 0.2) continue;
                    for (String part : labelParts(n)) {
                        if (part.contains("search or type")
                                || part.contains("खोजें या")
                                || part.contains("address and search")
                                || part.contains("पता और खोज")) {
                            clickSelfOrParent(n, bag);
                            return false;
                        }
                    }
                }
                return false;
            }
            try { target.performAction(
                    AccessibilityNodeInfo.ACTION_FOCUS); }
            catch (Throwable ignored) {}
            try { target.performAction(
                    AccessibilityNodeInfo.ACTION_CLICK); }
            catch (Throwable ignored) {}
            Bundle b = new Bundle();
            b.putCharSequence(
                    AccessibilityNodeInfo
                            .ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    url.trim());
            if (!target.performAction(
                    AccessibilityNodeInfo.ACTION_SET_TEXT, b))
                return false;
            // Enter: API 30+ par IME enter, warna suggestion dabao.
            if (Build.VERSION.SDK_INT >= 30) {
                try {
                    if (target.performAction(AccessibilityNodeInfo
                            .AccessibilityAction.ACTION_IME_ENTER
                            .getId()))
                        return true;
                } catch (Throwable ignored) {}
            }
            String domain = url.replaceAll("^https?://(www\\.)?", "")
                    .split("/")[0].toLowerCase(Locale.US);
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable()) continue;
                Rect r = new Rect(); n.getBoundsInScreen(r);
                if (r.top < h * 0.08) continue;
                for (String part : labelParts(n)) {
                    if (part.contains(domain)
                            && (clickSelfOrParent(n, bag)
                                || tapNode(n)))
                        return true;
                }
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Chrome page par koi shabd/domain dikh raha hai kya. */
    public boolean chromePageContains(String needle) {
        if (needle == null || needle.trim().isEmpty()) return false;
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !CHROME.equals(pkgOf(root)))
                return false;
            String want = needle.trim().toLowerCase(Locale.US);
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n)) continue;
                for (String part : labelParts(n))
                    if (part.contains(want)) return true;
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** 1 = video chal raha hai (Pause dikha), 0 = Play dikha /
     *  pakka nahi, -1 = Chrome saamne nahi. */
    public int chromeVideoPlayState() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !CHROME.equals(pkgOf(root))) return -1;
            boolean playSeen = false;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n)) continue;
                for (String part : labelParts(n)) {
                    if (part.equals("pause") || part.startsWith("pause ")
                            || part.equals("रोकें")
                            || part.equals("विराम"))
                        return 1;
                    if (part.equals("play") || part.startsWith("play ")
                            || part.equals("चलाएं")
                            || part.equals("प्ले"))
                        playSeen = true;
                }
            }
            return playSeen ? 0 : 0;
        } catch (Throwable t) { return -1; }
        finally { bag.recycleAll(); }
    }

    /** Chrome me YouTube video ka Play dabao. "Open in app"
     *  wala banner aaye to pehle use band karo (false do,
     *  polling phir Play dabayega). Chal raha ho to mat dabao. */
    public boolean clickChromeVideoPlay() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !CHROME.equals(pkgOf(root)))
                return false;
            if (chromeVideoPlayState() == 1) return true;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable()) continue;
                for (String part : labelParts(n)) {
                    if (part.equals("no thanks")
                            || part.equals("not now")
                            || part.equals("धन्यवाद नहीं")
                            || part.equals("अभी नहीं")) {
                        clickSelfOrParent(n, bag);
                        return false;
                    }
                }
            }
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable()) continue;
                for (String part : labelParts(n)) {
                    if (part.equals("play") || part.startsWith("play ")
                            || part.equals("चलाएं")
                            || part.equals("प्ले")) {
                        if (clickSelfOrParent(n, bag) || tapNode(n))
                            return true;
                    }
                }
            }
            // Play button label se na mile to video wali jagah
            // (upar ka hissa) par ek tap — YouTube web par isse
            // video chalta/controls dikhte hain. Sirf tab jab
            // page YouTube ka hi dikhe, andha tap kabhi nahi.
            if (chromePageContains("youtube")) {
                int w = getResources().getDisplayMetrics().widthPixels;
                int h = getResources().getDisplayMetrics().heightPixels;
                return tapAt(w * 0.5f, h * 0.30f);
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    /** Chrome me YouTube search result ka pehla video tap karo
     *  (v7.11 kadam-dar-kadam: search -> video link tap -> play).
     *  Views/duration wale label se asal video row pehchano,
     *  sabse upar wali; na mile to pehle thumbnail wali jagah. */
    public boolean clickChromeFirstSearchVideo() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null || !CHROME.equals(pkgOf(root)))
                return false;
            int h = getResources().getDisplayMetrics().heightPixels;
            AccessibilityNodeInfo best = null;
            int bestTop = Integer.MAX_VALUE;
            for (AccessibilityNodeInfo n : bfs(root, bag, false, false)) {
                if (!usable(n) || n.isEditable()) continue;
                Rect r = new Rect(); n.getBoundsInScreen(r);
                if (r.top < h * 0.16 || r.top >= bestTop) continue;
                for (String part : labelParts(n)) {
                    boolean videoRow = part.contains("views")
                            || part.contains("देखा गया")
                            || part.matches(".*\\b\\d{1,2}:\\d{2}\\b.*");
                    if (videoRow && part.length() > 12) {
                        best = n; bestTop = r.top; break;
                    }
                }
            }
            if (best != null
                    && (clickSelfOrParent(best, bag) || tapNode(best)))
                return true;
            if (chromePageContains("youtube")) {
                int w = getResources().getDisplayMetrics().widthPixels;
                return tapAt(w * 0.5f, h * 0.36f);
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { bag.recycleAll(); }
    }

    // ---------- type / read ----------

    /** Focused likhne wale box me text JODO (purana text mitaya
     *  nahi jata). Password box kabhi nahi, bina focus mana. */
    public boolean typeText(String text) { return typeText(text, null); }
    /** Sirf diye gaye app ke andar type karo (galat app me kabhi nahi). */
    public boolean typeText(String text, String[] pkgPrefixes) {
        if (text == null || text.isEmpty()) return false;
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return false;
            if (pkgPrefixes != null && !pkgStartsWith(pkgOf(root), pkgPrefixes))
                return false;
            List<AccessibilityNodeInfo> out = bfs(root, bag, false, true);
            AccessibilityNodeInfo target = null;
            for (AccessibilityNodeInfo n : out) {
                if (n.isFocused()) { target = n; break; }
            }
            if (target == null) {
                // Chat khuli hai par box par tap nahi hua — yahi sabse
                // aam wajah thi "type nahi hota". Neeche wala sabse
                // bada likhne box hi message box hota hai; use focus
                // karke likho. Password/search box kabhi nahi.
                int h = getResources().getDisplayMetrics().heightPixels;
                int w = getResources().getDisplayMetrics().widthPixels;
                Rect r = new Rect();
                int bestScore = -1;
                for (AccessibilityNodeInfo n : out) {
                    if (n.isPassword()) continue;
                    n.getBoundsInScreen(r);
                    if (r.top < h * 0.45 || r.width() < w * 0.35) continue;
                    String l = label(n);
                    // Search box aakhri raasta: koi aur box na ho
                    // to wahi (explicit type bola hai), score kam.
                    int penalty = (l.contains("search")
                            || l.contains("खोज")) ? h : 0;
                    int score = r.top + r.width() - penalty;
                    if (score > bestScore) { bestScore = score; target = n; }
                }
                if (target != null) {
                    try { target.performAction(
                            AccessibilityNodeInfo.ACTION_FOCUS); }
                    catch (Throwable ignored) {}
                    try { target.performAction(
                            AccessibilityNodeInfo.ACTION_CLICK); }
                    catch (Throwable ignored) {}
                }
            }
            if (target == null) return false;
            boolean fresh = false;
            try { fresh = target.refresh(); } catch (Throwable ignored) {}
            if (!fresh || target.isPassword() || !target.isEditable())
                return false; // stale/badla hua box — andha text nahi
            CharSequence cur = target.getText();
            String existing = cur == null ? "" : cur.toString();
            CharSequence hint = null;
            try { hint = target.getHintText(); } catch (Throwable ignored) {}
            if (hint != null && existing.equals(hint.toString())) existing = "";
            String merged;
            if (existing.trim().isEmpty()) {
                merged = text;
            } else if (existing.endsWith(" ") || existing.endsWith("\n")) {
                merged = existing + text;
            } else {
                merged = existing + " " + text;
            }
            Bundle b = new Bundle();
            b.putCharSequence(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    merged);
            if (target.performAction(
                    AccessibilityNodeInfo.ACTION_SET_TEXT, b))
                return true;
            // Kuch apps SET_TEXT nahi maante — clipboard paste try.
            try {
                android.content.ClipboardManager cm =
                        (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData
                            .newPlainText("Hey Shri", text));
                    return target.performAction(
                            AccessibilityNodeInfo.ACTION_PASTE);
                }
            } catch (Throwable ignored) {}
            return false;
        } catch (Throwable t) {
            return false;
        } finally {
            bag.recycleAll();
        }
    }

    public String readScreen() {
        try { return readScreenInner(); } catch (Throwable t) { return ""; }
    }
    private String readScreenInner() {
        Bag bag = new Bag();
        try {
            AccessibilityNodeInfo root = bag.add(getRootInActiveWindow());
            if (root == null) return "";
            StringBuilder sb = new StringBuilder();
            collect(root, sb, 0, new int[]{0}, bag);
            String s = sb.toString().trim();
            java.util.LinkedHashSet<String> seen =
                    new java.util.LinkedHashSet<>();
            for (String part : s.split("\\. ")) {
                String t = part.trim();
                if (!t.isEmpty()) seen.add(t);
            }
            s = String.join(". ", seen);
            return s.length() > 2500 ? s.substring(0, 2500) : s;
        } finally {
            bag.recycleAll();
        }
    }

    private void collect(AccessibilityNodeInfo n, StringBuilder sb,
                         int depth, int[] seen, Bag bag) {
        if (n == null || depth > MAX_DEPTH
                || sb.length() > 2600 || seen[0]++ > MAX_NODES) {
            return;
        }
        // Sirf visible, password kabhi nahi padho. Invisible hisse
        // ke andar bhi nahi jao — chhupa text (dusra tab) na padhe.
        if (depth > 0 && !n.isVisibleToUser()) return;
        if (depth == 0 || usable(n)) {
            CharSequence t = n.isPassword() ? null : n.getText();
            if (t != null && t.length() > 0) sb.append(t).append(". ");
            CharSequence d = n.getContentDescription();
            if (d != null && d.length() > 0
                    && (t == null || t.length() == 0)) {
                sb.append(d).append(". ");
            }
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo child = null;
            try { child = n.getChild(i); } catch (Throwable ignored) {}
            if (child != null) {
                bag.add(child);
                collect(child, sb, depth + 1, seen, bag);
            }
            if (sb.length() > 2600) break;
        }
    }

    private static void recycle(AccessibilityNodeInfo n) {
        if (n == null) return;
        try { n.recycle(); } catch (Throwable ignored) {}
    }
}
