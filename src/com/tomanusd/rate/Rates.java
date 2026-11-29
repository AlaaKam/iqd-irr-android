package com.tomanusd.rate;

import android.content.Context;
import android.content.SharedPreferences;

/** Saved rates: toman per $1, IQD per $1, gold 21K per mithqal in IQD, and when they were last updated. */
public final class Rates {
    private static final String PREFS = "rate_prefs";
    static final String TOMAN = "rate";   // same key as version 1, so the old rate carries over
    static final String IQD = "iqd";
    static final String GOLD = "gold21";

    private Rates() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static double get(Context c, String key) {
        return Double.longBitsToDouble(sp(c).getLong(key, Double.doubleToLongBits(0d)));
    }

    /** Saves a rate; returns true if it differs from the one saved before (and remembers the old one). */
    public static boolean put(Context c, String key, double v) {
        double old = get(c, key);
        boolean changed = Math.round(old) != Math.round(v);
        SharedPreferences.Editor e = sp(c).edit().putLong(key, Double.doubleToLongBits(v));
        if (changed && old > 0) e.putLong(key + "_prev", Double.doubleToLongBits(old));
        e.commit();
        return changed;
    }

    /** +1 if the rate went up at its last change, -1 if down, 0 if unknown. */
    public static int trend(Context c, String key) {
        double prev = Double.longBitsToDouble(sp(c).getLong(key + "_prev", Double.doubleToLongBits(0d)));
        double now = get(c, key);
        if (!(prev > 0) || !(now > 0) || Math.round(prev) == Math.round(now)) return 0;
        return now > prev ? 1 : -1;
    }

    public static final int UP_COLOR = 0xFF34E0A1, DOWN_COLOR = 0xFFFF5C6C;

    public static String arrow(int trend) {
        return trend > 0 ? "▲" : trend < 0 ? "▼" : "";
    }

    public static long time(Context c) {
        return sp(c).getLong("time", 0L);
    }

    public static void touch(Context c) {
        sp(c).edit().putLong("time", System.currentTimeMillis()).commit();
    }

    /** A rate as shown on screen: grouped, in the chosen language's digits. */
    public static String show(Context c, String key) {
        double v = get(c, key);
        return v > 0 ? L.num(c, Num.whole(v)) : "—";
    }

    public static String updatedLine(Context c) {
        long t = time(c);
        return t > 0 ? String.format(L.t(c, L.UPDATED), L.num(c, Num.when(t))) : null;
    }

    private static String tag(Context c, String key) {
        int t = trend(c, key);
        return t > 0 ? " 🔺" : t < 0 ? " 🔻" : "";
    }

    public static String shareText(Context c) {
        String one = L.t(c, L.ONE_USD);
        StringBuilder b = new StringBuilder(L.t(c, L.SHARE_HEAD));
        if (time(c) > 0) b.append(" · ").append(L.num(c, Num.when(time(c))));
        b.append("\n🇮🇶 ").append(one).append(' ').append(show(c, IQD)).append(' ').append(L.t(c, L.IQD))
                .append(tag(c, IQD));
        b.append("\n🇮🇷 ").append(one).append(' ').append(show(c, TOMAN)).append(' ').append(L.t(c, L.TOMAN))
                .append(tag(c, TOMAN));
        b.append("\n🥇 ").append(L.t(c, L.GOLD_SHORT)).append(" = ").append(show(c, GOLD))
                .append(' ').append(L.t(c, L.PER_MITHQAL)).append(tag(c, GOLD));
        return b.toString();
    }
}
