package com.ghora.zikrbar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.List;

/**
 * Bead tasbih: glass beads on a vertical string. Every tap pulls one bead down through the gap in the string, where it
 * takes its colour. Classic mode is 33 + 33 + 34 (SubhanAllah, Alhamdulillah, Allahu Akbar); any dhikr of the user's
 * list can be counted too, with a goal. The colour of the beads can be changed. The beads, the string and the click are
 * drawn and made for this app.
 */
public class BeadTasbihActivity extends Activity {

    static final int CLASSIC_TOTAL = 100;
    /** Where each phase ends in the classic mode. */
    static final int[] PHASE_END = {33, 66, 100};
    static final String[] AR = {"سُبْحَانَ اللَّهِ", "الْحَمْدُ لِلَّهِ", "اللَّهُ أَكْبَرُ"};

    /** Colour choices; index 0 is "automatic": each phase has its own colour. */
    static final int[] COLORS = {0, 0xFF2B55D6, 0xFFD81F2C, 0xFF1FA463, 0xFFF2B705, 0xFFF26B1D, 0xFFEDEAE3, 0xFF8A3FD1};
    static final int[] AUTO = {0xFF2B55D6, 0xFFE0541A, 0xFFEDEAE3};
    static final int[] GOAL_CHOICES = {33, 99, 100, 313, 500, 1000};

    private Kit k;
    private BeadView view;
    private TextView sndBtn, vibBtn;
    private LinearLayout swatches;

    private SharedPreferences sp() {
        return getSharedPreferences("bead_tasbih", Context.MODE_PRIVATE);
    }

    private SharedPreferences shared() {
        return getSharedPreferences("tasbih_app", Context.MODE_PRIVATE);
    }

    private boolean snd() { return shared().getBoolean("snd", true); }

    private boolean vib() { return shared().getBoolean("vib", true); }

    private static String tr(String ps, String fa, String en, String ur, String ar) {
        switch (L.lang) {
            case L.PS: return ps;
            case L.FA: return fa;
            case L.UR: return ur;
            case L.AR: return ar;
            default: return en;
        }
    }

    /** What is counted: null = the classic 33 + 33 + 34, otherwise one dhikr of the user's list. */
    private String phrase() {
        String s = sp().getString("phrase", "");
        return s == null || s.isEmpty() ? null : s;
    }

    private int goal() {
        return phrase() == null ? CLASSIC_TOTAL : Math.max(3, sp().getInt("goal", 33));
    }

