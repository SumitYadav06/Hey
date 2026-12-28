package com.prabhu.heyshri;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** v7.28: call aane/karne par robot khud ON NAHI hoga.
 *  Robot sirf Boss ke tap / call button use karne par chalega.
 *  Receiver rakha hai taaki purana manifest/update na toote. */
public class CallRobotReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        // Jaan-bujh kar kuch nahi — call par robot band.
    }
}
