package com.prabhu.heyshri;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * Latest notification padhne ke liye (user Settings se allow kare tabhi
 * system bind karta hai).
 *
 *  - Apni khud ki notifications (wake/overlay/boot wali) ignore —
 *    warna "latest notification" me Hey Shri khud hi sunai degi.
 *  - Sirf posted event par bharosa nahi: getActiveNotifications() se
 *    asal latest (postTime sabse bada) chunte hain, taaki listener
 *    judne se pehle aayi notification bhi mile aur hatayi gayi purani
 *    notification latest na bani rahe.
 *  - EXTRA_BIG_TEXT pehle (poora message), phir EXTRA_TEXT.
 *  - Group-summary aur ongoing (music/download) notifications chhod
 *    dete hain — woh asal message nahi hoti.
 */
public class ShriNotificationListener extends NotificationListenerService {
    public static volatile String last = "";
    /** Taaza notifications ki list (saar ke liye), naya pehle. */
    public static volatile java.util.List<String> recent =
            java.util.Collections.emptyList();
    private static volatile ShriNotificationListener instance;

    @Override public void onListenerConnected() {
        instance = this;
        refreshLatest();
    }

    @Override public void onListenerDisconnected() {
        if (instance == this) instance = null;
        last = "";   // purani (OTP tak) notification stale na bane
        recent = java.util.Collections.emptyList();
        // System se dobara bind maango — warna listener chup-chaap
        // mara rehta hai aur notification kabhi nahi milti.
        try {
            requestRebind(new android.content.ComponentName(
                    this, ShriNotificationListener.class));
        } catch (Throwable ignored) {}
    }

    @Override public void onDestroy() {
        if (instance == this) instance = null;
        last = "";
        recent = java.util.Collections.emptyList();
        super.onDestroy();
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            if (sbn != null && getPackageName().equals(sbn.getPackageName())) {
                return; // apni notification kabhi "latest" nahi
            }
            if (!refreshLatest() && sbn != null) {
                // Fallback par bhi wahi filter: group-summary/ongoing
                // kabhi "latest" nahi bane.
                Notification n = sbn.getNotification();
                if (n != null
                        && (n.flags & Notification.FLAG_GROUP_SUMMARY) == 0
                        && (n.flags & Notification.FLAG_ONGOING_EVENT) == 0) {
                    String s = extract(sbn);
                    if (s != null && !s.isEmpty()) last = s;
                }
            }
        } catch (Throwable ignored) {}
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn) {
        // Hatayi gayi notification latest bani na rahe.
        try { refreshLatest(); } catch (Throwable ignored) {}
    }

    /**
     * MainActivity notification padhne se pehle ye bula sakta hai taaki
     * `last` hamesha taaza rahe:
     *   ShriNotificationListener.refreshLatest();
     *   String s = ShriNotificationListener.last;
     * @return true agar active list se latest mil gaya
     */
    public static boolean refreshLatest() {
        ShriNotificationListener self = instance;
        if (self == null) {
            last = ""; // saaf sthiti: listener nahi, purana text nahi
            recent = java.util.Collections.emptyList();
            return false;
        }
        try {
            StatusBarNotification[] all = self.getActiveNotifications();
            if (all == null) return false;
            StatusBarNotification best = null;
            String bestText = null;
            java.util.List<StatusBarNotification> kept =
                    new java.util.ArrayList<>();
            java.util.Map<StatusBarNotification, String> texts =
                    new java.util.IdentityHashMap<>();
            for (StatusBarNotification sbn : all) {
                if (sbn == null) continue;
                if (self.getPackageName().equals(sbn.getPackageName())) continue;
                Notification n = sbn.getNotification();
                if (n == null) continue;
                if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
                if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0) continue;
                String s = extract(sbn);
                if (s == null || s.isEmpty()) continue;
                kept.add(sbn);
                texts.put(sbn, s);
                // Update-time: notification update hui ho to postTime
                // purana rehta hai — asal taaza wahi hai jo baad me
                // update hua.
                if (best == null || updateTime(sbn) > updateTime(best)) {
                    best = sbn;
                    bestText = s;
                }
            }
            kept.sort((a, b) -> Long.compare(updateTime(b), updateTime(a)));
            java.util.List<String> list = new java.util.ArrayList<>();
            for (StatusBarNotification sbn : kept) {
                String t = texts.get(sbn);
                if (t != null && !list.contains(t)) list.add(t);
                if (list.size() >= 10) break;
            }
            recent = list;
            if (bestText != null) {
                last = bestText;
                return true;
            }
            last = "";   // koi notification nahi bachi — purani saaf
            return false;
        } catch (Throwable t) {
            last = ""; // stale (OTP tak) purana text na bache
            return false;
        }
    }

    /** Notification ka asal update samay: postTime, when aur
     *  MessagingStyle ke aakhri message ka time — jo sabse bada. */
    private static long updateTime(StatusBarNotification sbn) {
        long cap = System.currentTimeMillis() + 60000L;
        long t = Math.min(sbn.getPostTime(), cap);
        try {
            Notification n = sbn.getNotification();
            if (n != null) {
                if (n.when > t) t = Math.min(n.when, cap);
                if (n.extras != null) {
                    android.os.Parcelable[] msgs = n.extras
                            .getParcelableArray(Notification.EXTRA_MESSAGES);
                    if (msgs != null && msgs.length > 0
                            && msgs[msgs.length - 1] instanceof Bundle) {
                        long mt = ((Bundle) msgs[msgs.length - 1])
                                .getLong("time", 0);
                        if (mt > t) t = Math.min(mt, cap);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return t;
    }

    private static String extract(StatusBarNotification sbn) {
        try {
            Notification n = sbn.getNotification();
            if (n == null || n.extras == null) return null;
            Bundle ex = n.extras;
            CharSequence title = ex.getCharSequence(Notification.EXTRA_TITLE);
            if (title == null) {
                title = ex.getCharSequence(Notification.EXTRA_TITLE_BIG);
            }
            CharSequence text = null;
            // WhatsApp jaise MessagingStyle: asal message yahan hota hai
            try {
                android.os.Parcelable[] msgs =
                        ex.getParcelableArray(Notification.EXTRA_MESSAGES);
                if (msgs != null && msgs.length > 0
                        && msgs[msgs.length - 1] instanceof Bundle) {
                    text = ((Bundle) msgs[msgs.length - 1])
                            .getCharSequence("text");
                }
            } catch (Throwable ignored) {}
            if (text == null || text.length() == 0)
                text = ex.getCharSequence(Notification.EXTRA_BIG_TEXT);
            if (text == null || text.length() == 0) {
                text = ex.getCharSequence(Notification.EXTRA_TEXT);
            }
            if ((text == null || text.length() == 0)
                    && ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES) != null) {
                StringBuilder sb = new StringBuilder();
                for (CharSequence line
                        : ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)) {
                    if (line != null && line.length() > 0) {
                        if (sb.length() > 0) sb.append(" ");
                        sb.append(line);
                    }
                }
                text = sb.toString();
            }
            if (text == null || text.length() == 0) return null;
            String t = text.toString().trim();
            if (t.isEmpty()) return null;
            String out = (title != null && title.length() > 0)
                    ? title.toString().trim() + ": " + t
                    : t;
            return out.length() > 600 ? out.substring(0, 600) : out;
        } catch (Throwable t) {
            return null;
        }
    }
}
