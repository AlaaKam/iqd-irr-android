package com.tomanusd.rate;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;

/** The "rates updated" notification, with the custom sound. */
public final class Notifier {
    // Android fixes a channel's sound once created, so "with sound" and "silent" are two channels.
    private static final String CHANNEL_SOUND = "rates_sound_v1";
    private static final String CHANNEL_SILENT = "rates_silent_v1";
    private static final int ID = 1;
    private static final int UPDATE_ID = 2;
    private static final String CHANNEL_UPDATES = "updates_v1";
    private static final int FLAG_IMMUTABLE = 0x04000000;

    private Notifier() {}

    public static boolean allowed(Context c) {
        return Build.VERSION.SDK_INT < 33
                || c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressWarnings("deprecation")
    public static void show(Context c) {
        if (!allowed(c) || !Prefs.notify(c)) return;
        boolean withSound = Prefs.sound(c);
        String channelId = withSound ? CHANNEL_SOUND : CHANNEL_SILENT;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Uri sound = Uri.parse("android.resource://" + c.getPackageName() + "/" + R.raw.notify_sound);

        Notification.Builder b = null;
        if (Build.VERSION.SDK_INT >= 26) {
            // Android 8+ APIs, called by reflection because this app is compiled against API 23.
            try {
                Class<?> ch = Class.forName("android.app.NotificationChannel");
                Object channel = ch.getConstructor(String.class, CharSequence.class, int.class)
                        .newInstance(channelId, L.t(c, L.NOTIF_CHANNEL) + (withSound ? "" : " 🔕"), 4 /* IMPORTANCE_HIGH */);
                ch.getMethod("setDescription", String.class).invoke(channel, L.t(c, L.NOTIF_CHANNEL));
                AudioAttributes aa = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                ch.getMethod("setSound", Uri.class, AudioAttributes.class)
                        .invoke(channel, withSound ? sound : null, withSound ? aa : null);
                NotificationManager.class.getMethod("createNotificationChannel", ch).invoke(nm, channel);
                b = Notification.Builder.class.getConstructor(Context.class, String.class)
                        .newInstance(c, channelId);
            } catch (Exception e) {
                return;
            }
        } else {
            b = new Notification.Builder(c).setPriority(Notification.PRIORITY_HIGH);
            if (withSound) b.setSound(sound, AudioManager.STREAM_NOTIFICATION);
        }

        String one = L.t(c, L.ONE_USD);
        String line = one + " " + Rates.show(c, Rates.IQD) + " " + L.t(c, L.IQD)
                + " · " + Rates.show(c, Rates.TOMAN) + " " + L.t(c, L.TOMAN);
        String big = "🇮🇶 " + one + " " + Rates.show(c, Rates.IQD) + " " + L.t(c, L.IQD) + " " + Rates.arrow(Rates.trend(c, Rates.IQD)) + "\n"
                + "🇮🇷 " + one + " " + Rates.show(c, Rates.TOMAN) + " " + L.t(c, L.TOMAN) + " " + Rates.arrow(Rates.trend(c, Rates.TOMAN)) + "\n"
                + "🥇 " + L.t(c, L.GOLD_SHORT) + " = " + Rates.show(c, Rates.GOLD) + " " + L.t(c, L.PER_MITHQAL) + " " + Rates.arrow(Rates.trend(c, Rates.GOLD));
        Intent open = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        b.setSmallIcon(R.drawable.ic_notify)
                .setColor(0xFF34E0A1)
                .setContentTitle(L.t(c, L.NOTIF_TITLE))
                .setContentText(line)
                .setStyle(new Notification.BigTextStyle().bigText(big))
                .setShowWhen(true)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 3, open,
                        PendingIntent.FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE));
        nm.notify(ID, b.build());
    }

    /** "Update available" notification; opens Settings at the update section. Not tied to the rate toggles. */
    @SuppressWarnings("deprecation")
    public static void showUpdate(Context c, AppUpdate.Info info) {
        if (!allowed(c)) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                Class<?> ch = Class.forName("android.app.NotificationChannel");
                Object channel = ch.getConstructor(String.class, CharSequence.class, int.class)
                        .newInstance(CHANNEL_UPDATES, L.t(c, L.UPDATE_CHANNEL), 3 /* IMPORTANCE_DEFAULT */);
                NotificationManager.class.getMethod("createNotificationChannel", ch).invoke(nm, channel);
                b = Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(c, CHANNEL_UPDATES);
            } catch (Exception e) {
                return;
            }
        } else {
            b = new Notification.Builder(c).setDefaults(Notification.DEFAULT_SOUND);
        }
        Intent open = new Intent(c, SettingsActivity.class)
                .putExtra(SettingsActivity.EXTRA_SHOW_UPDATE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        String text = String.format(L.t(c, L.UPDATE_NOTIF_TEXT), L.num(c, info.name));
        String notes = info.notes(c);
        b.setSmallIcon(R.drawable.ic_notify)
                .setColor(0xFF34E0A1)
                .setContentTitle(L.t(c, L.UPDATE_NOTIF_TITLE))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(notes.isEmpty() ? text : text + "\n" + notes))
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 4, open,
                        PendingIntent.FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE));
        nm.notify(UPDATE_ID, b.build());
    }
}
