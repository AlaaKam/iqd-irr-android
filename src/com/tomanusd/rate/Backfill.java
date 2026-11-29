package com.tomanusd.rate;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * One-time load of past daily rates so Week/Month/Year charts aren't empty on day one.
 * Each source is retried on later updates until it has loaded once.
 */
public final class Backfill {
    private static final String TOMAN_URL = "https://api.priceto.day/v1/history/irr/usd?from=";
    private static final String FX_URL = "https://iraqsm.com/data/fx-history.json?from=";
    private static final String GOLD_URL = "https://iraqsm.com/data/gold.json";

    private Backfill() {}

    public static boolean done(Context c) {
        return Prefs.flag(c, "bf_toman") && Prefs.flag(c, "bf_iqd") && Prefs.flag(c, "bf_gold");
    }

    public static synchronized void run(Context c) {
        String from = ymd(System.currentTimeMillis() - 370L * 24 * 60 * 60 * 1000);
        if (!Prefs.flag(c, "bf_toman")) {
            try {
                // priceto.day: tgju free-market dollar in rials, one row per day.
                JSONArray rows = json(TOMAN_URL + from).getJSONArray("result");
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject r = rows.getJSONObject(i);
                    History.addDaily(c, Rates.TOMAN, noon(r.getString("time").substring(0, 10)),
                            Math.round(r.getDouble("price") / 10.0));
                }
                Prefs.setFlag(c, "bf_toman");
            } catch (Exception ignored) {
            }
        }
        if (!Prefs.flag(c, "bf_iqd")) {
            try {
                JSONArray rows = json(FX_URL + from).getJSONObject("parallel").getJSONArray("rows");
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject r = rows.getJSONObject(i);
                    double v = r.optDouble("sell", 0);
                    if (!(v > 0)) v = r.optDouble("close", 0);
                    History.addDaily(c, Rates.IQD, noon(r.getString("date")), v);
                }
                Prefs.setFlag(c, "bf_iqd");
            } catch (Exception ignored) {
            }
        }
        if (!Prefs.flag(c, "bf_gold")) {
            try {
                JSONArray rows = json(GOLD_URL).getJSONArray("history");
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject r = rows.getJSONObject(i);
                    History.addDaily(c, Rates.GOLD, noon(r.getString("date")),
                            r.getJSONObject("mithqal").optDouble("21", 0));
                }
                Prefs.setFlag(c, "bf_gold");
            } catch (Exception ignored) {
            }
        }
    }

    private static String ymd(long t) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date(t));
    }

    /** Midday (local time) of a yyyy-MM-dd date. */
    private static long noon(String date) throws Exception {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        return f.parse(date.replace('/', '-') + " 12:00").getTime();
    }

    private static JSONObject json(String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(12000);
        con.setReadTimeout(20000);
        con.setRequestProperty("Accept", "application/json");
        con.setRequestProperty("User-Agent", "IQD-IRR-Android/5.0");
        try {
            if (con.getResponseCode() >= 400) throw new IOException("HTTP " + con.getResponseCode());
            InputStream in = con.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new JSONObject(out.toString("UTF-8"));
        } finally {
            con.disconnect();
        }
    }
}
