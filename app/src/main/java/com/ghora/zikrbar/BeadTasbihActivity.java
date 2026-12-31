package com.ghora.zikrbar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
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

/**
 * Bead tasbih: one hundred stone beads on a vertical string (33 + 33 + 34). Every tap pulls one bead down through the
 * gap in the string, where it takes its colour. The colour of the beads can be changed (or left to change with each
 * phase). The beads, the string and the click are drawn and made for this app.
 */
public class BeadTasbihActivity extends Activity {

    static final int TOTAL = 100;
    /** Where each phase ends: SubhanAllah 33, Alhamdulillah 33, Allahu Akbar 34. */
    static final int[] PHASE_END = {33, 66, 100};
    static final String[] AR = {"سُبْحَانَ اللَّهِ", "الْحَمْدُ لِلَّهِ", "اللَّهُ أَكْبَرُ"};

    /** Colour choices; index 0 is "automatic": each phase has its own colour. */
    static final int[] COLORS = {0, 0xFF2B55D6, 0xFFD81F2C, 0xFF1FA463, 0xFFF2B705, 0xFFF26B1D, 0xFFEDEAE3, 0xFF8A3FD1};
    static final int[] AUTO = {0xFF2B55D6, 0xFFE0541A, 0xFFEDEAE3};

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

