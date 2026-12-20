package com.ghora.zikrbar;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The four tabs at the bottom of the main pages: Home | Tasbih | Adhkar | More. */
final class BottomNav {

    static final int HOME = 0, TASBIH = 1, ADHKAR = 2, MORE = 3;

    private static final int[] ICONS = {R.drawable.ic_home, R.drawable.ic_beads, R.drawable.ic_book, R.drawable.ic_more};
    private static final String[] KEYS = {"nav_home", "nav_tasbih", "nav_adhkar", "nav_more"};
    private static final int ACTIVE = 0xFF0F7A4B, IDLE = 0xFF7A8A80;

    private BottomNav() {}

    /** The page with the tab bar under it. */
    static View wrap(Activity a, View content, int selected) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));
        View bar = bar(a, selected);
        if (Theme.glass) {
            FrameLayout holder = new FrameLayout(a);
            int m = Math.round(a.getResources().getDisplayMetrics().density * 8);
            holder.setPadding(m, 0, m, m);
            holder.addView(bar, new FrameLayout.LayoutParams(-1, -2));
            col.addView(holder, new LinearLayout.LayoutParams(-1, -2));
        } else {
            col.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        }
        return col;
    }

    private static View bar(Activity a, int selected) {
        Kit k = new Kit(a);
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        bar.setPadding(k.dp(6), k.dp(6), k.dp(6), k.dp(6));
        final boolean noor = Theme.glass;
        final int gold = Theme.id == Theme.NOOR ? 0xFFE3B53A : Kit.GOLD_LINE;
        final int idleC = Theme.id == Theme.NOOR ? 0xFF4F6F5E : (Theme.dark ? 0xFFC5D3CC : Kit.MUTED);
        final int activeC = Theme.dark ? Kit.GOLD : Kit.GREEN;
        if (noor) {
            GradientDrawable nb = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, Theme.id == Theme.NOOR ? new int[]{0xFFFFFDF1, 0xFFF7F0CD}
                    : Theme.dark ? new int[]{0xFF1B2F33, 0xFF10201F} : new int[]{0xFFFFFFFF, 0xFFFBF5DC});
            nb.setCornerRadius(k.dp(30));
            nb.setStroke(k.dp(2.2f), gold);
            bar.setBackground(nb);
            bar.setElevation(k.dp(6));
        } else {
            bar.setBackgroundColor(0xFFFFFFFF);
            bar.setElevation(k.dp(10));
        }
        for (int i = 0; i < 4; i++) {
            final int tab = i;
            boolean on = i == selected;
            LinearLayout t = new LinearLayout(a);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, k.dp(4), 0, k.dp(4));
            t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220F7A4B), null, k.rounded(0xFFFFFFFF, 16, 0)));

            FrameLayout pill = new FrameLayout(a);
            ImageView ic = new ImageView(a);
            ic.setImageResource(ICONS[i]);
            ic.setColorFilter(on ? 0xFFFFFFFF : (noor ? idleC : IDLE));
            pill.addView(ic, new FrameLayout.LayoutParams(k.dp(22), k.dp(22), Gravity.CENTER));
            if (on && noor) {
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, Theme.id == Theme.NOOR ? new int[]{0xFF1F9A6B, 0xFF0B5A3F} : new int[]{Kit.GREEN2, Kit.DARK});
                g.setCornerRadius(k.dp(18));
                g.setStroke(k.dp(2f), Theme.id == Theme.NOOR ? 0xFFF1D98A : Kit.GOLD);
                pill.setBackground(g);
            } else if (on) {
                GradientDrawable g = new GradientDrawable();
                g.setColor(ACTIVE);
                g.setCornerRadius(k.dp(16));
                pill.setBackground(g);
            }
            t.addView(pill, new LinearLayout.LayoutParams(k.dp(54), k.dp(30)));

            TextView label = k.strong(L.t(KEYS[i]), 11.5f, on ? (noor ? activeC : ACTIVE) : (noor ? idleC : IDLE));
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, k.dp(3), 0, 0);
            t.addView(label);

            t.setOnClickListener(v -> go(a, tab, selected));
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        return bar;
    }

    private static void go(Activity a, int tab, int current) {
        if (tab == current) return;
        Intent i;
        switch (tab) {
            case TASBIH: i = new Intent(a, TasbihActivity.class); break;
            case ADHKAR: i = new Intent(a, AdhkarActivity.class); break;
            case MORE: i = new Intent(a, SectionActivity.class).putExtra("section", "morepage"); break;
            default:
                i = new Intent(a, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        a.startActivity(i);
        a.overridePendingTransition(0, 0);
        if (tab != HOME && current != HOME) { AdManager.noAd = true; a.finish(); AdManager.noAd = false; }
    }
}
