package com.tomanusd.rate;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Home-screen widget: toman, dinar and gold 21 rates, update time, and a refresh button. */
public class RateWidget extends AppWidgetProvider {
    static final String ACTION_REFRESH = "com.tomanusd.rate.REFRESH";
    private static final int FLAG_IMMUTABLE = 0x04000000;

    @Override
    public void onEnabled(Context ctx) {
        Scheduler.ensure(ctx);
    }

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        Scheduler.ensure(ctx);
        render(ctx, null);
        if (System.currentTimeMillis() - Rates.time(ctx) > 60 * 60 * 1000L) fetchAsync(ctx);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (ACTION_REFRESH.equals(intent.getAction())) {
            render(ctx, L.t(ctx, L.UPDATING));
            fetchAsync(ctx);
            return;
        }
        super.onReceive(ctx, intent);
    }

    private void fetchAsync(final Context ctx) {
        final PendingResult pending = goAsync();
        final Context app = ctx.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                Updater.Result r = Updater.run(app);
                render(app, r.any() ? null : L.t(app, L.W_FAILED));
                pending.finish();
            }
        }).start();
    }

    private static void arrow(Context ctx, RemoteViews v, int id, String key) {
        int t = Rates.trend(ctx, key);
        v.setTextViewText(id, t == 0 ? "" : " " + Rates.arrow(t));
        v.setTextColor(id, t > 0 ? Rates.UP_COLOR : Rates.DOWN_COLOR);
    }

    static void render(Context ctx, String note) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, RateWidget.class));
        if (ids == null || ids.length == 0) return;

        RemoteViews v = new RemoteViews(ctx.getPackageName(),
                L.rtl(ctx) ? R.layout.widget_rate_rtl : R.layout.widget_rate);
        String one = L.t(ctx, L.ONE_USD);
        v.setTextViewText(R.id.w_l_toman, "🇮🇷 " + one);
        v.setTextViewText(R.id.w_l_iqd, "🇮🇶 " + one);
        v.setTextViewText(R.id.w_l_gold, "🥇 " + L.t(ctx, L.GOLD_SHORT));
        v.setTextViewText(R.id.w_u_toman, "  " + L.t(ctx, L.TOMAN));
        v.setTextViewText(R.id.w_u_iqd, "  " + L.t(ctx, L.IQD));
        v.setTextViewText(R.id.w_u_gold, "  " + L.t(ctx, L.IQD));
        v.setTextViewText(R.id.w_toman, Rates.show(ctx, Rates.TOMAN));
        v.setTextViewText(R.id.w_iqd, Rates.show(ctx, Rates.IQD));
        v.setTextViewText(R.id.w_gold, Rates.show(ctx, Rates.GOLD));
        arrow(ctx, v, R.id.w_a_iqd, Rates.IQD);
        arrow(ctx, v, R.id.w_a_toman, Rates.TOMAN);
        arrow(ctx, v, R.id.w_a_gold, Rates.GOLD);
        String up = Rates.updatedLine(ctx);
        v.setTextViewText(R.id.w_time, note != null ? note : (up != null ? up : L.t(ctx, L.W_TAP)));

        Intent refresh = new Intent(ctx, RateWidget.class).setAction(ACTION_REFRESH);
        v.setOnClickPendingIntent(R.id.w_refresh, PendingIntent.getBroadcast(
                ctx, 1, refresh, PendingIntent.FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE));
        Intent open = new Intent(ctx, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(
                ctx, 2, open, PendingIntent.FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE));

        mgr.updateAppWidget(ids, v);
    }
}
