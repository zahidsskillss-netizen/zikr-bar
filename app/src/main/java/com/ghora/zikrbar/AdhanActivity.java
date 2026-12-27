package com.ghora.zikrbar;

import android.app.Activity;
import android.app.AlarmManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Calendar;

import static com.ghora.zikrbar.Kit.*;
import static com.ghora.zikrbar.TasbihActivity.*;

/** Automatic adhan: a switch for each of the five prayers, short or full adhan, and one of three voices. */
public class AdhanActivity extends Activity {

    private Kit k;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        L.init(this);
        k = new Kit(this);
        Theme.darkWindow(this);
        setVolumeControlStream(AudioManager.STREAM_ALARM); // the adhan plays at the alarm volume
        scroll = new ScrollView(this);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        AdhanService.changed = this::build;
        PrayerAlarm.schedule(this); // the exact-alarm permission may have just been given
        build();
    }

    @Override
    protected void onPause() {
        super.onPause();
        AdhanService.changed = null;
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (AdhanService.testPrayer >= 0) stopTest(this);
    }

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(0, 0, 0, k.dp(28));
        scroll.removeAllViews();
        scroll.addView(root);

        LinearLayout h = k.row();
        h.setBackgroundColor(D_HEAD);
        h.setPadding(k.dp(8), k.dp(10), k.dp(8), k.dp(10));
        TextView back = k.title(L.rtl() ? "→" : "←", 22, D_TEXT);
        back.setGravity(Gravity.CENTER);
        back.setOnClickListener(v -> finish());
        h.addView(back, new LinearLayout.LayoutParams(k.dp(44), k.dp(44)));
        TextView t = k.title(L.t("ad_title"), 21, D_TEXT);
        t.setPadding(k.dp(14), 0, k.dp(14), 0);
        h.addView(t, k.weight());
        root.addView(h);

        if (!exactOk()) root.addView(warning(L.t("ad_exact"), v -> askExact()));
        if (!notifOk()) root.addView(warning(L.t("ad_notif"), v -> askNotif()));

        // all five at once
        boolean all = true;
        for (int p : PrayTimes.FIVE) all &= PrayTimes.isAdhan(PrayTimes.alertMode(this, p));
        LinearLayout master = card(root);
        LinearLayout mr = k.row();
        mr.addView(k.title(L.t("ad_all"), 17, D_GOLD), k.weight());
        mr.addView(toggle(all, on -> {
            for (int p : PrayTimes.FIVE) PrayTimes.setAdhan(this, p, on);
            changed(on);
        }));
        master.addView(mr);

        int[] m = PrayTimes.minutes(this, Calendar.getInstance());
        for (int p : PrayTimes.FIVE) {
            int mode = PrayTimes.alertMode(this, p);
            boolean on = PrayTimes.isAdhan(mode);
            LinearLayout c = card(root);
            LinearLayout r = k.row();
            r.addView(k.title(L.t(PrayTimes.KEYS[p]), 19, D_TEXT));
            TextView time = k.strong(PrayTimes.clock(m[p], true), 14, D_MUTED);
            time.setPadding(k.dp(12), 0, k.dp(12), 0);
            r.addView(time, k.weight());
            r.addView(toggle(on, x -> {
                PrayTimes.setAdhan(this, p, x);
                changed(x);
            }));
            c.addView(r);
            if (!on) continue;

            LinearLayout len = k.row();
            len.addView(chip(this, k, L.t("ad_short"), mode == PrayTimes.A_SHORT, v -> setMode(p, PrayTimes.A_SHORT)), chipSize(k));
            len.addView(chip(this, k, L.t("ad_full"), mode == PrayTimes.A_FULL, v -> setMode(p, PrayTimes.A_FULL)), chipSize(k));
            c.addView(len, k.topMargin(12));
            c.addView(voices(this, k, p, () -> {
                if (AdhanService.testPrayer >= 0) startTest(this, p, PrayTimes.alertMode(this, p));
                build();
            }), k.topMargin(8));

            boolean playing = AdhanService.testPrayer == p;
            TextView listen = k.strong(playing ? "■  " + L.t("pa_stop") : "▶  " + L.t("ad_listen"), 14.5f, D_ACCENT);
            listen.setGravity(Gravity.CENTER);
            listen.setPadding(0, k.dp(10), 0, k.dp(8));
            listen.setOnClickListener(v -> {
                if (AdhanService.testPrayer == p) stopTest(this);
                else startTest(this, p, mode);
            });
            c.addView(listen, k.topMargin(4));
        }

        TextView note = k.text(L.t("ad_hint"), 12.5f, D_MUTED);
        note.setGravity(Gravity.CENTER);
        note.setPadding(k.dp(22), k.dp(16), k.dp(22), 0);
        root.addView(note);
        LinearLayout.LayoutParams fp = k.matchWrap();
        fp.setMargins(k.dp(40), k.dp(14), k.dp(40), 0);
        root.addView(k.button(L.t("fix_delay"), true, v -> startActivity(new Intent(this, HealthActivity.class))), fp);
    }

    private void setMode(int p, int mode) {
        PrayTimes.setAlertMode(this, p, mode);
        if (AdhanService.testPrayer >= 0) startTest(this, p, mode);
        changed(false);
    }

    /** After any change: set the alarm again; when an adhan was switched on, ask for a missing permission. */
    private void changed(boolean switchedOn) {
        PrayerAlarm.schedule(this);
        if (switchedOn && !notifOk()) askNotif();
        scroll.post(this::build);
    }

    // ---------------------------------------------------------------- permissions
    private boolean exactOk() {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = getSystemService(AlarmManager.class);
        return am == null || am.canScheduleExactAlarms();
    }

    private boolean notifOk() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
    }

    private void askExact() {
        if (Build.VERSION.SDK_INT < 31) return;
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
        } catch (RuntimeException e) {
            appSettings();
        }
    }

    private boolean asked;

    private void askNotif() {
        if (Build.VERSION.SDK_INT < 33) return;
        // Android shows the question only a couple of times; after that only the settings page helps
        if (asked && !shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS")) {
            appSettings();
            return;
        }
        asked = true;
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 9);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        build();
    }

    private void appSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } catch (RuntimeException ignored) {
        }
    }

    // ---------------------------------------------------------------- blocks
    private LinearLayout card(LinearLayout root) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(k.glass(22));
        c.setPadding(k.dp(18), k.dp(12), k.dp(14), k.dp(12));
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(k.dp(14), k.dp(12), k.dp(14), 0);
        root.addView(c, lp);
        return c;
    }

    private View warning(String s, View.OnClickListener fix) {
        LinearLayout r = k.row();
        r.setBackground(k.rounded(0x33D64545, 18, 0xFFD64545));
        r.setPadding(k.dp(16), k.dp(10), k.dp(12), k.dp(10));
        r.addView(k.text(s, 13.5f, D_TEXT), k.weight());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.setMarginStart(k.dp(10));
        r.addView(k.button(L.t("hl_fix"), true, fix), bp);
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(k.dp(14), k.dp(12), k.dp(14), 0);
        r.setLayoutParams(lp);
        return r;
    }

    private interface OnToggle {
        void on(boolean on);
    }

    private Switch toggle(boolean on, OnToggle l) {
        Switch sw = new Switch(this);
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{D_GOLD, 0xFFF1F1F1}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{(D_GOLD & 0xFFFFFF) | 0x80000000, Theme.ov(0x40)}));
        sw.setChecked(on);
        sw.setMinHeight(k.dp(44));
        sw.setOnCheckedChangeListener((b, x) -> l.on(x));
        return sw;
    }

    private static LinearLayout.LayoutParams chipSize(Kit k) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(k.dp(3), 0, k.dp(3), 0);
        return lp;
    }

    private static TextView chip(Activity a, Kit k, String s, boolean sel, View.OnClickListener l) {
        TextView c = k.strong(s, 14, sel ? WHITE : D_TEXT);
        c.setGravity(Gravity.CENTER);
        c.setPadding(k.dp(6), k.dp(9), k.dp(6), k.dp(10));
        Drawable shape = sel ? k.greenGradient(14) : k.rounded(Theme.ov(0x12), 14, Theme.ov(0x33));
        c.setBackground(new RippleDrawable(ColorStateList.valueOf(Theme.ov(0x30)), shape, null));
        c.setSelected(sel);
        c.setOnClickListener(l);
        return c;
    }

    /** The three voices as chips; also used on the alert page of a single prayer. */
    static LinearLayout voices(Activity a, Kit k, int prayer, Runnable after) {
        LinearLayout r = k.row();
        for (int i = 0; i < PrayTimes.VOICES; i++) {
            final int voice = i;
            r.addView(chip(a, k, L.f("ad_voice", L.num(i + 1)), PrayTimes.voice(a, prayer) == i, v -> {
                PrayTimes.setVoice(a, prayer, voice);
                after.run();
            }), chipSize(k));
        }
        return r;
    }

    static void startTest(Activity a, int prayer, int mode) {
        Intent s = new Intent(a, AdhanService.class).putExtra("p", prayer).putExtra("mode", mode).putExtra("test", true);
        if (Build.VERSION.SDK_INT >= 26) a.startForegroundService(s);
        else a.startService(s);
    }

    static void stopTest(Activity a) {
        try {
            a.startService(new Intent(a, AdhanService.class).setAction(AdhanService.ACTION_STOP));
        } catch (RuntimeException ignored) {
        }
    }
}
