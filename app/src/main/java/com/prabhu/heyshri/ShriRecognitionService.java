package com.prabhu.heyshri;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionService;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

/**
 * Recognition service required by the voice-interaction metadata.
 * Delegates to the phone's built-in speech recognizer (Google Hindi
 * recognition on most phones) and forwards results to the caller.
 *
 * RecognizerFactory se EXPLICIT bahari component (Google) bind hota
 * hai — plain createSpeechRecognizer yahan apne hi service ko bind
 * karke infinite self-recursion kar sakta tha, mic kabhi sunta hi
 * nahi. Bahari recognizer na mile to saaf ERROR_CLIENT.
 *
 * SilentMic sirf beep ke pal bhar mute rehta hai (khud auto-unmute);
 * listening ke poore time mute nahi, warna kuch phones par recognizer
 * input ruk jata hai.
 */
public class ShriRecognitionService extends RecognitionService {
    private SpeechRecognizer recognizer;
    private boolean listening = false;
    private final Handler main = new Handler(Looper.getMainLooper());
    /** Har session ka number: purane session ke callback naye ko
     *  confuse na karein, purana cancel naye ko na mare. */
    private int sessionSeq = 0;
    private Callback currentListener;
    private boolean destroyed = false;
    /** Wake ko humne pause kiya tha — session ke baad wapas chalao. */
    private boolean pausedWake = false;

    @Override protected void onStartListening(Intent recognizerIntent,
                                              Callback listener) {
        main.post(() -> start(recognizerIntent, listener));
    }

