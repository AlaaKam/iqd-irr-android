package com.tomanusd.rate;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.io.FileOutputStream;

public class MainActivity extends Activity {
    private static final long AUTO_REFRESH_AFTER = 5 * 60 * 1000L;
    private static final int USD = 0, TOMAN = 1, IQD = 2;
    private static final String DIGITS = "0123456789.,۰۱۲۳۴۵۶۷۸۹٠١٢٣٤٥٦٧٨٩٫٬";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView tomanRate, iqdRate, goldRate, rateTime;
    private View refreshIcon;
    private final EditText[] fields = new EditText[3];
    private ObjectAnimator spin;
    private boolean updating, loading;
    private int lastEdited = USD;
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        tomanRate = (TextView) findViewById(R.id.rate_toman);
        iqdRate = (TextView) findViewById(R.id.rate_iqd);
        goldRate = (TextView) findViewById(R.id.rate_gold);
        rateTime = (TextView) findViewById(R.id.rate_time);
        refreshIcon = findViewById(R.id.refresh_icon);
        fields[USD] = (EditText) findViewById(R.id.usd_input);
        fields[TOMAN] = (EditText) findViewById(R.id.toman_input);
        fields[IQD] = (EditText) findViewById(R.id.iqd_input);
        for (int i = 0; i < 3; i++) setupField(i);

