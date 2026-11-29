package com.tomanusd.rate;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Hooj font for English and Arabic; Persian keeps the phone's own font. */
public final class Fonts {
    private static final Object SYSTEM = new Object();
    private static Typeface hooj;

    private Fonts() {}

    static Typeface hooj(Context c) {
        if (hooj == null) {
            try {
                hooj = Typeface.createFromAsset(c.getAssets(), "fonts/hooj.otf");
            } catch (Exception ignored) {
            }
        }
        return hooj;
    }

    /** Sets the right font on every text inside {@code root}, remembering each view's original font. */
    public static void apply(Context c, View root) {
        walk(root, L.lang(c) != L.FA ? hooj(c) : null);
    }

    private static void walk(View v, Typeface custom) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            Object orig = t.getTag(R.id.font_orig);
            if (orig == null) {
                orig = t.getTypeface() != null ? t.getTypeface() : SYSTEM;
                t.setTag(R.id.font_orig, orig);
            }
            if (custom != null) t.setTypeface(custom);
            else t.setTypeface(orig == SYSTEM ? null : (Typeface) orig);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), custom);
        }
    }
}
