package com.tomanusd.rate;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * In-app updates (Android only). GitHub Actions publishes each release with a small version.json:
 * {"code": 7, "name": "7.0", "apk": "https://…/IQD-IRR-Rates.apk", "sha256": "…", "notes_en": "…", "notes_ar": "…", "notes_fa": "…"}.
 * The app checks it now and then, notifies when a newer version exists, and downloads + hands the APK to
 * Android's installer from Settings. Android itself checks that the APK is signed with the same key.
 */
public final class AppUpdate {
    /** Always the newest release's version.json (to move to the user's own server later). */
    static final String INFO_URL = "https://github.com/AlaaKam/iqd-irr-android/releases/latest/download/version.json";
    private static final long CHECK_EVERY = 6 * 60 * 60 * 1000L;
    private static final int FLAG_GRANT_READ = Intent.FLAG_GRANT_READ_URI_PERMISSION;

    private AppUpdate() {}

    public static final class Info {
        public final int code;
        public final String name, apk, sha256;
        private final String[] notes;

        Info(JSONObject o) {
            code = o.optInt("code");
            name = o.optString("name", String.valueOf(code));
            apk = o.optString("apk");
            sha256 = o.optString("sha256", "").toLowerCase();
            notes = new String[]{o.optString("notes_en"), o.optString("notes_ar"), o.optString("notes_fa")};
        }

        public String notes(Context c) {
            String n = notes[L.lang(c)];
            return n == null || n.isEmpty() ? notes[0] : n;
        }
    }

    public interface Progress { void percent(int p); }

    public static int currentCode(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }

    public static String currentName(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return p.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    /** The last version.json seen (saved), or null. */
    public static Info cached(Context c) {
        String s = Prefs.sp(c).getString("update_info", null);
        if (s == null) return null;
        try { return new Info(new JSONObject(s)); } catch (Exception e) { return null; }
    }

    public static boolean available(Context c) {
        Info i = cached(c);
        return i != null && i.code > currentCode(c) && i.apk.startsWith("https://");
    }

    /** Downloads version.json now and saves it. */
    public static Info check(Context c) throws Exception {
        String json = new String(get(INFO_URL + "?t=" + System.currentTimeMillis(), null), "UTF-8");
        Info i = new Info(new JSONObject(json));
        if (i.code <= 0) throw new IOException("bad version.json");
        Prefs.sp(c).edit().putString("update_info", json)
                .putLong("update_checked", System.currentTimeMillis()).commit();
        return i;
    }

    /** From background updates: at most every 6 hours; notifies once per new version. */
    public static void checkInBackground(Context c) {
        if (System.currentTimeMillis() - Prefs.sp(c).getLong("update_checked", 0) < CHECK_EVERY) return;
        try {
            Info i = check(c);
            if (i.code > currentCode(c) && Prefs.sp(c).getInt("update_notified", 0) != i.code) {
                Notifier.showUpdate(c, i);
                Prefs.sp(c).edit().putInt("update_notified", i.code).commit();
            }
        } catch (Exception ignored) {
        }
    }

    public static File apkFile(Context c) {
        File dir = new File(c.getCacheDir(), "updates");
        dir.mkdirs();
        return new File(dir, ShareProvider.APK);
    }

    /** Downloads the APK (with progress) and checks its SHA-256 against version.json. */
    public static File download(Context c, Info i, Progress p) throws Exception {
        File out = apkFile(c);
        HttpURLConnection con = (HttpURLConnection) new URL(i.apk).openConnection();
        con.setConnectTimeout(15000);
        con.setReadTimeout(30000);
        con.setInstanceFollowRedirects(true);
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        try {
            if (con.getResponseCode() >= 400) throw new IOException("HTTP " + con.getResponseCode());
            int total = con.getContentLength();
            InputStream in = con.getInputStream();
            FileOutputStream fo = new FileOutputStream(out);
            byte[] buf = new byte[16384];
            long done = 0;
            int n, last = -1;
            while ((n = in.read(buf)) > 0) {
                fo.write(buf, 0, n);
                sha.update(buf, 0, n);
                done += n;
                int pct = total > 0 ? (int) (done * 100 / total) : 0;
                if (pct != last) { last = pct; p.percent(pct); }
            }
            fo.close();
            in.close();
        } finally {
            con.disconnect();
        }
        if (!i.sha256.isEmpty()) {
            StringBuilder hex = new StringBuilder();
            for (byte b : sha.digest()) hex.append(String.format("%02x", b));
            if (!hex.toString().equals(i.sha256)) {
                out.delete();
                throw new IOException("checksum mismatch");
            }
        }
        return out;
    }

    /** Android 8+: has the user allowed this app to install updates? (API 26, called by reflection.) */
    public static boolean canInstall(Context c) {
        if (Build.VERSION.SDK_INT < 26) return true;
        try {
            return (Boolean) PackageManager.class.getMethod("canRequestPackageInstalls").invoke(c.getPackageManager());
        } catch (Exception e) {
            return true;
        }
    }

    public static void askInstallPermission(Activity a) {
        try {
            a.startActivity(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES",
                    Uri.parse("package:" + a.getPackageName())));
        } catch (Exception e) {
            Power.appInfo(a);
        }
    }

    /** Opens Android's own install screen for the downloaded APK. */
    public static void install(Activity a) {
        Uri uri = ShareProvider.apkUri();
        Intent i = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(FLAG_GRANT_READ | Intent.FLAG_ACTIVITY_NEW_TASK);
        a.startActivity(i);
    }

    private static byte[] get(String url, Progress p) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(12000);
        con.setReadTimeout(15000);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("User-Agent", "IQD-IRR-Android");
        try {
            if (con.getResponseCode() >= 400) throw new IOException("HTTP " + con.getResponseCode());
            InputStream in = con.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return out.toByteArray();
        } finally {
            con.disconnect();
        }
    }
}
