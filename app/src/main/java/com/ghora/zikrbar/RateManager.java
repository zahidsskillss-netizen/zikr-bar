package com.ghora.zikrbar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Asks once for stars / a Google Play review after about 10 minutes of real use of the app.
 * Use time is counted only while one of the app's pages is on screen. If the person closes the box,
 * it comes back at most twice more, never sooner than 3 days apart. After a star is tapped it never returns.
 */
final class RateManager {

    private static final long NEED_MS = 10 * 60_000L;
    private static final long GAP_MS = 3 * 24 * 3600_000L;
    private static final long SESSION_CAP_MS = 20 * 60_000L;
    private static final int MAX_ASKS = 3;

    private static int started;
    private static long t0;
    private static boolean showing;

    private RateManager() {}

    static void onStart() {
        if (started++ == 0) t0 = System.currentTimeMillis();
    }

    static void onStop(Context c) {
        if (started > 0 && --started == 0) {
            long d = Math.min(Math.max(0, System.currentTimeMillis() - t0), SESSION_CAP_MS);
            SharedPreferences sp = Prefs.sp(c);
            sp.edit().putLong("useMs", sp.getLong("useMs", 0) + d).apply();
        }
    }

    /** Called when the home page is on screen. */
    static void maybeAsk(final Activity a) {
        if (showing || a.isFinishing() || a.isDestroyed()) return;
        SharedPreferences sp = Prefs.sp(a);
        if (sp.getBoolean("rateDone", false)) return;
        int asked = sp.getInt("rateAsked", 0);
        if (asked >= MAX_ASKS) return;
        long now = System.currentTimeMillis();
        long running = started > 0 ? Math.min(Math.max(0, now - t0), SESSION_CAP_MS) : 0;
        if (sp.getLong("useMs", 0) + running < NEED_MS) return;
        if (asked > 0 && now - sp.getLong("rateLast", 0) < GAP_MS) return;
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!a.isFinishing() && !a.isDestroyed()) show(a);
        }, 1200);
    }

    private static void show(final Activity a) {
        show(a, false);
    }

    private static void show(final Activity a, boolean manual) {
        if (showing) return;
        showing = true;
        final SharedPreferences sp = Prefs.sp(a);
        if (!manual) sp.edit().putInt("rateAsked", sp.getInt("rateAsked", 0) + 1).putLong("rateLast", System.currentTimeMillis()).apply();

        Kit k = new Kit(a);
        final int ink = 0xFF0F3D2E, gold = 0xFFE8B923, grey = 0xFFC9C4B4;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(k.dp(22), k.dp(24), k.dp(22), k.dp(14));
        box.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFF8E7);
        bg.setCornerRadius(k.dp(26));
        bg.setStroke(k.dp(2), gold);
        box.setBackground(bg);

        TextView icon = new TextView(a);
        icon.setText("★");
        icon.setTextSize(44);
        icon.setTextColor(gold);
        icon.setGravity(Gravity.CENTER);
        box.addView(icon);

        TextView title = k.strong(L.t("rate_t"), 20, ink);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, k.dp(6), 0, k.dp(8));
        box.addView(title);

        TextView msg = k.text(L.t("rate_m"), 14.5f, 0xFF3B4A43);
        msg.setGravity(Gravity.CENTER);
        msg.setLineSpacing(0, 1.25f);
        box.addView(msg);

        TextView hint = k.text(L.t("rate_hint"), 13, 0xFF6B7A72);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, k.dp(14), 0, k.dp(4));
        box.addView(hint);

        final TextView[] stars = new TextView[5];
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        box.addView(row);

        TextView later = k.strong(L.t("rate_later"), 15, 0xFF6B7A72);
        later.setGravity(Gravity.CENTER);
        later.setPadding(k.dp(20), k.dp(14), k.dp(20), k.dp(8));

        final AlertDialog dlg = new AlertDialog.Builder(a).setView(box).create();
        dlg.setOnDismissListener(d -> showing = false);

        for (int i = 0; i < 5; i++) {
            final int n = i + 1;
            TextView s = new TextView(a);
            s.setText("★");
            s.setTextSize(40);
            s.setTextColor(grey);
            s.setGravity(Gravity.CENTER);
            s.setPadding(k.dp(5), k.dp(2), k.dp(5), k.dp(2));
            s.setOnClickListener(v -> {
                for (int j = 0; j < 5; j++) stars[j].setTextColor(j < n ? gold : grey);
                sp.edit().putBoolean("rateDone", true).apply();
                try { Toast.makeText(a.getApplicationContext(), L.t("rate_thanks"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) { }
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    try { dlg.dismiss(); } catch (Throwable ignored) { }
                    review(a);
                }, 450);
            });
            stars[i] = s;
            row.addView(s);
        }

        later.setOnClickListener(v -> dlg.dismiss());
        box.addView(later);

        try {
            dlg.show();
            if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        } catch (Throwable e) {
            showing = false;
        }
    }

    /** The home shortcut: the same box, any time (the stars are not blocked by the "already rated" flag). */
    static void rateNow(Activity a) {
        show(a, true);
    }

    /** Google's own review card inside the app; if it does not appear (quota) the store page is opened. */
    static void review(final Activity a) {
        try {
            final com.google.android.play.core.review.ReviewManager m = com.google.android.play.core.review.ReviewManagerFactory.create(a);
            m.requestReviewFlow().addOnCompleteListener(t -> {
                if (!t.isSuccessful() || a.isFinishing() || a.isDestroyed()) { openStore(a); return; }
                final long t0 = System.currentTimeMillis();
                m.launchReviewFlow(a, t.getResult()).addOnCompleteListener(x -> {
                    // finishing at once means Google showed nothing (quota): take the person to the store page instead
                    if (System.currentTimeMillis() - t0 < 900 && !a.isFinishing() && !a.isDestroyed()) openStore(a);
                });
            });
        } catch (Throwable e) {
            openStore(a);
        }
    }

    private static void openStore(Activity a) {
        String id = a.getPackageName();
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + id)));
        } catch (Throwable e) {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + id)));
            } catch (Throwable ignored) { }
        }
    }
}
