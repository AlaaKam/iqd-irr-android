package com.tomanusd.rate;

import android.app.job.JobParameters;
import android.app.job.JobService;

/** Backup for the alarm: the periodic job runs the same automatic update. */
public class UpdateJob extends JobService {
    @Override
    public boolean onStartJob(final JobParameters params) {
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ok = BackgroundUpdate.run(getApplicationContext());
                Scheduler.scheduleNext(getApplicationContext());
                jobFinished(params, !ok);
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
