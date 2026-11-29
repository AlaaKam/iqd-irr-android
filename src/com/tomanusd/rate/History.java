package com.tomanusd.rate;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * Every rate the app gets is kept on the phone, so charts never need the internet.
 * Recent points (40 days) are all kept; older ones are thinned to one per day.
 */
public final class History extends SQLiteOpenHelper {
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long KEEP_ALL = 40 * DAY;
    private static History instance;

    public static final class Point {
        public final long time;
        public final double value;
        Point(long t, double v) { time = t; value = v; }
    }

    private History(Context c) {
        super(c.getApplicationContext(), "history.db", null, 1);
    }

    public static synchronized History get(Context c) {
        if (instance == null) instance = new History(c);
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE points (k TEXT NOT NULL, t INTEGER NOT NULL, day INTEGER NOT NULL, "
                + "v REAL NOT NULL, PRIMARY KEY (k, t))");
        db.execSQL("CREATE INDEX points_day ON points (k, day)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int from, int to) {}

    static long localDay(long t) {
        return (t + TimeZone.getDefault().getOffset(t)) / DAY;
    }

    /** Saves a rate taken at {@code time}. */
    public static void add(Context c, String key, long time, double value) {
        if (!(value > 0)) return;
        ContentValues v = new ContentValues();
        v.put("k", key);
        v.put("t", time);
        v.put("day", localDay(time));
        v.put("v", value);
        get(c).getWritableDatabase().insertWithOnConflict("points", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Past daily rate from a history feed: only used for days the app has no data of its own. */
    public static void addDaily(Context c, String key, long time, double value) {
        if (!(value > 0)) return;
        SQLiteDatabase db = get(c).getWritableDatabase();
        Cursor cur = db.rawQuery("SELECT 1 FROM points WHERE k=? AND day=? LIMIT 1",
                new String[]{key, String.valueOf(localDay(time))});
        boolean has = cur.moveToFirst();
        cur.close();
        if (!has) add(c, key, time, value);
    }

    /** Points of one rate since {@code from}, oldest first. */
    public static List<Point> since(Context c, String key, long from) {
        List<Point> out = new ArrayList<Point>();
        Cursor cur = get(c).getReadableDatabase().rawQuery(
                "SELECT t, v FROM points WHERE k=? AND t>=? ORDER BY t",
                new String[]{key, String.valueOf(from)});
        while (cur.moveToNext()) out.add(new Point(cur.getLong(0), cur.getDouble(1)));
        cur.close();
        return out;
    }

    /** The last point before {@code time} (to start a chart from the right level). */
    public static Point before(Context c, String key, long time) {
        Cursor cur = get(c).getReadableDatabase().rawQuery(
                "SELECT t, v FROM points WHERE k=? AND t<? ORDER BY t DESC LIMIT 1",
                new String[]{key, String.valueOf(time)});
        Point p = cur.moveToFirst() ? new Point(cur.getLong(0), cur.getDouble(1)) : null;
        cur.close();
        return p;
    }

    /** Thins points older than 40 days to the last one of each day. */
    public static void prune(Context c) {
        long cutoff = System.currentTimeMillis() - KEEP_ALL;
        get(c).getWritableDatabase().execSQL(
                "DELETE FROM points WHERE t<? AND rowid NOT IN "
                        + "(SELECT rowid FROM points p WHERE p.t<? AND p.t=(SELECT MAX(t) FROM points q "
                        + "WHERE q.k=p.k AND q.day=p.day))",
                new Object[]{cutoff, cutoff});
    }
}
