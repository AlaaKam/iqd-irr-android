package com.tomanusd.rate;

import android.content.Context;

/** What every automatic update does: fetch, save, refresh the widget, notify on change. */
public final class BackgroundUpdate {
    private BackgroundUpdate() {}

    /** @return true if at least one rate was fetched. */
    public static boolean run(Context c) {
        AppUpdate.checkInBackground(c);   // new app version? (at most every 6 hours)
        if (!Prefs.autoUpdate(c)) return true;
        // The alarm and the backup job can fire close together; skip the second one.
        long since = System.currentTimeMillis() - Rates.time(c);
        if (since >= 0 && since < Prefs.minutes(c) * 60 * 1000L / 3) return true;
        Updater.Result r = Updater.run(c);
        if (r.any()) RateWidget.render(c, null);
        if (r.changed) Notifier.show(c);
        if (!Backfill.done(c)) Backfill.run(c);
        return r.any();
    }
}
