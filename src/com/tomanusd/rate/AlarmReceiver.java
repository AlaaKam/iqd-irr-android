package com.tomanusd.rate;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Runs an update when the alarm fires; restarts the schedule after a reboot or app update. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        final Context c = ctx.getApplicationContext();
        String action = intent.getAction();
        if (!Scheduler.ACTION_ALARM.equals(action)) {
            Scheduler.ensure(c);   // BOOT_COMPLETED, MY_PACKAGE_REPLACED, etc.
            return;
        }
        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    BackgroundUpdate.run(c);
                } finally {
                    Scheduler.scheduleNext(c);
                    pending.finish();
                }
            }
        }).start();
    }
}
