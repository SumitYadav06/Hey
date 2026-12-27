package com.prabhu.heyshri;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Quick Settings tile: tap = Hey Shri khule aur sunna shuru kare.
 * Tile ki state wake listener ke hisaab se dikhti hai (ON = active).
 * Lock screen par tile dabaye to pehle unlock, phir app (unlockAndRun).
 */
public class ShriTileService extends TileService {
    private static final int REQ_TILE = 7901;

    @Override public void onTileAdded() {
        super.onTileAdded();
        updateTileState();
    }

    @Override public void onStartListening() {
        super.onStartListening();
        // Panel khulte hi taaza state — wake chalu hai ya nahi.
        updateTileState();
    }

    private void updateTileState() {
        try {
            Tile t = getQsTile();
            if (t == null) return;
            String name = getSharedPreferences("shri", MODE_PRIVATE)
                    .getString("assistant_name", "Siri");
            if (name == null || name.trim().isEmpty()) name = "Siri";
            boolean wakeOn = getSharedPreferences("shri", MODE_PRIVATE)
                    .getBoolean("wake_listener", true);
            // Sachhi state: pref ON hona sunna nahi hai.
            boolean listening = WakeListenerService.listeningNow;
            boolean running = WakeListenerService.running;
            t.setLabel("Hey " + name.trim());
            if (Build.VERSION.SDK_INT >= 29) {
                t.setSubtitle(listening ? "Sun rahi hoon 👂"
                        : running ? "Wake chalu hai 👂"
                        : wakeOn ? "Wake ON, abhi ruki hai"
                        : "Bolne ke liye dabao 🎤");
            }
            t.setState(listening || running
                    ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            t.updateTile();
        } catch (Throwable ignored) {}
    }

    @Override public void onClick() {
        try {
            if (isLocked()) {
                // Lock khule bina mic/app nahi — pehle unlock karwao,
                // phir wahi kaam chalao.
                unlockAndRun(this::openListening);
            } else {
                openListening();
            }
        } catch (Throwable ignored) {}
    }

    private void openListening() {
        try {
            // Wake mic pehle chhudao, warna Main mic se takrayega.
            try {
                if (WakeListenerService.running) {
                    startService(new Intent(this, WakeListenerService.class)
                            .setAction("PAUSE"));
                }
            } catch (Throwable ignored) {}
            Intent i = new Intent(this, MainActivity.class);
            i.setAction("com.prabhu.heyshri.action.TILE_LISTEN");
            i.putExtra("listen", true);
            InternalToken.stamp(this, i);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            if (Build.VERSION.SDK_INT >= 34) {
                PendingIntent pi = PendingIntent.getActivity(this, REQ_TILE, i,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE);
                startActivityAndCollapse(pi);
            } else {
                startActivityAndCollapse(i);
            }
        } catch (Throwable ignored) {}
    }
}
