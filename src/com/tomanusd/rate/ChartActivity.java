package com.tomanusd.rate;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Rate history: Dinar / Toman / Gold tabs on top, Day / Week / Month / Year below the chart. */
public class ChartActivity extends Activity {
    public static final String EXTRA_TAB = "tab";
    private static final String[] KEYS = {Rates.IQD, Rates.TOMAN, Rates.GOLD};
    private static final int[] COLORS = {0xFF4DA3FF, 0xFF34E0A1, 0xFFF5C451};
    private static final long HOUR = 3600L * 1000, DAY = 24 * HOUR;
    private static final long[] SPANS = {DAY, 7 * DAY, 30 * DAY, 365 * DAY};
    private static final int MAX_POINTS = 300;

    private final TextView[] tabs = new TextView[3];
    private final TextView[] ranges = new TextView[4];
    private int tab, range;
    private ChartView chart;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_chart);
        chart = (ChartView) findViewById(R.id.chart);
        tab = Math.max(0, Math.min(2, getIntent().getIntExtra(EXTRA_TAB, 0)));
        range = Prefs.sp(this).getInt("chart_range", 1);

        int[] tabIds = {R.id.tab_0, R.id.tab_1, R.id.tab_2};
        int[] rangeIds = {R.id.range_0, R.id.range_1, R.id.range_2, R.id.range_3};
        for (int i = 0; i < 3; i++) {
            final int which = i;
            tabs[i] = (TextView) findViewById(tabIds[i]);
            tabs[i].setText(L.CHART_TABS[L.lang(this)][i]);
            tabs[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { tab = which; load(); }
            });
        }
        for (int i = 0; i < 4; i++) {
            final int which = i;
            ranges[i] = (TextView) findViewById(rangeIds[i]);
            ranges[i].setText(L.RANGES[L.lang(this)][i]);
            ranges[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    range = which;
                    Prefs.sp(ChartActivity.this).edit().putInt("chart_range", which).apply();
                    load();
                }
            });
        }
        findViewById(R.id.back_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });

        getWindow().getDecorView().setLayoutDirection(L.direction(this));
        ((TextView) findViewById(R.id.c_title)).setText(L.t(this, L.CHART_TITLE));
        Fonts.apply(this, findViewById(R.id.chart_root));
        if (L.lang(this) != L.FA) chart.setTypeface(Fonts.hooj(this));
        load();

        // First time: fill in past rates, then redraw.
        if (!Backfill.done(this)) {
            final Handler ui = new Handler(Looper.getMainLooper());
            new Thread(new Runnable() {
                @Override public void run() {
                    Backfill.run(getApplicationContext());
                    ui.post(new Runnable() {
                        @Override public void run() { if (!isFinishing()) load(); }
                    });
                }
            }).start();
        }
    }

    private void load() {
        for (int i = 0; i < 3; i++) tabs[i].setSelected(i == tab);
        for (int i = 0; i < 4; i++) ranges[i].setSelected(i == range);

        String key = KEYS[tab];
        long to = System.currentTimeMillis(), span = SPANS[range], from = to - span;
        List<History.Point> pts = new ArrayList<History.Point>();
        History.Point start = History.before(this, key, from);
        if (start != null && range != 0) pts.add(new History.Point(from, start.value));
        pts.addAll(History.since(this, key, from));
        pts = thin(pts, from, to);
        // On the Day view, start the line where the data starts.
        if (!pts.isEmpty() && range == 0) from = Math.min(from, pts.get(0).time);

        final long spanF = to - from;
        chart.setData(pts, from, to, COLORS[tab], new ChartView.Formatter() {
            @Override public String value(double v) { return L.num(ChartActivity.this, Num.whole(v)); }
            @Override public String time(long t, boolean detailed) {
                return L.num(ChartActivity.this, ChartView.formatTime(t, spanF, detailed));
            }
        }, L.t(this, L.NO_DATA));

        String[] unit = {L.t(this, L.PER_USD_IQD), L.t(this, L.PER_USD_TOMAN), L.t(this, L.PER_MITHQAL)};
        ((TextView) findViewById(R.id.c_unit)).setText(unit[tab]);
        double now = Rates.get(this, key);
        if (!(now > 0) && !pts.isEmpty()) now = pts.get(pts.size() - 1).value;
        ((TextView) findViewById(R.id.c_value)).setText(now > 0 ? L.num(this, Num.whole(now)) : "—");

        TextView change = (TextView) findViewById(R.id.c_change);
        TextView hiLo = (TextView) findViewById(R.id.c_range);
        if (pts.size() >= 2) {
            double first = pts.get(0).value, last = pts.get(pts.size() - 1).value;
            double diff = last - first, pct = first > 0 ? diff / first * 100 : 0;
            String sign = diff > 0 ? "+" : diff < 0 ? "−" : "";
            change.setText(L.num(this, Rates.arrow(diff > 0 ? 1 : diff < 0 ? -1 : 0) + " " + sign
                    + Num.whole(Math.abs(diff)) + "  (" + sign + String.format(java.util.Locale.US, "%.2f", Math.abs(pct)) + "%)"));
            change.setTextColor(diff > 0 ? Rates.UP_COLOR : diff < 0 ? Rates.DOWN_COLOR : 0xFF9DB4DA);
            double hi = -Double.MAX_VALUE, lo = Double.MAX_VALUE;
            for (History.Point p : pts) { hi = Math.max(hi, p.value); lo = Math.min(lo, p.value); }
            hiLo.setText(L.t(this, L.HIGH) + " " + L.num(this, Num.whole(hi)) + "   ·   "
                    + L.t(this, L.LOW) + " " + L.num(this, Num.whole(lo)));
        } else {
            change.setText("");
            hiLo.setText("");
        }
    }

    /** At most ~300 points: the last value in each time slice. */
    private static List<History.Point> thin(List<History.Point> pts, long from, long to) {
        if (pts.size() <= MAX_POINTS) return pts;
        long slice = Math.max(1, (to - from) / MAX_POINTS);
        List<History.Point> out = new ArrayList<History.Point>();
        long current = Long.MIN_VALUE;
        for (History.Point p : pts) {
            long b = (p.time - from) / slice;
            if (b == current && !out.isEmpty()) out.set(out.size() - 1, p);
            else out.add(p);
            current = b;
        }
        return out;
    }
}
