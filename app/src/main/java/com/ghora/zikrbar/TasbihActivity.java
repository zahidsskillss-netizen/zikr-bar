package com.ghora.zikrbar;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Bitmap;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import static com.ghora.zikrbar.Kit.*;

/**
 * The tasbih inside the app: the chosen dhikr on top (swipe left or right to change it), a row of all
 * adhkar, a curved goal picker (7, 10, 33 …) and a large area that counts every tap.
 */
public class TasbihActivity extends Activity {


    static int D_BG = 0xFF0D1B18, D_BG2 = 0xFF0F2B27, D_CARD = 0xFF1A2724, D_HEAD = 0xFF0F2A1C;
    static int D_TEXT = Theme.ov(0xFF), D_MUTED = Theme.ov(0x99), D_ACCENT = 0xFF63D3A0, D_GOLD = 0xFFE9C46A;
    static final int[] GOALS = {3, 7, 10, 20, 30, 33, 41, 70, 99, 100, 200, 300, 313, 500, 1000, 0};
    static final String EXTRA_PHRASE = "phrase", EXTRA_GOAL = "goal";

    private Kit k;
    private List<String> list;
    private int idx;
    private FitText dhikr;
    private TextView sub;
    private LinearLayout chips;
    private HorizontalScrollView chipScroll;
    private View counter;
    private Runnable pulser;
    private boolean space;
    private android.media.MediaPlayer music;
    private TextView vibBtn, sndBtn, musBtn;

