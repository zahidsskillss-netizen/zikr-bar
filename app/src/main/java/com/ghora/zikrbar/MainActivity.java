package com.ghora.zikrbar;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import static com.ghora.zikrbar.Kit.*;

public class MainActivity extends Activity {

    private static final String AYAH = "فَاذْكُرُونِي أَذْكُرْكُمْ";

    private Kit k;
    private Switch barSwitch, tasbihSwitch, unlockSwitch;
    private TextView currentZk, countText, statBar, statCount, statGoal;
    private Spinner intervalSpinner, tasbihZkSpinner, targetSpinner, reminderSpinner;
    private final List<LinearLayout> tiles = new ArrayList<>();
    private boolean binding;
    private LinearLayout highlightBox;
    /** null on the home page; otherwise which feature this page manages (see SectionActivity). */
    private String section;
    private final java.util.Map<String, TextView> subs = new java.util.HashMap<>();
    private boolean waitingOverlay, waitingUnlock, waitingFace;
    private Switch faceSwitch;
    private static final int REQ_FACE = 7;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        L.init(this);
        k = new Kit(this);
        Theme.window(this);
        section = getIntent().getStringExtra("section");
        if (section == null) setContentView(BottomNav.wrap(this, SupportActivity.withFab(this, build()), BottomNav.HOME));
        else if (section.equals("morepage")) setContentView(BottomNav.wrap(this, AdManager.withBanner(this, build()), BottomNav.MORE));
        else setContentView(AdManager.withBanner(this, build()));
        if (section != null && !section.equals("morepage")) Intro.once(this, section);
        if (section == null) {
            startFlow();
            AdhkarAlarm.scheduleAll(this);
            PrayerAlarm.schedule(this);
            Tasks.scheduleAll(this);
            LearnAlarm.schedule(this);
        }
    }

    private boolean adAsked;

    @Override
    protected void onStart() {
        super.onStart();
        // a new visit begins after the app was away for 10 minutes or more
        if (section == null && System.currentTimeMillis() - AdManager.lastStop > 10 * 60_000L) AdManager.sessionStart = System.currentTimeMillis();
    }

    @Override
    protected void onStop() {
        super.onStop();
        AdManager.lastStop = System.currentTimeMillis();
    }

    @Override
    public void finish() {
        // an ad only when the user leaves the app from the home page (never while working inside it)
        if (section == null && !adAsked && !isFinishing()) {
            adAsked = true;
            if (AdManager.offerOnExit(this, () -> super.finish())) return;
        }
        super.finish();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (builtThemeId != -1 && builtThemeId != Theme.id) { recreate(); return; }
        if (section == null) autoStartBar();
        if (section == null) RateManager.maybeAsk(this);
        if (Prefs.running(this) && !Prefs.sp(this).getBoolean("healthAsked", false)) {
            Prefs.sp(this).edit().putBoolean("healthAsked", true).apply();
            startActivity(new Intent(this, HealthActivity.class));
        }
        if (getIntent().getBooleanExtra("power_on", false)) {
            getIntent().removeExtra("power_on");
            if (!Prefs.running(this)) startBar();
            AnnounceAlarm.barStarted(this);
        }
        if (waitingOverlay) {
            waitingOverlay = false;
            if (Settings.canDrawOverlays(this)) turnTasbihOn();
        }
        if (waitingFace) {
            waitingFace = false;
            if (Settings.canDrawOverlays(this)) requestFace();
        }
        if (waitingUnlock) {
            waitingUnlock = false;
            if (Settings.canDrawOverlays(this)) {
                Prefs.setUnlockPopup(this, true);
                if (!Prefs.running(this)) startBar();
            }
        }
        refresh();
    }

    // =============================== UI ===============================

    private View build() {
        if (section != null) return section.equals("morepage") ? buildMorePage() : buildSection();
        if (true) return buildHome();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(0, 0, 0, k.dp(110));

        root.addView(header());
        root.addView(stats());
        highlightBox = new LinearLayout(this);
        highlightBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(highlightBox, k.matchWrap());
        root.addView(toolsRow());
        TextView words = k.button("\uD83D\uDCD6\u2003" + L.t("sw_title"), false, v -> startActivity(new Intent(this, SalahWordsActivity.class)));
        LinearLayout.LayoutParams wlp = k.matchWrap();
        wlp.setMargins(k.dp(16), k.dp(10), k.dp(16), 0);
        if (L.lang == L.PS) root.addView(words, wlp);
        root.addView(featuresCard());
        TextView support = k.button("\u2764\u2003" + L.t("ad_btn"), false, v -> SupportActivity.open(this));
        LinearLayout.LayoutParams slp = k.matchWrap();
        slp.setMargins(k.dp(16), k.dp(14), k.dp(16), 0);
        root.addView(support, slp);

        TextView credit = k.text(L.t("credit"), 13, MUTED);
        credit.setGravity(Gravity.CENTER);
        credit.setPadding(k.dp(16), k.dp(22), k.dp(16), 0);
        root.addView(credit);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        return scroll;
    }

    // ============================ home list and feature pages ============================

    /** The home page: one small tab for each feature (icon, name and a sample); each opens its own page. */
    private View featuresCard() {
        LinearLayout c = k.card("\u2699", L.t("home_f_t"), L.t("home_f_s"));
        String first = "\u0633\u064F\u0628\u0652\u062D\u064E\u0627\u0646\u064E \u0627\u0644\u0644\u0651\u064E\u0647\u0650";
        try {
            java.util.List<String> l = Prefs.list(this);
            if (!l.isEmpty() && l.get(0) != null && !l.get(0).isEmpty()) first = l.get(0);
        } catch (RuntimeException ignored) {
        }
        // icon, id, title, sample (the adhkar tab comes first, then the tasbih, then the eyes-and-mouth dhikr)
        String[][] f = {
                {"\uD83D\uDCDD", "list", "c_list_t", first},
                {"\uD83D\uDCFF", "tasbih", "c_tas_t", "\u0633\u064F\u0628\u0652\u062D\u064E\u0627\u0646\u064E \u0627\u0644\u0644\u0651\u064E\u0647\u0650 \u0663\u0663"},
                {"\uD83D\uDC44", "face", "c_face_t", "\u0627\u0644\u0652\u062D\u064E\u0645\u0652\u062F\u064F \u0644\u0650\u0644\u0651\u064E\u0647\u0650"},
                {"\uFDF2", "bar", "c_bar_t", "\u0644\u064E\u0627 \u0625\u0650\u0644\u064E\u0647\u064E \u0625\u0650\u0644\u0651\u064E\u0627 \u0627\u0644\u0644\u0651\u064E\u0647\u064F"},
                {"\uD83D\uDD13", "unlock", "c_unl_t", "\u0627\u0644\u0644\u0651\u064E\u0647\u064F \u0623\u064E\u0643\u0652\u0628\u064E\u0631\u064F"},
                {"\uD83D\uDD14", "reminder", "c_rem_t", "\u0641\u064E\u0627\u0630\u0652\u0643\u064F\u0631\u064F\u0648\u0646\u0650\u064A \u0623\u064E\u0630\u0652\u0643\u064F\u0631\u0652\u0643\u064F\u0645\u0652"},
                {"\uD83D\uDCD6", "tilawat", "tl_title", "\u0648\u064E\u0631\u064E\u062A\u0651\u0650\u0644\u0650 \u0627\u0644\u0652\u0642\u064F\u0631\u0652\u0622\u0646\u064E"},
                {L.num(99), "names", "names99", "\u0627\u0644\u0631\u0651\u064E\u062D\u0652\u0645\u064E\u0670\u0646\u064F \u0627\u0644\u0631\u0651\u064E\u062D\u0650\u064A\u0645\u064F"},
                {"\u2705", "tasks", "tk_tile", "\u0648\u064E\u0623\u064E\u0642\u0650\u064A\u0645\u064F\u0648\u0627 \u0627\u0644\u0635\u0651\u064E\u0644\u064E\u0627\u0629\u064E"},
                {"\u2699\uFE0F", "more", "c_more_t", "\u0631\u064E\u0628\u0651\u064E\u0646\u064E\u0627 \u062A\u064E\u0642\u064E\u0628\u0651\u064E\u0644\u0652 \u0645\u0650\u0646\u0651\u064E\u0627"}};
        for (int i = 0; i < f.length; i += 2) {
            LinearLayout line = k.row();
            for (int j = 0; j < 2; j++) {
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
                tp.setMargins(k.dp(3), k.dp(3), k.dp(3), k.dp(3));
                if (i + j < f.length) {
                    String[] t = f[i + j];
                    line.addView(sectionTile(t[0], t[1], L.t(t[2]), t[3]), tp);
                } else {
                    line.addView(new View(this), tp);
                }
            }
            c.addView(line, k.topMargin(i == 0 ? 8 : 0));
        }
        return c;
    }

    private View sectionTile(String glyph, String id, String title, String sample) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.HORIZONTAL);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(k.dp(8), k.dp(8), k.dp(8), k.dp(8));
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x201B5E20), k.rounded(0x14FFFFFF, 16, 0x22000000), null));
        TextView badge = k.badge(glyph, 38);
        t.addView(badge);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPaddingRelative(k.dp(8), 0, 0, 0);
        TextView n = k.strong(title, 12.5f, INK);
        n.setMaxLines(1);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(n);
        TextView ex = k.arabic(sample, 12, MUTED);
        ex.setTextDirection(View.TEXT_DIRECTION_RTL);
        ex.setGravity(Gravity.START);
        ex.setMaxLines(1);
        ex.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(ex);
        TextView s = k.text("", 10.5f, MUTED);
        s.setMaxLines(1);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        s.setVisibility(View.GONE);
        col.addView(s);
        t.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        subs.put(id, s);
        t.setOnClickListener(v -> {
            if (id.equals("tilawat")) startActivity(new Intent(this, TilawatActivity.class));
            else if (id.equals("tasks")) startActivity(new Intent(this, TasksActivity.class));
            else if (id.equals("names")) startActivity(new Intent(this, AdhkarActivity.class).putExtra(AdhkarActivity.EXTRA_TAB, AdhkarData.NAMES));
            else startActivity(new Intent(this, SectionActivity.class).putExtra("section", id));
        });
        return t;
    }

    private void setSub(String id, String text, int color) {
        TextView s = subs.get(id);
        if (s == null) return;
        s.setText(text);
        s.setTextColor(color);
        s.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** A page that manages one feature (opened from the home page). */
    private View buildSection() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(0, 0, 0, k.dp(32));

        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setPadding(k.dp(18), k.dp(14), k.dp(18), k.dp(22));
        h.setBackground(k.headerBackground());
        TextView back = k.strong((L.rtl() ? "\u2192  " : "\u2190  ") + L.t("back"), 14, 0xE6FFFFFF);
        back.setPaddingRelative(k.dp(14), k.dp(6), k.dp(16), k.dp(8));
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), k.rounded(0x26FFFFFF, 18, 0x40FFFFFF), null));
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.gravity = Gravity.START;
        h.addView(back, bp);
        root.addView(h);

        switch (section) {
            case "bar": root.addView(statusCard()); break;
            case "tasbih": root.addView(tasbihCard()); break;
            case "face": root.addView(faceCard()); break;
            case "unlock": root.addView(unlockCard()); break;
            case "reminder": root.addView(periodicCard()); root.addView(reminderCard()); break;
            case "list": root.addView(listCard()); break;
            default: root.addView(moreCard()); break;
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        return scroll;
    }

    private View header() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setGravity(Gravity.CENTER_HORIZONTAL);
        h.setPadding(k.dp(14), k.dp(12), k.dp(14), k.dp(54));
        h.setBackground(k.headerBackground());

        // top bar: language chip + share
        LinearLayout top = k.row();
        TextView lang = k.strong("◐  " + L.NAMES[L.lang] + "  ▾", 13.5f, WHITE);
        lang.setPadding(k.dp(14), k.dp(6), k.dp(14), k.dp(8));
        lang.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), k.rounded(0x26FFFFFF, 18, 0x40FFFFFF), null));
        lang.setOnClickListener(v -> chooseLanguage());
        top.addView(lang);
        TextView theme = k.strong("\u2726", 15f, WHITE);
        theme.setPadding(k.dp(14), k.dp(6), k.dp(14), k.dp(8));
        theme.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), k.rounded(0x26FFFFFF, 18, 0x40FFFFFF), null));
        theme.setOnClickListener(v -> chooseTheme());
        LinearLayout.LayoutParams thp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        thp.setMarginStart(k.dp(8));
        top.addView(theme, thp);
        View spacer = new View(this);
        top.addView(spacer, k.weight());
        TextView share = k.strong("↗ " + L.t("share"), 11.5f, GOLD);
        share.setPadding(k.dp(10), k.dp(6), k.dp(10), k.dp(8));
        share.setSingleLine(true);
        share.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), k.rounded(0x1A000000, 18, 0x66F3E3A5), null));
        share.setOnClickListener(v -> InfoActivity.share(this));
        top.addView(share);
        powerChip = new PowerButton(this);
        powerChip.setContentDescription(L.t("bar_power"));
        powerChip.setOnClickListener(v -> {
            if (Prefs.running(this)) stopBar(); else startBar();
            refresh();
        });
        LinearLayout.LayoutParams pcp = new LinearLayout.LayoutParams(k.dp(46), k.dp(46));
        pcp.setMarginStart(k.dp(8));
        top.addView(powerChip, pcp);
        paintPower();
        h.addView(top, k.matchWrap());

        h.addView(adhkarRow());

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        brand.setGravity(Gravity.CENTER_VERTICAL | Gravity.CENTER_HORIZONTAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        logo.setBackground(k.rounded(0x00000000, 9, 0));
        logo.setClipToOutline(true);
        brand.addView(logo, new LinearLayout.LayoutParams(k.dp(34), k.dp(34)));
        TextView title = k.title(L.t("app_name"), 20, WHITE);
        title.setPadding(k.dp(8), 0, k.dp(8), 0);
        title.setSingleLine(true);
        brand.addView(title);
        TextView ayah = k.arabic(AYAH, 13, 0xE6FFFFFF);
        ayah.setSingleLine(true);
        brand.addView(ayah);
        h.addView(brand, k.topMargin(10));
        return h;
    }

    private PowerButton powerChip;

    /** The quick on/off chip at the left of the top bar. */
    private void paintPower() {
        if (powerChip == null) return;
        powerChip.setOn(Prefs.running(this));
    }

    /** A round power button (drawn icon, glows green when the status-bar zikr is on). */
    static final class PowerButton extends View {
        private boolean on;
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        PowerButton(android.content.Context c) {
            super(c);
            setClickable(true);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        void setOn(boolean v) {
            on = v;
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas c) {
            float w = getWidth(), cx = w / 2, r = w / 2 - w * 0.08f;
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setShader(new android.graphics.RadialGradient(cx - r * 0.3f, cx - r * 0.4f, r * 1.6f,
                    on ? new int[]{0xFF8DF0B0, 0xFF138A4C} : new int[]{0xFFFF9A9A, 0xFFC62828}, null, android.graphics.Shader.TileMode.CLAMP));
            p.setShadowLayer(w * 0.14f, 0, w * 0.05f, on ? 0xAA3DFF8A : 0x88000000);
            c.drawCircle(cx, cx, r, p);
            p.setShader(null);
            p.clearShadowLayer();
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setColor(0x99FFFFFF);
            p.setStrokeWidth(w * 0.035f);
            c.drawCircle(cx, cx, r, p);
            p.setColor(0xFFFFFFFF);
            p.setStrokeWidth(w * 0.085f);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            float ar = r * 0.5f;
            c.drawArc(cx - ar, cx - ar, cx + ar, cx + ar, -55, 290, false, p);
            c.drawLine(cx, cx - ar * 1.15f, cx, cx - ar * 0.1f, p);
        }
    }


    /** Top-bar chip look: cream (or dark) glass with a gold rim in the design themes. */
    private android.graphics.drawable.Drawable chipBg() {
        if (Theme.glass) {
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    Theme.dark ? new int[]{0xFF1B2F33, 0xFF10201F} : Theme.id == Theme.NOOR ? new int[]{0xFFFFFDF1, 0xFFF7F0CD} : new int[]{0xFFFFFFFF, 0xFFFBF5DC});
            g.setCornerRadius(k.dp(18));
            g.setStroke(k.dp(1.8f), Theme.id == Theme.NOOR ? 0xFFE3B53A : Kit.GOLD_LINE);
            return new RippleDrawable(ColorStateList.valueOf(0x22000000), g, null);
        }
        return new RippleDrawable(ColorStateList.valueOf(0x22000000), k.rounded(W_SOFT, 18, W_TRACK), null);
    }

    private int chipFg() {
        return Theme.glass ? (Theme.dark ? Kit.GOLD : Kit.GREEN) : W_INK;
    }

    private ImageView paletteChip() {
        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.ic_palette);
        iv.setColorFilter(chipFg());
        iv.setPadding(k.dp(12), k.dp(7), k.dp(12), k.dp(7));
        iv.setBackground(chipBg());
        iv.setOnClickListener(v -> chooseTheme());
        return iv;
    }


    // ============================ moving feature strip ============================

    private final android.os.Handler stripH = new android.os.Handler(android.os.Looper.getMainLooper());

    /** A slowly moving row of every feature of the app. Touching it stops the movement; it starts again after a few seconds. */
    private View featureStrip() {
        Object[][] f = {
                {"\uD83D\uDD4C", "prayer", L.t("tile_prayer")},
                {"\uD83E\uDDED", "qibla", L.t("tile_qibla")},
                {"\uD83E\uDD32", "duas", L.t("tile_duas")},
                {"\uD83D\uDCD6", "tilawat", L.t("tl_title")},
                {"\uD83D\uDD4B", "salat", L.t("sal_t")},
                {"\uD83D\uDCFF", "tasbih", L.t("c_tas_t")},
                {L.num(99), "names", L.t("names99")},
                {"\u2705", "tasks", L.t("tk_tile")},
                {"\uD83D\uDD14", "reminder", L.t("c_rem_t")},
                {"\uD83D\uDCDD", "list", L.t("c_list_t")},
                {"\uD83D\uDC44", "face", L.t("c_face_t")},
                {"\uFDF2", "bar", L.t("c_bar_t")},
                {"\uD83D\uDD13", "unlock", L.t("c_unl_t")},
                {"\uD83D\uDCD6", "words", L.t("sw_title")},
                {"\u2699\uFE0F", "health", L.t("hl_t")},
                {"\u2B50", "rate", L.t("rate_tile")},
                {"\u2764", "support", L.t("ad_btn")}};
        final HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(k.dp(6), k.dp(10), k.dp(6), k.dp(8));
        final boolean rtlMove = L.rtl();
        for (int rep = 0; rep < 2; rep++) {
            for (int fi = 0; fi < f.length; fi++) {
                Object[] x = f[rtlMove ? f.length - 1 - fi : fi];
                final String id = (String) x[1];
                if (id.equals("words") && L.lang != L.PS) continue;
                LinearLayout it = new LinearLayout(this);
                it.setOrientation(LinearLayout.VERTICAL);
                it.setGravity(Gravity.CENTER_HORIZONTAL);
                it.setPadding(k.dp(4), k.dp(2), k.dp(4), k.dp(2));
                TextView m = new TextView(this);
                m.setText((String) x[0]);
                m.setTextSize(18);
                m.setGravity(Gravity.CENTER);
                m.setIncludeFontPadding(false);
                m.setTextColor(Kit.GOLD);
                m.setBackground(Theme.glass ? new Kit.Medallion(k.dp(46)) : fill(W_SOFT, 16));
                it.addView(m, new LinearLayout.LayoutParams(k.dp(46), k.dp(46)));
                TextView l = k.strong((String) x[2], 10.5f, W_INK);
                l.setGravity(Gravity.CENTER);
                l.setMaxLines(2);
                l.setPadding(0, k.dp(4), 0, 0);
                it.addView(l, new LinearLayout.LayoutParams(k.dp(68), -2));
                it.setOnClickListener(v -> openFeature(id));
                row.addView(it, new LinearLayout.LayoutParams(k.dp(74), -2));
            }
        }
        hs.addView(row);
        final float speed = k.dp(34);   // pixels per second
        final boolean[] paused = {false};
        final boolean[] started = {false};
        final long[] last = {0};
        final Runnable[] tick = new Runnable[1];
        final Runnable resume = () -> paused[0] = false;
        tick[0] = () -> {
            if (!hs.isAttachedToWindow()) return;
            long now = android.os.SystemClock.uptimeMillis();
            int half = row.getWidth() / 2;
            if (half > 0 && !started[0]) {
                started[0] = true;
                if (rtlMove) hs.setScrollX(half);
            }
            if (last[0] != 0 && !paused[0] && half > 0) {
                float dx = speed * (now - last[0]) / 1000f;
                int step = Math.max(1, Math.round(dx));
                int x = hs.getScrollX() + (rtlMove ? -step : step);
                if (x >= half && !rtlMove) x -= half;
                if (x <= 0 && rtlMove) x += half;
                hs.setScrollX(x);
            }
            last[0] = now;
            hs.postOnAnimation(tick[0]);
        };
        hs.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                paused[0] = true;
                stripH.removeCallbacks(resume);
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                stripH.removeCallbacks(resume);
                stripH.postDelayed(resume, 3500);
            }
            return false;
        });
        hs.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {
                last[0] = 0;
                v.postOnAnimation(tick[0]);
            }
            @Override public void onViewDetachedFromWindow(View v) {
                stripH.removeCallbacks(resume);
            }
        });
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(k.glass(22));
        box.setPadding(k.dp(5), k.dp(2), k.dp(5), k.dp(2));
        box.setClipToOutline(true);
        box.addView(hs, k.matchWrap());
        return box;
    }

    private void chooseTheme() {
        final int[] ids = Theme.SHOWN;
        String[] names = new String[ids.length];
        int cur = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = L.t(Theme.KEYS[ids[i]]);
            if (ids[i] == Theme.id) cur = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(L.t("choose_theme"))
                .setSingleChoiceItems(names, cur, (d, w) -> {
                    d.dismiss();
                    int which = ids[w];
                    if (which == Theme.id) return;
                    Theme.save(this, which);
                    Theme.load(this);
                    recreate();
                })
                .show();
    }

    private void chooseLanguage() {
        new AlertDialog.Builder(this)
                .setTitle(L.t("choose_lang"))
                .setSingleChoiceItems(L.NAMES, L.lang, (d, which) -> {
                    d.dismiss();
                    if (which == L.lang) return;
                    Prefs.setLang(this, which);
                    L.init(this);
                    refreshService();
                    recreate();
                })
                .show();
    }

    /** Summary strip overlapping the header. */
    private View stats() {
        LinearLayout s = k.row();
        s.setPadding(k.dp(8), k.dp(14), k.dp(8), k.dp(14));
        s.setBackground(k.glass(22));
        Theme.elev(s, k.dp(5));
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(k.dp(20), -k.dp(38), k.dp(20), 0);
        s.setLayoutParams(lp);

        statBar = statCell(s, L.t("stat_status"));
        s.addView(divider());
        statCount = statCell(s, L.t("stat_count"));
        s.addView(divider());
        statGoal = statCell(s, L.t("stat_goal"));
        return s;
    }

    private TextView statCell(LinearLayout parent, String label) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        TextView v = k.title("", 20, GREEN);
        v.setGravity(Gravity.CENTER);
        cell.addView(v);
        TextView l = k.strong(label, 12, MUTED);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, k.dp(4), 0, 0);
        cell.addView(l);
        parent.addView(cell, k.weight());
        return v;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(k.dp(1), k.dp(36)));
        return v;
    }

    /** The three gold-framed arch cards: morning, evening, prayer times. */
    private View adhkarRow() {
        LinearLayout row = k.row();
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setGravity(Gravity.CENTER_HORIZONTAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(0, k.dp(14), 0, k.dp(4));
        row.setLayoutParams(lp);
        row.addView(arch(ArchCard.SUN, L.t("morning"), 0xFFFFFFFF, 0f,
                v -> startActivity(new Intent(this, AdhkarActivity.class).putExtra(AdhkarActivity.EXTRA_TAB, AdhkarData.MORNING))));
        row.addView(arch(ArchCard.MOON, L.t("evening"), 0xFFF4C95D, 0.8f,
                v -> startActivity(new Intent(this, AdhkarActivity.class).putExtra(AdhkarActivity.EXTRA_TAB, AdhkarData.EVENING))));
        row.addView(arch(ArchCard.MOSQUE, L.t("tile_prayer"), 0xFFFFFFFF, 1.6f,
                v -> startActivity(new Intent(this, PrayerActivity.class))));
        return row;
    }

    private View arch(int icon, String title, int ink, float phase, View.OnClickListener open) {
        ArchCard a = new ArchCard(this, k, icon, title, ink, phase, open);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(k.dp(106), k.dp(150));
        lp.setMargins(k.dp(3), 0, k.dp(3), 0);
        a.setLayoutParams(lp);
        return a;
    }

    /** Second row of tiles: the tasbih page, duas and prayer times. */
    private View toolsRow() {
        LinearLayout row = k.row();
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(k.dp(12), k.dp(8), k.dp(12), 0);
        row.setLayoutParams(lp);
        String[][] tiles = {{"\uD83D\uDCFF", "tile_tasbih"}, {"\uD83E\uDD32", "tile_duas"}};
        Class<?>[] pages = {TasbihActivity.class, DuaActivity.class};
        for (int i = 0; i < tiles.length; i++) {
            final Class<?> page = pages[i];
            LinearLayout t = new LinearLayout(this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(k.dp(6), k.dp(14), k.dp(6), k.dp(14));
            t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x201B5E20), k.glass(22), null));
            Theme.elev(t, k.dp(1.5f));
            TextView b = k.badge(tiles[i][0], 44);
            b.setTextSize(20);
            t.addView(b);
            TextView name = k.title(L.t(tiles[i][1]), 13.5f, INK);
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, k.dp(12), 0, 0);
            t.addView(name);
            t.setOnClickListener(v -> startActivity(new Intent(this, page)));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            tp.setMargins(k.dp(4), 0, k.dp(4), 0);
            row.addView(t, tp);
        }
        return row;
    }

    // ---------------------------------------------------------------- today's highlight

    /** The adhkar for this time of day. */
    private int adhkarNow() {
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        if (h >= 21 || h < 3) return AdhkarData.SLEEP;
        if (h >= 15) return AdhkarData.EVENING;
        if (h >= 12 && AdhkarData.allDone(this, AdhkarData.MORNING)) return AdhkarData.EVENING;
        return AdhkarData.MORNING;
    }

    private void fillHighlight() {
        highlightBox.removeAllViews();
        LinearLayout c = k.card(null, L.t("hl_title"), null);

        int cat = adhkarNow();
        AdhkarData.Item[] items = AdhkarData.items(this, cat);
        if (items.length > 0) {
            int[] left = AdhkarData.left(this, cat);
            int done = AdhkarData.doneCount(left);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(k.dp(12), k.dp(8), k.dp(12), k.dp(10));
            box.setBackground(new RippleDrawable(ColorStateList.valueOf(0x201B5E20), k.rounded(SOFT, 18, LINE), null));
            LinearLayout top = k.row();
            top.addView(k.iconGap(k.badge(AdhkarData.glyph(cat), 34), 12));
            LinearLayout tx = new LinearLayout(this);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(k.title(L.t(AdhkarData.nameKey(cat)), 16, INK));
            TextView pr = k.strong(done == items.length ? L.t("done") : L.f("prog", L.num(done), L.num(items.length)), 12.5f,
                    done > 0 ? GREEN2 : MUTED);
            pr.setPadding(0, k.dp(2), 0, 0);
            tx.addView(pr);
            top.addView(tx, k.weight());
            box.addView(top);
            android.widget.ProgressBar bar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(items.length);
            bar.setProgress(done);
            bar.setProgressTintList(ColorStateList.valueOf(GOLD_LINE));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(Theme.ov(0x22)));
            box.addView(bar, k.topMargin(8));
            int next = -1;
            for (int i = 0; i < left.length; i++) if (left[i] > 0) { next = i; break; }
            if (next >= 0) {
                TextView ar = k.arabic(items[next].text, 15, INK);
                ar.setMaxLines(1);
                ar.setEllipsize(android.text.TextUtils.TruncateAt.END);
                ar.setTextDirection(View.TEXT_DIRECTION_RTL);
                ar.setPadding(0, k.dp(6), 0, k.dp(2));
                box.addView(ar);
            }
            String go = done == items.length ? L.t("hl_again") : done > 0 ? L.t("hl_continue") : L.t("hl_start");
            TextView b = k.button(go + "  " + (L.rtl() ? "\u2190" : "\u2192"), done < items.length, null);
            box.addView(b, k.topMargin(6));
            final int fc = cat;
            View.OnClickListener open = v -> startActivity(new Intent(this, AdhkarActivity.class).putExtra(AdhkarActivity.EXTRA_TAB, fc));
            b.setOnClickListener(open);
            box.setOnClickListener(open);
            c.addView(box, k.topMargin(8));
        }

        DuaData.Dua day = DuaData.ofDay(this);
        if (day != null && day.parts.length > 0) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(k.dp(12), k.dp(8), k.dp(12), k.dp(10));
            box.setBackground(new RippleDrawable(ColorStateList.valueOf(0x201B5E20), k.rounded(SOFT, 18, LINE), null));
            LinearLayout top = k.row();
            top.addView(k.iconGap(k.badge("\u2766", 34), 12));
            LinearLayout tx = new LinearLayout(this);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(k.title(L.t("hl_dua"), 16, INK));
            TextView dt = k.text(day.title(), 12.5f, MUTED);
            dt.setMaxLines(1);
            dt.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(dt);
            top.addView(tx, k.weight());
            box.addView(top);
            TextView ar = k.arabic(day.parts[0].text, 15, INK);
            ar.setMaxLines(2);
            ar.setEllipsize(android.text.TextUtils.TruncateAt.END);
            ar.setTextDirection(View.TEXT_DIRECTION_RTL);
            ar.setPadding(0, k.dp(10), 0, 0);
            box.addView(ar);
            box.setOnClickListener(v -> startActivity(new Intent(this, DuaListActivity.class).putExtra(DuaListActivity.EXTRA_DUA, day.id())));
            c.addView(box, k.topMargin(10));
        }

        DuaData.Dua last = DuaData.last(this);
        if (last != null) {
            TextView cont = k.button(L.t("hl_last") + "  " + last.title(), false,
                    v -> startActivity(new Intent(this, DuaListActivity.class).putExtra(DuaListActivity.EXTRA_DUA, last.id())));
            cont.setMaxLines(1);
            cont.setEllipsize(android.text.TextUtils.TruncateAt.END);
            c.addView(cont, k.topMargin(10));
        }
        highlightBox.addView(c);
    }

    private View statusCard() {
        LinearLayout c = k.card("ﷲ", L.t("c_bar_t"), L.t("c_bar_s"));

        barSwitch = new Switch(this);
        c.addView(switchRow(L.t("enabled"), barSwitch));
        c.addView(AnnounceAlarm.toggleRow(this, AnnounceAlarm.POWER, 0xFF66746A));
        barSwitch.setOnCheckedChangeListener((b, on) -> {
            if (binding) return;
            if (on) startBar(); else stopBar();
        });

        c.addView(k.label(L.t("current_zikr")));
        currentZk = k.arabic("", 20, GREEN);
        currentZk.setPadding(k.dp(14), k.dp(12), k.dp(14), k.dp(14));
        currentZk.setBackground(k.rounded(SOFT, 16, LINE));
        c.addView(currentZk, k.matchWrap());

        c.addView(k.label(L.t("interval")));
        String[] labels = new String[Prefs.INTERVALS.length];
        for (int i = 0; i < labels.length; i++) {
            int m = Prefs.INTERVALS[i];
            labels[i] = m == 1 ? L.t("minute1") : L.f("minutes", L.num(m));
        }
        intervalSpinner = k.spinner(labels, false);
        c.addView(intervalSpinner, k.matchWrap());
        intervalSpinner.setOnItemSelectedListener(onSelect(pos -> {
            int m = Prefs.INTERVALS[pos];
            if (m == Prefs.intervalMinutes(this)) return;
            Prefs.setIntervalMinutes(this, m);
            refreshService();
        }));
        return c;
    }

    private View tasbihCard() {
        LinearLayout c = k.card(L.num(33), L.t("c_tas_t"), L.t("c_tas_s"));

        tasbihSwitch = new Switch(this);
        c.addView(switchRow(L.t("enabled"), tasbihSwitch));
        tasbihSwitch.setOnCheckedChangeListener((b, on) -> {
            if (binding) return;
            if (on) requestTasbih(); else turnTasbihOff();
        });

        c.addView(k.label(L.t("choose_design")));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < TasbihView.COUNT; i++) row.addView(tile(TasbihView.STYLES[i], i));
        hs.addView(row);
        c.addView(hs, k.matchWrap());

        // wheel designs: "krrr" sound and vibration while rolling
        Switch rollSnd = new Switch(this);
        rollSnd.setChecked(Prefs.rollSound(this));
        rollSnd.setOnCheckedChangeListener((b, on) -> Prefs.setRollSound(this, on));
        c.addView(switchRow(L.t("roll_snd"), rollSnd));
        Switch rollVib = new Switch(this);
        rollVib.setChecked(Prefs.rollVib(this));
        rollVib.setOnCheckedChangeListener((b, on) -> Prefs.setRollVib(this, on));
        c.addView(switchRow(L.t("roll_vib"), rollVib));
        TextView rollNote = k.text(L.t("roll_note"), 12.5f, MUTED);
        rollNote.setPadding(k.dp(4), k.dp(6), k.dp(4), 0);
        c.addView(rollNote);

        c.addView(k.label(L.t("tas_zikr")));
        tasbihZkSpinner = k.spinner(new String[0], true);
        c.addView(tasbihZkSpinner, k.matchWrap());
        tasbihZkSpinner.setOnItemSelectedListener(onSelect(pos -> {
            if (pos == Prefs.tasbihIndex(this)) return;
            Prefs.setTasbihIndex(this, pos);
            refresh();
            refreshService();
        }));

        c.addView(k.label(L.t("goal_label")));
        String[] tl = new String[Prefs.TARGETS.length];
        for (int i = 0; i < tl.length; i++) {
            tl[i] = Prefs.TARGETS[i] == 0 ? L.t("unlimited") : L.f("times", L.num(Prefs.TARGETS[i]));
        }
        targetSpinner = k.spinner(tl, false);
        c.addView(targetSpinner, k.matchWrap());
        targetSpinner.setOnItemSelectedListener(onSelect(pos -> {
            int t = Prefs.TARGETS[pos];
            if (t == Prefs.target(this)) return;
            Prefs.setTarget(this, t);
            refresh();
            refreshService();
        }));

        LinearLayout countRow = k.row();
        countRow.setPadding(k.dp(14), k.dp(10), k.dp(14), k.dp(10));
        countRow.setBackground(k.rounded(SOFT, 16, LINE));
        countRow.addView(k.title(L.t("count"), 15, INK));
        countText = k.title("0", 30, GREEN);
        countText.setPadding(k.dp(12), 0, k.dp(12), 0);
        countRow.addView(countText, k.weight());
        countRow.addView(k.button(L.t("reset"), false, v -> {
            Prefs.setCount(this, 0);
            refresh();
            refreshService();
        }));
        c.addView(countRow, k.topMargin(16));

        c.addView(k.button(L.t("orig_size"), false, v -> {
            Prefs.setScale(this, Prefs.DEFAULT_SCALE);
            refreshService();
            Toast.makeText(this, L.t("size_reset"), Toast.LENGTH_SHORT).show();
        }), k.topMargin(10));

        // collapsible "how to use"
        LinearLayout howBox = new LinearLayout(this);
        howBox.setOrientation(LinearLayout.VERTICAL);
        howBox.setVisibility(View.GONE);
        String[][] howTo = {
                {"h_tap_k", "h_tap_v"}, {"h_drag_k", "h_drag_v"}, {"h_pinch_k", "h_pinch_v"},
                {"h_edge_k", "h_edge_v"}, {"h_switch_k", "h_switch_v"}, {"h_close_k", "h_close_v"}, {"h_long_k", "h_long_v"},
                {"h_roll_k", "h_roll_v"}, {"h_grip_k", "h_grip_v"}
        };
        for (String[] h : howTo) howBox.addView(howRow(L.t(h[0]), L.t(h[1])));

        TextView howToggle = k.strong(L.t("howto") + "  ▾", 14.5f, GREEN);
        howToggle.setPadding(k.dp(14), k.dp(10), k.dp(14), k.dp(12));
        howToggle.setBackground(new RippleDrawable(ColorStateList.valueOf(0x201B5E20), k.rounded(0x0F1B5E20, 16, 0), null));
        howToggle.setOnClickListener(v -> {
            boolean show = howBox.getVisibility() != View.VISIBLE;
            howBox.setVisibility(show ? View.VISIBLE : View.GONE);
            howToggle.setText(L.t("howto") + (show ? "  ▴" : "  ▾"));
        });
        c.addView(howToggle, k.topMargin(14));
        c.addView(howBox, k.topMargin(4));
        return c;
    }

    private View howRow(String key, String desc) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, k.dp(5), 0, k.dp(5));
        TextView kk = k.strong(key, 12.5f, GREEN);
        kk.setGravity(Gravity.CENTER);
        kk.setPadding(k.dp(8), k.dp(4), k.dp(8), k.dp(6));
        kk.setBackground(k.rounded(0x141B5E20, 10, 0));
        row.addView(kk, new LinearLayout.LayoutParams(k.dp(104), LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView d = k.text(desc, 14, MUTED);
        d.setPadding(k.dp(10), k.dp(2), k.dp(10), 0);
        row.addView(d, k.weight());
        return row;
    }

    private View tile(int style, int index) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(k.dp(6), k.dp(6), k.dp(6), k.dp(8));

        ScaledBox box = new ScaledBox(this);
        GradientDrawable boxBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFFE9EEF3, 0xFFCFD8E2});
        boxBg.setCornerRadius(k.dp(18));
        box.setBackground(boxBg);
        box.setClipToOutline(true);
        TasbihView preview = new TasbihView(this);
        preview.setCompact();
        preview.setState(style, "سُبْحَانَ اللَّهِ", 12, 33);
        box.addView(preview);
        t.addView(box, new LinearLayout.LayoutParams(k.dp(140), k.dp(160)));

        TextView name = k.strong(L.num(index + 1) + " · " + TasbihView.name(style), 13, INK);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, k.dp(6), 0, 0);
        t.addView(name);

        t.setOnClickListener(v -> {
            Prefs.setTasbihStyle(this, style);
            refresh();
            refreshService();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(k.dp(8));
        t.setLayoutParams(lp);
        tiles.add(t);
        return t;
    }

    /** Separate option: count dhikr by blinking or by moving the lips, seen by the front camera (never shown). */
    private View faceCard() {
        LinearLayout c = k.card("\u25C9", L.t("c_face_t"), L.t("c_face_s"));
        faceSwitch = new Switch(this);
        c.addView(switchRow(L.t("enabled"), faceSwitch));
        faceSwitch.setOnCheckedChangeListener((b, on) -> {
            if (binding) return;
            if (on) requestFace(); else FaceService.stop(this);
        });
        c.addView(k.label(L.t("face_mode")));
        Spinner mode = k.spinner(new String[]{L.t("face_blink"), L.t("face_mouth")}, false);
        mode.setSelection(Prefs.faceMode(this) == 1 ? 1 : 0);
        mode.setOnItemSelectedListener(onSelect(pos -> {
            if (pos == Prefs.faceMode(this)) return;
            Prefs.setFaceMode(this, pos);
            if (FaceService.running) {
                FaceService.stop(this);
                faceSwitch.postDelayed(() -> FaceService.start(this), 500);
            }
        }));
        c.addView(mode, k.matchWrap());
        Switch snd = new Switch(this);
        snd.setChecked(Prefs.faceSound(this));
        snd.setOnCheckedChangeListener((b, on) -> Prefs.setFaceSound(this, on));
        c.addView(switchRow(L.t("face_sound"), snd));
        TextView note = k.text(L.t("face_note"), 12.5f, MUTED);
        note.setPadding(k.dp(4), k.dp(6), k.dp(4), 0);
        c.addView(note);
        return c;
    }

    /** Camera permission, then the draw-over-apps permission, then the counter starts. */
    private void requestFace() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, L.t("face_cam_perm"), Toast.LENGTH_LONG).show();
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_FACE);
            refresh();
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            waitingFace = true;
            askOverlay();
            refresh();
            return;
        }
        FaceService.start(this);
        faceSwitch.postDelayed(this::refresh, 700);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_FACE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) requestFace();
            else refresh();
        }
    }

    private View unlockCard() {
        LinearLayout c = k.card("☀", L.t("c_unl_t"), L.t("c_unl_s"));
        unlockSwitch = new Switch(this);
        c.addView(switchRow(L.t("enabled"), unlockSwitch));
        unlockSwitch.setOnCheckedChangeListener((b, on) -> {
            if (binding) return;
            if (!on) {
                Prefs.setUnlockPopup(this, false);
                refresh();
                return;
            }
            if (!Settings.canDrawOverlays(this)) {
                waitingUnlock = true;
                askOverlay();
                refresh();
                return;
            }
            Prefs.setUnlockPopup(this, true);
            if (!Prefs.running(this)) startBar();
            refresh();
        });
        TextView note = k.text(L.t("unl_note"), 13, MUTED);
        note.setPadding(0, k.dp(10), 0, 0);
        c.addView(note);

        c.addView(k.label(L.t("us_choose")));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] marks = {"\u25A4", "\u2B2D", "\u21BB", "\u25CB", "\u2738", "\u2229", "\u2581",
                "\u25C9", "\u25CD", "\u25CE", "\u2600", "\u273A", "\u2742", "\u2685"};
        for (int i = 0; i <= UnlockStyles.ROTATE; i++) {
            final int st = i;
            LinearLayout t = new LinearLayout(this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(k.dp(10), k.dp(12), k.dp(10), k.dp(10));
            TextView m = k.strong(marks[i], 22, GOLD_LINE);
            m.setGravity(Gravity.CENTER);
            t.addView(m);
            TextView n = k.strong(L.t(UnlockStyles.KEYS[i]), 12.5f, INK);
            n.setGravity(Gravity.CENTER);
            n.setPadding(0, k.dp(6), 0, 0);
            t.addView(n);
            t.setOnClickListener(v -> {
                Prefs.setUnlockStyle(this, st);
                paintStyles();
                previewUnlock();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(k.dp(92), LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(k.dp(8));
            row.addView(t, lp);
            styleTiles.add(t);
        }
        hs.addView(row);
        c.addView(hs, k.matchWrap());
        c.addView(k.label(L.t("us_size")));
        String[] sizes = {L.t("us_small"), L.t("us_normal"), L.t("us_large")};
        Spinner sizeSp = k.spinner(sizes, false);
        sizeSp.setSelection(Prefs.unlockSize(this));
        c.addView(sizeSp, k.matchWrap());
        sizeSp.setOnItemSelectedListener(onSelect(pos -> {
            if (pos == Prefs.unlockSize(this)) return;
            Prefs.setUnlockSize(this, pos);
            previewUnlock();
        }));
        c.addView(k.button("\u25B6\u2003" + L.t("us_preview"), false, v -> previewUnlock()), k.topMargin(12));
        TextView keep = k.text(L.t("us_keep"), 13, MUTED);
        keep.setPadding(0, k.dp(14), 0, 0);
        c.addView(keep);
        c.addView(k.button(L.t("us_keep_btn"), false, v -> openBatterySettings()), k.topMargin(8));
        paintStyles();
        return c;
    }

    private final List<LinearLayout> ppTiles = new ArrayList<>();
    private final List<TextView> ppChips = new ArrayList<>();

    /** The animated popup that appears over any app every few minutes. */
    private View periodicCard() {
        LinearLayout c = k.card("\u23F1", L.t("pp_title"), L.t("pp_sub"));
        Switch sw = new Switch(this);
        sw.setChecked(Prefs.popupOn(this));
        c.addView(switchRow(L.t("enabled"), sw));
        sw.setOnCheckedChangeListener((b, on) -> {
            if (binding) return;
            if (on && !Settings.canDrawOverlays(this)) {
                sw.setChecked(false);
                askOverlay();
                return;
            }
            Prefs.setPopupOn(this, on);
            if (on && !Prefs.running(this)) startBar(); else refreshService();
        });
        Switch own = new Switch(this);
        own.setChecked(Prefs.popupOwn(this));
        c.addView(switchRow(L.t("pp_own"), own));
        own.setOnCheckedChangeListener((b, on) -> { if (!binding) Prefs.setPopupOwn(this, on); });
        Switch adk = new Switch(this);
        adk.setChecked(Prefs.popupAdhkar(this));
        c.addView(switchRow(L.t("pp_adhkar"), adk));
        adk.setOnCheckedChangeListener((b, on) -> { if (!binding) Prefs.setPopupAdhkar(this, on); });
        c.addView(k.button("+\u2003" + L.t("pp_add"), false,
                v -> startActivity(new Intent(this, SectionActivity.class).putExtra("section", "list"))), k.topMargin(6));
        TextView win = k.text(L.t("pp_window"), 13, MUTED);
        win.setPadding(0, k.dp(8), 0, 0);
        c.addView(win);
        c.addView(k.label(L.t("pp_every")));
        HorizontalScrollView cs = new HorizontalScrollView(this);
        cs.setHorizontalScrollBarEnabled(false);
        LinearLayout crow = new LinearLayout(this);
        ppChips.clear();
        for (int m : PeriodicStyles.EVERY) {
            TextView chip = k.strong(m < 60 ? L.f("seconds", L.num(m)) : minuteLabel(m / 60), 13.5f, INK);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(k.dp(16), k.dp(10), k.dp(16), k.dp(10));
            chip.setOnClickListener(v -> {
                Prefs.setPopupEvery(this, m);
                paintPeriodic();
                refreshService();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMarginEnd(k.dp(8));
            crow.addView(chip, lp);
            ppChips.add(chip);
        }
        cs.addView(crow);
        c.addView(cs, k.matchWrap());
        c.addView(k.label(L.t("us_choose")));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        String[] marks = {"\u25C9", "\u2B2D", "\u25D0", "\u25AD", "\u25CE", "\u2550", "\u25EF", "\u25CC", "\u25C8"};
        ppTiles.clear();
        for (int i = 0; i < PeriodicStyles.COUNT; i++) {
            final int st = i;
            LinearLayout t = new LinearLayout(this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(k.dp(12), k.dp(12), k.dp(12), k.dp(10));
            TextView mk = k.strong(marks[i], 24, GOLD_LINE);
            mk.setGravity(Gravity.CENTER);
            t.addView(mk);
            TextView n = k.strong(L.num(i + 1) + " \u00B7 " + L.t(PeriodicStyles.KEYS[i]), 12.5f, INK);
            n.setGravity(Gravity.CENTER);
            n.setPadding(0, k.dp(6), 0, 0);
            t.addView(n);
            t.setOnClickListener(v -> {
                Prefs.setPopupStyle(this, st);
                paintPeriodic();
                previewPeriodic();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMarginEnd(k.dp(8));
            row.addView(t, lp);
            ppTiles.add(t);
        }
        hs.addView(row);
        c.addView(hs, k.matchWrap());
        c.addView(k.label(L.t("pp_size")), k.topMargin(10));
        TextView sizeV = k.strong("", 14, GOLD_LINE);
        sizeV.setGravity(Gravity.CENTER);
        SeekBar sb = new SeekBar(this);
        sb.setMax(26); // 50% .. 180%, step 5
        sb.setProgress(Math.round((Prefs.popupScale(this) * 100f - 50f) / 5f));
        sizeV.setText(L.num(Math.round(Prefs.popupScale(this) * 100f)) + "%");
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int p, boolean user) {
                sizeV.setText(L.num(50 + p * 5) + "%");
                if (user) Prefs.setPopupScale(MainActivity.this, (50 + p * 5) / 100f);
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {}

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                if (Settings.canDrawOverlays(MainActivity.this) && Prefs.running(MainActivity.this)) previewPeriodic();
            }
        });
        LinearLayout sizeRow = new LinearLayout(this);
        sizeRow.setGravity(Gravity.CENTER_VERTICAL);
        sizeRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        sizeRow.addView(k.strong("A", 12, INK));
        sizeRow.addView(sb, new LinearLayout.LayoutParams(0, -2, 1));
        sizeRow.addView(k.strong("A", 24, INK));
        c.addView(sizeRow, k.matchWrap());
        c.addView(sizeV, k.matchWrap());
        c.addView(k.button("\u25B6\u2003" + L.t("us_preview"), false, v -> previewPeriodic()), k.topMargin(12));
        paintPeriodic();
        return c;
    }

    private void paintPeriodic() {
        int sel = Prefs.popupStyle(this), every = Prefs.popupEvery(this);
        for (int i = 0; i < ppTiles.size(); i++) {
            ppTiles.get(i).setBackground(i == sel ? k.rounded(Theme.ov(0x1A), 18, GOLD_LINE) : k.rounded(SOFT, 18, LINE));
        }
        for (int i = 0; i < ppChips.size(); i++) {
            ppChips.get(i).setBackground(PeriodicStyles.EVERY[i] == every ? k.rounded(Theme.ov(0x1A), 20, GOLD_LINE) : k.rounded(SOFT, 20, LINE));
        }
    }

    private void previewPeriodic() {
        if (!Settings.canDrawOverlays(this)) {
            askOverlay();
            return;
        }
        if (!Prefs.running(this)) {
            Toast.makeText(this, L.t("us_need_on"), Toast.LENGTH_SHORT).show();
            return;
        }
        Ui.startZikrService(this, new Intent(this, ZikrService.class).setAction(ZikrService.ACTION_PREVIEW_PERIODIC));
    }

    private final List<LinearLayout> styleTiles = new ArrayList<>();

    private void paintStyles() {
        int sel = Prefs.unlockStyle(this);
        for (int i = 0; i < styleTiles.size(); i++) {
            styleTiles.get(i).setBackground(i == sel ? k.rounded(Theme.ov(0x1A), 18, GOLD_LINE) : k.rounded(SOFT, 18, LINE));
        }
    }

    /** Lets the person stop the phone's battery saver from killing the dhikr service. */
    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (RuntimeException e) {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + getPackageName())));
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void previewUnlock() {
        if (!Settings.canDrawOverlays(this)) {
            waitingUnlock = true;
            askOverlay();
            return;
        }
        if (!Prefs.running(this)) {
            Toast.makeText(this, L.t("us_need_on"), Toast.LENGTH_SHORT).show();
            return;
        }
        Ui.startZikrService(this, new Intent(this, ZikrService.class).setAction(ZikrService.ACTION_PREVIEW_UNLOCK));
    }

    private String minuteLabel(int m) {
        if (m == 0) return L.t("rem_off");
        if (m == 1) return L.t("minute1");
        if (m < 60) return L.f("minutes", L.num(m));
        return m == 60 ? L.t("hour1") : L.f("hours", L.num(m / 60));
    }

    private View reminderCard() {
        LinearLayout c = k.card("☾", L.t("c_rem_t"), L.t("c_rem_s"));
        TextView ayah = k.arabic(AYAH, 22, GREEN);
        ayah.setPadding(k.dp(12), k.dp(10), k.dp(12), k.dp(12));
        ayah.setBackground(k.rounded(SOFT, 16, LINE));
        c.addView(ayah, k.topMargin(6));

        c.addView(k.label(L.t("after_hours")));
        String[] labels = new String[Prefs.REMINDER_MINUTES.length];
        for (int i = 0; i < labels.length; i++) labels[i] = minuteLabel(Prefs.REMINDER_MINUTES[i]);
        reminderSpinner = k.spinner(labels, false);
        c.addView(reminderSpinner, k.matchWrap());
        reminderSpinner.setOnItemSelectedListener(onSelect(pos -> {
            int mm = Prefs.REMINDER_MINUTES[pos];
            if (mm == Prefs.reminderMinutes(this)) return;
            Prefs.setReminderMinutes(this, mm);
            Prefs.setLastReminder(this, 0);
        }));

        TextView note = k.text(L.t("quiet"), 13, MUTED);
        note.setPadding(0, k.dp(10), 0, 0);
        c.addView(note);
        return c;
    }

    private View listCard() {
        LinearLayout c = k.card("\u2261", L.t("c_list_t"), L.t("le_sub"));
        c.addView(ListEditor.inline(this, k, () -> {
            refresh();
            refreshService();
        }), k.topMargin(4));
        return c;
    }

    private View moreCard() {
        LinearLayout c = k.card("✦", L.t("c_more_t"), L.t("c_more_s"));
        c.addView(navRow(k.badge("ﷲ", 38), L.t("nav_about"), L.t("nav_about_s"), InfoActivity.PAGE_ABOUT));
        ImageView ph = k.photo(38);
        c.addView(navRow(ph, L.t("nav_dev"), L.t("dev_name") + " · " + L.t("ghora"), InfoActivity.PAGE_DEV));
        c.addView(navHealth());
        c.addView(k.button(L.t("share_btn"), true, v -> InfoActivity.share(this)), k.topMargin(12));
        c.addView(k.button("\u2764\u2003" + L.t("ad_btn"), false, v -> SupportActivity.open(this)), k.topMargin(10));
        return c;
    }

    private View navHealth() {
        LinearLayout r = (LinearLayout) navRow(k.badge("\u2699", 38), L.t("hl_t"), L.t("hl_s"), 0);
        r.setOnClickListener(v -> startActivity(new Intent(this, HealthActivity.class)));
        return r;
    }

    private View navRow(View icon, String title, String sub, int page) {
        LinearLayout r = k.row();
        r.setPadding(k.dp(4), k.dp(10), k.dp(4), k.dp(10));
        r.setBackground(new RippleDrawable(ColorStateList.valueOf(0x201B5E20), null, k.rounded(CARD, 14, 0)));
        r.setClickable(true);
        r.addView(k.iconGap(icon, 14));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(k.dp(4), 0, k.dp(4), 0);
        tx.addView(k.title(title, 16, INK));
        TextView s = k.text(sub, 13, MUTED);
        s.setPadding(0, k.dp(3), 0, 0);
        s.setMaxLines(2);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(s);
        r.addView(tx, k.weight());

        r.addView(k.chevron());
        r.setOnClickListener(v -> startActivity(new Intent(this, InfoActivity.class).putExtra(InfoActivity.EXTRA_PAGE, page)));
        return r;
    }

    private View switchRow(String label, Switch sw) {
        LinearLayout row = k.row();
        row.setPaddingRelative(k.dp(14), k.dp(8), k.dp(10), k.dp(8));
        row.setBackground(k.rounded(SOFT, 16, LINE));
        row.addView(k.title(label, 16, INK), k.weight());
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{GREEN, 0xFFF1F1F1}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{0x801B5E20, 0x40000000}));
        row.addView(sw);
        row.setLayoutParams(k.topMargin(8));
        return row;
    }

    // ============================ actions ============================

    private void askOverlay() {
        Toast.makeText(this, L.t("overlay_perm"), Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
    }

    private void startBar() {
        if (!hasNotificationPermission()) {
            askNotificationPermission();
            Toast.makeText(this, L.t("notif_perm"), Toast.LENGTH_LONG).show();
            refresh();
            return;
        }
        Prefs.setRunning(this, true);
        Ui.startZikrService(this, new Intent(this, ZikrService.class).setAction(ZikrService.ACTION_REFRESH));
        AnnounceAlarm.barStarted(this);
        refresh();
    }

    private void stopBar() {
        Prefs.setRunning(this, false);
        Prefs.setOverlay(this, false);
        stopService(new Intent(this, ZikrService.class));
        AnnounceAlarm.barStopped(this);
        refresh();
    }

    private void requestTasbih() {
        if (!Settings.canDrawOverlays(this)) {
            waitingOverlay = true;
            askOverlay();
            refresh();
            return;
        }
        turnTasbihOn();
    }

    private void turnTasbihOn() {
        Prefs.setOverlay(this, true);
        if (Prefs.running(this)) refreshService(); else startBar();
        refresh();
    }

    private void turnTasbihOff() {
        Prefs.setOverlay(this, false);
        refreshService();
        refresh();
    }

    private void refreshService() {
        if (Prefs.running(this)) {
            Ui.startZikrService(this, new Intent(this, ZikrService.class).setAction(ZikrService.ACTION_REFRESH));
        }
    }

    private void refresh() {
        if (highlightBox != null) fillHighlight();
        paintHome();
        binding = true;
        boolean running = Prefs.running(this);
        boolean canDraw = Settings.canDrawOverlays(this);
        int t = Prefs.target(this);
        if (barSwitch != null) barSwitch.setChecked(running);
        paintPower();
        if (tasbihSwitch != null) tasbihSwitch.setChecked(Prefs.overlay(this) && canDraw && running);
        if (faceSwitch != null) faceSwitch.setChecked(FaceService.running);
        if (unlockSwitch != null) unlockSwitch.setChecked(Prefs.unlockPopup(this) && canDraw && running);
        if (currentZk != null) currentZk.setText(Prefs.current(this));
        if (countText != null) countText.setText(L.num(Prefs.count(this)));

        if (statBar != null) {
            statBar.setText(running ? L.t("on") : L.t("off"));
            statBar.setTextColor(running ? GREEN : MUTED);
            statCount.setText(L.num(Prefs.count(this)));
            statGoal.setText(t == 0 ? "\u221E" : L.num(t));
        }

        if (intervalSpinner != null) {
            for (int i = 0; i < Prefs.INTERVALS.length; i++) {
                if (Prefs.INTERVALS[i] == Prefs.intervalMinutes(this)) intervalSpinner.setSelection(i);
            }
        }
        if (targetSpinner != null) {
            for (int i = 0; i < Prefs.TARGETS.length; i++) {
                if (Prefs.TARGETS[i] == t) targetSpinner.setSelection(i);
            }
        }
        if (reminderSpinner != null) {
            for (int i = 0; i < Prefs.REMINDER_HOURS.length; i++) {
                if (Prefs.REMINDER_HOURS[i] == Prefs.reminderHours(this)) reminderSpinner.setSelection(i);
            }
        }
        if (tasbihZkSpinner != null) {
            List<String> list = Prefs.list(this);
            tasbihZkSpinner.setAdapter(k.adapter(list.toArray(new String[0]), true));
            tasbihZkSpinner.setSelection(Prefs.tasbihIndex(this));
        }

        int sel = Prefs.tasbihStyle(this);
        for (int i = 0; i < tiles.size(); i++) {
            tiles.get(i).setBackground(TasbihView.STYLES[i] == sel ? k.rounded(0x141B5E20, 22, GREEN) : null);
        }

        // short status under each button on the home page
        if (!subs.isEmpty()) {
            TilawatData.Mark last = TilawatData.latest(this);
            setSub("tilawat", last == null ? "" : TilawatData.describe(last), MUTED);
            setSub("bar", running ? L.t("on") : L.t("off"), running ? GREEN : MUTED);
            boolean tOn = Prefs.overlay(this) && canDraw && running;
            setSub("tasbih", tOn ? L.t("on") : L.t("off"), tOn ? GREEN : MUTED);
            setSub("face", FaceService.running ? L.t("on") : L.t("off"), FaceService.running ? GREEN : MUTED);
            boolean uOn = Prefs.unlockPopup(this) && canDraw && running;
            setSub("unlock", uOn ? L.t("on") : L.t("off"), uOn ? GREEN : MUTED);
            int nTasks = Tasks.pendingCount(this);
            setSub("tasks", nTasks > 0 ? L.num(nTasks) : "", GREEN);
        }
        binding = false;
    }


    // ============================ new home (white cards) ============================

    private int W_INK = 0xFF16231A, W_MUTED = 0xFF5F7066, W_GREEN = 0xFF0F7A4B, W_SOFT = 0xFFE8F3EC, W_BTN = 0xFF0F7A4B, W_TRACK = 0xFFE3EAE5;

    /** The two light themes (colourful and white) keep solid white cards; every other theme gets see-through glass cards. */
    private int builtThemeId = -1;

    private boolean glassCards() {
        return Theme.glass;
    }

    private void wTheme() {
        builtThemeId = Theme.id;
        if (glassCards()) {
            W_INK = Kit.INK;
            W_MUTED = Kit.MUTED;
            W_GREEN = Kit.GREEN;
            W_SOFT = Kit.SOFT;
            W_BTN = Kit.GREEN2;
            W_TRACK = Theme.ov(0x30);
        } else {
            W_INK = 0xFF16231A;
            W_MUTED = 0xFF5F7066;
            W_GREEN = 0xFF0F7A4B;
            W_SOFT = 0xFFE8F3EC;
            W_BTN = 0xFF0F7A4B;
            W_TRACK = 0xFFE3EAE5;
        }
    }
    private TextView activeChip;
    private final java.util.Map<String, TextView> wsubs = new java.util.HashMap<>();

    /** Switches the status bar dhikr on by itself the first time the app is opened (once permission is there). */
    private void autoStartBar() {
        android.content.SharedPreferences sp = Prefs.sp(this);
        if (sp.getBoolean("autoBar", false)) return;
        if (!hasNotificationPermission()) return;
        sp.edit().putBoolean("autoBar", true).apply();
        if (!Prefs.running(this)) startBar();
    }

    private GradientDrawable fill(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(k.dp(radiusDp));
        return g;
    }

    private LinearLayout whiteCard(float radiusDp) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        if (glassCards()) {
            c.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), Theme.card(k.dp(radiusDp), k.dp(1.2f)), null));
            c.setElevation(0);
        } else {
            c.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220F7A4B), fill(0xFFFFFFFF, radiusDp), null));
            c.setElevation(k.dp(4));
        }
        c.setClickable(true);
        // cards rise in one after another, and shrink a little under the finger
        final int idx = (enterCount++) % 8;
        c.setAlpha(0f);
        c.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            boolean done;
            @Override public void onViewAttachedToWindow(View v) {
                if (done) return;
                done = true;
                v.setTranslationY(k.dp(30));
                v.animate().alpha(1f).translationY(0f).setStartDelay(70L * idx).setDuration(420)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
            }
            @Override public void onViewDetachedFromWindow(View v) {}
        });
        c.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) v.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
            return false;
        });
        return c;
    }

    private int enterCount;

    private View iconCircle(int res, String glyph, int color, int bg, float sizeDp) {
        FrameLayout f = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(bg);
        f.setBackground(g);
        if (res != 0) {
            ImageView iv = new ImageView(this);
            iv.setImageResource(res);
            // colour 0: a full-colour picture that nearly fills the circle, instead of a one-colour sign
            if (color != 0) iv.setColorFilter(color);
            int side = k.dp(sizeDp * (color != 0 ? 0.54f : 0.95f));
            f.addView(iv, new FrameLayout.LayoutParams(side, side, Gravity.CENTER));
        } else {
            TextView t = new TextView(this);
            t.setText(glyph);
            t.setTypeface(k.amiriBold);
            t.setTextSize(sizeDp * 0.4f);
            t.setTextColor(color);
            t.setGravity(Gravity.CENTER);
            t.setIncludeFontPadding(false);
            f.addView(t, new FrameLayout.LayoutParams(-1, -1));
        }
        f.setLayoutParams(new LinearLayout.LayoutParams(k.dp(sizeDp), k.dp(sizeDp)));
        return f;
    }

    /** Morning until the afternoon, then evening (and again for the small hours). */
    private int homeCat() {
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        if (h >= 15 || h < 3) return AdhkarData.EVENING;
        if (h >= 12 && AdhkarData.allDone(this, AdhkarData.MORNING)) return AdhkarData.EVENING;
        return AdhkarData.MORNING;
    }

    private View buildHome() {
        wTheme();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(k.dp(16), k.dp(14), k.dp(16), k.dp(110));
        root.setClipChildren(false);
        root.setClipToPadding(false);

        // very top: power, language, theme, share
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        powerChip = new PowerButton(this);
        powerChip.setContentDescription(L.t("bar_power"));
        powerChip.setOnClickListener(v -> {
            if (Prefs.running(this)) stopBar(); else startBar();
            refresh();
        });
        bar.addView(powerChip, new LinearLayout.LayoutParams(k.dp(46), k.dp(46)));
        paintPower();
        TextView lang = k.strong("\u25D0  " + L.NAMES[L.lang] + "  \u25BE", 13.5f, chipFg());
        lang.setPadding(k.dp(14), k.dp(7), k.dp(14), k.dp(9));
        lang.setBackground(chipBg());
        lang.setOnClickListener(v -> chooseLanguage());
        LinearLayout.LayoutParams lgp = new LinearLayout.LayoutParams(-2, -2);
        lgp.setMarginStart(k.dp(8));
        bar.addView(lang, lgp);
        ImageView thm = paletteChip();
        LinearLayout.LayoutParams thp2 = new LinearLayout.LayoutParams(k.dp(48), k.dp(36));
        thp2.setMarginStart(k.dp(8));
        bar.addView(thm, thp2);
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView shr = k.strong("\u2197", 16f, Theme.glass ? chipFg() : W_GREEN);
        shr.setPadding(k.dp(14), k.dp(7), k.dp(14), k.dp(9));
        shr.setBackground(chipBg());
        shr.setOnClickListener(v -> InfoActivity.share(this));
        bar.addView(shr);
        root.addView(bar, k.matchWrap());

        // the three hanging, swaying cards: morning, evening, prayer times
        root.addView(adhkarRow());

        // top: logo + name, and the small "active" tick
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        logo.setBackground(fill(0x00000000, 10));
        logo.setClipToOutline(true);
        top.addView(logo, new LinearLayout.LayoutParams(k.dp(38), k.dp(38)));
        TextView name = k.title(L.t("app_name"), 21, INK);
        name.setPaddingRelative(k.dp(10), 0, 0, 0);
        top.addView(name, k.weight());
        activeChip = k.strong("", 12.5f, 0xFFFFFFFF);
        activeChip.setPadding(k.dp(12), k.dp(6), k.dp(12), k.dp(7));
        activeChip.setOnClickListener(v -> {
            if (!Prefs.running(this)) startBar();
        });
        top.addView(activeChip);
        root.addView(top, k.topMargin(6));

        root.addView(featureStrip(), k.topMargin(14));
        root.addView(virtueCard(), k.topMargin(14));

        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.setClipChildren(false);
        r1.addView(gridMa(), gridLp());
        r1.addView(gridCard(R.drawable.i3_lock, null, "unlock", L.t("c_unl_t"), 0, 0xFFEDE8FB,
                v -> startActivity(new Intent(this, SectionActivity.class).putExtra("section", "unlock"))), gridLp());
        root.addView(r1, k.topMargin(14));

        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.setClipChildren(false);
        r2.addView(gridCard(R.drawable.btn_icon, null, "tasbih", L.t("hm_btn"), 0, 0xFFE3F4EA,
                v -> startActivity(new Intent(this, SectionActivity.class).putExtra("section", "tasbih"))), gridLp());
        if (L.lang == L.PS) r2.addView(gridCard(R.drawable.i3_pray, null, "words", L.t("sw_title"), 0, 0xFFFBF0D2,
                v -> startActivity(new Intent(this, SalahWordsActivity.class))), gridLp());
        else r2.addView(gridCard(R.drawable.i3_pray, null, "duas", L.t("tile_duas"), 0, 0xFFFBF0D2,
                v -> startActivity(new Intent(this, DuaActivity.class))), gridLp());
        root.addView(r2, k.topMargin(14));

        LinearLayout r3 = new LinearLayout(this);
        r3.setOrientation(LinearLayout.HORIZONTAL);
        r3.setClipChildren(false);
        r3.addView(gridCard(R.drawable.i3_bell, null, "reminder", L.t("c_rem_t"), 0, 0xFFFFE8D6,
                v -> startActivity(new Intent(this, SectionActivity.class).putExtra("section", "reminder"))), gridLp());
        r3.addView(gridCard(R.drawable.i3_qibla, null, "qibla", L.t("tile_qibla"), 0, 0xFFD9F2E6,
                v -> startActivity(new Intent(this, QiblaActivity.class))), gridLp());
        root.addView(r3, k.topMargin(14));

        LinearLayout r4 = new LinearLayout(this);
        r4.setOrientation(LinearLayout.HORIZONTAL);
        r4.setClipChildren(false);
        r4.addView(gridCard(R.drawable.i3_book, null, "tilawat", L.t("tl_title"), 0, 0xFFDDF1F5,
                v -> startActivity(new Intent(this, TilawatActivity.class))), gridLp());
        r4.addView(gridCard(R.drawable.i3_tasks, null, "tasks", L.t("tk_tile"), 0, 0xFFFFF1CC,
                v -> startActivity(new Intent(this, TasksActivity.class))), gridLp());
        root.addView(r4, k.topMargin(14));

        ScrollView scroll = new ScrollView(this);
        scroll.setClipChildren(false);
        scroll.addView(root);
        return scroll;
    }

    private LinearLayout.LayoutParams gridLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, k.dp(158), 1f);
        lp.setMargins(k.dp(7), 0, k.dp(7), 0);
        return lp;
    }

    private int virtueIdx = 0;

    /** The big card on top: virtues (Ikhlas, durood, repentance, ...) that change every 2 seconds, sliding in from the left. */
    private View virtueCard() {
        final int total = VirtueData.count();
        final LinearLayout c = whiteCard(28);
        c.setPadding(k.dp(18), k.dp(14), k.dp(18), k.dp(16));
        c.setClipChildren(true);
        c.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final TextView title = k.title("", 20, W_INK);
        final TextView sub = k.text("", 15.5f, W_INK);
        sub.setLineSpacing(0, 1.4f);
        sub.setMinLines(4);
        sub.setMaxLines(4);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        sub.setPadding(0, k.dp(10), 0, 0);
        final TextView dots = k.strong("", 12, W_MUTED);
        dots.setPadding(0, k.dp(8), 0, 0);
        title.setTextDirection(L.rtl() ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
        sub.setTextDirection(L.rtl() ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
        title.setGravity(Gravity.START);
        sub.setGravity(Gravity.START);
        dots.setGravity(Gravity.CENTER);
        body.addView(title);
        body.addView(sub);
        body.addView(dots);
        TextView b = k.strong(VirtueData.more(this) + (L.rtl() ? "  \u2190" : "  \u2192"), 16, 0xFFFFFFFF);
        b.setGravity(Gravity.CENTER);
        b.setPadding(0, k.dp(13), 0, k.dp(14));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), fill(W_BTN, 18), null));
        body.addView(b, k.topMargin(12));
        c.addView(body);

        final Runnable fill = () -> {
            title.setText(VirtueData.title(this, virtueIdx));
            sub.setText(VirtueData.shortText(this, virtueIdx));
            StringBuilder d = new StringBuilder();
            for (int i = 0; i < total; i++) d.append(i == virtueIdx ? "\u25CF " : "\u25CB ");
            dots.setText(d.toString().trim());
        };
        fill.run();
        View.OnClickListener open = v -> startActivity(new Intent(this, VirtueActivity.class).putExtra(VirtueActivity.EXTRA_INDEX, virtueIdx));
        c.setOnClickListener(open);
        b.setOnClickListener(open);

        c.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!c.isAttachedToWindow()) return;
                // every 6 seconds: the card slides out to the right, the next one comes in from the left
                final float w = c.getWidth();
                body.animate().translationX(w).alpha(0f).setDuration(260).withEndAction(() -> {
                    virtueIdx = (virtueIdx + 1) % total;
                    fill.run();
                    body.setTranslationX(-w);
                    body.animate().translationX(0f).alpha(1f).setDuration(260).start();
                }).start();
                c.postDelayed(this, 6000);
            }
        }, 6000);
        return c;
    }

    /** The big card on top: this time of day's adhkar (morning or evening), with progress and a start button. */
    private View homeNowCard() {
        final int cat = homeCat();
        AdhkarData.Item[] items = AdhkarData.items(this, cat);
        int[] left = AdhkarData.left(this, cat);
        int done = AdhkarData.doneCount(left);
        boolean morning = cat == AdhkarData.MORNING;

        LinearLayout c = whiteCard(28);
        c.setPadding(k.dp(18), k.dp(14), k.dp(18), k.dp(16));
        View.OnClickListener open = v -> startActivity(new Intent(this, AdhkarActivity.class).putExtra(AdhkarActivity.EXTRA_TAB, cat));
        c.setOnClickListener(open);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(k.iconGap(iconCircle(morning ? R.drawable.i3_sun : R.drawable.i3_moon, null,
                0, morning ? 0xFFFFF1D6 : 0xFFE6E9FA, 56), 0));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPaddingRelative(k.dp(14), 0, 0, 0);
        tx.addView(k.title(L.t(AdhkarData.nameKey(cat)), 20, W_INK));
        if (items.length > 0) {
            TextView pr = k.strong(done == items.length ? L.t("done") : L.f("prog", L.num(done), L.num(items.length)), 13, W_MUTED);
            pr.setPadding(0, k.dp(4), 0, 0);
            tx.addView(pr);
        }
        head.addView(tx, k.weight());
        c.addView(head);

        if (items.length > 0) {
            android.widget.ProgressBar bar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(items.length);
            bar.setProgress(done);
            bar.setProgressTintList(ColorStateList.valueOf(W_GREEN));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(W_TRACK));
            c.addView(bar, k.topMargin(14));
            int next = -1;
            for (int i = 0; i < left.length; i++) if (left[i] > 0) { next = i; break; }
            if (next >= 0) {
                TextView ar = k.arabic(items[next].text, 17, W_INK);
                ar.setMaxLines(2);
                ar.setEllipsize(android.text.TextUtils.TruncateAt.END);
                ar.setTextDirection(View.TEXT_DIRECTION_RTL);
                ar.setPadding(0, k.dp(12), 0, 0);
                c.addView(ar, k.matchWrap());
            }
        }
        String go = done == items.length && items.length > 0 ? L.t("hl_again") : done > 0 ? L.t("hl_continue") : L.t("hl_start");
        TextView b = k.strong(go + "  " + (L.rtl() ? "\u2190" : "\u2192"), 16, 0xFFFFFFFF);
        b.setGravity(Gravity.CENTER);
        b.setPadding(0, k.dp(13), 0, k.dp(14));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), fill(W_BTN, 18), null));
        b.setOnClickListener(open);
        c.addView(b, k.topMargin(14));
        return c;
    }

    /** One of the four big square cards. */
    private View gridCard(int res, String glyph, String id, String title, int color, int bg, View.OnClickListener open) {
        LinearLayout c = whiteCard(26);
        c.setPadding(k.dp(14), k.dp(16), k.dp(14), k.dp(14));
        c.setOnClickListener(open);
        c.addView(iconCircle(res, glyph, color, bg, color != 0 ? 52 : 57));
        TextView t = k.title(title, 15.5f, W_INK);
        t.setPadding(0, k.dp(12), 0, 0);
        t.setMaxLines(2);
        c.addView(t);
        TextView s = k.strong("", 12.5f, W_MUTED);
        s.setPadding(0, k.dp(4), 0, 0);
        s.setMaxLines(1);
        c.addView(s);
        wsubs.put(id, s);
        return c;
    }

    /** The morning-and-evening card: one tap on "morning" or "evening". */
    private View gridMa() {
        LinearLayout c = whiteCard(26);
        c.setPadding(k.dp(14), k.dp(16), k.dp(14), k.dp(14));
        c.setOnClickListener(v -> startActivity(new Intent(this, AdhkarActivity.class)));
        LinearLayout ic = new LinearLayout(this);
        ic.setOrientation(LinearLayout.HORIZONTAL);
        ic.addView(iconCircle(R.drawable.i3_sun, null, 0, 0xFFFFF1D6, 46));
        View gap = new View(this);
        ic.addView(gap, new LinearLayout.LayoutParams(k.dp(6), 1));
        ic.addView(iconCircle(R.drawable.i3_moon, null, 0, 0xFFE6E9FA, 46));
        c.addView(ic);
        TextView t = k.title(L.t("hm_ma"), 15.5f, W_INK);
        t.setPadding(0, k.dp(12), 0, 0);
        t.setMaxLines(2);
        c.addView(t);
        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        pills.setPadding(0, k.dp(6), 0, 0);
        pills.addView(pill(shortName(AdhkarData.MORNING), AdhkarData.MORNING));
        View g2 = new View(this);
        pills.addView(g2, new LinearLayout.LayoutParams(k.dp(6), 1));
        pills.addView(pill(shortName(AdhkarData.EVENING), AdhkarData.EVENING));
        c.addView(pills);
        return c;
    }

    private String shortName(int cat) {
        if (L.lang >= L.BUILT_IN) return L.t(cat == AdhkarData.MORNING ? "sm_morning" : "sm_evening");
        String[] w = L.t(AdhkarData.nameKey(cat)).split(" ");
        // "د سهار اذکار" -> the time-of-day word (second word in Pashto, first in English/Arabic)
        if (L.lang == L.PS && w.length >= 2) return w[1];
        return w[0];
    }

    private TextView pill(String text, int cat) {
        TextView p = k.strong(text, 11.5f, W_GREEN);
        p.setPadding(k.dp(10), k.dp(4), k.dp(10), k.dp(5));
        p.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330F7A4B), fill(W_SOFT, 14), null));
        p.setOnClickListener(v -> startActivity(new Intent(this, AdhkarActivity.class).putExtra(AdhkarActivity.EXTRA_TAB, cat)));
        return p;
    }

    /** Updates the small status lines on the white cards and the "active" tick. */
    private void paintHome() {
        boolean running = Prefs.running(this);
        if (activeChip != null) {
            activeChip.setText(running ? "\u2705  " + L.t("hm_active") : "\u25CB  " + L.t("hm_inactive"));
            activeChip.setBackground(fill(running ? W_BTN : 0xFFB26A00, 16));
        }
        boolean canDraw = Settings.canDrawOverlays(this);
        setWhite("unlock", Prefs.unlockPopup(this) && canDraw && running);
        setWhite("tasbih", Prefs.overlay(this) && canDraw && running);
        setWhite("face", FaceService.running);
        setWhite("bar", running);
        TextView tk = wsubs.get("tasks");
        if (tk != null) {
            int n = Tasks.pendingCount(this);
            tk.setText(n > 0 ? L.num(n) : "");
            tk.setTextColor(W_GREEN);
        }
        TextView tl = wsubs.get("tilawat");
        if (tl != null) {
            TilawatData.Mark last = TilawatData.latest(this);
            tl.setText(last == null ? "" : TilawatData.describe(last));
        }
    }

    private void setWhite(String id, boolean on) {
        TextView s = wsubs.get(id);
        if (s == null) return;
        s.setText(on ? L.t("on") : L.t("off"));
        s.setTextColor(on ? W_GREEN : W_MUTED);
    }

    // ============================ "More" page ============================

    private void openFeature(String id) {
        if (id.equals("tilawat")) startActivity(new Intent(this, TilawatActivity.class));
        else if (id.equals("salat")) startActivity(new Intent(this, SalatTasbihActivity.class));
        else if (id.equals("tasks")) startActivity(new Intent(this, TasksActivity.class));
        else if (id.equals("health")) startActivity(new Intent(this, HealthActivity.class));
        else if (id.equals("support")) SupportActivity.open(this);
        else if (id.equals("rate")) RateManager.rateNow(this);
        else if (id.equals("prayer")) startActivity(new Intent(this, PrayerActivity.class));
        else if (id.equals("qibla")) startActivity(new Intent(this, QiblaActivity.class));
        else if (id.equals("duas")) startActivity(new Intent(this, DuaActivity.class));
        else if (id.equals("words")) startActivity(new Intent(this, SalahWordsActivity.class));
        else if (id.equals("names")) startActivity(new Intent(this, AdhkarActivity.class).putExtra(AdhkarActivity.EXTRA_TAB, AdhkarData.NAMES));
        else startActivity(new Intent(this, SectionActivity.class).putExtra("section", id));
    }

    private View moreRow(String emoji, String id, String title, View.OnClickListener click) {
        LinearLayout r = whiteCard(20);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(k.dp(14), k.dp(12), k.dp(14), k.dp(12));
        TextView e = new TextView(this);
        e.setText(emoji);
        e.setTextSize(19);
        e.setGravity(Gravity.CENTER);
        e.setIncludeFontPadding(false);
        if (Theme.glass) {
            e.setBackground(new Kit.Medallion(k.dp(48)));
            e.setTextSize(18);
        } else {
            e.setBackground(fill(W_SOFT, 16));
        }
        r.addView(e, new LinearLayout.LayoutParams(k.dp(Theme.glass ? 48 : 44), k.dp(Theme.glass ? 48 : 44)));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPaddingRelative(k.dp(12), 0, k.dp(8), 0);
        TextView t = k.title(title, 15.5f, W_INK);
        t.setMaxLines(2);
        tx.addView(t);
        TextView s = k.strong("", 12.5f, W_MUTED);
        s.setMaxLines(1);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        s.setVisibility(View.GONE);
        tx.addView(s);
        if (id != null) wsubs.put(id, s);
        r.addView(tx, k.weight());
        TextView ch = k.title(L.rtl() ? "\u2039" : "\u203A", 22, Theme.glass ? 0xFFFFFFFF : 0xFF9AA79F);
        if (Theme.glass) {
            ch.setGravity(Gravity.CENTER);
            ch.setIncludeFontPadding(false);
            GradientDrawable cg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Kit.GREEN2, Kit.DARK});
            cg.setShape(GradientDrawable.OVAL);
            cg.setStroke(k.dp(1.5f), Kit.GOLD_LINE);
            ch.setBackground(cg);
            r.addView(ch, new LinearLayout.LayoutParams(k.dp(30), k.dp(30)));
        } else {
            r.addView(ch);
        }
        r.setOnClickListener(click);
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.topMargin = k.dp(10);
        r.setLayoutParams(lp);
        return r;
    }

    private View buildMorePage() {
        wTheme();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(k.dp(16), k.dp(16), k.dp(16), k.dp(30));
        root.setClipChildren(false);

        if (Theme.glass) {
            TextView plate = k.title(L.t("nav_more"), 26, 0xFFFFF0B0);
            plate.setGravity(Gravity.CENTER);
            plate.setPadding(k.dp(30), k.dp(8), k.dp(30), k.dp(12));
            GradientDrawable pg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, Theme.id == Theme.NOOR ? new int[]{0xFF1F9A6B, 0xFF0B5A3F} : new int[]{Kit.GREEN2, Kit.DARK});
            pg.setCornerRadius(k.dp(26));
            pg.setStroke(k.dp(2.4f), Theme.id == Theme.NOOR ? 0xFFE3B53A : Kit.GOLD_LINE);
            plate.setBackground(pg);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
            plp.gravity = Gravity.CENTER_HORIZONTAL;
            plp.topMargin = k.dp(6);
            root.addView(plate, plp);
        } else {
            root.addView(k.title(L.t("nav_more"), 26, INK), k.matchWrap());
        }

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.addView(toolChip("\u25D0  " + L.NAMES[L.lang] + "  \u25BE", v -> chooseLanguage()));
        {
            ImageView pc = paletteChip();
            LinearLayout.LayoutParams pcl = new LinearLayout.LayoutParams(k.dp(48), k.dp(36));
            pcl.setMarginEnd(k.dp(8));
            pcl.bottomMargin = k.dp(4);
            tools.addView(pc, pcl);
        }
        tools.addView(toolChip("\u2197  " + L.t("share_now"), v -> InfoActivity.share(this)));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(tools);
        root.addView(hs, k.topMargin(12));

        Object[][] rows = {
                {"\uD83D\uDD4C", "prayer", L.t("tile_prayer")},
                {"\uD83E\uDDED", "qibla", L.t("tile_qibla")},
                {"\uD83E\uDD32", "duas", L.t("tile_duas")},
                {"\uD83D\uDCD6", "tilawat", L.t("tl_title")},
                {"\uD83D\uDD4B", "salat", L.t("sal_t")},
                {"\u2705", "tasks", L.t("tk_tile")},
                {"\uD83D\uDD14", "reminder", L.t("c_rem_t")},
                {"\uD83D\uDCDD", "list", L.t("c_list_t")},
                {"\uD83D\uDC44", "face", L.t("c_face_t")},
                {"\uFDF2", "bar", L.t("c_bar_t")},
                {"\uD83D\uDCD6", "words", L.t("sw_title")},
        };
        for (Object[] r : rows) {
            final String id = (String) r[1];
            if (id.equals("words") && L.lang != L.PS) continue;
            root.addView(moreRow((String) r[0], id, (String) r[2], v -> openFeature(id)));
        }

        root.addView(moreRow("\uFDF2", null, L.t("nav_about"), v -> startActivity(new Intent(this, InfoActivity.class).putExtra(InfoActivity.EXTRA_PAGE, InfoActivity.PAGE_ABOUT))));
        root.addView(moreRow("\uD83D\uDC64", null, L.t("nav_dev"), v -> startActivity(new Intent(this, InfoActivity.class).putExtra(InfoActivity.EXTRA_PAGE, InfoActivity.PAGE_DEV))));
        root.addView(moreRow("\u2699\uFE0F", null, L.t("hl_t"), v -> startActivity(new Intent(this, HealthActivity.class))));
        root.addView(moreRow("\u2764", null, L.t("ad_btn"), v -> SupportActivity.open(this)));

        TextView credit = k.text(L.t("credit"), 12.5f, MUTED);
        credit.setGravity(Gravity.CENTER);
        credit.setPadding(k.dp(8), k.dp(22), k.dp(8), 0);
        root.addView(credit);

        ScrollView scroll = new ScrollView(this);
        scroll.setClipChildren(false);
        scroll.addView(root);
        return scroll;
    }

    private TextView toolChip(String text, View.OnClickListener click) {
        TextView c = k.strong(text, 13.5f, Theme.glass ? chipFg() : W_GREEN);
        c.setPadding(k.dp(14), k.dp(8), k.dp(14), k.dp(9));
        if (Theme.glass) {
            c.setBackground(chipBg());
        } else {
            c.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330F7A4B), fill(0xFFFFFFFF, 18), null));
            c.setElevation(k.dp(2));
        }
        c.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginEnd(k.dp(8));
        lp.bottomMargin = k.dp(4);
        c.setLayoutParams(lp);
        return c;
    }

    // ============================ helpers ============================

    private interface OnPos { void on(int pos); }

    private AdapterView.OnItemSelectedListener onSelect(OnPos f) {
        return new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!binding) f.on(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
    }

    private boolean hasNotificationPermission() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    /** First run: language, then the short tour; later runs just ask for the notification permission. */
    private void startFlow() {
        android.content.SharedPreferences sp = getSharedPreferences("zikr", MODE_PRIVATE);
        boolean chosen = sp.getBoolean("langChosen", false);
        boolean guided = sp.getBoolean("guided", false);
        if (!chosen && !guided) {
            Intro.chooseLanguage(this, this::recreate);
        } else if (!guided) {
            sp.edit().putBoolean("guided", true).apply();
            Intro.tour(this, this::askNotificationPermission);
        } else {
            if (!chosen) sp.edit().putBoolean("langChosen", true).apply();
            askNotificationPermission();
        }
    }

    private void showGuideOnce() {
        android.content.SharedPreferences sp = getSharedPreferences("zikr", MODE_PRIVATE);
        if (sp.getBoolean("guided", false)) return;
        sp.edit().putBoolean("guided", true).apply();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(k.dp(22), k.dp(18), k.dp(22), k.dp(6));
        String[] keys = {"g_1", "g_2", "g_3", "g_4"};
        for (String key : keys) {
            TextView tv = k.text(L.t(key), 15, INK);
            tv.setLineSpacing(0, 1.25f);
            tv.setPadding(0, k.dp(6), 0, k.dp(8));
            box.addView(tv);
        }
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this)
                .setTitle(L.t("g_title"))
                .setView(sv)
                .setCancelable(false)
                .setPositiveButton(L.t("g_ok"), null)
                .show();
    }

    private void askNotificationPermission() {
        if (!hasNotificationPermission()) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    /** Shows a child view centered and shrunk to fit, for the design previews. */
    static class ScaledBox extends FrameLayout {
        ScaledBox(Context c) {
            super(c);
        }

        @Override
        protected void onMeasure(int w, int h) {
            super.onMeasure(w, h);
            View ch = getChildAt(0);
            if (ch != null) ch.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            View ch = getChildAt(0);
            if (ch == null) return;
            int bw = r - l, bh = b - t, cw = ch.getMeasuredWidth(), chh = ch.getMeasuredHeight();
            int x = (bw - cw) / 2, y = (bh - chh) / 2;
            ch.layout(x, y, x + cw, y + chh);
            float s = Math.min(1f, Math.min(bw * 0.94f / cw, bh * 0.94f / chh));
            ch.setPivotX(cw / 2f);
            ch.setPivotY(chh / 2f);
            ch.setScaleX(s);
            ch.setScaleY(s);
        }
    }
}
