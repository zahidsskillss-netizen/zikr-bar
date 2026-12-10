package com.ghora.zikrbar;

import static com.ghora.zikrbar.Kit.*;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The "Support the app" page: a green animated thank-you screen shown for about two seconds,
 * then one ad. After the ad the page comes back with buttons for more support ads (2nd, 3rd, 4th).
 * An ad only ever appears because the user tapped the support button.
 */
public class SupportActivity extends Activity {

    private static final int[] ORB_X = {8, 70, 30, 85, 15, 55, 92, 40};
    private static final int[] ORB_Y = {12, 20, 45, 52, 70, 82, 8, 92};
    private static final int[] ORB_S = {90, 60, 130, 70, 110, 80, 50, 100};

    private Kit k;
    private FrameLayout root;
    private LinearLayout phase1, phase2;
    private TextView status;
    private final TextView[] btn = new TextView[3];
    private final boolean[] used = new boolean[3];
    private boolean busy;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<Animator> anims = new ArrayList<>();

    /** Opens the support page. */
    static void open(Context c) {
        c.startActivity(new Intent(c, SupportActivity.class));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        L.init(this);
        k = new Kit(this);
        AdManager.preload(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF03281A, 0xFF0A5C36, 0xFF13A25B});
        getWindow().setBackgroundDrawable(bg);
        getWindow().setStatusBarColor(0xFF03281A);
        getWindow().setNavigationBarColor(0xFF13A25B);

        root = new FrameLayout(this);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        setContentView(root);
        addOrbs();
        buildPhase1();
        buildPhase2();
        phase2.setVisibility(View.GONE);