    private SharedPreferences sp() {
        return getSharedPreferences("tasbih_app", Context.MODE_PRIVATE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        L.init(this);
        k = new Kit(this);
        Theme.darkWindow(this);
        list = Prefs.list(this);
        idx = Math.floorMod(sp().getInt("idx", 0), list.size());
        space = sp().getBoolean("space", true);
        String ph = getIntent().getStringExtra(EXTRA_PHRASE);
        if (ph != null) { // opened from a virtue card: this dhikr, with the chosen goal, counting from zero
            int goalNew = getIntent().getIntExtra(EXTRA_GOAL, 0);
            getIntent().removeExtra(EXTRA_PHRASE);
            int at = list.indexOf(ph);
            if (at < 0) {
                list.add(ph);
                Prefs.setList(this, list);
                list = Prefs.list(this);
                at = Math.max(0, list.indexOf(ph));
            }
            idx = at;
            sp().edit().putInt("idx", idx).putInt("goal", goalNew > 0 ? goalNew : goal())
                    .putInt("c_" + key(), 0).apply();
        }
        Sfx.prepare(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.addView(header());
        root.addView(dhikrCard());
        root.addView(chipRow());

        TextView goalT = k.title(L.t("goal_set"), 18, D_TEXT);
        goalT.setGravity(Gravity.CENTER);
        goalT.setPadding(0, k.dp(8), 0, 0);
        root.addView(goalT);
        GoalArc arc = new GoalArc(this);
        root.addView(arc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, k.dp(92)));

        if (space) {
            SpaceCounter sc = new SpaceCounter(this);
            counter = sc;
            pulser = sc::pulse;
        } else {
            CounterView cv = new CounterView(this);
            counter = cv;
            pulser = cv::pulse;
        }
        root.addView(counter, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(brandStrip());
        if (space) {
            android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
            frame.addView(new SpaceBackground(this), new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT, android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
            frame.addView(root, new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT, android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
            setContentView(BottomNav.wrap(this, frame, BottomNav.TASBIH));
        } else {
            setContentView(BottomNav.wrap(this, root, BottomNav.TASBIH));
        }
        select(idx, 0);
    }

    // ---------------------------------------------------------------- header
    private View header() {
        LinearLayout h = k.row();
        h.setBackgroundColor(space ? 0x66000000 : D_HEAD);
        h.setPadding(k.dp(8), k.dp(10), k.dp(8), k.dp(10));
        TextView back = icon(L.rtl() ? "→" : "←", v -> finish());
        h.addView(back);
        TextView t = k.title(L.t("tasbih_t"), 20, D_TEXT);
        t.setSingleLine(true);
        t.setPadding(k.dp(8), 0, k.dp(8), 0);
        h.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        h.addView(icon("\u21C5", v -> ListEditor.dialog(this, k, this::recreate)));
        h.addView(icon("↻", v -> confirmReset()));
        vibBtn = icon("📳", v -> {
            sp().edit().putBoolean("vib", !vib()).apply();
            paintToggles();
        });
        h.addView(vibBtn);
        sndBtn = icon("🔊", v -> {
            sp().edit().putBoolean("snd", !snd()).apply();
            paintToggles();
        });
        h.addView(sndBtn);
        musBtn = icon("🎵", v -> {
            sp().edit().putBoolean("music", !music()).apply();
            paintToggles();
            if (music()) startMusic(); else stopMusic();
        });
        if (space) h.addView(musBtn);
        if (space) h.addView(icon("\uD83C\uDFA8", v -> pickDesign()));
        h.addView(icon(space ? "🕋" : "🌌", v -> {
            sp().edit().putBoolean("space", !space).apply();
            recreate();
        }));
        paintToggles();
        return h;
    }

    private TextView icon(String glyph, View.OnClickListener l) {
        TextView b = new TextView(this);
        b.setText(glyph);
        b.setTextSize(22);
        b.setTextColor(D_TEXT);
        b.setGravity(Gravity.CENTER);
        b.setBackground(k.rounded(Theme.ov(0x14), 14, 0));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(k.dp(34), k.dp(34));
        lp.setMarginStart(k.dp(2));
        b.setTextSize(19);
        b.setLayoutParams(lp);
        return b;
    }

    private boolean vib() {
        return sp().getBoolean("vib", true);
    }

    private boolean snd() {
        return sp().getBoolean("snd", true);
    }

    private boolean music() {
        return sp().getBoolean("music", true);
    }

    private void startMusic() {
        if (!space || !music()) return;
        try {
            if (music == null) {
                music = android.media.MediaPlayer.create(this, R.raw.ambient);
                if (music == null) return;
                music.setLooping(true);
                music.setVolume(0.55f, 0.55f);
            }
            if (!music.isPlaying()) music.start();
        } catch (RuntimeException ignored) {
        }
    }

    private void stopMusic() {
        try {
            if (music != null && music.isPlaying()) music.pause();
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        startMusic();
    }

    @Override
    protected void onPause() {
        stopMusic();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (music != null) {
            try {
                music.release();
            } catch (RuntimeException ignored) {
            }
            music = null;
        }
        Sfx.release();
        super.onDestroy();
    }

    private void paintToggles() {
        vibBtn.setAlpha(vib() ? 1f : 0.35f);
        sndBtn.setText(snd() ? "🔊" : "🔇");
        sndBtn.setAlpha(snd() ? 1f : 0.5f);
        if (musBtn != null) musBtn.setAlpha(music() ? 1f : 0.35f);
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setMessage(L.t("tas_reset_q"))
                .setPositiveButton(L.t("tas_reset"), (d, w) -> {
                    sp().edit().putInt("c_" + key(), 0).putInt("r_" + key(), 0).apply();
                    refresh();
                })
                .setNegativeButton(L.t("cancel"), null)
                .show();
    }

    // ---------------------------------------------------------------- the app's name
    /** The name in English and Pashto, the logo and where to find it: seen in every screenshot or video of this page. */
    private View brandStrip() {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.HORIZONTAL);
        s.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        s.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xF0123A28, 0xF00B2419});
        bg.setCornerRadius(k.dp(21));
        bg.setStroke(k.dp(1.4f), 0xFFE9C46A);
        s.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, k.dp(42));
        lp.setMargins(k.dp(12), k.dp(2), k.dp(12), k.dp(6));
        s.setLayoutParams(lp);

        s.addView(brandName("Zikr Yad", android.graphics.Typeface.DEFAULT_BOLD, 17), k.weight());

        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setBackground(k.rounded(0, 8, 0));
        logo.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        logo.setClipToOutline(true);
        s.addView(logo, new LinearLayout.LayoutParams(k.dp(32), k.dp(32)));

        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(k.dp(9), 0, k.dp(10), 0);
        b.setBackground(k.rounded(0xFF000000, 8, 0x66FFFFFF));
        TextView play = fixed("\u25B6\uFE0E", 15, 0xFF63D3A0);
        play.setPadding(0, 0, k.dp(6), 0);
        b.addView(play);
        LinearLayout two = new LinearLayout(this);
        two.setOrientation(LinearLayout.VERTICAL);
        two.addView(fixed("SEARCH ON", 7, 0xCCFFFFFF));
        two.addView(fixed("Google Play", 13, 0xFFFFFFFF));
        b.addView(two);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, k.dp(32));
        bl.setMarginStart(k.dp(6));
        s.addView(b, bl);

        s.addView(brandName("ذکر یاد", k.titr, 18), k.weight());
        return s;
    }