    private String key() {
        String p = phrase();
        return p == null ? "0" : Integer.toHexString(p.hashCode()) + "_" + goal();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        L.init(this);
        k = new Kit(this);
        Sfx.prepare(this);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFF050607));
        getWindow().setStatusBarColor(0xFF050607);
        getWindow().setNavigationBarColor(0xFF050607);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF050607);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.addView(header());
        view = new BeadView(this);
        root.addView(view, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(colorRow());
        setContentView(root);
    }

    @Override
    protected void onDestroy() {
        Sfx.release();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ the three counter systems
    /** Lets the user pick the counter: simple, the old beads that slide sideways, or the new bead string. */
    static void chooseStyle(final Activity a, final Kit kit) {
        final SharedPreferences sh = a.getSharedPreferences("tasbih_app", Context.MODE_PRIVATE);
        int cur = sh.getInt("cstyle", sh.getBoolean("space", true) ? 1 : 0);
        String[] items = {L.t("ts_0"), L.t("ts_1"), L.t("ts_2")};
        new AlertDialog.Builder(a)
                .setTitle(L.t("ts_t"))
                .setSingleChoiceItems(items, cur, (d, which) -> {
                    d.dismiss();
                    SharedPreferences.Editor e = sh.edit().putInt("cstyle", which);
                    if (which == 0) e.putBoolean("space", false);
                    if (which == 1) e.putBoolean("space", true);
                    e.apply();
                    if (which == 2) {
                        if (!(a instanceof BeadTasbihActivity)) {
                            a.startActivity(new Intent(a, BeadTasbihActivity.class));
                            a.finish();
                        }
                    } else if (a instanceof BeadTasbihActivity) {
                        a.startActivity(new Intent(a, TasbihActivity.class));
                        a.finish();
                    } else {
                        a.recreate();
                    }
                })
                .setNegativeButton(L.t("cancel"), null)
                .show();
    }

    // ------------------------------------------------------------------ header and colour row
    private View header() {
        LinearLayout h = k.row();
        h.setBackgroundColor(0xFF0A0C0E);
        h.setPadding(k.dp(8), k.dp(10), k.dp(8), k.dp(10));
        h.addView(icon(L.rtl() ? "→" : "←", v -> finish()));
        TextView t = k.title(L.t("bead_t"), 19, 0xFFFFFFFF);
        t.setSingleLine(true);
        t.setPadding(k.dp(8), 0, k.dp(6), 0);
        h.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        h.addView(icon("\u21C5", v -> pickDhikr()));
        h.addView(icon("\uD83D\uDCFF", v -> chooseStyle(this, k)));
        h.addView(icon("↻", v -> confirmReset()));
        vibBtn = icon("📳", v -> {
            shared().edit().putBoolean("vib", !vib()).apply();
            paintToggles();
        });
        h.addView(vibBtn);
        sndBtn = icon("🔊", v -> {
            shared().edit().putBoolean("snd", !snd()).apply();
            paintToggles();
        });
        h.addView(sndBtn);
        paintToggles();
        return h;
    }

    private TextView icon(String glyph, View.OnClickListener l) {
        TextView b = new TextView(this);
        b.setText(glyph);
        b.setTextSize(18);
        b.setTextColor(0xFFFFFFFF);
        b.setGravity(Gravity.CENTER);
        b.setBackground(k.rounded(0x1AFFFFFF, 14, 0));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(k.dp(35), k.dp(35));
        lp.setMarginStart(k.dp(3));
        b.setLayoutParams(lp);
        return b;
    }

    private void paintToggles() {
        vibBtn.setAlpha(vib() ? 1f : 0.35f);
        sndBtn.setText(snd() ? "🔊" : "🔇");
        sndBtn.setAlpha(snd() ? 1f : 0.5f);
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setMessage(L.t("tas_reset_q"))
                .setPositiveButton(L.t("tas_reset"), (d, w) -> view.resetAll())
                .setNegativeButton(L.t("cancel"), null)
                .show();
    }

    /** Choose what to count: the classic three dhikr, or one dhikr of the user's own list with a goal. */
    private void pickDhikr() {
        final List<String> list = Prefs.list(this);
        final String[] items = new String[list.size() + 1];
        items[0] = L.t("bead_classic");
        for (int i = 0; i < list.size(); i++) items[i + 1] = list.get(i);
        String cur = phrase();
        int sel = 0;
        if (cur != null) sel = Math.max(0, list.indexOf(cur) + 1);
        new AlertDialog.Builder(this)
                .setTitle(L.t("bead_dhikr"))
                .setSingleChoiceItems(items, sel, (d, which) -> {
                    d.dismiss();
                    if (which == 0) {
                        sp().edit().putString("phrase", "").apply();
                        view.reload();
                    } else {
                        pickGoal(list.get(which - 1));
                    }
                })
                .setNegativeButton(L.t("cancel"), null)
                .show();
    }

    /** Swipe left or right: the next or previous dhikr (the classic three first, then the user's list). */
    private void cycleDhikr(int dir) {
        List<String> list = Prefs.list(this);
        int n = list.size() + 1;
        String cur = phrase();
        int at = cur == null ? 0 : Math.max(0, list.indexOf(cur) + 1);
        int nx = Math.floorMod(at + dir, n);
        if (nx == 0) sp().edit().putString("phrase", "").apply();
        else sp().edit().putString("phrase", list.get(nx - 1)).putInt("goal", Math.max(3, sp().getInt("goal", 33))).apply();
        view.reload();
        if (vib()) vibrate(12);
    }

    private void pickGoal(final String ph) {
        final String[] items = new String[GOAL_CHOICES.length];
        int sel = 0;
        for (int i = 0; i < items.length; i++) {
            items[i] = L.num(GOAL_CHOICES[i]);
            if (GOAL_CHOICES[i] == sp().getInt("goal", 33)) sel = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(L.t("goal_set"))
                .setSingleChoiceItems(items, sel, (d, which) -> {
                    d.dismiss();
                    sp().edit().putString("phrase", ph).putInt("goal", GOAL_CHOICES[which]).apply();
                    view.reload();
                })
                .setNegativeButton(L.t("cancel"), null)
                .show();
    }

    private View colorRow() {
        swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        swatches.setGravity(Gravity.CENTER);
        swatches.setPadding(k.dp(6), k.dp(8), k.dp(6), k.dp(14));
        swatches.setBackgroundColor(0xFF0A0C0E);
        paintSwatches();
        return swatches;
    }

    private void paintSwatches() {
        swatches.removeAllViews();
        final int cur = sp().getInt("cm", 0);
        for (int i = 0; i < COLORS.length; i++) {
            final int idx = i;
            View s = new View(this) {
                private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

                @Override
                protected void onDraw(Canvas c) {
                    float w = getWidth(), cx = w / 2f, r = w * 0.34f;
                    if (idx == 0) {
                        RectF o = new RectF(cx - r, cx - r, cx + r, cx + r);
                        p.setStyle(Paint.Style.FILL);
                        for (int q = 0; q < 3; q++) {
                            p.setColor(AUTO[q]);
                            c.drawArc(o, -90 + q * 120, 120, true, p);
                        }
                    } else {
                        p.setStyle(Paint.Style.FILL);
                        p.setShader(new android.graphics.RadialGradient(cx - r * 0.3f, cx - r * 0.35f, r * 1.4f,
                                new int[]{lighten(COLORS[idx], 0.45f), COLORS[idx], darken(COLORS[idx], 0.55f)},
                                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                        c.drawCircle(cx, cx, r, p);
                        p.setShader(null);
                    }
                    if (idx == cur) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(k.dp(2.2f));
                        p.setColor(0xFFFFE27A);
                        c.drawCircle(cx, cx, r + k.dp(4), p);
                    }
                }
            };
            s.setOnClickListener(v -> {
                sp().edit().putInt("cm", idx).apply();
                paintSwatches();
                view.invalidate();
            });
            swatches.addView(s, new LinearLayout.LayoutParams(0, k.dp(40), 1));
        }
    }

    static int lighten(int c, float f) {
        return Color.rgb((int) (Color.red(c) + (255 - Color.red(c)) * f), (int) (Color.green(c) + (255 - Color.green(c)) * f),
                (int) (Color.blue(c) + (255 - Color.blue(c)) * f));
    }

    static int darken(int c, float f) {
        return Color.rgb((int) (Color.red(c) * f), (int) (Color.green(c) * f), (int) (Color.blue(c) * f));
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

    /** Which phase (colour group) a bead belongs to. */
    int phaseOf(int bead) {
        if (phrase() != null) return 0;
        return bead < PHASE_END[0] ? 0 : bead < PHASE_END[1] ? 1 : 2;
    }

    // ================================================================== beads, drawn with light and shade
    private static final HashMap<Long, Bitmap> BEADS = new HashMap<>();

    private static float hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / 16777215f;
    }

    private static float vnoise(float x, float y, int s) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        float fx = x - xi, fy = y - yi;
        float u = fx * fx * (3 - 2 * fx), v = fy * fy * (3 - 2 * fy);
        float a = hash(xi, yi, s), b = hash(xi + 1, yi, s), c = hash(xi, yi + 1, s), d = hash(xi + 1, yi + 1, s);
        return (a + (b - a) * u) * (1 - v) + (c + (d - c) * u) * v;
    }

    private static float fbm(float x, float y, int s) {
        return vnoise(x, y, s) * 0.55f + vnoise(x * 2.1f, y * 2.1f, s + 7) * 0.3f + vnoise(x * 4.3f, y * 4.3f, s + 13) * 0.15f;
    }

    private static float clamp(float v, float a, float b) { return v < a ? a : Math.min(v, b); }

    private static float smooth(float a, float b, float v) {
        float t = clamp((v - a) / (b - a), 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    private static float angDist(float a, float b) {
        float d = (a - b + 3.14159265f) % 6.2831853f;
        if (d < 0) d += 6.2831853f;
        return Math.abs(d - 3.14159265f);
    }

    /** The matte, almost black bead that is still to be counted. */
    static synchronized Bitmap darkBead(int base) {
        long key = ((long) base << 2) | 1;
        Bitmap bm = BEADS.get(key);
        if (bm != null) return bm;
        final int S = 168;
        bm = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        int[] px = new int[S * S];
        float br = Color.red(base) / 255f, bg = Color.green(base) / 255f, bb = Color.blue(base) / 255f;
        float lx = -0.5f, ly = -0.6f, lz = 0.62f, ll = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        lx /= ll; ly /= ll; lz /= ll;
        float hx = lx, hy = ly, hz = lz + 1f, hl = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        hx /= hl; hy /= hl; hz /= hl;
        int seed = base & 0xFFFF;
        for (int py = 0; py < S; py++) {
            for (int pxl = 0; pxl < S; pxl++) {
                float nx = (pxl + 0.5f) / S * 2f - 1f, ny = (py + 0.5f) / S * 2f - 1f;
                float r = (float) Math.sqrt(nx * nx + ny * ny);
                float edge = clamp((1f - r) * S * 0.5f, 0f, 1f);
                if (edge <= 0f) continue;
                float z = (float) Math.sqrt(Math.max(0f, 1f - r * r));
                float m = fbm(nx * 3.2f + 5, ny * 3.2f + 5, seed);
                float v = 0.045f + 0.05f * m;
                float ar = br * 0.22f + v, ag = bg * 0.22f + v, ab = bb * 0.22f + v;
                float spk = hash(pxl / 2, py / 2, seed + 3);
                if (spk > 0.988f) { ar += 0.09f; ag += 0.08f; ab += 0.07f; }
                float dif = Math.max(0f, nx * lx + ny * ly + z * lz);
                float shade = 0.26f + 0.95f * dif;
                float nh = Math.max(0f, nx * hx + ny * hy + z * hz);
                float spec = (float) Math.pow(nh, 18) * 0.28f + (float) Math.pow(nh, 7) * 0.04f;
                float rim = 0.5f + 0.5f * (float) Math.pow(z, 0.55);
                float fres = (float) Math.pow(1f - z, 3.2f);
                float side = 0.35f + 0.65f * clamp(-nx * 0.9f - ny * 0.35f + 0.5f, 0f, 1f);
                float edgeLight = fres * side * 0.16f;
                float cr = (ar * shade + spec) * rim + edgeLight, cg = (ag * shade + spec) * rim + edgeLight, cb = (ab * shade + spec) * rim + edgeLight;
                int rr = (int) (clamp(cr, 0f, 1f) * 255), gg = (int) (clamp(cg, 0f, 1f) * 255), bl = (int) (clamp(cb, 0f, 1f) * 255);
                px[py * S + pxl] = ((int) (edge * 255) << 24) | (rr << 16) | (gg << 8) | bl;
            }
        }
        bm.setPixels(px, 0, S, 0, 0, S, S);
        BEADS.put(key, bm);
        return bm;
    }

    /** A polished glass bead: dark at the top, glowing below, thin bright edge lines and a tall window reflection. */
    static synchronized Bitmap glassBead(int base) {
        long key = ((long) base << 2) | 2;
        Bitmap bm = BEADS.get(key);
        if (bm != null) return bm;
        final int S = 168;
        bm = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        int[] px = new int[S * S];
        float[] bc = {Color.red(base) / 255f, Color.green(base) / 255f, Color.blue(base) / 255f};
        int seed = base & 0xFFFF;
        for (int py = 0; py < S; py++) {
            for (int pxl = 0; pxl < S; pxl++) {
                float nx = (pxl + 0.5f) / S * 2f - 1f, ny = (py + 0.5f) / S * 2f - 1f;
                float r = (float) Math.sqrt(nx * nx + ny * ny);
                float edge = clamp((1f - r) * S * 0.5f, 0f, 1f);
                if (edge <= 0f) continue;
                float top = smooth(-0.95f, 0f, ny);
                float gy = (ny - 0.28f) / 0.5f;
                float glow = (float) Math.exp(-gy * gy) * (1f - r * r * 0.55f);
                float st = 0.78f + 0.44f * vnoise(nx * 5.5f + 8f, ny * 0.7f + 8f, seed);
                float mixv = clamp(0.15f + 0.85f * top, 0f, 1f);
                float dk = 1f - 0.55f * smooth(0.8f, 1f, r);
                float bounce = smooth(0.55f, 0.95f, ny) * smooth(0f, 0.7f, r) * 0.18f;
                // marbled stone-like swirls inside the glass (lighter veins, a few dark clouds)
                float wx = fbm(nx * 1.7f + 3f, ny * 1.7f + 9f, seed + 21) * 2f;
                float mv = fbm(nx * 2.4f + wx, ny * 2.4f - wx, seed + 31);
                float vein = smooth(0.5f, 0.68f, mv) * (0.35f + 0.65f * top);
                float cloud = smooth(0.42f, 0.3f, mv) * 0.25f;
                float[] col = new float[3];
                for (int i = 0; i < 3; i++) {
                    float deep = bc[i] * 0.16f, light = bc[i] + (1f - bc[i]) * 0.22f;
                    float c0 = (deep * (1f - mixv) + bc[i] * 0.8f * mixv) * st + (light - bc[i] + 0.04f) * glow * 0.55f;
                    col[i] = clamp((c0 * (1f - cloud) + (0.18f + 0.35f * (1f - bc[i])) * vein * (0.4f + 0.6f * bc[i] + 0.3f)) * dk + bc[i] * bounce, 0f, 1f);
                }
                float th = (float) Math.atan2(ny, nx);
                float band = (float) Math.exp(-Math.pow((r - 0.935f) / 0.02f, 2));
                float la = clamp(1f - angDist(th, -2.55f) / 0.8f, 0f, 1f);
                float ra = clamp(1f - angDist(th, -0.55f) / 0.7f, 0f, 1f);
                float arcs = band * ((float) Math.pow(la, 0.7) + (float) Math.pow(ra, 0.7) * 0.9f);
                float hkb = (float) Math.exp(-Math.pow((r - 0.9f) / 0.018f, 2));
                float hk = hkb * (clamp(1f - angDist(th, 1.98f) / 0.17f, 0f, 1f) + clamp(1f - angDist(th, 1.16f) / 0.17f, 0f, 1f)) * 0.85f;
                float q = ny / 0.5f;
                float sx = -0.36f - 0.13f * q * q;
                float s1 = (float) Math.exp(-Math.pow((nx - sx) / 0.026f, 2)) * smooth(-0.62f, -0.35f, ny) * (1f - smooth(0.12f, 0.4f, ny)) * 0.9f;
                float s2 = (float) Math.exp(-Math.pow((nx - (0.19f + 0.05f * q * q)) / 0.05f, 2)) * smooth(-0.4f, -0.15f, ny) * (1f - smooth(0.15f, 0.35f, ny)) * 0.3f;
                float spk = (hash(pxl / 2, py / 2, seed + 5) > 0.9988f && r < 0.85f) ? 0.8f : 0f;
                float white = clamp(arcs + hk + s1 + s2 + spk, 0f, 1f);
                int rr = (int) (clamp(col[0] + white, 0f, 1f) * 255), gg = (int) (clamp(col[1] + white, 0f, 1f) * 255), bl = (int) (clamp(col[2] + white, 0f, 1f) * 255);
                px[py * S + pxl] = ((int) (edge * 255) << 24) | (rr << 16) | (gg << 8) | bl;
            }
        }
        bm.setPixels(px, 0, S, 0, 0, S, S);
        BEADS.put(key, bm);
        return bm;
    }

    // ================================================================== the page
    final class BeadView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Typeface arabic = Ui.amiri(BeadTasbihActivity.this);
        private Bitmap rope;
        private int ropeW;
        private long landT;
        private int lastFloor;
        private float pos;       // animated count (beads pulled through the gap so far)
        private long last;
        private boolean running;
        private final Path path = new Path();

        BeadView(Context c) {
            super(c);
            pos = count();
            lastFloor = (int) pos;
            tp.setTypeface(k.strong);
        }

        int count() { return Math.min(goal(), sp().getInt("c" + key(), 0)); }

        int rounds() { return sp().getInt("r" + key(), 0); }

        int total() { return sp().getInt("t" + key(), 0); }

        void reload() {
            pos = count();
            lastFloor = (int) pos;
            invalidate();
        }

        void resetAll() {
            sp().edit().putInt("c" + key(), 0).putInt("r" + key(), 0).apply();
            pos = 0;
            lastFloor = 0;
            invalidate();
        }

        void tap() {
            int total = goal();
            int c = count();
            if (c >= total) { // a new round: the beads go back and the next tap starts again
                c = 0;
                pos = 0;
                lastFloor = 0;
            }
            c++;
            boolean done = c >= total;
            boolean phaseEnd = phrase() == null && (c == PHASE_END[0] || c == PHASE_END[1]);
            SharedPreferences.Editor e = sp().edit().putInt("c" + key(), c).putInt("t" + key(), total() + 1);
            if (done) e.putInt("r" + key(), rounds() + 1);
            e.apply();
            Prefs.setLastZikr(BeadTasbihActivity.this, System.currentTimeMillis());
            if (vib()) vibrate(done ? 300 : phaseEnd ? 70 : 14);
            if (snd()) {
                Sfx.bead(); // the app's own tasbih tick
                Sfx.wood(); // plus the glass clink
                if (done || phaseEnd) Sfx.chime();
            }
            if (done) Toast.makeText(BeadTasbihActivity.this, L.f("bead_done", L.num(total)), Toast.LENGTH_SHORT).show();
            run();
        }

        private void run() {
            if (running) return;
            running = true;
            last = 0;
            postOnAnimation(step);
        }

        private final Runnable step = new Runnable() {
            @Override
            public void run() {
                long now = System.nanoTime();
                float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1e9f);
                last = now;
                float target = count();
                float d = target - pos;
                // fast taps queue up: the beads speed up so the string never falls behind
                float speed = Math.max(4.5f, Math.abs(d) * 9f);
                float mv = speed * dt;
                if (Math.abs(d) <= mv) pos = target; else pos += Math.signum(d) * mv;
                int fl = (int) Math.floor(pos);
                if (fl > lastFloor) landT = now;
                lastFloor = fl;
                invalidate();
                boolean settling = landT != 0 && (now - landT) / 1e9f < 0.5f;
                if (pos != target || settling) postOnAnimation(this); else running = false;
            }
        };

        private float downX, downY;

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX();
                    downY = e.getY();
                    return true;
                case MotionEvent.ACTION_UP: {
                    float dx = e.getX() - downX, dy = e.getY() - downY;
                    if (Math.abs(dx) > k.dp(55) && Math.abs(dx) > Math.abs(dy) * 1.4f) {
                        cycleDhikr(dx < 0 ? 1 : -1); // swipe: the next or the previous dhikr
                    } else if (Math.abs(dx) < k.dp(30) && Math.abs(dy) < k.dp(30)) {
                        tap();
                    }
                    return true;
                }
                default:
                    return true;
            }
        }

        private float yOf(float s, float yd, float yc, float pitch) {
            if (s >= 1f) return yc + (s - 1f) * pitch;
            if (s <= 0f) return yd + s * pitch;
            return yd + s * s * (yc - yd);
        }

        private int colorOf(int bead, int cm) {
            return cm == 0 ? AUTO[phaseOf(bead)] : COLORS[Math.min(cm, COLORS.length - 1)];
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            int total = goal();
            String ph = phrase();
            boolean classic = ph == null;
            int count = count();
            int shownPhase = classic ? Math.min(2, phaseOf(Math.min(count, total - 1))) : 0;
            int cm = sp().getInt("cm", 0);
            int accent = cm == 0 ? AUTO[shownPhase] : COLORS[Math.min(cm, COLORS.length - 1)];

            // ---- the string with the beads
            float D = Math.min(w * 0.235f, h * 0.15f), pitch = D * 0.99f;
            float cx = w * 0.745f;
            float yc = h * 0.63f, yd = yc - pitch * 2.25f;

            // the string: a thin twisted rope (it runs under the beads)
            int rw = Math.max(5, Math.round(D * 0.1f));
            if (rope == null || ropeW != rw) {
                ropeW = rw;
                rope = makeRope(rw);
            }
            float period = rope.getHeight();
            android.graphics.BitmapShader rs = new android.graphics.BitmapShader(rope, Shader.TileMode.CLAMP, Shader.TileMode.REPEAT);
            android.graphics.Matrix rm = new android.graphics.Matrix();
            rm.setTranslate(cx - rw / 2f, (pos * pitch) % period);
            rs.setLocalMatrix(rm);
            p.setStyle(Paint.Style.FILL);
            p.setShader(rs);
            c.drawRect(cx - rw / 2f, 0, cx + rw / 2f, h, p);
            p.setShader(null);

            // tassel below the first bead
            float y0 = yOf(pos, yd, yc, pitch);
            float tTop = y0 + D / 2f - D * 0.04f;
            if (tTop < h + D) drawTassel(c, cx, tTop, D);

            int first = (int) Math.floor(pos - 3);
            Bitmap dk = darkBead(accent);
            RectF dst = new RectF();
            float tt = landT == 0 ? 9f : (System.nanoTime() - landT) / 1e9f;
            for (int kk = Math.max(0, first - 8); kk < total; kk++) {
                float s = pos - kk;
                if (s < -6.5f) break;
                float y = yOf(s, yd, yc, pitch);
                if (y < -D || y > h + D) continue;
                dst.set(cx - D / 2f, y - D / 2f, cx + D / 2f, y + D / 2f);
                int col = colorOf(kk, cm);
                if (s >= 1f) {
                    c.drawBitmap(glassBead(col), null, dst, bp);
                    if (s < 2f && tt < 0.45f) { // the glass catches the light for a moment when it lands
                        float flash = (float) Math.exp(-tt * 9f) * 0.55f;
                        c.save();
                        path.reset();
                        path.addOval(dst, Path.Direction.CW);
                        c.clipPath(path);
                        p.setStyle(Paint.Style.FILL);
                        p.setShader(new android.graphics.RadialGradient(dst.left + dst.width() * 0.3f, dst.top + dst.height() * 0.3f, dst.width() * 0.75f,
                                new int[]{((int) (flash * 255) << 24) | 0xFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
                        c.drawRect(dst, p);
                        p.setShader(null);
                        c.restore();
                    }
                } else if (s <= 0f) {
                    c.drawBitmap(dk, null, dst, bp);
                } else { // the bead in the gap takes its colour from the bottom up, with a soft edge
                    c.drawBitmap(dk, null, dst, bp);
                    float fillS = smooth(0.5f, 1f, s);
                    float edgeY = y + D / 2f - fillS * D * 1.08f;
                    int sc = c.saveLayer(dst.left - 2, dst.top - 2, dst.right + 2, dst.bottom + 2, null);
                    c.drawBitmap(glassBead(col), null, dst, bp);
                    mask.setShader(new LinearGradient(0, edgeY - D * 0.1f, 0, edgeY + D * 0.1f, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
                    mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
                    c.drawRect(dst.left - 2, dst.top - 2, dst.right + 2, dst.bottom + 2, mask);
                    mask.setXfermode(null);
                    mask.setShader(null);
                    c.restoreToCount(sc);
                }
            }

            // ---- left: the steps, the dhikr and the ring with the number
            float hx = w * 0.285f;
            float lineL = w * 0.05f, lineR = w * 0.49f, ly = h * 0.19f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(k.dp(1.6f));
            p.setColor(0x33FFFFFF);
            c.drawLine(lineL, ly, lineR, ly, p);
            float prog = Math.min(1f, (float) Math.min(count, total) / total);
            p.setColor(0xFFE0B25A);
            c.drawLine(lineL, ly, lineL + (lineR - lineL) * prog, ly, p);
            p.setStyle(Paint.Style.FILL);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(k.dp(9f));
            if (classic) {
                String[] stepNames = {tr("تسبیح", "تسبیح", "TASBIH", "تسبیح", "تسبيح"), tr("تحمید", "تحمید", "TAHMID", "تحمید", "تحميد"), tr("تکبیر", "تکبیر", "TAKBIR", "تکبیر", "تكبير")};
                for (int i = 0; i < 3; i++) {
                    float nx = lineL + (lineR - lineL) * i / 2f;
                    boolean on = count > (i == 0 ? 0 : PHASE_END[i - 1]) || (count >= total);
                    p.setColor(on ? 0xFFE0B25A : 0xFF555A60);
                    c.drawCircle(nx, ly, k.dp(3.4f), p);
                    tp.setColor(on ? 0xFFE8E8E8 : 0xFF777C82);
                    c.drawText(stepNames[i], i == 0 ? nx + k.dp(14) : i == 2 ? nx - k.dp(14) : nx, ly + k.dp(15), tp);
                }
            } else {
                p.setColor(0xFFE0B25A);
                c.drawCircle(lineL, ly, k.dp(3.4f), p);
                p.setColor(prog >= 1f ? 0xFFE0B25A : 0xFF555A60);
                c.drawCircle(lineR, ly, k.dp(3.4f), p);
            }

            tp.setTypeface(arabic);
            tp.setColor(0xFFFFFFFF);
            tp.setTextAlign(Paint.Align.CENTER);
            if (classic) {
                tp.setTextSize(Math.min(k.dp(31), w * 0.085f));
                c.drawText(AR[shownPhase], hx, h * 0.285f, tp);
            } else {
                drawWrapped(c, ph, hx, h * 0.265f, w * 0.5f, Math.min(k.dp(28), w * 0.078f), tp);
            }
            tp.setTypeface(k.strong);
            tp.setColor(0xFF9AA0A6);
            tp.setTextSize(k.dp(11.5f));
            if (classic) {
                String[] mean = {L.t("bead_m0"), L.t("bead_m1"), L.t("bead_m2")};
                drawFit(c, mean[shownPhase], hx, h * 0.325f, w * 0.5f, tp);
            }

            // ring of dots
            float rcx = hx, rcy = h * 0.5f, rr = Math.min(w * 0.215f, h * 0.17f);
            int dots = Math.min(100, total);
            int lit = Math.round((float) count / total * dots);
            for (int i = 0; i < dots; i++) {
                double ang = -Math.PI / 2 + 2 * Math.PI * i / dots;
                float dx = (float) Math.cos(ang) * rr, dy = (float) Math.sin(ang) * rr;
                boolean on = i < lit;
                int dc = !on ? 0x30FFFFFF : (cm == 0 ? AUTO[classic ? phaseOf(i) : 0] : accent);
                p.setColor(dc);
                c.drawCircle(rcx + dx, rcy + dy, on ? k.dp(1.9f) : k.dp(1.4f), p);
            }
            tp.setTextAlign(Paint.Align.LEFT);
            tp.setTextSize(rr * 0.78f * (count > 999 ? 0.7f : 1f));
            String num = L.num(count);
            float numW = tp.measureText(num);
            tp.setTextSize(rr * 0.34f);
            String of = "/" + L.num(total);
            float ofW = tp.measureText(of);
            float tw = numW + ofW + k.dp(3);
            float startX = rcx - tw / 2f;
            tp.setTextSize(rr * 0.78f * (count > 999 ? 0.7f : 1f));
            tp.setColor(0xFFFFFFFF);
            c.drawText(num, startX, rcy + rr * 0.27f, tp);
            tp.setTextSize(rr * 0.34f);
            tp.setColor(0xFF8A9096);
            c.drawText(of, startX + numW + k.dp(3), rcy + rr * 0.27f, tp);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(k.dp(12));
            String line = count >= total ? L.f("bead_done", L.num(total)) : L.f("tas_rounds", L.num(rounds())) + "  ·  " + L.f("bead_total", L.num(total()));
            tp.setColor(count >= total ? 0xFFFFE27A : 0xFF9AA0A6);
            drawFit(c, line, hx, rcy + rr + k.dp(26), w * 0.5f, tp);
            if (count >= total) {
                tp.setColor(0xFF8A9096);
                tp.setTextSize(k.dp(11));
                drawFit(c, L.t("bead_again"), hx, rcy + rr + k.dp(46), w * 0.5f, tp);
            }
        }

        /** One line of text that is made smaller when it is wider than maxW. */
        private void drawFit(Canvas c, String s, float x, float y, float maxW, Paint paint) {
            float size = paint.getTextSize();
            float wid = paint.measureText(s);
            if (wid > maxW) paint.setTextSize(size * maxW / wid);
            c.drawText(s, x, y, paint);
            paint.setTextSize(size);
        }

        /** A dhikr on one or two lines, made smaller if it is still too wide. */
        private void drawWrapped(Canvas c, String s, float x, float y, float maxW, float size, Paint paint) {
            paint.setTextSize(size);
            if (paint.measureText(s) <= maxW) {
                c.drawText(s, x, y + size * 0.3f, paint);
                return;
            }
            int mid = s.length() / 2, cut = -1;
            for (int d = 0; d < s.length() / 2; d++) {
                if (mid + d < s.length() && s.charAt(mid + d) == ' ') { cut = mid + d; break; }
                if (mid - d >= 0 && s.charAt(mid - d) == ' ') { cut = mid - d; break; }
            }
            if (cut < 0) {
                drawFit(c, s, x, y + size * 0.3f, maxW, paint);
                return;
            }
            String a = s.substring(0, cut).trim(), b2 = s.substring(cut).trim();
            float widest = Math.max(paint.measureText(a), paint.measureText(b2));
            float sz = widest > maxW ? size * maxW / widest : size;
            paint.setTextSize(sz);
            c.drawText(a, x, y - sz * 0.2f, paint);
            c.drawText(b2, x, y + sz * 0.95f, paint);
            paint.setTextSize(size);
        }

        /** One repeat of a twisted dark-blue rope, shaded like a round cord. */
        private Bitmap makeRope(int rw) {
            int per = Math.max(12, Math.round(rw * 2.4f));
            Bitmap bm = Bitmap.createBitmap(rw, per, Bitmap.Config.ARGB_8888);
            for (int y = 0; y < per; y++) {
                for (int x = 0; x < rw; x++) {
                    float u = (x + 0.5f) / rw * 2f - 1f;
                    float cyl = (float) Math.sqrt(Math.max(0f, 1f - u * u));
                    float ph = ((y + 0.5f) / per + u * 0.32f) * 6.2832f;
                    float strand = 0.5f + 0.5f * (float) Math.sin(ph);
                    float groove = smooth(0.12f, 0.55f, strand);
                    float lum = (0.22f + 0.9f * cyl) * (0.45f + 0.55f * groove);
                    float spec = (float) Math.pow(Math.max(0f, cyl * groove), 5) * 0.28f;
                    int r = (int) clamp((0.10f * 255) * lum * 2.4f + spec * 255, 0, 255);
                    int g = (int) clamp((0.15f * 255) * lum * 2.4f + spec * 255, 0, 255);
                    int bl = (int) clamp((0.33f * 255) * lum * 2.4f + spec * 255, 0, 255);
                    bm.setPixel(x, y, Color.rgb(r, g, bl));
                }
            }
            return bm;
        }

        private void drawTassel(Canvas c, float cx, float top, float D) {
            float cw = D * 0.5f;
            // silver cap
            path.reset();
            path.moveTo(cx - cw * 0.2f, top);
            path.lineTo(cx + cw * 0.2f, top);
            path.lineTo(cx + cw * 0.34f, top + D * 0.14f);
            path.lineTo(cx + cw * 0.22f, top + D * 0.2f);
            path.lineTo(cx + cw * 0.5f, top + D * 0.62f);
            path.lineTo(cx - cw * 0.5f, top + D * 0.62f);
            path.lineTo(cx - cw * 0.22f, top + D * 0.2f);
            path.lineTo(cx - cw * 0.34f, top + D * 0.14f);
            path.close();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(cx - cw * 0.5f, 0, cx + cw * 0.5f, 0,
                    new int[]{0xFF2A2D33, 0xFFE6E9EE, 0xFF8E949D, 0xFF1D2025}, new float[]{0f, 0.3f, 0.65f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
            // threads
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(k.dp(1.3f));
            for (int i = 0; i < 26; i++) {
                float f = (i - 12.5f) / 12.5f;
                p.setColor(i % 3 == 0 ? 0xFF3C4F86 : 0xFF202B50);
                float x0 = cx + f * cw * 0.4f;
                c.drawLine(x0, top + D * 0.6f, cx + f * cw * 0.62f, top + D * 1.5f, p);
            }
            p.setStyle(Paint.Style.FILL);
        }
    }
}
