package com.ghora.zikrbar;

import android.animation.LayoutTransition;
import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import static com.ghora.zikrbar.Kit.*;

/**
 * The adhkar page. Without a category it shows the list of categories (morning, evening, mosque, waking up,
 * sleep, prayer, the 99 Names) and the daily reminder times. With a category it shows its adhkar as cards:
 * each tap counts one down, and a finished dhikr leaves the list so the next one moves up.
 */
public class AdhkarActivity extends Activity {

    private long adT0 = System.currentTimeMillis();
    private boolean adAsked;

    @Override
    public void finish() {
        if (!adAsked && !isFinishing()) {
            adAsked = true;
            if (AdManager.offerOnLeave(this, adT0, () -> super.finish())) return;
        }
        super.finish();
    }


    static final String EXTRA_TAB = "tab";
    /** Opens a dua list from assets/&lt;file&gt;.json with this title, instead of an adhkar category. */
    static final String EXTRA_FILE = "file", EXTRA_TITLE = "title";
    static final int MORNING = AdhkarData.MORNING, EVENING = AdhkarData.EVENING, NAMES = AdhkarData.NAMES;

    private Kit k;
    private int cat;
    private ScrollView scroll;
    private LinearLayout root;

    // category list state
    private AdhkarData.Item[] items;
    private int[] left;
    private LinearLayout list;
    private TextView progText;
    private ProgressBar progBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intro.once(this, "adhkar");
        L.init(this);
        k = new Kit(this);
        Theme.window(this);
        cat = getIntent().getIntExtra(EXTRA_TAB, AdhkarData.HUB);
        scroll = new ScrollView(this);
        setContentView(cat == AdhkarData.HUB ? BottomNav.wrap(this, scroll, BottomNav.ADHKAR) : scroll);
        build();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        cat = intent.getIntExtra(EXTRA_TAB, AdhkarData.HUB);
        build();
    }

    private boolean resumed;

    @Override
    protected void onResume() {
        super.onResume();
        // refresh the hub when coming back from a category (progress) or after midnight
        if (resumed && cat == AdhkarData.HUB) build();
        resumed = true;
    }

    private void build() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(0, 0, 0, k.dp(32));
        scroll.removeAllViews();
        scroll.addView(root);
        String file = getIntent().getStringExtra(EXTRA_FILE);
        if (file != null) buildDuas(file, getIntent().getStringExtra(EXTRA_TITLE));
        else if (cat == AdhkarData.HUB) buildHub();
        else if (cat == AdhkarData.NAMES) buildNames();
        else buildCategory();
    }

    // ================================================== header
    private LinearLayout header(String title, String arabicLine) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setGravity(Gravity.CENTER_HORIZONTAL);
        h.setPadding(k.dp(18), k.dp(14), k.dp(18), k.dp(24));
        if (Theme.glass) h.setBackgroundColor(0);
        else h.setBackground(k.headerBackground());

        TextView back = k.strong((L.rtl() ? "→  " : "←  ") + L.t("back"), 14, 0xE6FFFFFF);
        back.setPaddingRelative(k.dp(14), k.dp(6), k.dp(16), k.dp(8));
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), k.rounded(0x26FFFFFF, 18, 0x40FFFFFF), null));
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.gravity = Gravity.START;
        h.addView(back, bp);

        TextView t = k.title(title, 28, Theme.glass ? 0xFFFFF0B0 : WHITE);
        t.setGravity(Gravity.CENTER);
        if (Theme.glass) {
            t.setPadding(k.dp(30), k.dp(8), k.dp(30), k.dp(12));
            GradientDrawable pg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Kit.GREEN2, Kit.DARK});
            pg.setCornerRadius(k.dp(26));
            pg.setStroke(k.dp(2.4f), Kit.GOLD_LINE);
            t.setBackground(pg);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
            tl.topMargin = k.dp(10);
            tl.bottomMargin = k.dp(6);
            h.addView(t, tl);
        } else {
            t.setPadding(0, k.dp(12), 0, k.dp(6));
            h.addView(t);
        }
        if (arabicLine != null) h.addView(k.arabic(arabicLine, 19, Theme.glass ? (Theme.dark ? 0xFFF3E3A5 : Kit.DARK) : 0xE6F3E3A5));
        root.addView(h);
        return h;
    }

    // ================================================== hub: list of categories
    private void buildHub() {
        header(L.t("adhkar_t"), "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ");

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(k.dp(12), k.dp(6), k.dp(12), 0);
        root.addView(grid);
        LinearLayout row = null;
        int[] order = AdhkarData.ORDER;
        for (int i = 0; i < order.length; i++) {
            boolean last = i == order.length - 1 && order.length % 2 == 1;
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                grid.addView(row, k.matchWrap());
            }
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            tp.setMargins(k.dp(4), k.dp(8), k.dp(4), 0);
            row.addView(catTile(order[i], last), tp);
        }

        root.addView(reminderCard());
    }

    private View catTile(int c, boolean wide) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setPadding(k.dp(10), k.dp(16), k.dp(10), k.dp(16));
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x201B5E20), k.glass(22), null));
        Theme.elev(t, k.dp(1.5f));
        t.addView(wide ? k.iconGap(k.badge(AdhkarData.glyph(c), 40), 12) : k.badge(AdhkarData.glyph(c), 42));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setGravity(wide ? Gravity.START | Gravity.CENTER_VERTICAL : Gravity.CENTER);
        if (wide) tx.setPadding(k.dp(18), 0, k.dp(18), 0);
        TextView name = k.title(L.t(AdhkarData.nameKey(c)), 15, INK);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, wide ? 0 : k.dp(12), 0, k.dp(4));
        tx.addView(name);

        String sub;
        int subColor = MUTED;
        if (c == AdhkarData.NAMES) {
            sub = L.t("names_s");
        } else {
            int n = AdhkarData.items(this, c).length;
            if (n == 0) {
                sub = L.t("soon");
                subColor = GOLD_LINE;
            } else {
                int[] l = AdhkarData.left(this, c);
                int d = AdhkarData.doneCount(l);
                if (d == n) {
                    sub = L.t("done");
                    subColor = GREEN2;
                } else if (d > 0) {
                    sub = L.f("prog", L.num(d), L.num(n));
                    subColor = GREEN2;
                } else {
                    sub = L.f("n_adhkar", L.num(n));
                }
            }
        }
        TextView s = k.strong(sub, 12, subColor);
        s.setGravity(Gravity.CENTER);
        if (Theme.glass) {
            s.setTextColor(0xFFFFF0B0);
            s.setPadding(k.dp(14), k.dp(3), k.dp(14), k.dp(4));
            GradientDrawable pill = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Kit.GREEN2, Kit.DARK});
            pill.setCornerRadius(k.dp(14));
            pill.setStroke(k.dp(1.2f), Kit.GOLD_LINE);
            s.setBackground(pill);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
            sp.gravity = Gravity.CENTER_HORIZONTAL;
            tx.addView(s, sp);
        } else {
            tx.addView(s);
        }
        t.addView(tx, wide ? new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1) : k.matchWrap());

        t.setOnClickListener(v -> startActivity(new Intent(this, AdhkarActivity.class).putExtra(EXTRA_TAB, c)));
        return t;
    }

    private View reminderCard() {
        LinearLayout card = k.card("\u25F7", L.t("rem_daily_t"), L.t("rem_daily_s"));
        for (int c : AdhkarAlarm.CATS) {
            LinearLayout r = k.row();
            r.setPadding(0, k.dp(12), 0, 0);
            TextView name = k.strong(L.t(AdhkarData.nameKey(c)), 15, INK);
            r.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            TextView time = k.strong(AdhkarData.clock(AdhkarData.remindAt(this, c)), 16, GREEN);
            time.setTextDirection(View.TEXT_DIRECTION_LTR);
            time.setPadding(k.dp(16), k.dp(6), k.dp(16), k.dp(8));
            time.setBackground(new RippleDrawable(ColorStateList.valueOf(0x201B5E20), k.rounded(SOFT, 14, LINE), null));
            time.setOnClickListener(v -> {
                int at = AdhkarData.remindAt(this, c);
                new TimePickerDialog(this, android.R.style.Theme_Material_Light_Dialog, (picker, h, m) -> {
                    AdhkarData.setRemindAt(this, c, h * 60 + m);
                    AdhkarData.setRemindOn(this, c, true);
                    AdhkarAlarm.schedule(this, c);
                    build();
                }, at / 60, at % 60, true).show();
            });
            r.addView(time);

            Switch sw = new Switch(this);
            sw.setChecked(AdhkarData.remindOn(this, c));
            sw.setThumbTintList(ColorStateList.valueOf(sw.isChecked() ? GREEN2 : 0xFFBDBDBD));
            sw.setOnCheckedChangeListener((b, on) -> {
                AdhkarData.setRemindOn(this, c, on);
                AdhkarAlarm.schedule(this, c);
                sw.setThumbTintList(ColorStateList.valueOf(on ? GREEN2 : 0xFFBDBDBD));
                time.setAlpha(on ? 1f : 0.45f);
            });
            time.setAlpha(sw.isChecked() ? 1f : 0.45f);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            sp.setMarginStart(k.dp(10));
            r.addView(sw, sp);
            card.addView(r);
        }

        // show as the round logo over the screen, or as a normal message
        LinearLayout br = k.row();
        br.setPadding(k.dp(14), k.dp(10), k.dp(10), k.dp(10));
        br.setBackground(k.rounded(SOFT, 16, LINE));
        LinearLayout btx = new LinearLayout(this);
        btx.setOrientation(LinearLayout.VERTICAL);
        btx.addView(k.strong(L.t("bub_t"), 15, INK));
        TextView bs = k.text(L.t("bub_s"), 12.5f, MUTED);
        btx.addView(bs);
        br.addView(btx, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        Switch bsw = new Switch(this);
        bsw.setChecked(AdhkarData.bubbleOn(this));
        bsw.setThumbTintList(ColorStateList.valueOf(bsw.isChecked() ? GREEN2 : 0xFFBDBDBD));
        bsw.setOnCheckedChangeListener((b, on) -> {
            AdhkarData.setBubbleOn(this, on);
            bsw.setThumbTintList(ColorStateList.valueOf(on ? GREEN2 : 0xFFBDBDBD));
            if (on && !android.provider.Settings.canDrawOverlays(this)) {
                android.widget.Toast.makeText(this, L.t("overlay_perm"), android.widget.Toast.LENGTH_LONG).show();
                startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:" + getPackageName())));
            }
        });
        br.addView(bsw);
        card.addView(br, k.topMargin(16));
        card.addView(k.button("\u25B6\u2003" + L.t("bub_try"), false, v -> AdhkarAlarm.show(this, AdhkarData.MORNING)), k.topMargin(10));

        // design of the sleep page
        card.addView(k.label(L.t("sl_choose")));
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        String[] marks = {"\u263E\uFE0E", "\u25CE", "\u2605\uFE0E", "\u2630"};
        List<TextView> chips = new ArrayList<>();
        for (int i = 0; i < SleepActivity.KEYS.length; i++) {
            if (i % 2 == 0) {
                row = k.row();
                grid.addView(row, k.matchWrap());
            }
            final int st = i;
            TextView t = k.strong(marks[i] + "  " + L.t(SleepActivity.KEYS[i]), 14, INK);
            t.setGravity(Gravity.CENTER);
            t.setPadding(k.dp(8), k.dp(12), k.dp(8), k.dp(14));
            t.setOnClickListener(v -> {
                AdhkarData.setSleepStyle(this, st);
                for (int j = 0; j < chips.size(); j++) {
                    chips.get(j).setBackground(k.rounded(j == st ? Theme.ov(0x1A) : SOFT, 16, j == st ? GOLD_LINE : LINE));
                }
                startActivity(new Intent(this, SleepActivity.class).putExtra(SleepActivity.EXTRA_STYLE, st));
            });
            t.setBackground(k.rounded(i == AdhkarData.sleepStyle(this) ? Theme.ov(0x1A) : SOFT, 16,
                    i == AdhkarData.sleepStyle(this) ? GOLD_LINE : LINE));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            tp.setMargins(k.dp(4), k.dp(4), k.dp(4), k.dp(4));
            row.addView(t, tp);
            chips.add(t);
        }
        card.addView(grid, k.matchWrap());
        return card;
    }

    // ================================================== one category
    private void buildCategory() {
        items = AdhkarData.items(this, cat);
        LinearLayout h = header(L.t(AdhkarData.nameKey(cat)), null);

        if (items.length == 0) {
            LinearLayout soon = k.card(AdhkarData.glyph(cat), L.t("soon"), L.t("soon_s"));
            root.addView(soon);
            return;
        }

        left = AdhkarData.left(this, cat);
        progText = k.strong("", 13.5f, 0xE6FFFFFF);
        progText.setGravity(Gravity.CENTER);
        h.addView(progText);
        progBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progBar.setMax(items.length);
        progBar.setProgressTintList(ColorStateList.valueOf(GOLD_LINE));
        progBar.setProgressBackgroundTintList(ColorStateList.valueOf(0x40FFFFFF));
        LinearLayout.LayoutParams pb = k.matchWrap();
        pb.setMargins(k.dp(30), k.dp(8), k.dp(30), 0);
        h.addView(progBar, pb);

        if (cat == AdhkarData.MORNING || cat == AdhkarData.EVENING) root.addView(basmalaBlock(false));
        TextView hint = k.text(L.t("adhkar_tap"), 13, MUTED);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(k.dp(22), k.dp(14), k.dp(22), 0);
        root.addView(hint);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LayoutTransition lt = new LayoutTransition();
        lt.setAnimator(LayoutTransition.DISAPPEARING, null);
        lt.setDuration(260);
        list.setLayoutTransition(lt);
        root.addView(list, k.matchWrap());
        for (int i : displayOrder()) if (left[i] > 0) list.addView(itemCard(i));

        TextView src = k.text(L.t("source"), 12, MUTED);
        src.setGravity(Gravity.CENTER);
        src.setPadding(0, k.dp(18), 0, 0);
        root.addView(src);
        TextView reset = k.button(L.t("reset_all"), false, v -> {
            AdhkarData.reset(this, cat);
            build();
            scroll.scrollTo(0, 0);
        });
        LinearLayout.LayoutParams rp = k.matchWrap();
        rp.setMargins(k.dp(16), k.dp(10), k.dp(16), 0);
        root.addView(reset, rp);

        updateProgress();
    }

    /**
     * Morning and evening adhkar: the short ones first, then the list turns around by one place every day,
     * so yesterday's first dhikr goes to the end and the next one comes to the top.
     * (Other categories keep the order of the book, as the order matters there.)
     */
    private Integer[] displayOrder() {
        Integer[] o = new Integer[items.length];
        for (int i = 0; i < o.length; i++) o[i] = i;
        if (cat == AdhkarData.MORNING || cat == AdhkarData.EVENING) {
            final int[] score = new int[items.length];
            for (int i = 0; i < score.length; i++) {
                AdhkarData.Item it = items[i];
                score[i] = it.text.length() + (it.times - 1) * 25;
            }
            java.util.Arrays.sort(o, (a, b) -> Integer.compare(score[a], score[b])); // stable
            int n = o.length;
            if (n > 1) {
                java.util.Calendar cal = java.util.Calendar.getInstance();
                int day = cal.get(java.util.Calendar.YEAR) * 366 + cal.get(java.util.Calendar.DAY_OF_YEAR);
                int shift = day % n;
                Integer[] r = new Integer[n];
                for (int i = 0; i < n; i++) r[i] = o[(i + shift) % n];
                o = r;
            }
        }
        return o;
    }

    /** Dragging a card to the left sends it away (said once, said some times, or not said at all). */
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private void enableSwipeAway(LinearLayout c, int i) {
        final int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        final float[] down = new float[2];
        final boolean[] drag = {false};
        c.setOnTouchListener((v, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down[0] = ev.getRawX();
                    down[1] = ev.getRawY();
                    drag[0] = false;
                    return false;
                case MotionEvent.ACTION_MOVE: {
                    float dx = ev.getRawX() - down[0], dy = ev.getRawY() - down[1];
                    if (!drag[0] && dx < -slop && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                        drag[0] = true;
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        MotionEvent cancel = MotionEvent.obtain(ev);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        v.onTouchEvent(cancel); // drop the pressed look / pending tap
                        cancel.recycle();
                    }
                    if (drag[0]) {
                        float x = Math.min(0f, dx);
                        v.setTranslationX(x);
                        v.setAlpha(Math.max(0.25f, 1f - Math.abs(x) / (v.getWidth() * 0.9f)));
                        return true;
                    }
                    return false;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (drag[0]) {
                        drag[0] = false;
                        float x = v.getTranslationX();
                        if (ev.getActionMasked() == MotionEvent.ACTION_UP && x < -v.getWidth() * 0.28f) {
                            left[i] = 0;
                            AdhkarData.save(this, cat, left);
                            vibrate(25);
                            v.setClickable(false);
                            v.animate().translationX(-v.getWidth()).alpha(0f).setDuration(200)
                                    .withEndAction(() -> {
                                        list.removeView(v);
                                        updateProgress();
                                        maybeDoneAd();
                                    }).start();
                        } else {
                            v.animate().translationX(0f).alpha(1f).setDuration(180).start();
                        }
                        return true;
                    }
                    return false;
                default:
                    return false;
            }
        });
    }

    private View itemCard(int i) {
        AdhkarData.Item it = items[i];
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(k.dp(18), k.dp(16), k.dp(18), k.dp(14));
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(k.dp(14), k.dp(12), k.dp(14), 0);
        c.setLayoutParams(lp);
        Theme.elev(c, k.dp(2));
        c.setBackground(new RippleDrawable(ColorStateList.valueOf(0x301B5E20), k.glass(22), null));

        if (!it.title.isEmpty()) {
            TextView title = k.arabic(it.title, 17, GOLD_LINE);
            title.setPadding(0, 0, 0, k.dp(8));
            c.addView(title);
        }
        TextView text = k.arabic(it.text, 21, INK);
        text.setLineSpacing(0, 1.45f);
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        c.addView(text);
        addMeaning(c, it);

        if (!it.virtue.isEmpty()) {
            TextView v = k.arabic(it.virtue, 14.5f, MUTED);
            v.setLineSpacing(0, 1.3f);
            v.setTextDirection(View.TEXT_DIRECTION_RTL);
            v.setPadding(k.dp(12), k.dp(8), k.dp(12), k.dp(10));
            v.setBackground(k.rounded(SOFT, 14, 0));
            LinearLayout.LayoutParams vp = k.matchWrap();
            vp.setMargins(0, k.dp(12), 0, 0);
            c.addView(v, vp);
        }

        LinearLayout bottom = k.row();
        bottom.setPadding(0, k.dp(12), 0, 0);
        TextView count = k.title(L.num(left[i]), 18, WHITE);
        count.setGravity(Gravity.CENTER);
        count.setBackground(k.greenGradient(24));
        bottom.addView(count, new LinearLayout.LayoutParams(k.dp(48), k.dp(48)));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(k.dp(16), 0, k.dp(16), 0);
        TextView times = k.strong(it.times == 1 ? L.t("once") : L.f("times", L.num(it.times)), 13, INK);
        info.addView(times);
        if (!it.ref.isEmpty()) {
            TextView ref = k.text(it.ref, 11.5f, MUTED);
            ref.setMaxLines(2);
            info.addView(ref);
        }
        bottom.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        c.addView(bottom);

        c.setOnClickListener(v -> {
            if (left[i] <= 0) return;
            left[i]--;
            AdhkarData.save(this, cat, left);
            count.setText(L.num(left[i]));
            count.animate().cancel();
            count.setScaleX(1.25f);
            count.setScaleY(1.25f);
            count.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
            Prefs.setLastZikr(this, System.currentTimeMillis());
            if (left[i] > 0) {
                vibrate(14);
                return;
            }
            vibrate(60);
            c.setClickable(false);
            float dx = (L.rtl() ? -1 : 1) * c.getWidth() * 0.35f;
            c.animate().alpha(0f).translationX(dx).scaleX(0.94f).scaleY(0.94f).setDuration(240)
                    .withEndAction(() -> {
                        list.removeView(c);
                        updateProgress();
                        maybeDoneAd();
                    }).start();
        });
        enableSwipeAway(c, i);
        return c;
    }

    private boolean doneAdAsked;

    /** After the user finishes the morning/evening list: a thank-you with a polite request, then one ad. */
    private void maybeDoneAd() {
        if (doneAdAsked || (cat != AdhkarData.MORNING && cat != AdhkarData.EVENING)) return;
        if (AdhkarData.doneCount(left) != items.length) return;
        doneAdAsked = true;
        root.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;
            if (AdManager.offer(this, L.t("ad_done"), () -> { })) adAsked = true;
        }, 1400);
    }

    private void updateProgress() {
        int d = AdhkarData.doneCount(left);
        progText.setText(L.f("prog", L.num(d), L.num(items.length)));
        progBar.setProgress(d);
        if (d == items.length && list.getChildCount() == 0) list.addView(doneCard());
    }

    private View doneCard() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(k.dp(20), k.dp(26), k.dp(20), k.dp(24));
        c.setBackground(k.rounded(Theme.ov(0x14), 24, 0xFF9CCB9F));
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(k.dp(14), k.dp(14), k.dp(14), 0);
        c.setLayoutParams(lp);
        c.addView(k.badge("✓", 64));
        TextView t = k.title(L.t("all_done"), 18, GREEN);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, k.dp(14), 0, k.dp(6));
        c.addView(t);
        c.addView(k.arabic("جَزَاكَ اللَّهُ خَيْرًا", 20, GOLD_LINE));
        return c;
    }

    // ================================================== duas (read-only cards)
    private void buildDuas(String file, String title) {
        header(title == null ? L.t("duas_t") : title, null);
        AdhkarData.Item[] duas = AdhkarData.items(this, file);
        if (duas.length == 0) {
            root.addView(k.card("\u2741", L.t("soon"), L.t("duas_soon")));
            return;
        }
        TextView hint = k.text(L.t("dua_copy"), 13, MUTED);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(k.dp(22), k.dp(14), k.dp(22), 0);
        root.addView(hint);
        for (AdhkarData.Item it : duas) {
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(k.dp(18), k.dp(16), k.dp(18), k.dp(14));
            LinearLayout.LayoutParams lp = k.matchWrap();
            lp.setMargins(k.dp(14), k.dp(12), k.dp(14), 0);
            Theme.elev(c, k.dp(2));
            c.setBackground(new RippleDrawable(ColorStateList.valueOf(0x301B5E20), k.glass(22), null));
            if (!it.title.isEmpty()) {
                TextView t = k.title(it.title, 15, GOLD_LINE);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, 0, 0, k.dp(8));
                c.addView(t);
            }
            TextView text = k.arabic(it.text, 21, INK);
            text.setLineSpacing(0, 1.45f);
            text.setTextDirection(View.TEXT_DIRECTION_RTL);
            c.addView(text);
            addMeaning(c, it);
            if (!it.virtue.isEmpty()) {
                TextView v = k.text(it.virtue, 14, MUTED);
                v.setGravity(Gravity.CENTER);
                v.setPadding(k.dp(12), k.dp(8), k.dp(12), k.dp(10));
                v.setBackground(k.rounded(SOFT, 14, 0));
                LinearLayout.LayoutParams vp = k.matchWrap();
                vp.setMargins(0, k.dp(12), 0, 0);
                c.addView(v, vp);
            }
            if (!it.ref.isEmpty()) {
                TextView r = k.text(it.ref, 11.5f, MUTED);
                r.setGravity(Gravity.CENTER);
                r.setPadding(0, k.dp(8), 0, 0);
                c.addView(r);
            }
            c.setOnLongClickListener(v -> {
                android.content.ClipboardManager cm = getSystemService(android.content.ClipboardManager.class);
                if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("dua", it.text));
                android.widget.Toast.makeText(this, L.t("copied"), android.widget.Toast.LENGTH_SHORT).show();
                return true;
            });
            c.setOnClickListener(v -> { });
            root.addView(c, lp);
        }
    }

    // ================================================== 99 names (Allah + 98, as in the book)
    private static String[][] book;

    private String[][] names() {
        if (book == null) {
            try (java.io.InputStream in = getAssets().open("names_book.json")) {
                java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                byte[] b = new byte[4096];
                int n;
                while ((n = in.read(b)) > 0) buf.write(b, 0, n);
                org.json.JSONArray a = new org.json.JSONArray(new String(buf.toByteArray(), "UTF-8"));
                String[][] r = new String[a.length()][2];
                for (int j = 0; j < r.length; j++) {
                    r[j][0] = a.getJSONObject(j).optString("n");
                    r[j][1] = a.getJSONObject(j).optString("m");
                }
                book = r;
            } catch (Exception e) {
                String[][] r = new String[Adhkar.NAMES.length][2];
                for (int j = 0; j < r.length; j++) { r[j][0] = Adhkar.NAMES[j]; r[j][1] = ""; }
                book = r;
            }
        }
        return book;
    }

    /** Isti'adha and basmala, written at the top where the names are read (isti'adha only when asked). */
    private View basmalaBlock(boolean istiadha) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER_HORIZONTAL);
        b.setPadding(k.dp(16), k.dp(16), k.dp(16), k.dp(2));
        if (istiadha) {
            TextView a = k.arabic("\u0623\u064E\u0639\u064F\u0648\u0630\u064F \u0628\u0650\u0627\u0644\u0644\u064E\u0651\u0647\u0650 \u0645\u0650\u0646\u064E \u0627\u0644\u0634\u064E\u0651\u064A\u0652\u0637\u064E\u0627\u0646\u0650 \u0627\u0644\u0631\u064E\u0651\u062C\u0650\u064A\u0645\u0650", 20, GREEN);
            a.setGravity(Gravity.CENTER);
            b.addView(a);
        }
        TextView m = k.arabic("\u0628\u0650\u0633\u0652\u0645\u0650 \u0627\u0644\u0644\u064E\u0651\u0647\u0650 \u0627\u0644\u0631\u064E\u0651\u062D\u0652\u0645\u064E\u0670\u0646\u0650 \u0627\u0644\u0631\u064E\u0651\u062D\u0650\u064A\u0645\u0650", 24, GOLD_LINE);
        m.setGravity(Gravity.CENTER);
        m.setPadding(0, k.dp(6), 0, 0);
        b.addView(m);
        return b;
    }

    private void buildNames() {
        header(L.t("names99"), null);
        root.addView(basmalaBlock(true));
        TextView sub = k.text(L.t("names_s"), 14, MUTED);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(k.dp(20), k.dp(16), k.dp(20), k.dp(4));
        root.addView(sub);
        root.addView(namesIntro());
        root.addView(AnnounceAlarm.toggleRow(this, AnnounceAlarm.ASMA_AM, MUTED));
        String[][] all = names();
        int cols = 3;
        LinearLayout row = null;
        for (int i = 0; i < all.length; i++) {
            if (i % cols == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                // the names always run from the right, in every language
                row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                LinearLayout.LayoutParams rp = k.matchWrap();
                rp.setMargins(k.dp(12), k.dp(8), k.dp(12), 0);
                root.addView(row, rp);
            }
            row.addView(nameCell(i, all[i][0], all[i][1]), cellParams());
        }
        int rest = all.length % cols;
        if (rest != 0) for (int j = rest; j < cols; j++) row.addView(new View(this), cellParams());
    }

    private LinearLayout.LayoutParams cellParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
        lp.setMargins(k.dp(4), 0, k.dp(4), 0);
        return lp;
    }

    private View nameCell(int i, String arabic, String meaning) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setMinimumHeight(k.dp(112));
        c.setPadding(k.dp(6), k.dp(8), k.dp(6), k.dp(8));
        c.setBackground(k.glass(20));
        TextView n = k.strong(L.num(i + 1), 11, GOLD_LINE);
        n.setGravity(Gravity.CENTER);
        c.addView(n);
        TextView name = k.arabic(arabic, arabic.length() > 14 ? 15 : 20, GREEN);
        name.setTextDirection(View.TEXT_DIRECTION_RTL);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, k.dp(2), 0, 0);
        c.addView(name);
        if (!meaning.isEmpty()) {
            TextView mt = k.text(meaning, 11, MUTED);
            mt.setGravity(Gravity.CENTER);
            mt.setTextDirection(View.TEXT_DIRECTION_RTL);
            mt.setPadding(0, k.dp(3), 0, 0);
            c.addView(mt);
        }
        return c;
    }

    /** Evidence from the Qur'an and Sunnah, from the book; folded until the title is tapped. */
    private View namesIntro() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(k.dp(16), k.dp(12), k.dp(16), k.dp(12));
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(k.dp(14), k.dp(10), k.dp(14), 0);
        card.setLayoutParams(lp);
        card.setBackground(k.glass(22));

        TextView head = k.title("📖  " + L.t("an_evidence") + "  ▾", 16, GREEN);
        head.setGravity(Gravity.CENTER);
        card.addView(head);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(View.GONE);
        card.addView(body);
        introBlock(body, "وَلِلَّهِ الْأَسْمَاءُ الْحُسْنَىٰ فَادْعُوهُ بِهَا", "[الأعراف: ۱۸۰]",
                "ژباړه: او ښه نومونه یوازې د الله لره دي، نو الله په هغو ښو نومونو سره ر بولئ!\n\nتفسیر: الله تر ټولو ښکلي او غوره نومونه لري، چې په بهترینو معناوو او صفاتو دلالت کوي، نو کله چې غواړئ له الله څخه کوم څه شي وغواړئ، نو د دعاء په وخت کې ورته په همدغو نومونو اواز کوئ.\n\n• که د بخښنې غوښتنه کوئ، نو د «الغفار» په نوم ورته فریاد کوئ: يَا غَفَّارُ اغْفِرْ لِي. ژباړه: ای بخښونکيه ذاته، ماته بخښنه وکړه.\n• که د رحم غوښتنه کوئ، نو د «الرحمن» په نوم ورته فریاد کوئ: يَا رَحْمَنُ ارْحَمْنِي. ژباړه: ای لوراندې او مهربانه ذاته، پر ما رحم وکړه.");
        introBlock(body, "سُبْحَانَكَ لَا إِلَهَ إِلَّا أَنْتَ، اغْفِرْ لِي ذَنْبِي، وَأَصْلِحْ لِي عَمَلِي، إِنَّكَ تَغْفِرُ الذُّنُوبَ لِمَنْ تَشَاءُ، وَأَنْتَ الْغَفُورُ الرَّحِيمُ. يَا غَفَّارُ اغْفِرْ لِي، يَا تَوَّابُ تُبْ عَلَيَّ، يَا رَحْمَنُ ارْحَمْنِي، يَا عَفُوُّ اعْفُ عَنِّي، يَا رَءُوفُ ارْأَفْ بِي",
                "المعجم الكبير للطبراني (۲/۱۳۳)",
                "امام طبراني رحمه الله له عبد الله ابن مسعود رضي الله عنه څخه همدغه ډول دعا را نقلوي.");
        introBlock(body, "إِنَّ لِلَّهِ تِسْعَةً وَتِسْعِينَ اسْمًا مَنْ أَحْصَاهَا دَخَلَ الْجَنَّةَ", "[متفق علیه]",
                "رسول الله ﷺ په یوه حدیث شریف کې فرمايي. ژباړه: الله ﷻ لره ۹۹ نومونه دي، که چا دا نومونه یاد کړل، جنت ته به داخل سي.");
        introBlock(body, "أَيْ مَنْ حَفِظَهَا، وَفَهِمَ مَعَانِيَهَا وَمَدْلُولَهَا، وَأَثْنَى عَلَى اللَّهِ بِهَا، وَسَأَلَهُ بِهَا، وَاعْتَقَدَهَا دَخَلَ الْجَنَّةَ",
                "وهب القحطاني رحمه الله — شرح أسماء الله الحسنى في ضوء الكتاب والسنة (ص: ۵)",
                "ژباړه: یعنی که چا یاد کړل، په معنی یې ځان پوه کړ، او الله ﷻ یې په همدې نومونو یادوي، دعا یې په همدغو نومونو کول او عقیده یې ورباندې لرل؛ نو جنت ته به داخل سي.\n\nنو هر مسلمان باید دا مبارک نومونه یاد کړي، په ترجمه یې ځان پوه کړي او په خپلو دعاګانو کې په همدغو نومونو الله ﷻ را وبولي او خپلې غوښتنې ورڅخه وغواړي.");

        head.setOnClickListener(v -> {
            boolean open = body.getVisibility() == View.VISIBLE;
            body.setVisibility(open ? View.GONE : View.VISIBLE);
            head.setText("📖  " + L.t("an_evidence") + (open ? "  ▾" : "  ▴"));
        });
        return card;
    }

    private void introBlock(LinearLayout body, String arabic, String ref, String ps) {
        TextView z = k.arabic(arabic, 19, INK);
        z.setLineSpacing(0, 1.4f);
        z.setTextDirection(View.TEXT_DIRECTION_RTL);
        z.setPadding(0, k.dp(14), 0, 0);
        body.addView(z);
        TextView r = k.text(ref, 11.5f, MUTED);
        r.setGravity(Gravity.CENTER);
        r.setPadding(0, k.dp(4), 0, 0);
        body.addView(r);
        TextView m = k.text(ps, 13.5f, MUTED);
        m.setLineSpacing(0, 1.3f);
        m.setTextDirection(View.TEXT_DIRECTION_RTL);
        m.setPadding(0, k.dp(6), 0, k.dp(4));
        body.addView(m);
    }

    // ================================================== helpers
    private void vibrate(long ms) {
        Vibrator v = getSystemService(Vibrator.class);
        if (v == null || !v.hasVibrator()) return;
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            v.vibrate(ms);
        }
    }

    /** Small meaning text under the Arabic, in the app language. */
    private void addMeaning(LinearLayout c, AdhkarData.Item it) {
        if (it.meaning == null || it.meaning.isEmpty()) return;
        TextView m = k.text(it.meaning, 13, MUTED);
        m.setLineSpacing(0, 1.3f);
        m.setPadding(0, k.dp(10), 0, 0);
        c.addView(m);
    }
}
