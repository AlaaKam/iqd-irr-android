package com.tomanusd.rate;

/** Writes a toman amount in Arabic words with English digits, e.g. "179 ألف و600 تومان", "2 مليون و345 ألف تومان". */
public final class Words {
    private Words() {}

    public static String toman(double amount) {
        long n = Math.round(amount);
        if (n <= 0) return "";
        long billions = n / 1_000_000_000L, millions = (n / 1_000_000L) % 1000, thousands = (n / 1000L) % 1000, rest = n % 1000;
        StringBuilder b = new StringBuilder();
        part(b, billions, "مليار");
        part(b, millions, "مليون");
        part(b, thousands, "ألف");
        part(b, rest, null);
        return b.append(" تومان").toString();
    }

    private static void part(StringBuilder b, long v, String unit) {
        if (v == 0) return;
        if (b.length() > 0) b.append(" و");
        b.append(v);
        if (unit != null) b.append(' ').append(unit);
    }
}
