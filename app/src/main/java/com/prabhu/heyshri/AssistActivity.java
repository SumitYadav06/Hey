package com.prabhu.heyshri;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;

/**
 * System ASSIST intent (home long-press / assist gesture) ko main
 * screen par listening mode me bhejo.
 *
 * Suraksha: ye activity exported hai, isliye koi bhi app explicit
 * intent bhej kar bina gesture mic chalu na kar sake — sirf asal
 * ASSIST action, aur referrer system/assistant/launcher ka ho tabhi
 * token stamp hota hai. Bahari app ka referrer dikhe to chup-chaap
 * band. (Referrer spoof poori tarah roka nahi ja sakta, lekin bina
 * gesture mic khulna jitna sambhav ho utna roka gaya hai.)
 *
 * Lock screen: showWhenLocked + turnScreenOn, aur MainActivity ko
 * wake=true taaki woh bhi lock ke upar khule.
 */
public class AssistActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            if (Build.VERSION.SDK_INT >= 27) {
                setShowWhenLocked(true);
                setTurnScreenOn(true);
            } else {
                getWindow().addFlags(
                        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
            }
        } catch (Throwable ignored) {}
        Intent in = getIntent();
        if (in == null || !Intent.ACTION_ASSIST.equals(in.getAction())
                || !referrerOk()) {
            finish();
            return;
        }
        try {
            if (WakeListenerService.running) {
                startService(new Intent(this, WakeListenerService.class)
                        .setAction("PAUSE"));
            }
        } catch (Throwable ignored) {}
        Intent i = new Intent(this, MainActivity.class);
        i.setAction(Intent.ACTION_ASSIST);
        i.putExtra("listen", true);
        i.putExtra("wake", true); // MainActivity lock ke upar khule
        InternalToken.stamp(this, i);
        i.putExtra("from_assist", true);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try { startActivity(i); } catch (Throwable ignored) {}
        finish();
    }

    /** Referrer system/assistant ka hai ya khaali (system gesture par
     *  aksar khaali hota hai) tabhi theek. Kisi aam app ka package
     *  dikhe to woh bina-gesture mic kholne ki koshish hai. */
    private boolean referrerOk() {
        try {
            Uri ref = getReferrer();
            if (ref == null) return true;
            String host = ref.getHost();
            if (host == null || host.isEmpty()) return true;
            // OEM launcher se assist aaye to woh bhi asal gesture hai.
            return host.equals("android")
                    || host.equals(getPackageName())
                    || host.equals("com.android.systemui")
                    || host.equals("com.google.android.googlequicksearchbox")
                    || host.contains("launcher")
                    || host.contains("home")
                    || host.equals("com.android.settings")
                    || host.endsWith(".home");
        } catch (Throwable t) {
            return true;
        }
    }
}
