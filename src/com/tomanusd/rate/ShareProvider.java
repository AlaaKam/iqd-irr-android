package com.tomanusd.rate;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/** Hands the screenshot to the app you share with, and the downloaded update to Android's installer (read-only). */
public class ShareProvider extends ContentProvider {
    public static final String AUTHORITY = "com.tomanusd.rate.share";
    public static final String NAME = "rates.png";
    public static final String APK = "IQD-IRR-Rates.apk";

    public static File file(android.content.Context c) {
        File dir = new File(c.getCacheDir(), "shared");
        dir.mkdirs();
        return new File(dir, NAME);
    }

    public static Uri uri() {
        return Uri.parse("content://" + AUTHORITY + "/" + NAME);
    }

    public static Uri apkUri() {
        return Uri.parse("content://" + AUTHORITY + "/" + APK);
    }

    private File fileFor(Uri uri) throws FileNotFoundException {
        String last = uri.getLastPathSegment();
        if (NAME.equals(last)) return file(getContext());
        if (APK.equals(last)) return AppUpdate.apkFile(getContext());
        throw new FileNotFoundException();
    }

    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(fileFor(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public String getType(Uri uri) {
        return APK.equals(uri.getLastPathSegment()) ? "application/vnd.android.package-archive" : "image/png";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String sel, String[] args, String sort) {
        File f;
        try { f = fileFor(uri); } catch (FileNotFoundException e) { return null; }
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        c.addRow(new Object[]{f.getName(), f.length()});
        return c;
    }

    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
