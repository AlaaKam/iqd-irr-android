package com.tomanusd.rate;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Number helpers: Persian/Arabic digits, thousands separators, dates. */
public final class Num {
    private Num() {}

    /** Turns ۰-۹ and ٠-٩ into 0-9, and Persian separators into , and . */
    public static String latinDigits(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '۰' && ch <= '۹') ch = (char) ('0' + (ch - '۰'));
            else if (ch >= '٠' && ch <= '٩') ch = (char) ('0' + (ch - '٠'));
            else if (ch == '٬') ch = ',';  // Arabic thousands separator
            else if (ch == '٫') ch = '.';  // Arabic decimal separator
            b.append(ch);
        }
        return b.toString();
    }

    /** Parses user input like "1,250,000" or "۱۲۵۰" to a number; NaN when empty/invalid. */
    public static double parse(String s) {
        String t = latinDigits(s).replace(",", "").trim();
        if (t.isEmpty() || t.equals(".")) return Double.NaN;
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static DecimalFormat fmt(String pattern) {
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.US));
    }

    public static String whole(double v) {
        return fmt("#,##0").format(Math.round(v));
    }

    public static String money(double v) {
        return fmt("#,##0.##").format(v);
    }

    /**
     * Re-groups what the user is typing, keeping a trailing "." and at most
     * maxDecimals digits after it.
     */
    public static String groupTyping(String raw, int maxDecimals) {
        String t = latinDigits(raw).replace(",", "");
        StringBuilder clean = new StringBuilder();
        boolean dot = false;
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch >= '0' && ch <= '9') clean.append(ch);
            else if (ch == '.' && !dot && maxDecimals > 0) { clean.append('.'); dot = true; }
        }
        String s = clean.toString();
        if (s.isEmpty()) return "";
        String intPart = s, frac = null;
        int d = s.indexOf('.');
        if (d >= 0) {
            intPart = s.substring(0, d);
            frac = s.substring(d + 1);
            if (frac.length() > maxDecimals) frac = frac.substring(0, maxDecimals);
        }
        while (intPart.length() > 1 && intPart.charAt(0) == '0') intPart = intPart.substring(1);
        if (intPart.isEmpty()) intPart = "0";
        StringBuilder g = new StringBuilder();
        int n = intPart.length();
        for (int i = 0; i < n; i++) {
            g.append(intPart.charAt(i));
            int left = n - 1 - i;
            if (left > 0 && left % 3 == 0) g.append(',');
        }
        if (frac != null) g.append('.').append(frac);
        return g.toString();
    }

    public static String when(long millis) {
        return new SimpleDateFormat("HH:mm · d/M/yyyy", Locale.US).format(new Date(millis));
    }
}
