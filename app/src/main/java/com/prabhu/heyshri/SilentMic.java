package com.prabhu.heyshri;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;

/**
 * Mic beep ("ting/tung") band — lekin SIRF beep ke pal bhar ke liye.
 *
 * Purana tareeka poori listening ke time MUSIC+NOTIFICATION+SYSTEM+DTMF
 * mute + volume 0 rakhta tha. Kuch phones par isse recognizer ka audio
 * route/input ruk jata hai — voice command par "samajh nahi aa raha",
 * jabki text par sab chalta hai. Isliye ab:
 *
 *  1. Sirf beep wale streams mute hote hain (NOTIFICATION, SYSTEM,
 *     DTMF). MUSIC stream ko haath hi nahi lagate — gaana/awaaz aur
 *     recognizer ka audio route dono safe.
 *  2. mute() khud ~1.2 second me auto-unmute kar deta hai. Listening
 *     shuru hote hi awaaz wapas; mic input kabhi band nahi rehta,
 *     chahe caller unmute bulana bhool hi jaye.
 *  3. Volume 0 nahi karte, sirf mute flag. Purani volume/mute state
 *     SharedPreferences me save hoti hai: process beech me kill ho
 *     jaye to agle start par restoreIfNeeded() purani awaaz wapas
 *     kar deta hai — volume stuck nahi rehti.
 *
 * End-beep ke liye caller onEndOfSpeech/onError par dobara mute()
 * karke unmuteDelayed() kar sakta hai; woh bhi pal bhar ka hi hoga.
 */
final class SilentMic {
    private static final int[] STREAMS = {
            AudioManager.STREAM_NOTIFICATION,
            AudioManager.STREAM_SYSTEM,
            AudioManager.STREAM_DTMF
            // STREAM_MUSIC jaan-boojh kar NAHI: music mute karne se kuch
            // phones par recognizer input rukta hai aur user ka gaana
            // bhi band hota hai. Beep inhi streams par aata hai.
    };
    private static final long AUTO_UNMUTE_MS = 1200L;
    private static final String PREFS = "shri";
    private static final String KEY_SAVED = "silentmic_saved";
    /** Mute abhi chal raha hai ya nahi. Bina iske saved-state hamesha
     *  rehti thi aur naye process me restoreIfNeeded user ki khud ki
     *  baad me ki gayi mute/volume bhi "stuck" samajh kar khol deta tha. */
    private static final String KEY_ACTIVE = "silentmic_active";

    private static boolean muted = false;
    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static Runnable pendingUnmute;

    private SilentMic() {}

