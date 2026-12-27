package com.prabhu.heyshri;

import android.content.Intent;
import android.os.Bundle;
import android.service.voice.VoiceInteractionSession;
import android.service.voice.VoiceInteractionSessionService;

/**
 * Session shown when the assistant is invoked (home long-press / corner
 * swipe). We immediately open the main Hey Shri screen in listening mode,
 * so the user can just start speaking.
 */
public class ShriVoiceInteractionSessionService extends VoiceInteractionSessionService {

    @Override public VoiceInteractionSession onNewSession(Bundle args) {
        return new ShriSession(this);
    }

    private static class ShriSession extends VoiceInteractionSession {
        ShriSession(android.content.Context context) { super(context); }

        @Override public void onHandleAssist(Bundle data,
                android.app.assist.AssistStructure structure,
                android.app.assist.AssistContent content) {
            // Kuch phone assist ko yahan bhejte hain, onShow nahi aata.
            try { onShowInner(new Bundle(), SHOW_WITH_ASSIST); }
            catch (Throwable ignored) {}
        }

        @Override public void onShow(Bundle args, int showFlags) {
          try { onShowInner(args, showFlags); } catch (Throwable ignored) {}
        }
        private void onShowInner(Bundle args, int showFlags) {
            super.onShow(args, showFlags);
            try {
                if (WakeListenerService.running) {
                    getContext().startService(new Intent(getContext(),
                            WakeListenerService.class).setAction("PAUSE"));
                }
            } catch (Throwable ignored) {}
            Intent i = new Intent(getContext(), MainActivity.class);
            i.putExtra("listen", true);
            i.putExtra("wake", true); // lock screen ke upar khule
            InternalToken.stamp(getContext(), i);
            i.putExtra("from_assist", true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            boolean launched = false;
            try {
                // Preferred: assistant activities may start over the lock
                // screen / other apps when invoked as the assistant.
                startAssistantActivity(i);
                launched = true;
            } catch (Exception ignored) {}
            if (!launched) {
                try { getContext().startActivity(i); launched = true; }
                catch (Exception ignored) {}
            }
            if (!launched) {
                // Aakhri raasta: floating orb sunne lage, gesture
                // khaali na jaye.
                try {
                    Intent o = new Intent(getContext(), OverlayService.class)
                            .setAction(OverlayService.ACTION_ORB_LISTEN);
                    if (android.os.Build.VERSION.SDK_INT >= 26)
                        getContext().startForegroundService(o);
                    else getContext().startService(o);
                } catch (Throwable ignored) {}
            }
            // Turant hide() kuch phone par activity launch hi cancel
            // kar deta tha — thoda ruk kar band karo (v6.8).
            new android.os.Handler(android.os.Looper.getMainLooper())
                    .postDelayed(() -> {
                        try { hide(); } catch (Throwable ignored) {}
                    }, 700);
        }
    }
}
