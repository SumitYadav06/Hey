package com.prabhu.heyshri;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * Home-screen widget: tap the mic and Hey Shri opens already listening.
 *
 * PendingIntent requestCodes + actions har jagah alag rakhe hain
 * (widget 7801-7803). Pehle widget aur wake notification dono 1/2/3
 * use karte the aur PendingIntent extras ko pehchan me nahi ginta —
 * isliye widget ka tap wake wale intent se takra sakta tha.
 */
public class ShriWidgetProvider extends AppWidgetProvider {
    private static final int REQ_LISTEN = 7801;
    private static final int REQ_YOUTUBE = 7802;
    private static final int REQ_TORCH = 7803;

    /** Har update par PendingIntent taaza token ke saath banta hai.
     *  Mic button LISTEN action use karta hai, isliye token purana
     *  pad jaye tab bhi mic khulta hai (command nahi, sirf sunna). */
    @Override public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
      try {
        if (ctx == null || mgr == null || ids == null) return;
        for (int id : ids) {
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_shri);
            rv.setOnClickPendingIntent(R.id.widget_root,
                    pending(ctx, REQ_LISTEN, "com.prabhu.heyshri.action.LISTEN",
                            true, null));
            rv.setOnClickPendingIntent(R.id.widget_youtube,
                    pending(ctx, REQ_YOUTUBE, "com.prabhu.heyshri.action.WIDGET_YOUTUBE",
                            false, "YouTube खोलो"));
            rv.setOnClickPendingIntent(R.id.widget_torch,
                    pending(ctx, REQ_TORCH, "com.prabhu.heyshri.action.WIDGET_TORCH",
                            false, "टॉर्च चालू करो"));
            mgr.updateAppWidget(id, rv);
        }
      } catch (Throwable ignored) {}
    }

    private PendingIntent pending(Context ctx, int code, String action,
                                  boolean listen, String command) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.setAction(action);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (listen) i.putExtra("listen", true);
        InternalToken.stamp(ctx, i);
        if (command != null) i.putExtra("command", command);
        return PendingIntent.getActivity(ctx, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
