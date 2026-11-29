package com.tomanusd.rate;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Keeps automatic updates running: an alarm that also fires while the phone sleeps (Doze),
 * plus a periodic job as a backup. Both use the interval from Settings.
 */
public final class Scheduler {
    static final String ACTION_ALARM = "com.tomanusd.rate.ALARM";
    private static final int JOB_ID = 9;
    private static final int[] OLD_JOB_IDS = {7, 8};
    private static final int FLAG_IMMUTABLE = 0x04000000;

    private Scheduler() {}

    public static void ensure(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js != null) for (int id : OLD_JOB_IDS) js.cancel(id);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);

        if (!Prefs.autoUpdate(c)) {
            if (js != null) js.cancel(JOB_ID);
            if (am != null) am.cancel(alarmIntent(c));
            return;
        }
        long every = Prefs.minutes(c) * 60 * 1000L;
        if (js != null) {
            boolean ok = false;
            for (JobInfo j : js.getAllPendingJobs()) {
                if (j.getId() == JOB_ID && j.getIntervalMillis() == every) ok = true;
            }
            if (!ok) {
                js.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(c, UpdateJob.class))
                        .setPeriodic(every)
                        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                        .setPersisted(true)
                        .build());
            }
        }
        scheduleNext(c);
    }

    /** Sets the alarm for one interval after the last update (or soon, if that time has passed). */
    public static void scheduleNext(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null || !Prefs.autoUpdate(c)) return;
        long every = Prefs.minutes(c) * 60 * 1000L;
        long now = System.currentTimeMillis();
        long next = Math.max(Rates.time(c) + every, now + 60 * 1000L);
        if (next > now + every) next = now + every;
        PendingIntent pi = alarmIntent(c);
        if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        else am.set(AlarmManager.RTC_WAKEUP, next, pi);
    }

    private static PendingIntent alarmIntent(Context c) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACTION_ALARM);
        return PendingIntent.getBroadcast(c, 10, i, PendingIntent.FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE);
    }
}
