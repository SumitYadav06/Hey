package com.prabhu.heyshri;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

/**
 * Phone restart ke baad wake listener khud chale (toggle ON ho to).
 *
 * Android 14+ par boot se microphone foreground-service start karna
 * aksar blocked hota hai (ForegroundServiceStartNotAllowed /
 * SecurityException). Us haal me crash bilkul nahi: ek notification
 * bhej dete hain — "Hey Siri kholo wake chalu karne ke liye". User
 * app khol kar band karega to MainActivity ke onPause se wake listener
 * normal tareeke se chalu ho jayega (pref ON hi rehti hai, kyunki
 * user ki marzi ON hai; jhootha ON isliye nahi lagta kyunki
 * notification saaf bata deti hai ki abhi chalu nahi hua).
 */
public class BootReceiver extends BroadcastReceiver {
    static final int NOTIF_ID = 7950;
    private static final int REQ_OPEN = 7951;

    @Override public void onReceive(Context c, Intent i) {
        if (c == null || i == null) return;
        String a = i.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(a)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(a)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) return;
        // Process kill ke baad stuck volume pehle theek karo.
        try { SilentMic.restoreIfNeeded(c); } catch (Throwable ignored) {}
        // Schedule task restart ke baad bhi samay par chalein.
        try { ScheduleReceiver.rearmAll(c); } catch (Throwable ignored) {}
        SharedPreferences p = c.getSharedPreferences("shri", Context.MODE_PRIVATE);
        // Widget PendingIntent taaza token ke saath (app update ke
        // baad purana token mic rok sakta tha).
        refreshWidgets(c);
        // Floating bubble: overlay_on ho aur permission ho to wapas.
        if (p.getBoolean("overlay_on", false)) {
            if (Build.VERSION.SDK_INT >= 23
                    && !android.provider.Settings.canDrawOverlays(c)) {
                p.edit().putBoolean("overlay_on", false).apply();
            } else {
                try {
                    Intent oi = new Intent(c, OverlayService.class);
                    if (Build.VERSION.SDK_INT >= 26) {
                        c.startForegroundService(oi);
                    } else {
                        c.startService(oi);
                    }
                } catch (Throwable t) {
                    notifyOpenApp(c, true);
                }
            }
        }
        if (!p.getBoolean("wake_listener", true)) return;
        if (c.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            notifyOpenApp(c);
            return;
        }
        try {
            Intent wi = new Intent(c, WakeListenerService.class);
            wi.putExtra("from_boot", true);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(wi);
            else c.startService(wi);
            // Note: startForegroundService safal hone ke baad bhi
            // service ke andar startForeground() fail ho sakta hai;
            // WakeListenerService from_boot dekh kar wahi notification
            // bhej dega. Dono taraf se ek hi notification id hai,
            // duplicate nahi banega.
        } catch (Throwable t) {
            // Android 14 mic FGS blocked — crash nahi, notification.
            notifyOpenApp(c);
        }
    }

    private static void refreshWidgets(Context c) {
        try {
            android.appwidget.AppWidgetManager mgr =
                    android.appwidget.AppWidgetManager.getInstance(c);
            int[] ids = mgr.getAppWidgetIds(new android.content.ComponentName(
                    c, ShriWidgetProvider.class));
            if (ids != null && ids.length > 0) {
                new ShriWidgetProvider().onUpdate(c, mgr, ids);
            }
        } catch (Throwable ignored) {}
    }

    static void notifyOpenApp(Context c) { notifyOpenApp(c, false); }

    /** "Hey Siri kholo" notification (wake ya floating button ke liye). */
    static void notifyOpenApp(Context c, boolean overlay) {
        try {
            NotificationManager nm = (NotificationManager)
                    c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26
                    && nm.getNotificationChannel("wake_boot") == null) {
                nm.createNotificationChannel(new NotificationChannel(
                        "wake_boot", "Hey Shri Wake",
                        NotificationManager.IMPORTANCE_DEFAULT));
            }
            String name = c.getSharedPreferences("shri", Context.MODE_PRIVATE)
                    .getString("assistant_name", "Siri");
            if (name == null || name.trim().isEmpty()) name = "Siri";
            Intent open = new Intent(c, MainActivity.class)
                    .setAction("com.prabhu.heyshri.action.BOOT_WAKE")
                    .putExtra("from_boot_wake", true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            // Token PI banne se PEHLE: baad me stamp karne se PI ke
            // andar token jata hi nahi tha, tap par bharosa fail.
            InternalToken.stamp(c, open);
            PendingIntent pi = PendingIntent.getActivity(c, REQ_OPEN, open,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, "wake_boot")
                    : new Notification.Builder(c);
            Notification n = b
                    .setContentTitle("Hey " + name.trim() + " taiyaar hai")
                    .setContentText(overlay
                            ? "Floating orb chalu karne ke liye app kholo."
                            : "\"Hey " + name.trim() + "\" sunna chalu karne ke liye app kholo.")
                    .setSmallIcon(R.drawable.ic_launcher)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build();
            nm.notify(overlay ? NOTIF_ID + 2 : NOTIF_ID, n);
        } catch (Throwable ignored) {}
    }
}
