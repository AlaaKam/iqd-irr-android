package com.tomanusd.rate;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Language, auto update + interval (15/30/60/180 min), notifications, sound, background helpers,
 * app update (download + install), About.
 */
public class SettingsActivity extends Activity {
    public static final String EXTRA_SHOW_UPDATE = "show_update";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private Switch auto, notify, sound;
    private final TextView[] chips = new TextView[4];
    private final TextView[] langs = new TextView[3];
    private boolean binding;
    private boolean checking, downloading, downloaded;
    private String updateError;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_settings);
        auto = (Switch) findViewById(R.id.sw_auto);
        notify = (Switch) findViewById(R.id.sw_notify);
        sound = (Switch) findViewById(R.id.sw_sound);
        int[] chipIds = {R.id.chip_0, R.id.chip_1, R.id.chip_2, R.id.chip_3};
        for (int i = 0; i < 4; i++) {
            final int minutes = Prefs.MINUTES[i];
            chips[i] = (TextView) findViewById(chipIds[i]);
            chips[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Prefs.setMinutes(SettingsActivity.this, minutes);
                    Scheduler.ensure(SettingsActivity.this);
                    bind();
                }
            });
        }
        int[] langIds = {R.id.lang_0, R.id.lang_1, R.id.lang_2};
        for (int i = 0; i < 3; i++) {
            final int lang = i;
            langs[i] = (TextView) findViewById(langIds[i]);
            langs[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (lang == L.lang(SettingsActivity.this)) return;
                    L.setLang(SettingsActivity.this, lang);
                    RateWidget.render(SettingsActivity.this, null);
                    applyLanguage();   // the home screen follows when you go back
                }
            });
        }

        findViewById(R.id.back_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        toggleRow(R.id.row_auto, auto);
        toggleRow(R.id.row_notify, notify);
        toggleRow(R.id.row_sound, sound);
        auto.setOnCheckedChangeListener(listener("auto"));
        notify.setOnCheckedChangeListener(listener("notify"));
        sound.setOnCheckedChangeListener(listener("sound"));
        findViewById(R.id.b_battery).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Power.askUnrestricted(SettingsActivity.this); }
        });
        findViewById(R.id.b_update).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { updateButton(); }
        });
        findViewById(R.id.b_about).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAbout(); }
        });

        applyLanguage();
        // Check for a new version when Settings opens (quietly).
        checkUpdate(false);
        if (getIntent().getBooleanExtra(EXTRA_SHOW_UPDATE, false)) scrollToUpdate();
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        if (intent.getBooleanExtra(EXTRA_SHOW_UPDATE, false)) scrollToUpdate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bind();   // battery / install permission may have changed in Android's settings
    }

    private void scrollToUpdate() {
        final ScrollView sv = (ScrollView) findViewById(R.id.settings_scroll);
        sv.post(new Runnable() {
            @Override public void run() { sv.smoothScrollTo(0, findViewById(R.id.update_card).getTop()); }
        });
    }

    /** All texts, direction and font in the chosen language, in place. */
    private void applyLanguage() {
        getWindow().getDecorView().setLayoutDirection(L.direction(this));
        String[] chipText = L.INTERVAL_CHIPS[L.lang(this)];
        for (int i = 0; i < 4; i++) chips[i].setText(chipText[i]);
        text(R.id.s_title, L.t(this, L.SETTINGS));
        text(R.id.t_lang, L.t(this, L.LANGUAGE));
        text(R.id.t_auto, L.t(this, L.AUTO));
        text(R.id.d_auto, L.t(this, L.AUTO_SUB));
        text(R.id.t_every, L.t(this, L.EVERY));
        text(R.id.t_notify, L.t(this, L.NOTIFY));
        text(R.id.d_notify, L.t(this, L.NOTIFY_SUB));
        text(R.id.t_sound, L.t(this, L.SOUND));
        text(R.id.d_sound, L.t(this, L.SOUND_SUB));
        text(R.id.t_bg, L.t(this, L.BG_TITLE));
        text(R.id.b_battery, L.t(this, L.ALLOW));
        text(R.id.t_update, L.t(this, L.UPDATE_TITLE));
        text(R.id.b_about, "ⓘ  " + L.t(this, L.ABOUT));
        bindVendor();
        Fonts.apply(this, findViewById(R.id.settings_root));
        // Each language name keeps its own look regardless of the chosen language.
        for (int i = 0; i < 3; i++) langs[i].setTypeface(i == L.FA ? null : Fonts.hooj(this));
        bind();
    }

    /** This phone brand's own background settings: steps and one or two buttons. */
    private void bindVendor() {
        final Power.Vendor v = Power.vendor();
        findViewById(R.id.vendor_group).setVisibility(v == null ? View.GONE : View.VISIBLE);
        if (v == null) return;
        text(R.id.t_vendor, v.title(this));
        text(R.id.d_vendor, L.num(this, v.steps(this)));
        int[] ids = {R.id.b_vendor_0, R.id.b_vendor_1};
        for (int i = 0; i < ids.length; i++) {
            TextView b = (TextView) findViewById(ids[i]);
            if (i >= v.actions.length) { b.setVisibility(View.GONE); continue; }
            final Power.Action action = v.actions[i];
            b.setText(action.label(this));
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { action.open(SettingsActivity.this); }
            });
        }
    }

    /** Tapping anywhere on a row flips its switch. */
    private void toggleRow(int rowId, final Switch sw) {
        findViewById(rowId).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (sw.isEnabled()) sw.toggle(); }
        });
    }

    private CompoundButton.OnCheckedChangeListener listener(final String key) {
        return new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                if (binding) return;
                Prefs.set(SettingsActivity.this, key, on);
                if ("auto".equals(key)) Scheduler.ensure(SettingsActivity.this);
                if ("notify".equals(key) && on && Build.VERSION.SDK_INT >= 33
                        && !Notifier.allowed(SettingsActivity.this)) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
                }
                bind();
            }
        };
    }

    /** Shows the saved choices; dims what doesn't apply (interval when auto is off, etc.). */
    private void bind() {
        binding = true;
        boolean a = Prefs.autoUpdate(this), n = Prefs.notify(this), s = Prefs.sound(this);
        auto.setChecked(a);
        notify.setChecked(n);
        sound.setChecked(s);
        binding = false;

        int minutes = Prefs.minutes(this);
        for (int i = 0; i < 4; i++) {
            chips[i].setSelected(Prefs.MINUTES[i] == minutes);
            chips[i].setEnabled(a);
        }
        for (int i = 0; i < 3; i++) langs[i].setSelected(i == L.lang(this));
        dim(R.id.every_group, a);
        // Notifications only come from automatic updates.
        notify.setEnabled(a);
        dim(R.id.row_notify, a);
        sound.setEnabled(a && n);
        dim(R.id.row_sound, a && n);

        boolean free = Power.unrestricted(this);
        text(R.id.d_battery, L.t(this, free ? L.BG_OK : L.BG_LIMITED));
        ((TextView) findViewById(R.id.d_battery)).setTextColor(free ? Rates.UP_COLOR : 0xFFF5C451);
        findViewById(R.id.b_battery).setVisibility(free ? View.GONE : View.VISIBLE);
        dim(R.id.bg_card, a);
        bindUpdate();
    }

    // ---- app update ------------------------------------------------------------

    private void bindUpdate() {
        text(R.id.d_update_current, String.format(L.t(this, L.UPDATE_CURRENT), L.num(this, AppUpdate.currentName(this))));
        TextView status = (TextView) findViewById(R.id.d_update_status);
        TextView notes = (TextView) findViewById(R.id.d_update_notes);
        TextView button = (TextView) findViewById(R.id.b_update);
        AppUpdate.Info info = AppUpdate.cached(this);
        boolean available = AppUpdate.available(this);

        if (checking) {
            status.setText(L.t(this, L.UPDATE_CHECKING));
        } else if (updateError != null) {
            status.setText(updateError);
        } else if (available) {
            status.setText(String.format(L.t(this, L.UPDATE_AVAILABLE), L.num(this, info.name)));
        } else if (info != null) {
            status.setText(L.t(this, L.UPDATE_LATEST));
        } else {
            status.setText("");
        }
        status.setTextColor(updateError != null ? 0xFFF5C451 : Rates.UP_COLOR);
        status.setVisibility(status.getText().length() == 0 && !downloading ? View.GONE : View.VISIBLE);

        String n = available ? info.notes(this) : "";
        notes.setText(n);
        notes.setVisibility(n.isEmpty() ? View.GONE : View.VISIBLE);

        button.setText(L.t(this, available ? L.UPDATE_BUTTON : L.UPDATE_CHECK));
        button.setEnabled(!checking && !downloading);
        button.setAlpha(checking || downloading ? 0.5f : 1f);
        findViewById(R.id.update_progress).setVisibility(downloading ? View.VISIBLE : View.GONE);
    }

    private void updateButton() {
        if (AppUpdate.available(this)) startUpdate();
        else checkUpdate(true);
    }

    private void checkUpdate(final boolean userAsked) {
        if (checking) return;
        checking = true;
        updateError = null;
        if (userAsked) bindUpdate();
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ok;
                try { AppUpdate.check(getApplicationContext()); ok = true; } catch (Exception e) { ok = false; }
                final boolean fine = ok;
                ui.post(new Runnable() {
                    @Override public void run() {
                        checking = false;
                        if (!fine && userAsked) updateError = L.t(SettingsActivity.this, L.UPDATE_CHECK_FAILED);
                        if (!isFinishing()) bindUpdate();
                    }
                });
            }
        }).start();
    }

    private void startUpdate() {
        if (!AppUpdate.canInstall(this)) {
            updateError = L.t(this, L.UPDATE_ALLOW);
            bindUpdate();
            AppUpdate.askInstallPermission(this);
            return;
        }
        if (downloaded && AppUpdate.apkFile(this).exists()) {
            AppUpdate.install(this);
            return;
        }
        final AppUpdate.Info info = AppUpdate.cached(this);
        if (info == null) return;
        downloading = true;
        updateError = null;
        bindUpdate();
        final ProgressBar bar = (ProgressBar) findViewById(R.id.update_progress);
        final TextView status = (TextView) findViewById(R.id.d_update_status);
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ok;
                try {
                    AppUpdate.download(getApplicationContext(), info, new AppUpdate.Progress() {
                        @Override public void percent(final int p) {
                            ui.post(new Runnable() {
                                @Override public void run() {
                                    bar.setProgress(p);
                                    status.setText(String.format(L.t(SettingsActivity.this, L.UPDATE_DOWNLOADING), p));
                                }
                            });
                        }
                    });
                    ok = true;
                } catch (Exception e) {
                    ok = false;
                }
                final boolean fine = ok;
                ui.post(new Runnable() {
                    @Override public void run() {
                        downloading = false;
                        downloaded = fine;
                        if (!fine) updateError = L.t(SettingsActivity.this, L.UPDATE_FAILED);
                        if (isFinishing()) return;
                        bindUpdate();
                        if (fine) AppUpdate.install(SettingsActivity.this);
                    }
                });
            }
        }).start();
    }

    private void showAbout() {
        AlertDialog d = new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle(L.t(this, L.ABOUT))
                .setMessage(L.t(this, L.ABOUT_TEXT))
                .setPositiveButton(L.t(this, L.OK), null)
                .create();
        d.show();
        View decor = d.getWindow().getDecorView();
        decor.setLayoutDirection(L.direction(this));
        Fonts.apply(this, decor);
    }

    private void dim(int id, boolean on) {
        findViewById(id).setAlpha(on ? 1f : 0.4f);
    }

    private void text(int id, String s) {
        ((TextView) findViewById(id)).setText(s);
    }
}