        findViewById(R.id.refresh_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refresh(true); }
        });
        findViewById(R.id.share_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { shareText(); }
        });
        findViewById(R.id.screenshot_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { shareScreenshot(); }
        });
        findViewById(R.id.settings_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        findViewById(R.id.row_iqd).setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                askManualRate(Rates.IQD, L.MANUAL_IQD_TITLE, 500, 20000, "1,665");
                return true;
            }
        });
        findViewById(R.id.row_toman).setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                askManualRate(Rates.TOMAN, L.MANUAL_TITLE, RateFetcher.MIN_RATE, RateFetcher.MAX_RATE, "267,400");
                return true;
            }
        });
        paintCredit();
        matchCardHeights();
        final Context appCtx = getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() { AppUpdate.checkInBackground(appCtx); }
        }).start();
        findViewById(R.id.chart_button).setOnClickListener(chartOpener(0));
        findViewById(R.id.row_iqd).setOnClickListener(chartOpener(0));
        findViewById(R.id.row_toman).setOnClickListener(chartOpener(1));
        findViewById(R.id.row_gold).setOnClickListener(chartOpener(2));

        Scheduler.ensure(this);
        if (Build.VERSION.SDK_INT >= 33 && !Notifier.allowed(this)) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        applyLanguage();
        maybeAskBackground();
        if (!Backfill.done(this)) {
            final Context app = getApplicationContext();
            new Thread(new Runnable() {
                @Override public void run() { Backfill.run(app); }
            }).start();
        }
    }

    private View.OnClickListener chartOpener(final int tab) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ChartActivity.class)
                        .putExtra(ChartActivity.EXTRA_TAB, tab));
            }
        };
    }

    /** Once: explain that background updates need the battery limit removed, plus this brand's own steps. */
    private void maybeAskBackground() {
        if (!Prefs.autoUpdate(this) || Prefs.flag(this, "bg_prompted")) return;
        final Power.Vendor v = Power.vendor();
        if (Power.unrestricted(this) && v == null) return;
        Prefs.setFlag(this, "bg_prompted");
        String msg = L.t(this, L.BG_PROMPT_TEXT);
        if (v != null) msg += "\n\n" + v.title(this) + "\n" + L.num(this, v.steps(this));
        AlertDialog.Builder b = new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle(L.t(this, L.BG_PROMPT_TITLE))
                .setMessage(msg)
                .setNegativeButton(L.t(this, L.LATER), null);
        if (!Power.unrestricted(this)) {
            b.setPositiveButton(L.t(this, L.ALLOW), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { Power.askUnrestricted(MainActivity.this); }
            });
        }
        if (v != null) {
            // The brand screens are all in Settings → Background updates.
            b.setNeutralButton(L.t(this, L.SETTINGS), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            });
        }
        show(b.create());
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyLanguage();   // the language may have been changed in Settings
        if (System.currentTimeMillis() - Rates.time(this) > AUTO_REFRESH_AFTER) refresh(false);
    }

    @Override
    protected void onDestroy() {
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }

    // ---- language --------------------------------------------------------------

    /** Puts every text, the direction (RTL/LTR) and the digits in the chosen language, in place. */
    private void applyLanguage() {
        getWindow().getDecorView().setLayoutDirection(L.direction(this));
        String one = L.t(this, L.ONE_USD);
        text(R.id.title, L.t(this, L.TITLE));
        text(R.id.l_toman, "🇮🇷  " + one);
        text(R.id.l_iqd, "🇮🇶  " + one);
        text(R.id.l_gold, "🥇  " + L.t(this, L.GOLD21));
        text(R.id.u_toman, L.t(this, L.TOMAN));
        text(R.id.u_iqd, L.t(this, L.IQD));
        text(R.id.u_gold, L.t(this, L.IQD));
        text(R.id.f_usd, "🇺🇸  " + L.t(this, L.USD_LABEL));
        text(R.id.f_toman, "🇮🇷  " + L.t(this, L.TOMAN_LABEL));
        text(R.id.f_iqd, "🇮🇶  " + L.t(this, L.IQD_LABEL));
        text(R.id.fu_iqd, L.t(this, L.IQD_UNIT));
        text(R.id.fu_toman, L.t(this, L.TOMAN_UNIT));
        text(R.id.chart_button, L.t(this, L.VIEW_CHART));
        updating = true;
        for (int i = 0; i < 3; i++) {
            fields[i].setHint(L.num(this, "0"));
            String s = fields[i].getText().toString();
            if (!s.isEmpty()) fields[i].setText(L.num(this, Num.groupTyping(s, i == USD ? 2 : 0)));
        }
        updating = false;
        Fonts.apply(this, findViewById(R.id.content));
        showRates();
    }

    /** The converter card is kept the same height as the rates card above it. */
    private void matchCardHeights() {
        final View rates = findViewById(R.id.rate_card), conv = findViewById(R.id.converter_card);
        rates.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (conv.getMinimumHeight() != v.getHeight()) {
                    conv.setMinimumHeight(v.getHeight());
                    conv.requestLayout();
                }
            }
        });
    }

    /** Fixed box: what 1,000 Iraqi dinars are worth in toman, with the toman amount in Arabic words. */
    private void showThousand() {
        double ir = Rates.get(this, Rates.IQD), tr = Rates.get(this, Rates.TOMAN);
        TextView line = (TextView) findViewById(R.id.k_line), words = (TextView) findViewById(R.id.k_words);
        if (ir > 0 && tr > 0) {
            double toman = 1000 / ir * tr;
            line.setText(L.t(this, L.PER_1000_IQD) + " " + L.num(this, Num.whole(toman)) + " " + L.t(this, L.TOMAN));
            words.setText(Words.toman(toman));
            words.setVisibility(View.VISIBLE);
        } else {
            line.setText(L.t(this, L.PER_1000_IQD) + " — " + L.t(this, L.TOMAN));
            words.setVisibility(View.GONE);
        }
    }

    /** "Designed and programmed by AK" in a green → cyan → gold gradient. */
    private void paintCredit() {
        final TextView credit = (TextView) findViewById(R.id.credit);
        credit.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                float w = credit.getPaint().measureText(credit.getText().toString());
                float start = (credit.getWidth() - w) / 2f;
                credit.getPaint().setShader(new LinearGradient(start, 0, start + w, 0,
                        new int[]{0xFF34E0A1, 0xFF22D3EE, 0xFFF5C451}, null, Shader.TileMode.CLAMP));
                credit.invalidate();
            }
        });
    }

    private void text(int id, String s) {
        ((TextView) findViewById(id)).setText(s);
    }

    private void show(AlertDialog d) {
        d.show();
        View decor = d.getWindow().getDecorView();
        decor.setLayoutDirection(L.direction(this));
        Fonts.apply(this, decor);
    }

    // ---- converter -------------------------------------------------------------

    private void setupField(final int which) {
        final EditText field = fields[which];
        final int decimals = which == USD ? 2 : 0;
        field.setKeyListener(DigitsKeyListener.getInstance(DIGITS));
        field.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) {
                if (updating) return;
                updating = true;
                String grouped = L.num(MainActivity.this, Num.groupTyping(e.toString(), decimals));
                if (!grouped.equals(e.toString())) {
                    e.replace(0, e.length(), grouped);
                    field.setSelection(field.length());
                }
                updating = false;
                lastEdited = which;
                convert();
            }
        });
    }

    /** Fills the other two boxes from the one typed in last, going through the dollar. */
    private void convert() {
        double toman = Rates.get(this, Rates.TOMAN), iqd = Rates.get(this, Rates.IQD);
        double v = Num.parse(fields[lastEdited].getText().toString());
        double usd = Double.NaN;
        if (!Double.isNaN(v)) {
            if (lastEdited == USD) usd = v;
            else if (lastEdited == TOMAN && toman > 0) usd = v / toman;
            else if (lastEdited == IQD && iqd > 0) usd = v / iqd;
        }
        boolean none = Double.isNaN(usd);
        updating = true;
        if (lastEdited != USD) fields[USD].setText(none ? "" : L.num(this, Num.money(usd)));
        if (lastEdited != TOMAN) fields[TOMAN].setText(none || !(toman > 0) ? "" : L.num(this, Num.whole(usd * toman)));
        if (lastEdited != IQD) fields[IQD].setText(none || !(iqd > 0) ? "" : L.num(this, Num.whole(usd * iqd)));
        updating = false;
    }

    // ---- rates -----------------------------------------------------------------

    private void showRates() {
        tomanRate.setText(Rates.show(this, Rates.TOMAN));
        iqdRate.setText(Rates.show(this, Rates.IQD));
        goldRate.setText(Rates.show(this, Rates.GOLD));
        showThousand();
        arrow(R.id.a_iqd, Rates.IQD);
        arrow(R.id.a_toman, Rates.TOMAN);
        arrow(R.id.a_gold, Rates.GOLD);
        if (loading) {
            rateTime.setText(L.t(this, L.UPDATING));
        } else {
            String up = Rates.updatedLine(this);
            rateTime.setText(up != null ? up : L.t(this, L.TAP_REFRESH));
        }
    }

    private void arrow(int id, String key) {
        int t = Rates.trend(this, key);
        TextView a = (TextView) findViewById(id);
        a.setText(Rates.arrow(t));
        a.setTextColor(t > 0 ? Rates.UP_COLOR : Rates.DOWN_COLOR);
    }

    private void refresh(final boolean userAsked) {
        if (loading) return;
        loading = true;
        showRates();
        startSpin();
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                final Updater.Result r = Updater.run(app);
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (r.toman) done(r, userAsked);
                        else tomanWithBrowser(r, userAsked);
                    }
                });
            }
        }).start();
    }

    /** Backup for the toman rate: load arzdigital in an invisible browser and read the page text. */
    private void tomanWithBrowser(final Updater.Result r, final boolean userAsked) {
        if (web == null) {
            web = new WebView(this);
            web.getSettings().setJavaScriptEnabled(true);
            web.getSettings().setDomStorageEnabled(true);
        }
        final boolean[] finished = {false};
        final Runnable readText = new Runnable() {
            @Override public void run() {
                if (finished[0] || web == null) return;
                web.evaluateJavascript("(function(){return document.body?document.body.innerText:''})()",
                        new ValueCallback<String>() {
                            @Override public void onReceiveValue(String json) {
                                if (finished[0]) return;
                                double v = 0;
                                try {
                                    v = RateFetcher.parse(new JSONArray("[" + json + "]").getString(0));
                                } catch (Exception ignored) {
                                }
                                if (v > 0) {
                                    finished[0] = true;
                                    Rates.put(MainActivity.this, Rates.TOMAN, v);
                                    History.add(MainActivity.this, Rates.TOMAN, System.currentTimeMillis(), v);
                                    Rates.touch(MainActivity.this);
                                    r.toman = true;
                                    done(r, userAsked);
                                }
                            }
                        });
            }
        };
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                ui.postDelayed(readText, 1500);
                ui.postDelayed(readText, 4000);
            }
        });
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                if (finished[0]) return;
                finished[0] = true;
                done(r, userAsked);
            }
        }, 25000);
        web.loadUrl(RateFetcher.PAGE_URL);
    }

    private void done(Updater.Result r, boolean userAsked) {
        loading = false;
        stopSpin();
        if (web != null) web.stopLoading();
        RateWidget.render(this, null);
        showRates();
        convert();
        if (!userAsked) return;
        if (r.toman && r.iqd && r.gold) toast(L.t(this, L.RATES_UPDATED));
        else if (!r.any()) toast(L.t(this, L.NO_CONNECTION));
        else {
            StringBuilder m = new StringBuilder(L.t(this, L.COULDNT));
            if (!r.toman) m.append(' ').append(L.t(this, L.TOMAN));
            if (!r.iqd) m.append(' ').append(L.t(this, L.IQD));
            if (!r.gold) m.append(' ').append(L.t(this, L.GOLD_WORD));
            toast(m.toString());
        }
    }

    // ---- sharing ---------------------------------------------------------------

    /** Option A: the rates as text, for Telegram, WhatsApp, SMS… */
    private void shareText() {
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, Rates.shareText(this));
        startActivity(Intent.createChooser(send, L.t(this, L.SHARE_RATES)));
    }

    /** Option B: a picture of the rates and the converter with the amount typed in. */
    private void shareScreenshot() {
        boolean hasAmount = false;
        for (EditText f : fields) if (!Double.isNaN(Num.parse(f.getText().toString()))) hasAmount = true;
        if (!hasAmount) {
            toast(L.t(this, L.ENTER_AMOUNT));
            fields[USD].requestFocus();
            return;
        }
        View focus = getCurrentFocus();
        if (focus != null) {
            ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
        final int[] hide = {R.id.settings_button, R.id.share_button,
                R.id.refresh_button, R.id.screenshot_button, R.id.chart_button};
        for (int id : hide) findViewById(id).setVisibility(View.INVISIBLE);
        // Let the hidden buttons and the cleared focus redraw first.
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                try {
                    View content = findViewById(R.id.content);
                    Bitmap bmp = Bitmap.createBitmap(content.getWidth(), content.getHeight(),
                            Bitmap.Config.ARGB_8888);
                    Canvas canvas = new Canvas(bmp);
                    Drawable bg = getResources().getDrawable(R.drawable.bg_screen);
                    bg.setBounds(0, 0, bmp.getWidth(), bmp.getHeight());
                    bg.draw(canvas);
                    content.draw(canvas);
                    FileOutputStream out = new FileOutputStream(ShareProvider.file(MainActivity.this));
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                    out.close();
                    bmp.recycle();

                    Intent send = new Intent(Intent.ACTION_SEND)
                            .setType("image/png")
                            .putExtra(Intent.EXTRA_STREAM, ShareProvider.uri())
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    send.setClipData(ClipData.newRawUri("", ShareProvider.uri()));
                    startActivity(Intent.createChooser(send, L.t(MainActivity.this, L.SHARE_RATES)));
                } catch (Exception e) {
                    toast(L.t(MainActivity.this, L.SCREENSHOT_FAILED));
                } finally {
                    for (int id : hide) findViewById(id).setVisibility(View.VISIBLE);
                }
            }
        }, 150);
    }

    // ---- info / manual rate ---------------------------------------------------

    /** Long-press on the dinar or toman rate: type the rate by hand. */
    private void askManualRate(final String key, String[] title, final double min, final double max, String hint) {
        final EditText in = new EditText(this);
        in.setKeyListener(DigitsKeyListener.getInstance(DIGITS));
        in.setRawInputType(InputType.TYPE_CLASS_NUMBER);
        in.setGravity(Gravity.CENTER);
        in.setHint(L.num(this, hint));
        double cur = Rates.get(this, key);
        if (cur > 0) in.setText(L.num(this, Num.whole(cur)));
        show(new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle(L.t(this, title))
                .setView(in)
                .setNegativeButton(L.t(this, L.CANCEL), null)
                .setPositiveButton(L.t(this, L.SAVE), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        double v = Num.parse(in.getText().toString());
                        if (v >= min && v <= max) {
                            Rates.put(MainActivity.this, key, Math.round(v));
                            History.add(MainActivity.this, key, System.currentTimeMillis(), Math.round(v));
                            Rates.touch(MainActivity.this);
                            RateWidget.render(MainActivity.this, null);
                            showRates();
                            convert();
                        } else {
                            toast(L.t(MainActivity.this, L.BAD_RATE));
                        }
                    }
                })
                .create());
    }

    private void startSpin() {
        if (spin == null) {
            spin = ObjectAnimator.ofFloat(refreshIcon, "rotation", 0f, 360f);
            spin.setDuration(800);
            spin.setRepeatCount(ValueAnimator.INFINITE);
            spin.setInterpolator(new LinearInterpolator());
        }
        spin.start();
    }

    private void stopSpin() {
        if (spin != null) spin.cancel();
        refreshIcon.setRotation(0f);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