    /**
     * Beep wale streams pal bhar mute karo (listening shuru hone se
     * theek pehle). Khud auto-unmute ho jayega; dobara mute() aaye to
     * pal aur badh jata hai (cancel/end beep ke liye).
     */
    static synchronized void mute(Context ctx) {
        if (ctx == null) return;
        final Context app = ctx.getApplicationContext();
        // Pichli baar process kill hua tha to purani stuck state pehle
        // saaf karo, warna muted volume hi "purani" save ho jayegi.
        if (!muted) restoreIfNeeded(app);
        try {
            AudioManager am = audio(app);
            if (am == null) return;
            if (!muted) {
                // Saved-state sirf pehli baar / badlaav par, apply se —
                // har mute cycle par disk commit nahi.
                SharedPreferences p =
                        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                boolean firstSave = !p.getBoolean(KEY_SAVED, false);
                SharedPreferences.Editor e = null;
                for (int st : STREAMS) {
                    try {
                        int v = am.getStreamVolume(st);
                        boolean m = am.isStreamMute(st);
                        if (!p.getBoolean(KEY_SAVED, false)
                                || p.getInt("silentmic_vol_" + st, -1) != v
                                || p.getBoolean("silentmic_muted_" + st, false) != m) {
                            if (e == null) e = p.edit();
                            e.putInt("silentmic_vol_" + st, v);
                            e.putBoolean("silentmic_muted_" + st, m);
                        }
                    } catch (Throwable ignored) {}
                }
                if (e == null) e = p.edit();
                e.putBoolean(KEY_ACTIVE, true);
                {
                    e.putBoolean(KEY_SAVED, true);
                    // Pehli saved-state commit() se: mute ke turant baad
                    // process kill ho jaye to bhi purani awaaz wapas
                    // milegi, phone muted nahi rahega. Baad ke badlaav
                    // apply() se (har cycle disk commit nahi).
                    if (firstSave) e.commit(); else e.apply();
                }
                muted = true;
            }
            // Har mute par streams dobara apply karo — beech me system
            // ya user ne unmute kar diya ho to beep phir bhi band rahe.
            for (int st : STREAMS) {
                try {
                    am.adjustStreamVolume(st, AudioManager.ADJUST_MUTE, 0);
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        // Beep ka pal khatam -> khud unmute. Listening iske baad bina
        // mute ke chalegi, mic input par koi asar nahi.
        scheduleUnmute(app, AUTO_UNMUTE_MS);
    }

    /** Turant purani awaaz wapas (TTS bolne se pehle / listening shuru). */
    static synchronized void unmuteNow(Context ctx) {
        cancelPending();
        if (ctx == null) return;
        restore(ctx.getApplicationContext());
    }

    /**
     * Thodi der baad unmute — recognizer ka end-beep bhi mute me hi
     * guzar jaye. Beech me dobara mute() aaye to ye pal badh jata hai.
     */
    static void unmuteDelayed(final Context ctx, long delayMs) {
        if (ctx == null) return;
        scheduleUnmute(ctx.getApplicationContext(),
                Math.min(delayMs, 2500L));
    }

    /**
     * App/service start par bulao: pichli baar mute ke beech process
     * kill hua tha to SharedPrefs se purani volume/mute wapas karo.
     * Isi process me jaan-boojh kar mute chal raha ho to kuch nahi
     * karta (muted flag sirf process kill par hi false hota hai).
     */
    private static boolean restoreChecked = false;

    static synchronized void restoreIfNeeded(Context ctx) {
        if (ctx == null || muted || restoreChecked) return;
        restoreChecked = true;
        try {
            Context app = ctx.getApplicationContext();
            SharedPreferences p =
                    app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            boolean stuck = p.contains(KEY_ACTIVE)
                    ? p.getBoolean(KEY_ACTIVE, false)
                    : p.getBoolean(KEY_SAVED, false); // purana version
            if (stuck) {
                restore(app);
                // Ek baar saaf: agli baar purani state user ki nayi
                // volume/mute ko na chhede.
                SharedPreferences.Editor e = p.edit();
                e.putBoolean(KEY_ACTIVE, false);
                e.remove(KEY_SAVED);
                for (int st : STREAMS) {
                    e.remove("silentmic_vol_" + st);
                    e.remove("silentmic_muted_" + st);
                }
                e.apply();
            }
        } catch (Throwable ignored) {}
    }

    /** Saved state se awaaz wapas. User ki nayi volume kabhi nahi
     *  udti: volume sirf tab chhuo jab woh 0 par atki ho aur saved
     *  volume usse zyada thi (purane version ki galti). Prefs yahan
     *  saaf nahi hote — har cycle disk likhai nahi; process-kill
     *  wala saaf restoreIfNeeded ek baar karta hai. */
    private static void restore(Context app) {
        boolean wasMuted = muted;
        muted = false;
        try {
            SharedPreferences p =
                    app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (!p.getBoolean(KEY_SAVED, false)) return;
            if (!wasMuted && p.contains(KEY_ACTIVE)
                    && !p.getBoolean(KEY_ACTIVE, false)) return;
            p.edit().putBoolean(KEY_ACTIVE, false).apply();
            AudioManager am = audio(app);
            if (am == null) return;
            for (int st : STREAMS) {
                try {
                    boolean savedMuted =
                            p.getBoolean("silentmic_muted_" + st, false);
                    if (!savedMuted && am.isStreamMute(st)) {
                        am.adjustStreamVolume(
                                st, AudioManager.ADJUST_UNMUTE, 0);
                    }
                    int v = p.getInt("silentmic_vol_" + st, -1);
                    if (!savedMuted && v > 0 && am.getStreamVolume(st) == 0) {
                        am.setStreamVolume(st, v, 0);
                    }
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
    }

    private static AudioManager audio(Context app) {
        try {
            return (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        } catch (Throwable t) {
            return null;
        }
    }

    private static synchronized void scheduleUnmute(final Context app, long ms) {
        cancelPending();
        pendingUnmute = () -> unmuteNow(app);
        ui.postDelayed(pendingUnmute, Math.max(0L, ms));
    }

    private static void cancelPending() {
        if (pendingUnmute != null) {
            ui.removeCallbacks(pendingUnmute);
            pendingUnmute = null;
        }
    }

    static synchronized boolean isMuted() { return muted; }
}
