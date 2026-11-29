package com.tomanusd.rate;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.widget.TextView;

/** Auto update, interval (15/30/60/180 min), notifications, sound, and background permission helpers. */
public class SettingsActivity extends Activity {
    private Switch auto, notify, sound;
    private final TextView[] chips = new TextView[4];
    private boolean binding;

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

        findViewById(R.id.back_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        toggleRow(R.id.row_auto, auto);
        toggleRow(R.id.row_notify, notify);
        toggleRow(R.id.row_sound, sound);

        auto.setOnCheckedChangeListener(listener("auto"));
        notify.setOnCheckedChangeListener(listener("notify"));
        sound.setOnCheckedChangeListener(listener("sound"));

        getWindow().getDecorView().setLayoutDirection(L.direction(this));
        String[] chipText = L.INTERVAL_CHIPS[L.lang(this)];
        for (int i = 0; i < 4; i++) chips[i].setText(chipText[i]);
        text(R.id.s_title, L.t(this, L.SETTINGS));
        text(R.id.t_auto, L.t(this, L.AUTO));
        text(R.id.d_auto, L.t(this, L.AUTO_SUB));
        text(R.id.t_every, L.t(this, L.EVERY));
        text(R.id.t_notify, L.t(this, L.NOTIFY));
        text(R.id.d_notify, L.t(this, L.NOTIFY_SUB));
        text(R.id.t_sound, L.t(this, L.SOUND));
        text(R.id.d_sound, L.t(this, L.SOUND_SUB));
        text(R.id.t_bg, L.t(this, L.BG_TITLE));
        text(R.id.b_battery, L.t(this, L.ALLOW));
        bindVendor();
        findViewById(R.id.b_battery).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Power.askUnrestricted(SettingsActivity.this); }
        });
        Fonts.apply(this, findViewById(R.id.settings_root));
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

    @Override
    protected void onResume() {
        super.onResume();
        bind();   // battery status may have changed in Android's settings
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
    }

    private void dim(int id, boolean on) {
        findViewById(id).setAlpha(on ? 1f : 0.4f);
    }

    private void text(int id, String s) {
        ((TextView) findViewById(id)).setText(s);
    }
}
