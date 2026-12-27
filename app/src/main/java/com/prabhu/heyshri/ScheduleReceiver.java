package com.prabhu.heyshri;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Schedule task (v7.15): "5 minute baad papa ko message bhejna",
 * "1 hafte baad ...", "kal 9 baje ..." — samay par khud command
 * chalega. Task phone me save rehta hai (1 mahine tak), phone
 * restart ho to BootReceiver dobara alarm lagata hai.
 */
public class ScheduleReceiver extends BroadcastReceiver {
    static final String ACTION = "com.prabhu.heyshri.SCHEDULE_FIRE";

    @Override public void onReceive(Context c, Intent i) {
        if (c == null || i == null) return;
        long id = i.getLongExtra("id", -1);
        String cmd = i.getStringExtra("cmd");
        remove(c, id);
        if (cmd == null || cmd.trim().isEmpty()) return;
        // Orb wale raaste se chalao — app khule bina kaam hoga,
        // zarurat pade to wahi app khol degi.
        try {
            Intent oi = new Intent(c, OverlayService.class);
            oi.setAction(OverlayService.ACTION_ORB_LISTEN);
            oi.putExtra("command", cmd.trim());
            if (Build.VERSION.SDK_INT >= 26)
                c.startForegroundService(oi);
            else c.startService(oi);
        } catch (Throwable t) {
            try {
                Intent mi = new Intent(c, MainActivity.class);
                mi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                mi.putExtra("command", cmd.trim());
                InternalToken.stamp(c, mi);
                c.startActivity(mi);
            } catch (Throwable ignored) {}
        }
    }

    /** Task save + alarm. Return task id. */
    static long add(Context c, long atMs, String cmd) {
        long id = System.currentTimeMillis();
        try {
            SharedPreferences p = c.getSharedPreferences(
                    "shri", Context.MODE_PRIVATE);
            JSONArray a = new JSONArray(
                    p.getString("scheduled_tasks", "[]"));
            JSONObject o = new JSONObject();
            o.put("id", id); o.put("at", atMs); o.put("cmd", cmd);
            a.put(o);
            p.edit().putString("scheduled_tasks", a.toString())
                    .apply();
        } catch (Throwable ignored) {}
        arm(c, id, atMs, cmd);
        return id;
    }

    static void arm(Context c, long id, long atMs, String cmd) {
        try {
            AlarmManager am = (AlarmManager)
                    c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent i = new Intent(c, ScheduleReceiver.class);
            i.setAction(ACTION);
            i.putExtra("id", id);
            i.putExtra("cmd", cmd);
            PendingIntent pi = PendingIntent.getBroadcast(c,
                    (int) (id & 0x7fffffff), i,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            boolean exact = Build.VERSION.SDK_INT < 31
                    || am.canScheduleExactAlarms();
            if (exact) {
                am.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, atMs, pi);
            } else {
                am.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, atMs, pi);
            }
        } catch (Throwable ignored) {}
    }

    /** Restart/update ke baad saare bache task dobara lagao.
     *  Samay nikal gaya ho to turant chalao. */
    static void rearmAll(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences(
                    "shri", Context.MODE_PRIVATE);
            JSONArray a = new JSONArray(
                    p.getString("scheduled_tasks", "[]"));
            long now = System.currentTimeMillis();
            for (int k = 0; k < a.length(); k++) {
                JSONObject o = a.getJSONObject(k);
                long at = o.optLong("at", 0);
                arm(c, o.optLong("id", k), Math.max(at, now + 5000),
                        o.optString("cmd", ""));
            }
        } catch (Throwable ignored) {}
    }

    private static void remove(Context c, long id) {
        try {
            SharedPreferences p = c.getSharedPreferences(
                    "shri", Context.MODE_PRIVATE);
            JSONArray a = new JSONArray(
                    p.getString("scheduled_tasks", "[]"));
            JSONArray b = new JSONArray();
            for (int k = 0; k < a.length(); k++) {
                JSONObject o = a.getJSONObject(k);
                if (o.optLong("id", -2) != id) b.put(o);
            }
            p.edit().putString("scheduled_tasks", b.toString())
                    .apply();
        } catch (Throwable ignored) {}
    }
}
