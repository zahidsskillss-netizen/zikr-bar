package com.ghora.zikrbar;

import static com.ghora.zikrbar.Kit.*;

import android.app.Activity;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** "Keep it working": what the phone must allow so popups and the unlock dhikr keep coming, with one-tap fixes. */
public class HealthActivity extends Activity {

    private Kit k;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        L.init(this);
        k = new Kit(this);
        Theme.window(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(0, k.dp(8), 0, k.dp(32));
        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(AdManager.withBanner(this, sv));
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private boolean batteryOk() {
        if (Build.VERSION.SDK_INT < 23) return true;
        PowerManager pm = getSystemService(PowerManager.class);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private boolean alarmsOk() {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = getSystemService(AlarmManager.class);
        return am != null && am.canScheduleExactAlarms();
    }

    private boolean notifOk() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission("android.permission.POST_NOTIFICATIONS") == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    private void build() {
        root.removeAllViews();
        long killAt = Prefs.sp(this).getLong("dgKillAt", 0);
        if (killAt > 0 && System.currentTimeMillis() - killAt < 86_400_000L) {
            long back = Prefs.sp(this).getLong("dgKillBack", killAt);
            LinearLayout w = k.card("!", L.t("hl_kill_t"), L.f("hl_kill_s",
                    new SimpleDateFormat("HH:mm", Locale.US).format(new Date(killAt)),
                    L.num((int) Math.max(1, (back - killAt) / 60_000L))));
            TextView ws = k.text(L.t("hl_kill_steps"), 14, INK);
            ws.setLineSpacing(0, 1.35f);
            w.addView(ws, k.topMargin(6));
            w.addView(k.button(L.t("hl_autostart"), true, v -> openAutoStart()), k.topMargin(12));
            w.addView(k.button(L.t("hl_kill_ok"), false, v -> {
                Prefs.sp(this).edit().remove("dgKillAt").remove("dgKillBack").apply();
                build();
            }), k.topMargin(8));
            root.addView(w);
        }
        LinearLayout c = k.card("⚙", L.t("hl_t"), L.t("hl_s"));
        row(c, Settings.canDrawOverlays(this), L.t("hl_overlay"), () ->
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        row(c, batteryOk(), L.t("hl_battery"), this::askBattery);
        row(c, alarmsOk(), L.t("hl_alarm"), () -> {
            if (Build.VERSION.SDK_INT >= 31) {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
            }
        });
        row(c, notifOk(), L.t("hl_notif"), this::appSettings);
        row(c, Prefs.running(this), L.t("hl_running"), () -> {
            Prefs.setRunning(this, true);
            Ui.startZikrService(this, new Intent(this, ZikrService.class).setAction(ZikrService.ACTION_REFRESH));
            PopupAlarm.schedule(this);
            build();
        });
        row(c, ZikrService.live != null, L.t("hl_alive"), () -> {
            if (Prefs.running(this)) {
                Ui.startZikrService(this, new Intent(this, ZikrService.class).setAction(ZikrService.ACTION_REFRESH));
            }
            root.postDelayed(this::build, 800);
        });
        root.addView(c);

        LinearLayout h = k.card("★", L.t("hl_phone_t"), L.t("hl_phone_s"));
        TextView steps = k.text(L.t("hl_steps"), 14, INK);
        steps.setLineSpacing(0, 1.35f);
        h.addView(steps, k.topMargin(6));
        h.addView(k.button(L.t("hl_autostart"), true, v -> openAutoStart()), k.topMargin(12));
        h.addView(k.button(L.t("hl_appinfo"), true, v -> appSettings()), k.topMargin(8));
        root.addView(h);

        LinearLayout d = k.card("☰", L.t("hl_diag_t"), L.t("hl_diag_s"));
        d.addView(k.text(L.t("hl_d_alarm") + ": " + ago("dgAlarm") + "\n"
                + L.t("hl_d_popup") + ": " + ago("dgShown") + "\n"
                + L.t("hl_d_unlock") + ": " + ago("dgUnlock") + "\n"
                + L.t("hl_d_restart") + ": " + ago("dgRestart") + "\n"
                + L.t("hl_d_err") + ": " + Prefs.sp(this).getString("dgErr", "-"), 13.5f, MUTED), k.topMargin(4));
        d.addView(k.text(L.t("hl_d_draw") + ": " + ago("dgDraw") + "\n" + L.t("hl_d_vis") + ": "
                + Prefs.sp(this).getString("dgVis", "-"), 13.5f, MUTED), k.topMargin(2));
        d.addView(k.text(L.t("hl_log") + ":\n" + Prefs.sp(this).getString("dgLog", "-"), 12f, MUTED), k.topMargin(8));
        root.addView(d);

        LinearLayout t = k.card("▶", L.t("hl_test_t"), L.t("hl_test_s"));
        android.widget.Switch sw = new android.widget.Switch(this);
        sw.setText(L.t("hl_heads"));
        sw.setTextColor(INK);
        sw.setChecked(Prefs.headsUp(this));
        sw.setOnCheckedChangeListener((b, on) -> Prefs.setHeadsUp(this, on));
        t.addView(sw, k.topMargin(6));
        t.addView(k.button(L.t("hl_test_p"), true, v -> test(ZikrService.ACTION_PREVIEW_PERIODIC)), k.topMargin(10));
        t.addView(k.button(L.t("hl_test_u"), true, v -> test(ZikrService.ACTION_PREVIEW_UNLOCK)), k.topMargin(8));
        root.addView(t);
    }

    /** Shows a popup 6 seconds from now, so the person can leave the app and see whether it appears over other apps. */
    private void test(String action) {
        android.widget.Toast.makeText(this, L.t("hl_test_go"), android.widget.Toast.LENGTH_LONG).show();
        final Context app = getApplicationContext();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {
                Ui.startZikrService(app, new Intent(app, ZikrService.class).setAction(action));
            } catch (RuntimeException ignored) {
            }
        }, 6000);
    }

    private String ago(String key) {
        long t = Prefs.sp(this).getLong(key, 0);
        if (t == 0) return "-";
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(t));
    }

