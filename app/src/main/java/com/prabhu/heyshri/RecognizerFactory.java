package com.prabhu.heyshri;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.speech.RecognitionService;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.List;

/**
 * SpeechRecognizer hamesha KISI AUR app ke RecognitionService se banao.
 *
 * Kyun: Hey Shri khud ek RecognitionService (ShriRecognitionService)
 * register karta hai taaki default assistant ban sake. Agar phone par
 * Hey Shri hi default speech recognizer chuna gaya ho, to plain
 * SpeechRecognizer.createSpeechRecognizer(context) apne hi service ko
 * bind karega, woh phir createSpeechRecognizer karega... infinite
 * self-recursion, mic kabhi asal me sunega hi nahi ("samajh nahi aa
 * raha" ka ek bada root cause).
 *
 * Isliye: RecognitionService query karke apna package exclude karo,
 * Google (com.google.android.googlequicksearchbox) ko pehle rakho,
 * phir jo bhi pehla bahari component mile use explicit bind karo.
 * Bahari recognizer na mile to null — recursion se behtar saaf error.
 *
 * MainActivity ko bhi yahi use karna hai:
 *   recognizer = RecognizerFactory.create(this);
 *   recognizer.startListening(RecognizerFactory.recognizeIntent());
 */
final class RecognizerFactory {
    private static final String GOOGLE_PKG =
            "com.google.android.googlequicksearchbox";

    private RecognizerFactory() {}

    /** Fallback rotation: chuna component baar-baar fail ho to
     *  rotate() agla bahari component deta hai. */
    private static volatile int rotation = 0;

    /** Aakhri bana recognizer kis app ka tha — status/voice-test me
     *  sach dikhane ke liye ("Google" ya dusri app ka naam). */
    private static volatile String lastLabel = "";

    static String lastLabel() { return lastLabel; }

    private static String labelFor(Context ctx, String pkg) {
        if (GOOGLE_PKG.equals(pkg)) return "Google (net)";
        try {
            CharSequence l = ctx.getPackageManager()
                    .getApplicationLabel(ctx.getPackageManager()
                            .getApplicationInfo(pkg, 0));
            if (l != null && l.length() > 0) return l.toString();
        } catch (Throwable ignored) {}
        return pkg;
    }

    static synchronized void rotate() { rotation++; }

    /** Component chal gaya — Google (pehla) par wapas. Warna ek baar
     *  rotate hone par hamesha kamzor recognizer hi milta rehta tha. */
    static synchronized void resetRotation() { rotation = 0; }

    /** Saare bahari components, Google pehle. */
    static java.util.List<ComponentName> externalComponents(Context ctx) {
        java.util.List<ComponentName> out = new java.util.ArrayList<>();
        try {
            PackageManager pm = ctx.getPackageManager();
            Intent q = new Intent(RecognitionService.SERVICE_INTERFACE);
            List<ResolveInfo> list = pm.queryIntentServices(q, 0);
            if (list == null) return out;
            ComponentName google = null;
            for (ResolveInfo ri : list) {
                if (ri == null || ri.serviceInfo == null) continue;
                String pkg = ri.serviceInfo.packageName;
                if (pkg == null || pkg.equals(ctx.getPackageName())) continue;
                // Band / non-exported service bind nahi hoga — pehle
                // hi chhodo, warna wahi chuna jata aur mic fail.
                if (!ri.serviceInfo.enabled || !ri.serviceInfo.exported)
                    continue;
                ComponentName cn = new ComponentName(pkg, ri.serviceInfo.name);
                if (GOOGLE_PKG.equals(pkg)) { if (google == null) google = cn; }
                else if (!out.contains(cn)) out.add(cn);
            }
            if (google != null) out.add(0, google);
        } catch (Throwable ignored) {}
        return out;
    }

    /** Rotation ke hisaab se chuna bahari component, ya null. */
    static ComponentName externalComponent(Context ctx) {
        java.util.List<ComponentName> all = externalComponents(ctx);
        if (all.isEmpty()) return null;
        int idx = ((rotation % all.size()) + all.size()) % all.size();
        return all.get(idx);
    }

    static boolean isAvailable(Context ctx) {
        return externalComponent(ctx) != null;
    }

    /**
     * Explicit bahari component wala recognizer, ya null agar phone par
     * koi bahari recognizer hi nahi hai. Caller null handle kare.
     * Main thread par hi bulana hai (SpeechRecognizer ki shart).
     */
    static SpeechRecognizer create(Context ctx) {
        try {
            // Chuna component banne me fail ho to agla try karo,
            // seedha null nahi.
            java.util.List<ComponentName> all = externalComponents(ctx);
            if (!all.isEmpty()) {
                int start = ((rotation % all.size()) + all.size())
                        % all.size();
                for (int k = 0; k < all.size(); k++) {
                    try {
                        ComponentName cn =
                                all.get((start + k) % all.size());
                        SpeechRecognizer sr = SpeechRecognizer
                                .createSpeechRecognizer(ctx, cn);
                        if (sr != null) {
                            lastLabel = labelFor(ctx, cn.getPackageName());
                            return sr;
                        }
                    } catch (Throwable ignored) {}
                }
                return null;
            }
            // Query khali aaya (kuch phones par visibility): plain
            // recognizer tabhi, jab apna service default NA ho —
            // warna self-recursion hoga.
            String def = android.provider.Settings.Secure.getString(
                    ctx.getContentResolver(), "voice_recognition_service");
            // Default unset ho to plain recognizer hum khud ho sakte
            // hain — recursion ka risk, isliye sirf saaf bahari default.
            if (def == null || def.isEmpty()) return null;
            ComponentName defCn = ComponentName.unflattenFromString(def);
            if (defCn != null
                    && ctx.getPackageName().equals(defCn.getPackageName()))
                return null;
            if (!SpeechRecognizer.isRecognitionAvailable(ctx)) return null;
            SpeechRecognizer sr = SpeechRecognizer.createSpeechRecognizer(ctx);
            if (sr != null && defCn != null)
                lastLabel = labelFor(ctx, defCn.getPackageName());
            return sr;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Standard listening intent: Hindi pehle, English fallback,
     * partial results ON (bolte-bolte text mile, final ka wait nahi).
     */
    static Intent recognizeIntent() {
        return recognizeIntent("hi-IN");
    }

    static Intent recognizeIntent(String lang) {
        String l = (lang == null || lang.isEmpty()) ? "hi-IN" : lang;
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, l);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, l);
        // false = hi-IN na mile to en-IN / system language par gir jao,
        // bilkul fail hone se behtar hai.
        i.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false);
        i.putExtra("android.speech.extra.ADDITIONAL_LANGUAGES",
                VoiceRoute.additionalLanguages(l));
        // Offline pack kamzor sunta hai — net wala Google hi pehle.
        // (Orb wale mic me ye band nahi tha, wahi galat type tha.)
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE,
                "com.prabhu.heyshri");
        return i;
    }
}