    private void start(Intent recognizerIntent, Callback listener) {
        if (destroyed) return; // destroy ke baad queued start leak nahi
        final int seq = ++sessionSeq;
        // Wake listener sun raha ho to pehle use chhudao — warna dono
        // recognizer takra kar BUSY error denge.
        try {
            if (getSharedPreferences("shri", MODE_PRIVATE)
                    .getBoolean("wake_listener", true)) {
                pausedWake = true;
            }
            if (WakeListenerService.running) {
                startService(new Intent(this, WakeListenerService.class)
                        .setAction("PAUSE"));
            }
        } catch (Throwable ignored) {}
        currentListener = listener;
        try {
            SilentMic.restoreIfNeeded(this);
            if (recognizer != null) {
                try { recognizer.cancel(); } catch (Throwable ignored) {}
                try { recognizer.destroy(); } catch (Throwable ignored) {}
                recognizer = null;
                listening = false;
            }
            recognizer = RecognizerFactory.create(this);
            if (recognizer == null) {
                // Phone par koi bahari recognizer nahi — recursion ki
                // jagah saaf error do.
                try { listener.error(SpeechRecognizer.ERROR_CLIENT); }
                catch (Throwable ignored) {}
                resumeWake(seq);
                return;
            }
            recognizer.setRecognitionListener(new android.speech.RecognitionListener() {
                public void onReadyForSpeech(Bundle p) {
                    RecognizerFactory.resetRotation();
                    // Listening shuru — beep ka pal khatam, awaaz wapas.
                    SilentMic.unmuteDelayed(ShriRecognitionService.this, 500);
                    if (seq == sessionSeq) try { listener.readyForSpeech(p); } catch (Exception ignored) {}
                }
                public void onBeginningOfSpeech() {
                    if (seq == sessionSeq) try { listener.beginningOfSpeech(); } catch (Exception ignored) {}
                }
                public void onRmsChanged(float rms) {
                    if (seq == sessionSeq) try { listener.rmsChanged(rms); } catch (Exception ignored) {}
                }
                public void onBufferReceived(byte[] b) {
                    if (seq == sessionSeq) try { listener.bufferReceived(b); } catch (Exception ignored) {}
                }
                public void onEndOfSpeech() {
                    if (seq != sessionSeq) return;
                    // End-beep ke pal bhar mute, phir khud unmute.
                    SilentMic.mute(ShriRecognitionService.this);
                    SilentMic.unmuteDelayed(ShriRecognitionService.this, 700);
                    if (seq == sessionSeq) try { listener.endOfSpeech(); } catch (Exception ignored) {}
                }
                public void onError(int e) {
                    if (seq != sessionSeq) return;
                    listening = false;
                    currentListener = null;
                    SilentMic.mute(ShriRecognitionService.this);
                    SilentMic.unmuteDelayed(ShriRecognitionService.this, 700);
                    if (seq == sessionSeq) try { listener.error(e); } catch (Exception ignored) {}
                    resumeWake(seq);
                }
                public void onResults(Bundle r) {
                    if (seq != sessionSeq) return;
                    listening = false;
                    currentListener = null;
                    SilentMic.unmuteDelayed(ShriRecognitionService.this, 500);
                    if (seq == sessionSeq) try { listener.results(r); } catch (Exception ignored) {}
                    resumeWake(seq);
                }
                public void onPartialResults(Bundle r) {
                    if (seq == sessionSeq) try { listener.partialResults(r); } catch (Exception ignored) {}
                }
                public void onEvent(int t, Bundle p) {}
            });
            // Caller ki language preference maano: LANGUAGE_PREFERENCE
            // pehle, phir LANGUAGE, warna hi-IN default.
            String lang = null;
            boolean onlyPref = false;
            if (recognizerIntent != null) {
                lang = recognizerIntent.getStringExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE);
                if (lang == null || lang.isEmpty()) {
                    lang = recognizerIntent.getStringExtra(
                            RecognizerIntent.EXTRA_LANGUAGE);
                }
                onlyPref = recognizerIntent.getBooleanExtra(
                        RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE,
                        false);
            }
            Intent i = RecognizerFactory.recognizeIntent(
                    (lang == null || lang.isEmpty()) ? "hi-IN" : lang);
            i.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE,
                    onlyPref);
            if (recognizerIntent != null) {
                String[] extraLangs = recognizerIntent.getStringArrayExtra(
                        "android.speech.extra.ADDITIONAL_LANGUAGES");
                if (extraLangs != null && extraLangs.length > 0) {
                    i.putExtra("android.speech.extra.ADDITIONAL_LANGUAGES",
                            extraLangs);
                }
                if (recognizerIntent.hasExtra(
                        RecognizerIntent.EXTRA_PARTIAL_RESULTS)) {
                    i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                            recognizerIntent.getBooleanExtra(
                                    RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                                    true));
                }
                if (recognizerIntent.hasExtra(
                        RecognizerIntent.EXTRA_MAX_RESULTS)) {
                    i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,
                            recognizerIntent.getIntExtra(
                                    RecognizerIntent.EXTRA_MAX_RESULTS, 5));
                }
                String model = recognizerIntent.getStringExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL);
                if (model != null && !model.isEmpty()) {
                    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, model);
                }
                for (String k : new String[]{
                        RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                        RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                        RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS}) {
                    if (recognizerIntent.hasExtra(k)) {
                        i.putExtra(k, recognizerIntent.getLongExtra(k, 0L));
                    }
                }
            }
            SilentMic.mute(this); // start-beep ke pal bhar hi mute
            listening = true;
            recognizer.startListening(i);
        } catch (Throwable e) {
            listening = false;
            if (recognizer != null) {
                try { recognizer.destroy(); } catch (Throwable ignored) {}
                recognizer = null;
            }
            RecognizerFactory.rotate(); // agla component try hoga
            try { SilentMic.unmuteDelayed(this, 500); } catch (Throwable ignored) {}
            if (seq == sessionSeq) {
                try { listener.error(SpeechRecognizer.ERROR_CLIENT); }
                catch (Throwable ignored) {}
            }
            resumeWake(seq);
        }
    }

    /** Humne wake pause kiya tha to session ke baad wapas chalao
     *  (toggle ON + Main foreground na ho tabhi). */
    private void resumeWake(final int seq) {
        if (!pausedWake) return;
        pausedWake = false;
        main.postDelayed(() -> {
            try {
                if (destroyed || seq != sessionSeq || listening) return;
                if (MainActivity.foreground) return;
                if (!getSharedPreferences("shri", MODE_PRIVATE)
                        .getBoolean("wake_listener", true)) return;
                Intent wi = new Intent(this, WakeListenerService.class);
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(wi);
                } else {
                    startService(wi);
                }
            } catch (Throwable ignored) {}
        }, 800);
    }

    @Override protected void onCancel(Callback listener) {
        main.post(() -> {
            if (listener != currentListener || !listening) return;
            SilentMic.mute(this); // cancel-beep ke pal bhar
            if (recognizer != null) {
                try { recognizer.cancel(); } catch (Exception ignored) {}
            }
            listening = false;
            currentListener = null;
            SilentMic.unmuteDelayed(this, 700);
            resumeWake(sessionSeq);
        });
    }

    @Override protected void onStopListening(Callback listener) {
        main.post(() -> {
            if (listener != currentListener || !listening) return;
            SilentMic.mute(this); // end-beep ke pal bhar
            if (recognizer != null && listening) {
                try { recognizer.stopListening(); } catch (Exception ignored) {}
            }
            SilentMic.unmuteDelayed(this, 700);
        });
    }

    @Override public void onDestroy() {
        destroyed = true;
        sessionSeq++; // bache hue callback bekaar
        currentListener = null;
        listening = false;
        try { SilentMic.unmuteDelayed(this, 500); } catch (Throwable ignored) {}
        try { if (recognizer != null) recognizer.destroy(); }
        catch (Throwable ignored) {}
        recognizer = null;
        super.onDestroy();
    }
}
