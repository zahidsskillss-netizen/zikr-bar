package com.ghora.zikrbar;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

/**
 * App themes. "Midnight Aurora" (glass) is the default; the others are Emerald Night, Golden Dawn,
 * Pearl Frost, Turquoise Mosaic and the original Classic look. Glass themes draw soft colour lights
 * behind see-through cards with a thin light border.
 */
final class Theme {

    static final int AURORA = 0, EMERALD = 1, DAWN = 2, FROST = 3, TURQUOISE = 4, CLASSIC = 5, SUNRISE = 6, NOOR = 7;
    static final String[] KEYS = {"th_aurora", "th_emerald", "th_dawn", "th_frost", "th_turquoise", "th_classic", "th_sunrise", "th_noor"};

    static int id = AURORA;
    static boolean dark, glass;
    /** page colour, three light spots behind the glass, and their strengths */
    static int base, spot1, spot2, spot3;
    /** see-through card fill (top and bottom) and its border */
    static int cardTop, cardBottom, border;

    private Theme() {}

    static int saved(Context c) {
        return c.getSharedPreferences("zikr", Context.MODE_PRIVATE).getInt("theme", NOOR);
    }

    static void save(Context c, int t) {
        c.getSharedPreferences("zikr", Context.MODE_PRIVATE).edit().putInt("theme", t).apply();
    }

    /** Loads the saved theme into the shared colours (called from L.init on every screen). */
    static void load(Context c) {
        set(saved(c));
    }

    static void set(int t) {
        id = Math.max(0, Math.min(NOOR, t));
        switch (id) {
            case EMERALD:
                pal(true, 0xFF04140D, 0xD90F8A53, 0x73C9A227, 0x991D6B8F,
                        0xFFF2FFF7, 0xFFBFE6CF, 0xFF8FF0BF, 0xFF13A463, 0xFF0B5D39, 0xFF0A3D26, 0xFFF3D77A, 0xFFF3D77A);
                break;
            case DAWN:
                pal(false, 0xFFFBE7C6, 0xBFF5A524, 0x80E9795A, 0xE6FFF3B0,
                        0xFF2B1C02, 0xFF6E4A0C, 0xFF7A4E06, 0xFF5A3B06, 0xFF3D2803, 0xFF2B1C02, 0xFFF6D27A, 0xFFB7791F);
                break;
            case FROST:
                pal(false, 0xFFEEF3F0, 0xCC8FE3B8, 0xB3A9CDFA, 0xB3F7DC8F,
                        0xFF10281C, 0xFF3F5A4C, 0xFF0F7A4B, 0xFF0F7A4B, 0xFF0B5D39, 0xFF0B3D27, 0xFFF3E3A5, 0xFFB8860B);
                break;
            case TURQUOISE:
                pal(true, 0xFF053B3F, 0x8C14B8A6, 0x66E7B36A, 0x800E7490,
                        0xFFEFFFFC, 0xFFA7E6DD, 0xFF7FF5E6, 0xFF0D9488, 0xFF115E59, 0xFF0B3F3C, 0xFFF4CF96, 0xFFF4CF96);
                break;
            case SUNRISE:
                pal(false, 0xFFEAF6FF, 0xCCFFE27A, 0xB3A5E2B8, 0xB38FD3FF,
                        0xFF10301F, 0xFF3F6153, 0xFF0F7A4B, 0xFF16A163, 0xFF0B7A4B, 0xFF0B4D33, 0xFFFFE27A, 0xFFD9A60E);
                break;
            case NOOR:
                pal(false, 0xFF54BE97, 0xCCFFE9A0, 0x9946C79A, 0x99FFF3C4,
                        0xFF0C3B2A, 0xFF3F6B58, 0xFF0F7A4B, 0xFF16A163, 0xFF0B7A4B, 0xFF0B4D33, 0xFFFFE27A, 0xFFD9A60E);
                cardTop = 0xFFFFFDF0;
                cardBottom = 0xFFF6EFCB;
                border = 0xFFE3B53A;
                Kit.SOFT = 0xFFFFF6D6;
                Kit.CARD = 0xFFFFFBEA;
                Kit.LINE = 0xFFE3B53A;
                base = 0xFFE3F3D5;
                Kit.BG = 0xFFE3F3D5;
                break;
            case CLASSIC:
                classic();
                break;
            default:
                pal(true, 0xFF070B1F, 0x732DD4BF, 0x807C3AED, 0x59E0B040,
                        0xFFEEF4FF, 0xFFA9C2E8, 0xFF5EEAD4, 0xFF0F9B8E, 0xFF115E59, 0xFF0B3B39, 0xFFE8C96A, 0xFFE8C96A);
        }
    }