        // two seconds to read the thank-you text, then the ad
        h.postDelayed(() -> runAd(-1), 2500);
    }

    @Override
    protected void onDestroy() {
        for (Animator a : anims) a.cancel();
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // ------------------------------------------------------------------ background

    private void addOrbs() {
        final float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < ORB_X.length; i++) {
            final View o = new View(this);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0x55FFFFFF, 0x0DFFFFFF});
            g.setShape(GradientDrawable.OVAL);
            o.setBackground(g);
            int size = Math.round(ORB_S[i] * d);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size, Gravity.LEFT | Gravity.TOP);
            root.addView(o, lp);
            final int xi = i;
            root.post(() -> {
                o.setX(root.getWidth() * ORB_X[xi] / 100f - o.getWidth() / 2f);
                o.setY(root.getHeight() * ORB_Y[xi] / 100f - o.getHeight() / 2f);
                loop(ObjectAnimator.ofFloat(o, "translationY", -28 * d, 28 * d), 3800 + xi * 700L);
                loop(ObjectAnimator.ofFloat(o, "scaleX", 0.85f, 1.15f), 3000 + xi * 500L);
                loop(ObjectAnimator.ofFloat(o, "scaleY", 0.85f, 1.15f), 3000 + xi * 500L);
            });
        }
    }

    private ObjectAnimator loop(ObjectAnimator a, long ms) {
        a.setDuration(ms);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.setInterpolator(new AccelerateDecelerateInterpolator());
        a.start();
        anims.add(a);
        return a;
    }

    // ------------------------------------------------------------------ phase 1: thank-you card (3D)

    private void buildPhase1() {
        phase1 = new LinearLayout(this);
        phase1.setOrientation(LinearLayout.VERTICAL);
        phase1.setGravity(Gravity.CENTER);
        phase1.setPadding(k.dp(22), k.dp(30), k.dp(22), k.dp(30));
        root.addView(phase1, new FrameLayout.LayoutParams(-1, -1));

        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(k.dp(24), k.dp(30), k.dp(24), k.dp(26));
        GradientDrawable cg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF22B96C, 0xFF0B6B3B});
        cg.setCornerRadius(k.dp(34));
        cg.setStroke(k.dp(2), 0xAAF3E3A5);
        card.setBackground(cg);
        card.setElevation(k.dp(26));
        card.setCameraDistance(getResources().getDisplayMetrics().density * 9000f);

        // heart with a pulsing ring
        FrameLayout heartBox = new FrameLayout(this);
        final View ring = new View(this);
        GradientDrawable rg = new GradientDrawable();
        rg.setShape(GradientDrawable.OVAL);
        rg.setStroke(k.dp(3), 0xCCF3E3A5);
        ring.setBackground(rg);
        heartBox.addView(ring, new FrameLayout.LayoutParams(k.dp(92), k.dp(92), Gravity.CENTER));
        final TextView heart = new TextView(this);
        heart.setText("💚");
        heart.setTextSize(54);
        heart.setIncludeFontPadding(false);
        heart.setShadowLayer(18, 0, 6, 0x88000000);
        heartBox.addView(heart, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        card.addView(heartBox, new LinearLayout.LayoutParams(k.dp(130), k.dp(120)));

        TextView t1 = k.title(L.t("sp_title"), 26, WHITE);
        t1.setGravity(Gravity.CENTER);
        t1.setLineSpacing(0, 1.25f);
        t1.setShadowLayer(14, 0, 5, 0x77000000);
        t1.setPadding(0, k.dp(10), 0, 0);
        card.addView(t1, new LinearLayout.LayoutParams(-1, -2));

        TextView t2 = k.strong(L.t("sp_sub"), 18, 0xFFFFF3C4);
        t2.setGravity(Gravity.CENTER);
        t2.setLineSpacing(0, 1.4f);
        t2.setPadding(0, k.dp(16), 0, 0);
        card.addView(t2, new LinearLayout.LayoutParams(-1, -2));

        // thin gold bar that fills in two seconds
        FrameLayout track = new FrameLayout(this);
        track.setBackground(k.rounded(0x33000000, 4, 0));
        final View fill = new View(this);
        fill.setBackground(k.rounded(0xFFF3E3A5, 4, 0));
        track.addView(fill, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, k.dp(5));
        tp.topMargin = k.dp(24);
        card.addView(track, tp);

        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.setMargins(k.dp(6), 0, k.dp(6), 0);
        phase1.addView(card, cp);

        // entrance
        card.setAlpha(0f);
        card.setScaleX(0.6f);
        card.setScaleY(0.6f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(520)
                .setInterpolator(new OvershootInterpolator(1.4f)).start();
        t1.setAlpha(0f);
        t2.setAlpha(0f);
        t1.animate().alpha(1f).setStartDelay(250).setDuration(500).start();
        t2.animate().alpha(1f).setStartDelay(550).setDuration(500).start();

        // 3D sway, heart beat, ring pulse, bar
        card.post(() -> {
            loop(ObjectAnimator.ofFloat(card, "rotationY", -16f, 16f), 3300);
            loop(ObjectAnimator.ofFloat(card, "rotationX", 7f, -7f), 2700);
            loop(ObjectAnimator.ofFloat(heart, "scaleX", 1f, 1.2f), 650);
            loop(ObjectAnimator.ofFloat(heart, "scaleY", 1f, 1.2f), 650);
            ObjectAnimator rs = ObjectAnimator.ofFloat(ring, "scaleX", 0.8f, 1.5f);
            ObjectAnimator ra = ObjectAnimator.ofFloat(ring, "scaleY", 0.8f, 1.5f);
            ObjectAnimator rl = ObjectAnimator.ofFloat(ring, "alpha", 0.9f, 0f);
            for (ObjectAnimator a : new ObjectAnimator[]{rs, ra, rl}) {
                a.setDuration(1300);
                a.setRepeatCount(ValueAnimator.INFINITE);
                a.start();
                anims.add(a);
            }
            fill.setPivotX(0);
            fill.setScaleX(0f);
            fill.animate().scaleX(1f).setDuration(2200).start();
        });
    }

    // ------------------------------------------------------------------ phase 2: more support

    private void buildPhase2() {
        phase2 = new LinearLayout(this);
        phase2.setOrientation(LinearLayout.VERTICAL);
        phase2.setGravity(Gravity.CENTER_HORIZONTAL);
        phase2.setPadding(k.dp(22), k.dp(60), k.dp(22), k.dp(30));
        root.addView(phase2, new FrameLayout.LayoutParams(-1, -1));

        TextView heart = new TextView(this);
        heart.setText("💚");
        heart.setTextSize(52);
        heart.setIncludeFontPadding(false);
        phase2.addView(heart, new LinearLayout.LayoutParams(-2, -2));
        loop(ObjectAnimator.ofFloat(heart, "scaleX", 1f, 1.15f), 800);
        loop(ObjectAnimator.ofFloat(heart, "scaleY", 1f, 1.15f), 800);

        TextView t = k.title(L.t("sp_thanks"), 26, WHITE);
        t.setGravity(Gravity.CENTER);
        t.setShadowLayer(12, 0, 4, 0x66000000);
        t.setPadding(0, k.dp(14), 0, 0);
        phase2.addView(t, new LinearLayout.LayoutParams(-1, -2));

        status = k.strong("", 16, 0xFFFFF3C4);
        status.setGravity(Gravity.CENTER);
        status.setLineSpacing(0, 1.35f);
        status.setPadding(0, k.dp(10), 0, k.dp(8));
        phase2.addView(status, new LinearLayout.LayoutParams(-1, -2));

        TextView more = k.strong(L.t("sp_more"), 15, 0xDDFFFFFF);
        more.setGravity(Gravity.CENTER);
        more.setPadding(0, k.dp(10), 0, k.dp(8));
        phase2.addView(more, new LinearLayout.LayoutParams(-1, -2));

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView b = k.strong("", 17, 0xFF0B5A32);
            b.setGravity(Gravity.CENTER);
            b.setPadding(k.dp(16), k.dp(15), k.dp(16), k.dp(16));
            b.setBackground(k.rounded(0xFFFFF3C4, 18, 0xFFF3E3A5));
            b.setElevation(k.dp(6));
            b.setClickable(true);
            b.setOnClickListener(v -> runAd(idx));
            btn[i] = b;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = k.dp(12);
            phase2.addView(b, lp);
        }
        refreshButtons();

        View sp = new View(this);
        phase2.addView(sp, new LinearLayout.LayoutParams(1, 0, 1f));
        TextView back = k.strong(L.t("sp_back"), 16, WHITE);
        back.setGravity(Gravity.CENTER);
        back.setPadding(k.dp(20), k.dp(12), k.dp(20), k.dp(14));
        back.setBackground(k.rounded(0x33FFFFFF, 16, 0x66FFFFFF));
        back.setOnClickListener(v -> finish());
        phase2.addView(back, new LinearLayout.LayoutParams(-2, -2));
    }

    private void refreshButtons() {
        for (int i = 0; i < 3; i++) {
            String s = L.f("sp_ad", L.num(i + 2));
            btn[i].setText(used[i] ? "✓ " + s : "❤ " + s);
            btn[i].setAlpha(used[i] ? 0.55f : 1f);
        }
    }

    // ------------------------------------------------------------------ the ad

    /** idx -1 = the first ad right after the thank-you card; 0..2 = the buttons for ad 2, 3, 4. */
    private void runAd(final int idx) {
        if (busy || isFinishing()) return;
        busy = true;
        if (idx >= 0) {
            status.setText(L.t("sp_loading"));
            btn[idx].setAlpha(0.5f);
        }
        AdManager.showRewarded(this, (watched, shown) -> {
            busy = false;
            if (isFinishing() || isDestroyed()) return;
            if (idx >= 0 && shown) used[idx] = true;
            refreshButtons();
            status.setText(shown ? L.t("sp_ok") : L.t("sp_none"));
            if (phase2.getVisibility() != View.VISIBLE) {
                phase1.animate().alpha(0f).setDuration(250).withEndAction(() -> phase1.setVisibility(View.GONE)).start();
                phase2.setAlpha(0f);
                phase2.setVisibility(View.VISIBLE);
                phase2.animate().alpha(1f).setDuration(450).start();
            }
        });
    }

    // ------------------------------------------------------------------ the round floating button

    /** Wraps a page with the round "Support" button at the bottom-left corner. */
    static View withFab(final Activity a, View content) {
        final Kit k = new Kit(a);
        FrameLayout f = new FrameLayout(a);
        f.addView(content, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        // colours follow the chosen theme: light, dark, ring glow
        int[] pal;
        switch (Theme.id) {
            case Theme.EMERALD: pal = new int[]{0xFF5CE0A8, 0xFF067A4B, 0xFF34D399}; break;
            case Theme.DAWN: pal = new int[]{0xFFFFD166, 0xFFC2540A, 0xFFFFB020}; break;
            case Theme.FROST: pal = new int[]{0xFF8FD8FF, 0xFF0B6FB5, 0xFF38BDF8}; break;
            case Theme.TURQUOISE: pal = new int[]{0xFF5EEAD4, 0xFF0F766E, 0xFF2DD4BF}; break;
            case Theme.CLASSIC: pal = new int[]{0xFF66BB6A, 0xFF1B5E20, 0xFF4CAF50}; break;
            case Theme.NOOR: pal = new int[]{0xFFFFD166, 0xFFC2540A, 0xFFFFB020}; break;
            case Theme.SUNRISE: pal = new int[]{0xFFFF9E80, 0xFFD84315, 0xFFFF7043}; break;
            default: pal = new int[]{0xFFC4A4FF, 0xFF6D28D9, 0xFFA78BFA};
        }
        FrameLayout circleBox = new FrameLayout(a);
        final View ring = new View(a);
        GradientDrawable rg = new GradientDrawable();
        rg.setShape(GradientDrawable.OVAL);
        rg.setStroke(k.dp(3), (pal[2] & 0xFFFFFF) | 0xCC000000);
        ring.setBackground(rg);
        circleBox.addView(ring, new FrameLayout.LayoutParams(k.dp(62), k.dp(62), Gravity.CENTER));

        FrameLayout bubble = new FrameLayout(a);
        GradientDrawable cg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{pal[0], pal[1]});
        cg.setShape(GradientDrawable.OVAL);
        cg.setStroke(k.dp(2.5f), 0xFFFFF1B8);
        bubble.setBackground(cg);
        bubble.setElevation(k.dp(12));
        // glossy highlight
        View gloss = new View(a);
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x88FFFFFF, 0x00FFFFFF});
        gd.setShape(GradientDrawable.OVAL);
        gloss.setBackground(gd);
        FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(k.dp(40), k.dp(24), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        gp.topMargin = k.dp(4);
        bubble.addView(gloss, gp);
        final TextView heart = new TextView(a);
        heart.setText("\u2665\uFE0E");
        heart.setTextColor(0xFFFFFFFF);
        heart.setTextSize(30);
        heart.setGravity(Gravity.CENTER);
        heart.setIncludeFontPadding(false);
        heart.setShadowLayer(k.dp(4), 0, k.dp(2), 0x88000000);
        bubble.addView(heart, new FrameLayout.LayoutParams(-1, -1));
        circleBox.addView(bubble, new FrameLayout.LayoutParams(k.dp(60), k.dp(60), Gravity.CENTER));
        box.addView(circleBox, new LinearLayout.LayoutParams(k.dp(84), k.dp(84)));

        TextView cap = k.strong(L.t("sp_btn"), 11.5f, WHITE);
        cap.setGravity(Gravity.CENTER);
        cap.setPadding(k.dp(11), k.dp(4), k.dp(11), k.dp(5));
        GradientDrawable capBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{pal[1], pal[0]});
        capBg.setCornerRadius(k.dp(13));
        capBg.setStroke(k.dp(1.5f), 0xFFFFF1B8);
        cap.setBackground(capBg);
        cap.setShadowLayer(k.dp(2), 0, k.dp(1), 0x99000000);
        cap.setElevation(k.dp(6));
        cap.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.topMargin = -k.dp(4);
        box.addView(cap, cl);
        // heartbeat
        ObjectAnimator hx = ObjectAnimator.ofFloat(heart, "scaleX", 1f, 1.18f, 1f, 1.1f, 1f);
        ObjectAnimator hy = ObjectAnimator.ofFloat(heart, "scaleY", 1f, 1.18f, 1f, 1.1f, 1f);
        for (ObjectAnimator o : new ObjectAnimator[]{hx, hy}) {
            o.setDuration(1500);
            o.setRepeatCount(ValueAnimator.INFINITE);
            o.start();
        }

        box.setOnClickListener(v -> open(a));
        box.setClickable(true);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.LEFT);
        lp.setMargins(k.dp(8), 0, 0, k.dp(14));
        f.addView(box, lp);

        // gentle pulse so it is noticed without being annoying
        ObjectAnimator rx = ObjectAnimator.ofFloat(ring, "scaleX", 0.9f, 1.25f);
        ObjectAnimator ry = ObjectAnimator.ofFloat(ring, "scaleY", 0.9f, 1.25f);
        ObjectAnimator ra = ObjectAnimator.ofFloat(ring, "alpha", 0.9f, 0f);
        for (ObjectAnimator o : new ObjectAnimator[]{rx, ry, ra}) {
            o.setDuration(1600);
            o.setRepeatCount(ValueAnimator.INFINITE);
            o.start();
        }
        return f;
    }
}
