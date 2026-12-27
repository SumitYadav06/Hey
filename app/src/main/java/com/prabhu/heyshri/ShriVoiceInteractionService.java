package com.prabhu.heyshri;

import android.os.Bundle;
import android.service.voice.VoiceInteractionService;

/**
 * Makes Hey Shri selectable as the phone's default digital assistant.
 * Once chosen in Settings, long-pressing the home button (or swiping
 * from a bottom corner) opens Shri instead of the previous assistant.
 */
public class ShriVoiceInteractionService extends VoiceInteractionService {

    /** Lock screen se assist bulaya jaye to session pakka dikhao —
     *  kuch phone par ye alag raasta aata hai, onShow nahi aata. */
    @Override public void onLaunchVoiceAssistFromKeyguard() {
        try {
            showSession(new Bundle(),
                    VoiceInteractionSessionShowFlags());
        } catch (Throwable ignored) {}
    }

    private static int VoiceInteractionSessionShowFlags() {
        return android.service.voice.VoiceInteractionSession.SHOW_WITH_ASSIST;
    }
}