    /** Sets a glass palette and maps it onto the colours every screen uses. */
    private static void pal(boolean isDark, int bg, int s1, int s2, int s3, int ink, int muted, int link,
                            int green2, int green, int deep, int gold, int goldLine) {
        dark = isDark;
        glass = true;
        base = bg;
        spot1 = s1;
        spot2 = s2;
        spot3 = s3;
        cardTop = isDark ? 0x2EFFFFFF : 0x99FFFFFF;
        cardBottom = isDark ? 0x12FFFFFF : 0x59FFFFFF;
        border = isDark ? 0x40FFFFFF : 0xE6FFFFFF;

        Kit.GREEN = link;
        Kit.GREEN2 = green2;
        Kit.DARK = deep;
        Kit.INK = ink;
        Kit.MUTED = muted;
        Kit.LINE = border;
        Kit.BG = bg;
        Kit.SOFT = isDark ? 0x14FFFFFF : 0x66FFFFFF;
        Kit.GOLD = gold;
        Kit.GOLD_LINE = goldLine;
        Kit.CARD = isDark ? 0x1AFFFFFF : 0x80FFFFFF;
        Kit.ON_CARD_DIM = isDark ? 0x24FFFFFF : 0x1A000000;

        TasbihActivity.D_BG = bg;
        TasbihActivity.D_BG2 = bg;
        TasbihActivity.D_CARD = Kit.CARD;
        TasbihActivity.D_HEAD = 0x00000000;
        TasbihActivity.D_TEXT = ink;
        TasbihActivity.D_MUTED = muted;
        TasbihActivity.D_ACCENT = link;
        TasbihActivity.D_GOLD = isDark ? gold : goldLine;
    }

    private static void classic() {
        dark = false;
        glass = false;
        base = 0xFFF1F4EF;
        spot1 = spot2 = spot3 = 0;
        cardTop = cardBottom = 0xFFFFFFFF;
        border = 0xFFE1E8E0;
        Kit.GREEN = 0xFF1B5E20;
        Kit.GREEN2 = 0xFF2E7D32;
        Kit.DARK = 0xFF0B3319;
        Kit.INK = 0xFF16231A;
        Kit.MUTED = 0xFF66746A;
        Kit.LINE = 0xFFE1E8E0;
        Kit.BG = 0xFFF1F4EF;
        Kit.SOFT = 0xFFF6F8F4;
        Kit.GOLD = 0xFFF3E3A5;
        Kit.GOLD_LINE = 0xFFC9A227;
        Kit.CARD = 0xFFFFFFFF;
        Kit.ON_CARD_DIM = 0x1A000000;
        TasbihActivity.D_BG = 0xFF0D1B18;
        TasbihActivity.D_BG2 = 0xFF0F2B27;
        TasbihActivity.D_CARD = 0xFF1A2724;
        TasbihActivity.D_HEAD = 0xFF0F2A1C;
        TasbihActivity.D_TEXT = 0xFFFFFFFF;
        TasbihActivity.D_MUTED = 0x99FFFFFF;
        TasbihActivity.D_ACCENT = 0xFF63D3A0;
        TasbihActivity.D_GOLD = 0xFFE9C46A;
    }

