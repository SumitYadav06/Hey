package com.prabhu.heyshri;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.telephony.TelephonyManager;

/**
 * Call wala robot (v7.17): call aate hi / call lagte hi
 * floating robot (orb) khud ON ho jayega — bilkul simple,
 * kuch dabana nahi. Call khud nahi uthayegi, sirf robot
 * screen par aa jayega taaki Boss bolkar kaam kara sake.
 * Settings > "Call par robot" se band ho sakta hai.
 * Number kabhi nahi padhti, sirf call ki haalat dekhti hai.
 */
public class CallRobotReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        try {
            if (intent == null
                    || !TelephonyManager.ACTION_PHONE_STATE_CHANGED
                            .equals(intent.getAction()))
                return;
            boolean on = ctx.getSharedPreferences("shri",
                    Context.MODE_PRIVATE)
                    .getBoolean("call_robot", true);
            if (!on) return;
            String state = intent.getStringExtra(
                    TelephonyManager.EXTRA_STATE);
            boolean ringing = TelephonyManager.EXTRA_STATE_RINGING
                    .equals(state);
            boolean offhook = TelephonyManager.EXTRA_STATE_OFFHOOK
                    .equals(state);
            if (!ringing && !offhook) return;
            if (Build.VERSION.SDK_INT >= 23
                    && !Settings.canDrawOverlays(ctx))
                return; // overlay Allow nahi hai to chup raho
            Intent i = new Intent(ctx, OverlayService.class)
                    .setAction(OverlayService.ACTION_CALL_ROBOT)
                    .putExtra("ringing", ringing);
            if (Build.VERSION.SDK_INT >= 26)
                ctx.startForegroundService(i);
            else ctx.startService(i);
        } catch (Throwable ignored) {}
    }
}
