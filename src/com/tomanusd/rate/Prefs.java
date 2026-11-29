package com.tomanusd.rate;

import android.content.Context;
import android.content.SharedPreferences;

/** The settings page's choices. */
public final class Prefs {
    /** Update interval choices, in minutes. */
    static final int[] MINUTES = {15, 30, 60, 180};

    private Prefs() {}

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("rate_prefs", Context.MODE_PRIVATE);
    }

    public static boolean autoUpdate(Context c) { return sp(c).getBoolean("auto", true); }
    public static boolean notify(Context c) { return sp(c).getBoolean("notify", true); }
    public static boolean sound(Context c) { return sp(c).getBoolean("sound", true); }

    public static int minutes(Context c) {
        SharedPreferences p = sp(c);
        if (p.contains("minutes")) return p.getInt("minutes", 60);
        // Version 4 stored hours (1/3/6/12); keep 1 h and 3 h, cap the rest at 3 h.
        int h = p.getInt("hours", 1);
        return h <= 1 ? 60 : 180;
    }

    public static void set(Context c, String key, boolean v) { sp(c).edit().putBoolean(key, v).commit(); }
    public static void setMinutes(Context c, int m) { sp(c).edit().putInt("minutes", m).commit(); }

    public static boolean flag(Context c, String key) { return sp(c).getBoolean(key, false); }
    public static void setFlag(Context c, String key) { sp(c).edit().putBoolean(key, true).commit(); }
}