    /** A faint overlay that shows on this theme: white on dark themes, black on light ones. */
    static int ov(int alpha) {
        boolean darkPage = dark || id == CLASSIC;
        return (alpha << 24) | (darkPage ? 0xFFFFFF : 0x000000);
    }

    /** Sets the page background (colour lights) and the system bar colours. */
    static void window(Activity a) {
        a.getWindow().setBackgroundDrawable(new Lights());
        int bar = glass ? (dark ? base : Kit.DARK) : Kit.GREEN2;
        a.getWindow().setStatusBarColor(bar);
        a.getWindow().setNavigationBarColor(base);
    }

    /** Same for the dark pages (tasbih, prayer, duas) in the classic theme. */
    static void darkWindow(Activity a) {
        if (glass) {
            window(a);
            return;
        }
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{TasbihActivity.D_BG, TasbihActivity.D_BG2});
        a.getWindow().setBackgroundDrawable(g);
        a.getWindow().setStatusBarColor(TasbihActivity.D_HEAD);
        a.getWindow().setNavigationBarColor(TasbihActivity.D_BG2);
    }

    /** Shadows look muddy under see-through cards, so only the classic theme keeps them. */
    static void elev(View v, float px) {
        v.setElevation(glass ? 0 : px);
    }

    /** See-through glass card. */
    static GradientDrawable card(float radiusPx, float strokePx) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{cardTop, cardBottom});
        g.setCornerRadius(radiusPx);
        g.setStroke(Math.max(1, Math.round(id == NOOR ? strokePx * 1.8f : strokePx)), border);
        return g;
    }

    /** Page background: base colour with three soft colour lights (and, in the Noor theme, a living night-to-dawn scene). */
    static final class Lights extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                if (getCallback() == null) return;
                invalidateSelf();
                h.postDelayed(this, 50);
            }
        };
        private final float[] fx = new float[22], fy = new float[22], fs = new float[22], fp = new float[22];

        Lights() {
            java.util.Random r = new java.util.Random(7);
            for (int i = 0; i < fx.length; i++) {
                fx[i] = r.nextFloat();
                fy[i] = r.nextFloat();
                fs[i] = 0.6f + r.nextFloat() * 1.6f;
                fp[i] = r.nextFloat() * 6.28f;
            }
        }

        @Override
        public boolean setVisible(boolean visible, boolean restart) {
            boolean r = super.setVisible(visible, restart);
            h.removeCallbacks(tick);
            if (visible && id == NOOR) h.postDelayed(tick, 50);
            return r;
        }

        private void noor(Canvas c, Rect b) {
            float w = b.width(), hh = b.height();
            float t = (System.nanoTime() / 1_000_000L % 600000L) / 1000f;
            p.setShader(new android.graphics.LinearGradient(0, 0, 0, hh,
                    new int[]{0xFF1E9577, 0xFF4DB894, 0xFF9FDDC2, 0xFFE3F3D5}, new float[]{0f, 0.28f, 0.6f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, hh, p);
            p.setShader(null);
            // glow behind the skyline, slowly breathing
            float br = 0.5f + 0.5f * (float) Math.sin(t * 0.9);
            spot(c, w * 0.5f, hh * 0.20f, w * 0.9f, ((int) (60 + 40 * br) << 24) | 0xFFF2B0);
            // crescent moon
            float mx = w * 0.84f, my = hh * 0.075f, mr = w * 0.07f;
            spot(c, mx, my, mr * 3.2f, ((int) (70 + 40 * br) << 24) | 0xFFF4C8);
            p.setColor(0xFFFFEFB0);
            c.drawCircle(mx, my, mr, p);
            p.setColor(0xFF1E9577);
            c.drawCircle(mx + mr * 0.45f, my - mr * 0.12f, mr * 0.92f, p);
            // twinkling stars in the upper sky
            for (int i = 0; i < 12; i++) {
                float a = 0.5f + 0.5f * (float) Math.sin(t * 1.8f + fp[i]);
                p.setColor(((int) (60 + 190 * a) << 24) | 0xFFF6D6);
                c.drawCircle(fx[i] * w, fy[i] * hh * 0.16f, 0.8f + fs[i] * a, p);
            }
            // skyline of domes and minarets with warm windows
            p.setColor(0x66086B52);
            float base0 = hh * 0.235f, u = w / 100f;
            Path sk = new Path();
            sk.moveTo(0, base0);
            sk.lineTo(0, base0 - 3 * u);
            sk.lineTo(10 * u, base0 - 3 * u);
            sk.cubicTo(10 * u, base0 - 13 * u, 30 * u, base0 - 13 * u, 30 * u, base0 - 3 * u);
            sk.lineTo(36 * u, base0 - 3 * u);
            sk.lineTo(36 * u, base0 - 20 * u);
            sk.lineTo(38.5f * u, base0 - 25 * u);
            sk.lineTo(41 * u, base0 - 20 * u);
            sk.lineTo(41 * u, base0 - 3 * u);
            sk.lineTo(44 * u, base0 - 3 * u);
            sk.cubicTo(44 * u, base0 - 22 * u, 66 * u, base0 - 22 * u, 66 * u, base0 - 3 * u);
            sk.lineTo(70 * u, base0 - 3 * u);
            sk.lineTo(70 * u, base0 - 18 * u);
            sk.lineTo(72.5f * u, base0 - 23 * u);
            sk.lineTo(75 * u, base0 - 18 * u);
            sk.lineTo(75 * u, base0 - 3 * u);
            sk.lineTo(82 * u, base0 - 3 * u);
            sk.cubicTo(82 * u, base0 - 10 * u, 96 * u, base0 - 10 * u, 96 * u, base0 - 3 * u);
            sk.lineTo(w, base0 - 3 * u);
            sk.lineTo(w, base0);
            sk.close();
            c.drawPath(sk, p);
            for (int i = 0; i < 6; i++) {
                float a = 0.55f + 0.45f * (float) Math.sin(t * 2.1f + i * 1.7f);
                float wx = (20 + i * 11 + (i > 2 ? 4 : 0)) * u;
                spot(c, wx, base0 - 5.5f * u, 2.2f * u, ((int) (200 * a) << 24) | 0xFFD878);
            }
            // light rays
            p.setShader(null);
            float ray = 0.5f + 0.5f * (float) Math.sin(t * 0.6);
            p.setColor(((int) (22 + 18 * ray) << 24) | 0xFFFFFF);
            Path r = new Path();
            r.moveTo(w * 0.5f - 6 * u, 0);
            r.lineTo(w * 0.5f + 6 * u, 0);
            r.lineTo(w * 0.95f, hh * 0.6f);
            r.lineTo(w * 0.55f, hh * 0.6f);
            r.close();
            c.drawPath(r, p);
            // rising golden fireflies
            for (int i = 0; i < fx.length; i++) {
                float y = ((fy[i] - t * 0.012f * fs[i]) % 1f + 1f) % 1f;
                float x = fx[i] + 0.02f * (float) Math.sin(t * 0.7 + fp[i]);
                float a = 0.5f + 0.5f * (float) Math.sin(t * 2.2f + fp[i]);
                spot(c, x * w, y * hh, 3.5f * fs[i] * u * 0.5f + 2, ((int) (150 * a) << 24) | 0xFFE6A0);
            }
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            if (id == NOOR) {
                noor(c, b);
                return;
            }
            c.drawColor(base);
            if (!glass) return;
            float w = b.width(), h = b.height();
            spot(c, w * 0.95f, h * 0.08f, w * 0.85f, spot1);
            spot(c, w * 0.05f, h * 0.42f, w * 0.80f, spot2);
            spot(c, w * 0.70f, h * 0.95f, w * 0.75f, spot3);
        }

        private void spot(Canvas c, float x, float y, float r, int color) {
            p.setShader(new RadialGradient(x, y, r, new int[]{color, color & 0x00FFFFFF},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r, p);
        }

        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