    private TextView brandName(String name, android.graphics.Typeface f, float dp) {
        TextView t = fixed(name, dp, 0xFFFFE9A8);
        t.setTypeface(f);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** One line whose size does not follow the phone's font size, so the strip always fits. */
    private TextView fixed(String s, float dp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, k.dp(dp));
        t.setTextColor(color);
        t.setSingleLine(true);
        t.setIncludeFontPadding(false);
        return t;
    }

    // ---------------------------------------------------------------- dhikr card
    private View dhikrCard() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(k.dp(12), k.dp(6), k.dp(12), k.dp(6));
        if (!space) {
            c.setBackground(k.glass(26));
            Theme.elev(c, k.dp(6));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, k.dp(136));
        lp.setMargins(k.dp(16), k.dp(6), k.dp(16), 0);
        c.setLayoutParams(lp);
        dhikr = new FitText(this, k.dp(30), D_TEXT);
        c.addView(dhikr, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        if (space) dhikr.setShadow(k.dp(8), 0xAA000000);
        sub = k.strong("", 13, D_MUTED);
        sub.setGravity(Gravity.CENTER);
        c.addView(sub);

        // swipe left = next dhikr, swipe right = previous
        final float[] downX = new float[1];
        c.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) downX[0] = e.getX();
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX[0];
                if (Math.abs(dx) > k.dp(60)) select(idx + (dx < 0 ? 1 : -1), dx < 0 ? -1 : 1);
            }
            return true;
        });
        return c;
    }

    private View chipRow() {
        chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setClipToPadding(false);
        chipScroll.setPadding(k.dp(12), 0, k.dp(12), 0);
        chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < list.size(); i++) {
            final int n = i;
            FitText t = new FitText(this, k.dp(17), D_ACCENT);
            t.setText(list.get(i));
            t.setPadding(k.dp(10), k.dp(4), k.dp(10), k.dp(4));
            t.setOnClickListener(v -> select(n, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(k.dp(136), k.dp(76));
            lp.setMargins(k.dp(5), 0, k.dp(5), 0);
            chips.addView(t, lp);
        }
        chipScroll.addView(chips);
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(0, k.dp(8), 0, 0);
        chipScroll.setLayoutParams(lp);
        return chipScroll;
    }

    private void select(int i, int dir) {
        idx = Math.floorMod(i, list.size());
        sp().edit().putInt("idx", idx).apply();
        for (int j = 0; j < chips.getChildCount(); j++) {
            boolean sel = j == idx;
            if (Theme.glass) {
                GradientDrawable cg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, sel
                        ? new int[]{Kit.GREEN2, Kit.DARK}
                        : Theme.dark ? new int[]{0xFF1B2F33, 0xFF10201F}
                        : Theme.id == Theme.NOOR ? new int[]{0xFFFFFDF1, 0xFFF7F0CD} : new int[]{0xFFFFFFFF, 0xFFFBF5DC});
                cg.setCornerRadius(k.dp(22));
                cg.setStroke(k.dp(sel ? 2.2f : 1.8f), Theme.id == Theme.NOOR ? 0xFFE3B53A : Kit.GOLD_LINE);
                chips.getChildAt(j).setBackground(cg);
                ((FitText) chips.getChildAt(j)).setTextColor(sel ? 0xFFFFF0B0 : (Theme.dark ? 0xFFEFFFFC : Kit.INK));
                continue;
            }
            chips.getChildAt(j).setBackground(k.rounded(sel ? Theme.ov(0x33) : D_CARD, 20, sel ? D_GOLD : Theme.ov(0x10)));
            ((FitText) chips.getChildAt(j)).setTextColor(sel ? D_GOLD : D_ACCENT);
        }
        View chip = chips.getChildAt(idx);
        chipScroll.post(() -> chipScroll.smoothScrollTo(Math.max(0, chip.getLeft() - (chipScroll.getWidth() - chip.getWidth()) / 2), 0));
        String text = list.get(idx);
        dhikr.setText(text);
        if (dir != 0) {
            dhikr.setTranslationX(-dir * k.dp(90));
            dhikr.setAlpha(0f);
            dhikr.animate().translationX(0).alpha(1f).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
        }
        refresh();
    }

    // ---------------------------------------------------------------- counting
    private String key() {
        return Integer.toHexString(list.get(idx).hashCode());
    }

    int count() {
        return sp().getInt("c_" + key(), 0);
    }

    int rounds() {
        return sp().getInt("r_" + key(), 0);
    }

    int total() {
        return sp().getInt("t_" + key(), 0);
    }

    int goal() {
        return sp().getInt("goal", 33);
    }

    void setGoal(int g) {
        sp().edit().putInt("goal", g).apply();
        refresh();
    }

    void tap() {
        int c = count() + 1, r = rounds(), g = goal();
        boolean reached = g > 0 && c >= g;
        if (reached) {
            c = 0;
            r++;
        }
        sp().edit().putInt("c_" + key(), c).putInt("r_" + key(), r).putInt("t_" + key(), total() + 1).apply();
        Prefs.setLastZikr(this, System.currentTimeMillis());
        if (vib()) vibrate(reached ? 300 : 18);
        if (snd()) {
            if (reached) Sfx.chime(); else Sfx.bead();
        }
        if (reached) Toast.makeText(this, L.t("goal_done"), Toast.LENGTH_SHORT).show();
        refresh();
        if (pulser != null) pulser.run();
    }

    private void refresh() {
        int g = goal();
        String goalS = g > 0 ? L.num(g) : "∞";
        sub.setText(L.f("tas_line", L.num(count()), goalS, L.num(total())));
        if (counter != null) counter.invalidate();
    }

    private void vibrate(long ms) {
        Vibrator v = getSystemService(Vibrator.class);
        if (v == null || !v.hasVibrator()) return;
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            v.vibrate(ms);
        }
    }

    float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    // ================================================================ goal picker on a curve
    final class GoalArc extends View {
        private final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float offset;
        private float downX, lastX;
        private boolean moved;
        private ValueAnimator snap;

        GoalArc(Context c) {
            super(c);
            num.setTypeface(k.strong);
            num.setTextAlign(Paint.Align.CENTER);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(k.dp(1.5f));
            line.setColor(Theme.ov(0x40));
            int g = goal();
            for (int i = 0; i < GOALS.length; i++) if (GOALS[i] == g) offset = i;
        }

        private float spacing() {
            return getWidth() / 4.2f;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2f;
            Path p = new Path();
            p.moveTo(0, h * 0.98f);
            p.quadTo(cx, h * 0.48f, w, h * 0.98f);
            c.drawPath(p, line);
            for (int i = 0; i < GOALS.length; i++) {
                float dx = (i - offset) * spacing();
                float t = dx / (w / 2f);
                if (Math.abs(t) > 1.25f) continue;
                float y = h * 0.52f + t * t * h * 0.32f;
                float focus = Math.max(0f, 1f - Math.abs(i - offset));
                num.setTextSize(sp(22 + 12 * focus));
                num.setColor(focus > 0.5f ? D_TEXT : Theme.ov(0xCC));
                num.setAlpha((int) (255 * Math.max(0.25f, 1f - 0.55f * Math.abs(t))));
                c.save();
                c.rotate(t * 22f, cx + dx, y);
                c.drawText(GOALS[i] > 0 ? L.num(GOALS[i]) : "∞", cx + dx, y, num);
                c.restore();
                if (focus > 0.5f) {
                    num.setTextSize(sp(10));
                    num.setColor(D_GOLD);
                    c.drawCircle(cx + dx, y + k.dp(9), k.dp(2.5f), num);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    if (snap != null) snap.cancel();
                    downX = lastX = e.getX();
                    moved = false;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(e.getX() - downX) > k.dp(6)) moved = true;
                    offset -= (e.getX() - lastX) / spacing();
                    offset = Math.max(0, Math.min(GOALS.length - 1, offset));
                    lastX = e.getX();
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float target = Math.round(offset);
                    if (!moved) target = Math.max(0, Math.min(GOALS.length - 1,
                            Math.round(offset + (e.getX() - getWidth() / 2f) / spacing())));
                    animateTo(target);
                    return true;
            }
            return super.onTouchEvent(e);
        }

        private void animateTo(float target) {
            snap = ValueAnimator.ofFloat(offset, target);
            snap.setDuration(220);
            snap.setInterpolator(new DecelerateInterpolator());
            snap.addUpdateListener(a -> {
                offset = (float) a.getAnimatedValue();
                invalidate();
            });
            snap.start();
            int g = GOALS[(int) target];
            if (g != goal()) {
                setGoal(g);
                if (vib()) vibrate(10);
            }
        }
    }

    // ================================================================ big tap area
    final class CounterView extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float press;
        private ValueAnimator anim;

        CounterView(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeCap(Paint.Cap.ROUND);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTypeface(k.strong);
        }

        void pulse() {
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofFloat(1f, 0f);
            anim.setDuration(380);
            anim.addUpdateListener(a -> {
                press = (float) a.getAnimatedValue();
                invalidate();
            });
            anim.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2f;
            // curved lighter panel
            Path bg = new Path();
            bg.moveTo(0, h * 0.14f);
            bg.quadTo(cx, -h * 0.06f, w, h * 0.14f);
            bg.lineTo(w, h);
            bg.lineTo(0, h);
            bg.close();
            fill.setShader(new LinearGradient(0, 0, 0, h, Theme.ov(0x1A), Theme.ov(0x05), Shader.TileMode.CLAMP));
            c.drawPath(bg, fill);
            fill.setShader(null);

            float cy = h * 0.54f;
            float r = Math.min(w, h) * 0.30f;

            // tap ripple
            if (press > 0) {
                fill.setColor(D_ACCENT);
                fill.setAlpha((int) (60 * press));
                c.drawCircle(cx, cy, r * (1.25f - 0.15f * press), fill);
            }

            // progress towards the goal
            int g = goal();
            ring.setStrokeWidth(k.dp(5));
            ring.setColor(Theme.ov(0x1F));
            RectF oval = new RectF(cx - r * 1.18f, cy - r * 1.18f, cx + r * 1.18f, cy + r * 1.18f);
            c.drawArc(oval, 0, 360, false, ring);
            if (g > 0) {
                ring.setColor(D_GOLD);
                c.drawArc(oval, -90, 360f * count() / g, false, ring);
            }

            // fingerprint lines
            ring.setStrokeWidth(k.dp(3.2f));
            ring.setColor(Theme.ov(0x3D));
            for (int i = 0; i < 6; i++) {
                float rr = r * (0.28f + i * 0.13f);
                RectF o = new RectF(cx - rr * 0.82f, cy - rr, cx + rr * 0.82f, cy + rr);
                float start = 200 + (i % 2) * 18 - i * 4;
                c.drawArc(o, start, 150 - i * 6, false, ring);
                c.drawArc(o, start + 175 - i * 3, 90 + i * 9, false, ring);
            }

            // number
            text.setColor(D_TEXT);
            text.setTextSize(r * (count() > 999 ? 0.62f : 0.9f));
            Paint.FontMetrics fm = text.getFontMetrics();
            c.drawText(L.num(count()), cx, cy - (fm.ascent + fm.descent) / 2f, text);

            text.setTextSize(sp(13));
            text.setColor(D_MUTED);
            c.drawText(L.f("tas_rounds", L.num(rounds())), cx, Math.min(h - k.dp(14), cy + r * 1.18f + k.dp(30)), text);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                tap();
                return true;
            }
            return e.getAction() == MotionEvent.ACTION_UP || super.onTouchEvent(e);
        }
    }

    // ================================================================ beads on a string, like a real tasbih
    static final int[] DES_RES = {R.drawable.btn_d1, R.drawable.btn_d2, R.drawable.btn_d3, R.drawable.btn_d4,
            R.drawable.btn_d5, R.drawable.btn_d6, R.drawable.btn_d7, R.drawable.btn_d8};
    static final float[][] DES_Q = {
            {0.3751f, 0.4275f, 0.8913f, 0.4275f, 0.8913f, 0.5456f, 0.3751f, 0.5456f},
            {0.4501f, 0.4583f, 0.8773f, 0.4583f, 0.8773f, 0.5474f, 0.4501f, 0.5474f},
            {0.2495f, 0.1172f, 0.6552f, 0.1444f, 0.6451f, 0.2443f, 0.2394f, 0.2171f},
            {0.3080f, 0.0640f, 0.7059f, 0.1177f, 0.6854f, 0.2154f, 0.2875f, 0.1618f},
            {0.4698f, 0.2124f, 0.8580f, 0.1978f, 0.8642f, 0.3046f, 0.4759f, 0.3191f},
            {0.5062f, 0.4532f, 0.8355f, 0.4547f, 0.8343f, 0.5193f, 0.5050f, 0.5178f},
            {0.4244f, 0.0343f, 0.7707f, 0.1040f, 0.7197f, 0.2393f, 0.3734f, 0.1696f},
            {0.4390f, 0.2016f, 0.8508f, 0.1855f, 0.8567f, 0.2980f, 0.4450f, 0.3141f}};
    static final int[] DES_COL = {0xFF46FF82, 0xFFFFBE19, 0xFFFFFFFF, 0xFF5AFF96, 0xFF46FF78, 0xFF96FFD7, 0xFF6EFFAF, 0xFF64FFAA};
    static final float[] DES_AR = {0.5580f, 0.5432f, 0.8146f, 0.8007f, 0.8071f, 0.5158f, 0.7310f, 0.8604f};

    int design() {
        int d = sp().getInt("design", 0);
        return d < 0 || d > 7 ? 0 : d;
    }

    void pickDesign() {
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(k.dp(8), k.dp(8), k.dp(8), k.dp(8));
        final AlertDialog[] dlg = new AlertDialog[1];
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(this);
            for (int q = 0; q < 4; q++) {
                final int idx = r * 4 + q;
                android.widget.ImageView iv = new android.widget.ImageView(this);
                iv.setImageResource(DES_RES[idx]);
                iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                iv.setPadding(k.dp(3), k.dp(3), k.dp(3), k.dp(3));
                iv.setBackground(k.rounded(idx == design() ? 0x55FFE27A : 0x22FFFFFF, 12, idx == design() ? 0xFFFFE27A : 0));
                iv.setOnClickListener(v -> {
                    sp().edit().putInt("design", idx).apply();
                    if (dlg[0] != null) dlg[0].dismiss();
                    recreate();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, k.dp(96), 1);
                lp.setMargins(k.dp(3), k.dp(3), k.dp(3), k.dp(3));
                row.addView(iv, lp);
            }
            grid.addView(row);
        }
        dlg[0] = new AlertDialog.Builder(this).setView(grid).create();
        dlg[0].show();
    }

    final class SpaceCounter extends View {
        private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float slide, plus;
        private ValueAnimator anim;

        private float idle;
        private ValueAnimator idleA;

        SpaceCounter(Context c) {
            super(c);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTypeface(k.strong);
        }

        private final Bitmap[] desBmp = new Bitmap[8];

        Bitmap designBmp(int i) {
            if (desBmp[i] == null) desBmp[i] = android.graphics.BitmapFactory.decodeResource(getResources(), DES_RES[i]);
            return desBmp[i];
        }

        private final boolean[][] SEG = {
                {true, true, true, true, true, true, false}, {false, true, true, false, false, false, false},
                {true, true, false, true, true, false, true}, {true, true, true, true, false, false, true},
                {false, true, true, false, false, true, true}, {true, false, true, true, false, true, true},
                {true, false, true, true, true, true, true}, {true, true, true, false, false, false, false},
                {true, true, true, true, true, true, true}, {true, true, true, true, false, true, true}};

        void drawSeg(Canvas c, String t, float dw, float dh, int col) {
            int n = t.length();
            float cw = dw / n, pad = cw * 0.16f, th = Math.min(cw, dh) * 0.13f;
            float dgh = dh * 0.74f, top = (dh - dgh) / 2f, slant = 0.08f;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int pass = 0; pass < 3; pass++) {
                for (int i = 0; i < n; i++) {
                    int d = t.charAt(i) - '0';
                    float x0 = i * cw + pad, x1 = (i + 1) * cw - pad, y0 = top, y1 = top + dgh, ym = (y0 + y1) / 2f, g2 = th * 0.9f;
                    float[][] SL = {
                            {x0 + g2, y0, x1 - g2, y0}, {x1, y0 + g2, x1, ym - g2 / 2}, {x1, ym + g2 / 2, x1, y1 - g2},
                            {x0 + g2, y1, x1 - g2, y1}, {x0, ym + g2 / 2, x0, y1 - g2}, {x0, y0 + g2, x0, ym - g2 / 2},
                            {x0 + g2, ym, x1 - g2, ym}};
                    for (int q = 0; q < 7; q++) {
                        boolean on = SEG[d][q];
                        if (pass < 2 && !on) continue;
                        if (pass == 2 && on) {
                            continue;
                        }
                        p.setStrokeWidth(pass == 0 ? th * 2.6f : th);
                        int a = pass == 0 ? 0x40 : 0xFF;
                        if (pass == 2) { a = 0x14; p.setStrokeWidth(th); }
                        p.setColor((col & 0x00FFFFFF) | (a << 24));
                        float sk = slant * dgh;
                        c.drawLine(SL[q][0] + sk * (1f - (SL[q][1] - y0) / dgh), SL[q][1], SL[q][2] + sk * (1f - (SL[q][3] - y0) / dgh), SL[q][3], p);
                    }
                }
            }
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            idleA = ValueAnimator.ofFloat(0f, 1f);
            idleA.setDuration(3000);
            idleA.setRepeatCount(ValueAnimator.INFINITE);
            idleA.setInterpolator(new android.view.animation.LinearInterpolator());
            idleA.addUpdateListener(a -> {
                idle = (float) a.getAnimatedValue();
                invalidate();
            });
            idleA.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (idleA != null) idleA.cancel();
            super.onDetachedFromWindow();
        }

        void pulse() {
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofFloat(1f, 0f);
            anim.setDuration(240);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> {
                slide = (float) a.getAnimatedValue();
                plus = slide;
                invalidate();
            });
            anim.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2f;
            float s = w / 15f, stringY = h * 0.10f, sag = h * 0.14f;
            int count = count(), g = goal(), period = g > 0 ? g : 33;
            int n = (int) (w / s / 2f) + 3;

            // the string
            Path path = new Path();
            for (int i = 0; i <= 40; i++) {
                float x = w * i / 40f, t = (x - cx) / (w / 2f);
                float y = stringY + sag * (1f - t * t);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            bp.setStyle(Paint.Style.STROKE);
            bp.setStrokeWidth(k.dp(1.4f));
            bp.setColor(0x88C9DCE8);
            bp.setShader(null);
            c.drawPath(path, bp);
            bp.setStyle(Paint.Style.FILL);

            // beads, from the sides to the middle so the middle one lies on top
            for (int kk = n; kk >= 0; kk--) {
                for (int sgn = 0; sgn < 2; sgn++) {
                    if (sgn == 1 && kk == 0) break;
                    int slot = sgn == 0 ? kk : -kk;
                    float x = cx + (slot + slide) * s;
                    if (x < -s || x > w + s) continue;
                    float t = (x - cx) / (w / 2f);
                    float y = stringY + sag * (1f - t * t);
                    float r = s * (0.32f + 0.2f * (1f - Math.min(1f, t * t)));
                    boolean marker = Math.floorMod(count + slot, period) == 0;
                    int c0 = marker ? 0xFFFFC08A : 0xFFEAF6FF, c1 = marker ? 0xFFE8541C : 0xFF6F8FA3, c2 = marker ? 0xFF7A2406 : 0xFF2F4656;
                    bp.setShader(new RadialGradient(x - r * 0.35f, y - r * 0.4f, r * 1.5f,
                            new int[]{c0, c1, c2}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                    c.drawCircle(x, y, r, bp);
                    bp.setShader(null);
                }
            }

            // halo on the bead that is counted now
            float hy = stringY + sag;
            bp.setStyle(Paint.Style.STROKE);
            bp.setStrokeWidth(k.dp(1.2f));
            bp.setColor(0x66FFFFFF);
            c.drawCircle(cx, hy, s * 0.95f, bp);
            bp.setStyle(Paint.Style.FILL);

            // the tap button: the chosen 3D counter design with a live 7-segment count on its screen
            int di = design();
            Bitmap db = designBmp(di);
            float areaTop = h * 0.285f, areaBot = h - k.dp(34);
            float availH = Math.max(k.dp(80), areaBot - areaTop), availW = w * 0.86f;
            float ar = DES_AR[di];
            float bh = Math.min(availH, availW / ar), bw = bh * ar;
            float ncy = areaTop + availH / 2f;
            float rr = bh / 2f;
            float press = 1f - 0.06f * plus;
            c.save();
            c.scale(press, press, cx, ncy);
            float ox = cx - bw / 2f, oy = ncy - bh / 2f - plus * k.dp(3);
            if (db != null) {
                bp.setStyle(Paint.Style.FILL);
                bp.setShader(null);
                bp.setFilterBitmap(true);
                c.drawBitmap(db, null, new RectF(ox, oy, ox + bw, oy + bh), bp);
                float[] qd = DES_Q[di];
                float[] dst = new float[8];
                for (int i = 0; i < 4; i++) {
                    dst[i * 2] = ox + qd[i * 2] * bw;
                    dst[i * 2 + 1] = oy + qd[i * 2 + 1] * bh;
                }
                float qw = (qd[2] - qd[0]) * ar, qh = qd[7] - qd[1];
                float dh = 100f, dw = dh * qw / qh;
                c.save();
                Matrix mx = new Matrix();
                mx.setPolyToPoly(new float[]{0, 0, dw, 0, dw, dh, 0, dh}, 0, dst, 0, 4);
                c.concat(mx);
                drawSeg(c, String.format(java.util.Locale.US, "%04d", count), dw, dh, DES_COL[di]);
                c.restore();
            }
            c.restore();
            float barY = Math.min(h - k.dp(24), oy + bh + k.dp(8));
            if (g > 0) {
                float bw2 = Math.min(w * 0.5f, k.dp(180));
                bp.setStyle(Paint.Style.FILL);
                bp.setColor(0x33FFFFFF);
                c.drawRoundRect(new RectF(cx - bw2 / 2, barY, cx + bw2 / 2, barY + k.dp(4)), k.dp(2), k.dp(2), bp);
                bp.setColor(0xFFFFE27A);
                c.drawRoundRect(new RectF(cx - bw2 / 2, barY, cx - bw2 / 2 + bw2 * Math.min(1f, count / (float) g), barY + k.dp(4)), k.dp(2), k.dp(2), bp);
            }
            // one small line under the button: goal and rounds
            tp.setColor(0xCCFFFFFF);
            tp.setTextSize(sp(11.5f));
            String info = "/ " + (g > 0 ? L.num(g) : "\u221E") + "   \u00B7   " + L.f("tas_rounds", L.num(rounds()));
            c.drawText(info, cx, Math.min(h - k.dp(6), barY + k.dp(20)), tp);
            if (plus > 0.02f) {
                tp.setColor(0xFFFFE27A);
                tp.setAlpha((int) (255 * plus));
                tp.setTextSize(sp(20));
                c.drawText("+1", cx + rr * 0.7f, ncy - rr * 0.8f - (1f - plus) * k.dp(26), tp);
                tp.setAlpha(255);
                bp.setStyle(Paint.Style.FILL);
                for (int q = 0; q < 10; q++) {
                    double ang = q / 10.0 * 6.2832;
                    float dd = rr * (1.1f + (1f - plus) * 0.7f);
                    bp.setColor(((int) (plus * 230) << 24) | 0xFFE27A);
                    c.drawCircle(cx + (float) Math.cos(ang) * dd, ncy + (float) Math.sin(ang) * dd, k.dp(2.2f) * plus + 1, bp);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                tap();
                return true;
            }
            return e.getAction() == MotionEvent.ACTION_UP || super.onTouchEvent(e);
        }
    }
}
