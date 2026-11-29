package com.tomanusd.rate;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the toman-per-dollar rate from arzdigital.com's toman-to-dollar converter page.
 *
 * The page shows conversions such as "29,340,000 تومان = 109.72 دلار" and tables like
 * "1 دلار = 267,400 تومان". Every (toman, dollar) pair that sits close together gives a
 * rate; the biggest group of agreeing rates wins, so one odd number on the page can't
 * throw the result off.
 */
public final class RateFetcher {
    public static final String PAGE_URL =
            "https://arzdigital.com/convert/ir-toman/united-states-dollar/?amount=29340000";

    /** Plausible toman-per-dollar range, to ignore unrelated numbers. */
    static final double MIN_RATE = 10_000, MAX_RATE = 10_000_000;

    private RateFetcher() {}

    public static double fetch() throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(PAGE_URL).openConnection();
        con.setConnectTimeout(12000);
        con.setReadTimeout(20000);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
                        + "(KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36");
        con.setRequestProperty("Accept", "text/html,application/xhtml+xml,*/*;q=0.8");
        con.setRequestProperty("Accept-Language", "fa-IR,fa;q=0.9,en;q=0.8");
        try {
            int code = con.getResponseCode();
            if (code >= 400) throw new IOException("Site answered " + code);
            InputStream in = con.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            double r = parse(out.toString("UTF-8"));
            if (!(r > 0)) throw new IOException("Rate not found on page");
            return r;
        } finally {
            con.disconnect();
        }
    }

    // ---- parsing -------------------------------------------------------------------

    private static final String NUM = "(\\d{1,3}(?:,\\d{3})+(?:\\.\\d+)?|\\d+(?:\\.\\d+)?)";
    private static final Pattern TOMAN = Pattern.compile(
            NUM + "\\s*(?:تومان|تومن|toman|irt)(?![a-z])", Pattern.CASE_INSENSITIVE);
    private static final Pattern DOLLAR_AFTER = Pattern.compile(
            NUM + "\\s*(?:دلار|usd|us\\s*dollars?|dollars?|\\$)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DOLLAR_BEFORE = Pattern.compile(
            "(?:\\$|usd)\\s*" + NUM, Pattern.CASE_INSENSITIVE);

    private static final class Q {
        final int start, end; final double value; final boolean toman;
        Q(int s, int e, double v, boolean t) { start = s; end = e; value = v; toman = t; }
    }

    private static final class R {
        final double rate, dollars;
        R(double r, double d) { rate = r; dollars = d; }
    }

    /** Finds the rate in page HTML or visible text. Returns 0 if nothing believable. */
    public static double parse(String page) {
        String s = Num.latinDigits(page);
        s = s.replaceAll("(?is)<(script|style|noscript)[^>]*>.*?</\\1>", " ");
        s = s.replaceAll("(?s)<[^>]+>", " ");
        s = s.replace("&nbsp;", " ").replace("&#160;", " ").replace("‌", " ")
                .replace("&#36;", "$").replaceAll("\\s+", " ");

        List<Q> qs = new ArrayList<Q>();
        collect(qs, TOMAN, s, true);
        collect(qs, DOLLAR_AFTER, s, false);
        collect(qs, DOLLAR_BEFORE, s, false);
        Collections.sort(qs, new Comparator<Q>() {
            @Override public int compare(Q a, Q b) { return a.start - b.start; }
        });

        // Pair each dollar amount with the toman amount it belongs to: its nearest
        // neighbour, preferring one joined by "=", "معادل" or "برابر".
        List<R> rates = new ArrayList<R>();
        for (int i = 0; i < qs.size(); i++) {
            Q d = qs.get(i);
            if (d.toman || d.value <= 0) continue;
            Q best = null;
            int bestScore = Integer.MAX_VALUE;
            for (int j = i - 1; j <= i + 1; j += 2) {
                if (j < 0 || j >= qs.size()) continue;
                Q t = qs.get(j);
                if (!t.toman || overlaps(t, d)) continue;
                int score = linkScore(s, t, d);
                if (score < bestScore) { bestScore = score; best = t; }
            }
            if (best == null || bestScore > 80) continue;
            double r = best.value / d.value;
            if (r >= MIN_RATE && r <= MAX_RATE) rates.add(new R(r, d.value));
        }
        if (rates.isEmpty()) return 0;

        // Largest group of rates that agree within 0.6%.
        List<R> best = null;
        for (R center : rates) {
            List<R> group = new ArrayList<R>();
            for (R o : rates) if (Math.abs(o.rate - center.rate) <= center.rate * 0.006) group.add(o);
            if (best == null || group.size() > best.size()) best = group;
        }
        // Prefer an exact "1 dollar = X" quote, else the pair with the biggest dollar amount
        // (least rounding error).
        R pick = null;
        for (R o : best) if (Math.abs(o.dollars - 1) < 1e-9) { pick = o; break; }
        if (pick == null) for (R o : best) if (pick == null || o.dollars > pick.dollars) pick = o;
        return Math.round(pick.rate);
    }

    /** Lower is a stronger link: the gap in characters, minus a bonus for "=" style words. */
    private static int linkScore(String s, Q a, Q b) {
        Q first = a.start < b.start ? a : b, second = first == a ? b : a;
        String between = s.substring(Math.min(first.end, second.start), second.start);
        int score = between.length();
        if (between.contains("=") || between.contains("معادل") || between.contains("برابر")) score -= 40;
        if (between.contains("|") || between.contains("\n")) score += 40;
        return score;
    }

    private static boolean overlaps(Q a, Q b) {
        return a.start < b.end && b.start < a.end;
    }

    private static void collect(List<Q> out, Pattern p, String s, boolean toman) {
        Matcher m = p.matcher(s);
        while (m.find()) {
            try {
                double v = Double.parseDouble(m.group(1).replace(",", ""));
                out.add(new Q(m.start(), m.end(), v, toman));
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