    // ------------------------------------------------------------------ header and colour row
    private View header() {
        LinearLayout h = k.row();
        h.setBackgroundColor(0xFF0A0C0E);
        h.setPadding(k.dp(8), k.dp(10), k.dp(8), k.dp(10));
        h.addView(icon(L.rtl() ? "→" : "←", v -> finish()));
        TextView t = k.title(L.t("bead_t"), 20, 0xFFFFFFFF);
        t.setSingleLine(true);
        t.setPadding(k.dp(10), 0, k.dp(8), 0);
        h.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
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
        b.setTextSize(19);
        b.setTextColor(0xFFFFFFFF);
        b.setGravity(Gravity.CENTER);
        b.setBackground(k.rounded(0x1AFFFFFF, 14, 0));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(k.dp(36), k.dp(36));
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

    static int phaseOf(int bead) {
        return bead < PHASE_END[0] ? 0 : bead < PHASE_END[1] ? 1 : 2;
    }

    /** Colour of a counted bead, by the colour choice. */
    int beadColor(int bead) {
        int cm = sp().getInt("cm", 0);
        return cm == 0 ? AUTO[phaseOf(bead)] : COLORS[Math.min(cm, COLORS.length - 1)];
    }

    // ================================================================== stone beads, drawn with light and shade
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

    /** A glossy stone sphere. dark = the matte, almost black bead that is still to be counted. */
    static synchronized Bitmap bead(int base, boolean dark) {
        long key = ((long) base << 1) | (dark ? 1 : 0);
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
                float ar, ag, ab;
                if (dark) {
                    float m = fbm(nx * 3.2f + 5, ny * 3.2f + 5, seed);
                    float v = 0.045f + 0.05f * m;
                    ar = br * 0.22f + v; ag = bg * 0.22f + v; ab = bb * 0.22f + v;
                    float sp = hash(pxl / 2, py / 2, seed + 3);
                    if (sp > 0.988f) { ar += 0.09f; ag += 0.08f; ab += 0.07f; }
                } else {
                    float m = fbm(nx * 2.4f + 3, ny * 2.4f + 3, seed);
                    float vein = Math.abs((float) Math.sin((nx * 3.1f + ny * 1.7f + m * 5.5f) * 1.6f));
                    float lightMix = 0.2f * (1f - smooth(0.0f, 0.3f, vein));
                    float tone = 0.5f + 0.5f * smooth(0.2f, 0.85f, m);
                    ar = br * tone; ag = bg * tone; ab = bb * tone;
                    ar += (1f - ar) * lightMix * 0.55f; ag += (1f - ag) * lightMix * 0.55f; ab += (1f - ab) * lightMix * 0.55f;
                    float sss = z * z * 0.12f;
                    ar += br * sss; ag += bg * sss; ab += bb * sss;
                    float fl = hash(pxl / 2, py / 2, seed + 9);
                    if (fl > 0.994f && base == 0xFF2B55D6) { ar += 0.5f; ag += 0.38f; ab += 0.1f; }
                }
                float dif = Math.max(0f, nx * lx + ny * ly + z * lz);
                float shade = 0.26f + 0.95f * dif;
                float bounce = (float) Math.pow(Math.max(0f, nx * 0.55f + ny * 0.65f + z * 0.1f), 2) * 0.2f;
                float cr = ar * (shade + bounce), cg = ag * (shade + bounce), cb = ab * (shade + bounce);
                float nh = Math.max(0f, nx * hx + ny * hy + z * hz);
                float spec = (float) Math.pow(nh, dark ? 18 : 110) * (dark ? 0.28f : 0.75f);
                float sheen = (float) Math.pow(nh, 9) * (dark ? 0.04f : 0.09f);
                cr += spec + sheen; cg += spec + sheen; cb += spec + sheen;
                float rim = 0.5f + 0.5f * (float) Math.pow(z, 0.55);
                cr *= rim; cg *= rim; cb *= rim;
                // glass: a bright thin edge light, a tall window reflection on the left and a soft one at the bottom right
                float fres = (float) Math.pow(1f - z, 3.2f);
                float side = 0.35f + 0.65f * clamp(-nx * 0.9f - ny * 0.35f + 0.5f, 0f, 1f);
                float edgeLight = fres * side * (dark ? 0.16f : 0.95f);
                float wx = (nx + 0.46f) / 0.11f, wy = ny / 0.62f;
                float window = (float) Math.exp(-(wx * wx) - (wy * wy * wy * wy)) * (dark ? 0.05f : 0.5f);
                float wx2 = (nx - 0.5f) / 0.1f, wy2 = (ny - 0.42f) / 0.28f;
                float window2 = (float) Math.exp(-(wx2 * wx2) - (wy2 * wy2)) * (dark ? 0.02f : 0.2f);
                float glass = edgeLight + window + window2;
                cr += glass; cg += glass; cb += glass;
                int rr = (int) (clamp(cr, 0f, 1f) * 255), gg = (int) (clamp(cg, 0f, 1f) * 255), bl = (int) (clamp(cb, 0f, 1f) * 255);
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
        private Bitmap rope;
        private int ropeW;
        private long landT;
        private int lastFloor;
        private final Typeface arabic = Ui.amiri(BeadTasbihActivity.this);
        private float pos;       // animated count (beads pulled through the gap so far)
        private long last;
        private boolean running;
        private final Path path = new Path();

        BeadView(Context c) {
            super(c);
            pos = count();
            tp.setTypeface(k.strong);
        }

        int count() { return sp().getInt("c", 0); }

        int rounds() { return sp().getInt("r", 0); }

        int total() { return sp().getInt("t", 0); }

        void resetAll() {
            sp().edit().putInt("c", 0).putInt("r", 0).apply();
            pos = 0;
            lastFloor = 0;
            invalidate();
        }

        void tap() {
            int c = count();
            if (c >= TOTAL) { // a new round: the beads go back and the next tap starts again
                c = 0;
                pos = 0;
                lastFloor = 0;
            }
            c++;
            boolean done = c >= TOTAL;
            boolean phaseEnd = c == PHASE_END[0] || c == PHASE_END[1];
            SharedPreferences.Editor e = sp().edit().putInt("c", c).putInt("t", total() + 1);
            if (done) e.putInt("r", rounds() + 1);
            e.apply();
            Prefs.setLastZikr(BeadTasbihActivity.this, System.currentTimeMillis());
            if (vib()) vibrate(done ? 300 : phaseEnd ? 70 : 16);
            if (snd()) {
                Sfx.wood();
                if (done || phaseEnd) Sfx.chime();
            }
            if (done) Toast.makeText(BeadTasbihActivity.this, L.f("bead_done", L.num(TOTAL)), Toast.LENGTH_SHORT).show();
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
                boolean settling = landT != 0 && (now - landT) / 1e9f < 0.65f;
                if (pos != target || settling) postOnAnimation(this); else running = false;
            }
        };

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                tap();
                return true;
            }
            return e.getAction() == MotionEvent.ACTION_UP || super.onTouchEvent(e);
        }

        private float yOf(float s, float yd, float yc, float pitch) {
            if (s >= 1f) return yc + (s - 1f) * pitch;
            if (s <= 0f) return yd + s * pitch;
            return yd + s * s * (yc - yd);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            int count = count();
            int shownPhase = Math.min(2, phaseOf(Math.min(count, TOTAL - 1)));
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

            int first = (int) Math.floor(pos - 3), lastB = (int) Math.ceil(pos + 5);
            Bitmap dk = bead(cm == 0 ? darkTone(AUTO[shownPhase]) : darkTone(accent), true);
            RectF dst = new RectF();
            for (int kk = Math.max(0, first - 8); kk < TOTAL; kk++) {
                float s = pos - kk;
                if (s < -6.5f) break;
                float y = yOf(s, yd, yc, pitch);
                if (y < -D || y > h + D) continue;
                float sqy = 1f, sqx = 1f, flash = 0f;
                if (s >= 1f && s < 4f && landT != 0) {
                    float tt = (System.nanoTime() - landT) / 1e9f;
                    if (tt < 0.6f) {
                        float fall = 1f / (1f + (s - 1f) * 1.3f);
                        float am = (float) (Math.exp(-tt * 9f) * Math.sin(tt * 34f)) * 0.075f * fall;
                        sqy = 1f - am;
                        sqx = 1f + am * 0.6f;
                        if (s < 2f) flash = (float) Math.exp(-tt * 9f) * 0.6f;
                    }
                }
                dst.set(cx - D / 2f * sqx, y - D / 2f * sqy, cx + D / 2f * sqx, y + D / 2f * sqy);
                int col = cm == 0 ? AUTO[phaseOf(kk)] : COLORS[Math.min(cm, COLORS.length - 1)];
                if (s >= 1f) {
                    c.drawBitmap(bead(col, false), null, dst, bp);
                    if (flash > 0.01f) { // the glass catches the light for a moment when it lands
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
                } else { // the bead in the gap takes its colour from the bottom up
                    c.drawBitmap(dk, null, dst, bp);
                    c.save();
                    float fillS = smooth(0.45f, 1f, s);
                    float edgeY = y + D / 2f - fillS * D;
                    path.reset();
                    path.moveTo(dst.left - 2, edgeY);
                    int n = 8;
                    for (int q = 0; q <= n; q++) {
                        float xx = dst.left - 2 + (D + 4) * q / n;
                        path.lineTo(xx, edgeY + (float) Math.sin(q * 1.9f + s * 7f) * D * 0.035f);
                    }
                    path.lineTo(dst.right + 2, dst.bottom + 2);
                    path.lineTo(dst.left - 2, dst.bottom + 2);
                    path.close();
                    c.clipPath(path);
                    c.drawBitmap(bead(col, false), null, dst, bp);
                    c.restore();
                }
            }

            // ---- left: the three steps, the dhikr and the ring with the number
            float hx = w * 0.285f;
            float lineL = w * 0.05f, lineR = w * 0.49f, ly = h * 0.19f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(k.dp(1.6f));
            p.setColor(0x33FFFFFF);
            c.drawLine(lineL, ly, lineR, ly, p);
            float prog = Math.min(1f, (float) Math.min(count, TOTAL) / TOTAL);
            p.setColor(0xFFE0B25A);
            c.drawLine(lineL, ly, lineL + (lineR - lineL) * Math.min(1f, prog * 1.0f), ly, p);
            p.setStyle(Paint.Style.FILL);
            String[] stepNames = {tr("تسبیح", "تسبیح", "TASBIH", "تسبیح", "تسبيح"), tr("تحمید", "تحمید", "TAHMID", "تحمید", "تحميد"), tr("تکبیر", "تکبیر", "TAKBIR", "تکبیر", "تكبير")};
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(k.dp(9f));
            for (int i = 0; i < 3; i++) {
                float nx = lineL + (lineR - lineL) * i / 2f;
                boolean on = count > (i == 0 ? 0 : PHASE_END[i - 1]) || (count >= TOTAL);
                p.setColor(on ? 0xFFE0B25A : 0xFF555A60);
                c.drawCircle(nx, ly, k.dp(3.4f), p);
                tp.setColor(on ? 0xFFE8E8E8 : 0xFF777C82);
                c.drawText(stepNames[i], i == 0 ? nx + k.dp(14) : i == 2 ? nx - k.dp(14) : nx, ly + k.dp(15), tp);
            }

            tp.setTypeface(arabic);
            tp.setColor(0xFFFFFFFF);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(Math.min(k.dp(31), w * 0.085f));
            c.drawText(AR[shownPhase], hx, h * 0.285f, tp);
            tp.setTypeface(k.strong);
            tp.setColor(0xFF9AA0A6);
            tp.setTextSize(k.dp(11.5f));
            String[] mean = {L.t("bead_m0"), L.t("bead_m1"), L.t("bead_m2")};
            drawFit(c, mean[shownPhase], hx, h * 0.325f, w * 0.5f, tp);

            // ring of 100 dots
            float rcx = hx, rcy = h * 0.5f, rr = Math.min(w * 0.215f, h * 0.17f);
            int dots = TOTAL;
            for (int i = 0; i < dots; i++) {
                double ang = -Math.PI / 2 + 2 * Math.PI * i / dots;
                float dx = (float) Math.cos(ang) * rr, dy = (float) Math.sin(ang) * rr;
                boolean on = i < count;
                p.setColor(on ? (cm == 0 ? AUTO[phaseOf(i)] : accent) : 0x30FFFFFF);
                c.drawCircle(rcx + dx, rcy + dy, on ? k.dp(1.9f) : k.dp(1.4f), p);
            }
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setColor(0xFFFFFFFF);
            tp.setTextSize(rr * 0.78f);
            String num = L.num(count);
            float numW = tp.measureText(num);
            tp.setTextSize(rr * 0.34f);
            String of = "/" + L.num(TOTAL);
            float ofW = tp.measureText(of);
            float total = numW + ofW + k.dp(3);
            float startX = rcx - total / 2f;
            tp.setTextAlign(Paint.Align.LEFT);
            tp.setTextSize(rr * 0.78f);
            tp.setColor(0xFFFFFFFF);
            c.drawText(num, startX, rcy + rr * 0.27f, tp);
            tp.setTextSize(rr * 0.34f);
            tp.setColor(0xFF8A9096);
            c.drawText(of, startX + numW + k.dp(3), rcy + rr * 0.27f, tp);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(k.dp(12));
            tp.setColor(0xFF9AA0A6);
            String line = count >= TOTAL ? L.f("bead_done", L.num(TOTAL)) : L.f("tas_rounds", L.num(rounds())) + "  ·  " + L.f("bead_total", L.num(total()));
            tp.setColor(count >= TOTAL ? 0xFFFFE27A : 0xFF9AA0A6);
            drawFit(c, line, hx, rcy + rr + k.dp(26), w * 0.5f, tp);
            if (count >= TOTAL) {
                tp.setColor(0xFF8A9096);
                tp.setTextSize(k.dp(11));
                drawFit(c, L.t("bead_again"), hx, rcy + rr + k.dp(46), w * 0.5f, tp);
            }
        }

        private int darkTone(int c) { return c; }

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

        /** One line of text that is made smaller when it is wider than maxW. */
        private void drawFit(Canvas c, String s, float x, float y, float maxW, Paint paint) {
            float size = paint.getTextSize();
            float wid = paint.measureText(s);
            if (wid > maxW) paint.setTextSize(size * maxW / wid);
            c.drawText(s, x, y, paint);
            paint.setTextSize(size);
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
