package com.tomanusd.rate;

import android.content.Context;

/**
 * Fetches all three rates at the same time (so a background run stays short); each one that
 * succeeds is saved, and added to the chart history, even if the others fail.
 */
public final class Updater {
    private Updater() {}

    public static final class Result {
        public volatile boolean toman, iqd, gold;
        /** True when at least one saved rate is different from before. */
        public volatile boolean changed;
        public boolean any() { return toman || iqd || gold; }
    }

    private interface Source { double fetch() throws Exception; }

    public static Result run(final Context c) {
        final Result r = new Result();
        final long now = System.currentTimeMillis();
        Thread t1 = start(c, r, Rates.TOMAN, now, new Source() {
            @Override public double fetch() throws Exception { return RateFetcher.fetch(); }
        });
        Thread t2 = start(c, r, Rates.IQD, now, new Source() {
            @Override public double fetch() throws Exception { return IraqFetcher.dollar(); }
        });
        Thread t3 = start(c, r, Rates.GOLD, now, new Source() {
            @Override public double fetch() throws Exception { return IraqFetcher.gold21(); }
        });
        try { t1.join(); t2.join(); t3.join(); } catch (InterruptedException ignored) {}
        if (r.any()) {
            Rates.touch(c);
            try { History.prune(c); } catch (Exception ignored) {}
        }
        return r;
    }

    private static Thread start(final Context c, final Result r, final String key, final long now,
                                final Source s) {
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    double v = s.fetch();
                    boolean changed;
                    synchronized (Updater.class) {
                        changed = Rates.put(c, key, v);
                        History.add(c, key, now, v);
                    }
                    if (changed) r.changed = true;
                    if (Rates.TOMAN.equals(key)) r.toman = true;
                    else if (Rates.IQD.equals(key)) r.iqd = true;
                    else r.gold = true;
                } catch (Exception ignored) {
                }
            }
        });
        t.start();
        return t;
    }
}
