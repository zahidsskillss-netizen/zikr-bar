package com.ghora.zikrbar;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** First-run help: language choice, a short tour, and a one-time note the first time each section is opened. */
final class Intro {
    private Intro() {}

    private static int panel() { return Theme.dark ? 0xFF16202B : 0xFFFFFFFF; }
    private static int ink() { return Theme.dark ? 0xFFEEF4FF : 0xFF16231A; }
    private static int muted() { return Theme.dark ? 0xFFA9C2E8 : 0xFF4B5A50; }
    private static int accent() { return Theme.dark ? Kit.GREEN : 0xFF0F7A4B; }

    private static Dialog base(Activity a, Kit k, LinearLayout content) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        content.setBackground(k.rounded(panel(), 24, 0));
        content.setPadding(k.dp(22), k.dp(20), k.dp(22), k.dp(16));
        content.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        d.setContentView(content);
        d.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        d.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
        return d;
    }

    private static TextView button(Kit k, String text, boolean main) {
        TextView b = k.strong(text, 15.5f, main ? 0xFFFFFFFF : accent());
        b.setGravity(Gravity.CENTER);
        b.setPadding(k.dp(18), k.dp(11), k.dp(18), k.dp(12));
        b.setBackground(k.rounded(main ? accent() : 0x00000000, 16, main ? 0 : accent()));
        return b;
    }

    /** A short note, shown only the first time a section is opened. */
    static void once(final Activity a, final String key) {
        final SharedPreferences sp = a.getSharedPreferences("zikr", Activity.MODE_PRIVATE);
        if (sp.getBoolean("intro_" + key, false)) return;
        L.init(a);
        final String body = L.t("in_" + key);
        if (body.equals("in_" + key)) return;
        a.getWindow().getDecorView().post(() -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            sp.edit().putBoolean("intro_" + key, true).apply();
            Kit k = new Kit(a);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            Dialog d = base(a, k, box);
            TextView t = k.title(L.t("in_title"), 19, ink());
            box.addView(t);
            TextView b = k.text(body, 15.5f, muted());
            b.setLineSpacing(0, 1.3f);
            b.setPadding(0, k.dp(10), 0, k.dp(14));
            ScrollView sv = new ScrollView(a);
            sv.addView(b);
            box.addView(sv, new LinearLayout.LayoutParams(-1, -2));
            TextView ok = button(k, L.t("in_ok"), true);
            ok.setOnClickListener(v -> d.dismiss());
            box.addView(ok, k.matchWrap());
            d.show();
        });
    }

    /** The very first screen: pick a language. */
    static void chooseLanguage(final Activity a, final Runnable done) {
        final Kit k = new Kit(a);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        final Dialog d = base(a, k, box);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        TextView t = k.title("◐  Choose your language  ·  ژبه وټاکئ", 18, ink());
        t.setGravity(Gravity.CENTER);
        box.addView(t, k.matchWrap());
        for (int i = 0; i < L.NAMES.length; i++) {
            final int which = i;
            TextView b = button(k, L.NAMES[i], false);
            b.setOnClickListener(v -> {
                a.getSharedPreferences("zikr", Activity.MODE_PRIVATE).edit().putBoolean("langChosen", true).apply();
                Prefs.setLang(a, which);
                L.init(a);
                d.dismiss();
                done.run();
            });
            box.addView(b, k.topMargin(10));
        }
        d.setCancelable(false);
        d.show();
    }

    private static final int STEPS = 6;
    private static final String[] ICONS = {"🌙", "⏻", "🔔", "📿", "☀️", "🎨"};

    /** A short step-by-step tour for new users. */
    static void tour(final Activity a, final Runnable done) {
        final Kit k = new Kit(a);
        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        final Dialog d = base(a, k, box);
        final TextView icon = k.title("", 40, ink());
        icon.setGravity(Gravity.CENTER);
        final TextView title = k.title("", 20, ink());
        title.setGravity(Gravity.CENTER);
        final TextView body = k.text("", 15.5f, muted());
        body.setLineSpacing(0, 1.3f);
        body.setPadding(0, k.dp(10), 0, k.dp(10));
        final TextView dots = k.strong("", 16, accent());
        dots.setGravity(Gravity.CENTER);
        final TextView next = button(k, "", true);
        final TextView skip = button(k, L.t("tr_skip"), false);
        ScrollView sv = new ScrollView(a);
        sv.addView(body);
        box.addView(icon, k.matchWrap());
        box.addView(title, k.matchWrap());
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        box.addView(dots, k.matchWrap());
        LinearLayout row = new LinearLayout(a);
        row.addView(skip, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(new View(a), new LinearLayout.LayoutParams(k.dp(8), 1));
        row.addView(next, new LinearLayout.LayoutParams(0, -2, 1.4f));
        box.addView(row, k.topMargin(10));
        final int[] at = {0};
        final Runnable[] show = new Runnable[1];
        show[0] = () -> {
            int i = at[0] + 1;
            icon.setText(ICONS[at[0]]);
            title.setText(L.t("tr_t" + i));
            body.setText(L.t("tr_b" + i));
            StringBuilder s = new StringBuilder();
            for (int j = 0; j < STEPS; j++) s.append(j == at[0] ? "● " : "○ ");
            dots.setText(s.toString().trim());
            next.setText(at[0] == STEPS - 1 ? L.t("tr_start") : L.t("tr_next"));
        };
        next.setOnClickListener(v -> {
            if (at[0] >= STEPS - 1) {
                d.dismiss();
                done.run();
            } else {
                at[0]++;
                show[0].run();
            }
        });
        skip.setOnClickListener(v -> {
            d.dismiss();
            done.run();
        });
        d.setCancelable(false);
        show[0].run();
        d.show();
    }
}
