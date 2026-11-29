package com.tomanusd.rate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Line chart of one rate over time; drag a finger across it to read the rate at any point. */
public class ChartView extends View {
    public interface Formatter {
        String value(double v);
        String time(long t, boolean detailed);
    }

    private List<History.Point> points;
    private long from, to;
    private int color = 0xFF34E0A1;
    private Formatter fmt;
    private String empty = "";
    private int touchIndex = -1;

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubble = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubbleText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path area = new Path();
    private final float d;

    public ChartView(Context c, AttributeSet a) {
        super(c, a);
        d = getResources().getDisplayMetrics().density;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(2.5f * d);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeCap(Paint.Cap.ROUND);
        grid.setColor(0x332D5BA8);
        grid.setStrokeWidth(1f * d);
        grid.setPathEffect(new DashPathEffect(new float[]{4 * d, 4 * d}, 0));
        label.setColor(0xFF9DB4DA);
        label.setTextSize(11 * d);
        bubble.setColor(0xFF12295A);
        bubbleText.setColor(0xFFFFFFFF);
        bubbleText.setTextSize(13 * d);
        setLayoutDirection(LAYOUT_DIRECTION_LTR); // time always runs left → right
    }

    public void setTypeface(Typeface tf) {
        label.setTypeface(tf);
        bubbleText.setTypeface(tf);
        invalidate();
    }

    public void setData(List<History.Point> pts, long from, long to, int color, Formatter f, String emptyText) {
        this.points = pts;
        this.from = from;
        this.to = to;
        this.color = color;
        this.fmt = f;
        this.empty = emptyText;
        this.touchIndex = -1;
        invalidate();
    }

    // Chart area inside the view: room on the left for value labels, at the bottom for times.
    private float left() { return 8 * d; }
    private float right() { return getWidth() - 56 * d; }
    private float top() { return 16 * d; }
    private float bottom() { return getHeight() - 24 * d; }

    private double min, max;

    private float x(long t) {
        return left() + (right() - left()) * (float) ((t - from) / (double) Math.max(1, to - from));
    }

    private float y(double v) {
        return bottom() - (bottom() - top()) * (float) ((v - min) / (max - min));
    }

    @Override
    protected void onDraw(Canvas c) {
        if (fmt == null) return;
        if (points == null || points.size() < 2) {
            label.setTextAlign(Paint.Align.CENTER);
            c.drawText(empty, getWidth() / 2f, getHeight() / 2f, label);
            return;
        }
        min = Double.MAX_VALUE;
        max = -Double.MAX_VALUE;
        for (History.Point p : points) {
            min = Math.min(min, p.value);
            max = Math.max(max, p.value);
        }
        double pad = (max - min) * 0.12;
        if (pad == 0) pad = Math.max(1, max * 0.002);
        min -= pad;
        max += pad;

        // Grid lines with values on the right.
        label.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i <= 3; i++) {
            double v = min + (max - min) * i / 3.0;
            float yy = y(v);
            c.drawLine(left(), yy, right(), yy, grid);
            c.drawText(fmt.value(v), right() + 6 * d, yy + 4 * d, label);
        }
        // Time labels: start, middle, end.
        label.setTextAlign(Paint.Align.LEFT);
        c.drawText(fmt.time(from, false), left(), getHeight() - 6 * d, label);
        label.setTextAlign(Paint.Align.CENTER);
        c.drawText(fmt.time((from + to) / 2, false), (left() + right()) / 2, getHeight() - 6 * d, label);
        label.setTextAlign(Paint.Align.RIGHT);
        c.drawText(fmt.time(to, false), right(), getHeight() - 6 * d, label);

        // Line and the soft fill under it.
        path.reset();
        area.reset();
        for (int i = 0; i < points.size(); i++) {
            History.Point p = points.get(i);
            float xx = x(p.time), yy = y(p.value);
            if (i == 0) { path.moveTo(xx, yy); area.moveTo(xx, bottom()); area.lineTo(xx, yy); }
            else { path.lineTo(xx, yy); area.lineTo(xx, yy); }
        }
        area.lineTo(x(points.get(points.size() - 1).time), bottom());
        area.close();
        fill.setShader(new LinearGradient(0, top(), 0, bottom(),
                (color & 0x00FFFFFF) | 0x55000000, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(area, fill);
        line.setColor(color);
        c.drawPath(path, line);

        // Last point, or the touched point with its value bubble.
        int idx = touchIndex >= 0 ? touchIndex : points.size() - 1;
        History.Point p = points.get(idx);
        float px = x(p.time), py = y(p.value);
        if (touchIndex >= 0) {
            Paint v = new Paint(grid);
            v.setColor(0x669DB4DA);
            c.drawLine(px, top(), px, bottom(), v);
        }
        dot.setColor(color);
        c.drawCircle(px, py, 5 * d, dot);
        dot.setColor(0xFF061430);
        c.drawCircle(px, py, 2.2f * d, dot);
        if (touchIndex >= 0) {
            String s = fmt.value(p.value) + "  ·  " + fmt.time(p.time, true);
            float w = bubbleText.measureText(s) + 20 * d, h = 30 * d;
            float bx = Math.max(left(), Math.min(px - w / 2, right() - w));
            float by = Math.max(0, py - h - 12 * d);
            if (by < top() && py + h + 12 * d < bottom()) by = py + 12 * d;
            c.drawRoundRect(new RectF(bx, by, bx + w, by + h), 10 * d, 10 * d, bubble);
            bubbleText.setTextAlign(Paint.Align.CENTER);
            c.drawText(s, bx + w / 2, by + h / 2 + 4.5f * d, bubbleText);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (points == null || points.size() < 2) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                getParent().requestDisallowInterceptTouchEvent(true);
                float best = Float.MAX_VALUE;
                for (int i = 0; i < points.size(); i++) {
                    float dx = Math.abs(x(points.get(i).time) - e.getX());
                    if (dx < best) { best = dx; touchIndex = i; }
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                touchIndex = -1;
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }

    /** Default time format per range length. */
    public static String formatTime(long t, long span, boolean detailed) {
        String p;
        if (span <= 26L * 3600 * 1000) p = "HH:mm";
        else if (span <= 40L * 24 * 3600 * 1000) p = detailed ? "d/M HH:mm" : "d/M";
        else p = detailed ? "d/M/yyyy" : "M/yyyy";
        return new SimpleDateFormat(p, Locale.US).format(new Date(t));
    }
}