    private void row(LinearLayout parent, boolean ok, String label, Runnable fix) {
        LinearLayout r = k.row();
        r.setPadding(k.dp(2), k.dp(8), k.dp(2), k.dp(8));
        TextView mark = k.strong(ok ? "✓" : "✗", 20, ok ? 0xFF2E9E5B : 0xFFD64545);
        mark.setPadding(0, 0, k.dp(10), 0);
        r.addView(mark);
        r.addView(k.text(label, 14.5f, INK), k.weight());
        if (!ok && fix != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            r.addView(k.button(L.t("hl_fix"), true, v -> fix.run()), lp);
        }
        parent.addView(r);
    }

    private void askBattery() {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
                return;
            }
        } catch (RuntimeException ignored) {
        }
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (RuntimeException e) {
            appSettings();
        }
    }

    /** Opens the phone maker's own "Auto-start" list (Infinix/Tecno/itel, Xiaomi, Oppo/Realme, Vivo, Huawei), else app settings. */
    private void openAutoStart() {
        String[][] places = {
                {"com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"},
                {"com.transsion.phonemaster", "com.cyin.himgr.applicationmanager.view.activities.AppManagerActivity"},
                {"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
                {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
                {"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"},
                {"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
                {"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"},
                {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                {"com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"},
        };
        for (String[] p : places) {
            try {
                Intent i = new Intent().setComponent(new android.content.ComponentName(p[0], p[1]))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                return;
            } catch (RuntimeException ignored) {
            }
        }
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage("com.transsion.phonemaster");
            if (i != null) {
                startActivity(i);
                return;
            }
        } catch (RuntimeException ignored) {
        }
        appSettings();
    }

    private void appSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } catch (RuntimeException ignored) {
        }
    }
}
