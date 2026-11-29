package com.tomanusd.rate;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Baghdad street dollar rate and gold 21K from IQWealth's free JSON feeds (iraqsm.com). */
public final class IraqFetcher {
    static final String FX_URL = "https://iraqsm.com/data/fx.json";
    static final String GOLD_URL = "https://iraqsm.com/data/gold.json";

    private IraqFetcher() {}

    /** IQD per $1 on the Baghdad (Al-Kifah) parallel market. */
    public static double dollar() throws Exception {
        JSONObject p = get(FX_URL).getJSONObject("parallel");
        double v = p.optDouble("sell", 0);
        if (!(v > 0)) v = p.optDouble("buy", 0);
        if (v < 500 || v > 20000) throw new IOException("Odd dinar rate " + v);
        return v;
    }

    /** IQD per mithqal of 21-karat gold. */
    public static double gold21() throws Exception {
        JSONArray arr = get(GOLD_URL).getJSONArray("gramByCarat");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject k = arr.getJSONObject(i);
            if (k.optInt("karat") == 21) {
                double v = k.optDouble("mithqalIqd", 0);
                if (!(v > 0)) v = k.optDouble("iqd", 0) * 5;
                if (v > 10000) return v;
            }
        }
        throw new IOException("No 21K price");
    }

    private static JSONObject get(String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(12000);
        con.setReadTimeout(15000);
        con.setRequestProperty("Accept", "application/json");
        con.setRequestProperty("User-Agent", "IQD-IRR-Android/2.0");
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
