package com.prabhu.heyshri;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Apne hi components (wake/widget/tile/overlay/assist) ke intent par
 *  bharosa karne ka token. Bahar ki app ye token nahi jaanti, isliye
 *  forged referrer/action se command execute nahi kara sakti. */
final class InternalToken {
    private InternalToken() {}

    static String get(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences("shri", Context.MODE_PRIVATE);
        String t = p.getString("internal_token", "");
        if (t == null || t.isEmpty()) {
            t = java.util.UUID.randomUUID().toString();
            p.edit().putString("internal_token", t).apply();
        }
        return t;
    }

    static Intent stamp(Context ctx, Intent i) {
        i.putExtra("internal_token", get(ctx));
        return i;
    }

    static boolean trusted(Context ctx, Intent i) {
        if (i == null) return false;
        String given = i.getStringExtra("internal_token");
        return given != null && given.equals(get(ctx));
    }
}
