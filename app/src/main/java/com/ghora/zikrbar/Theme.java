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
    /** Themes offered in the picker (the others are retired and map to Noor). */
    static final int[] SHOWN = {AURORA, EMERALD, DAWN, NOOR};

    private static int live(int t) {
        for (int x : SHOWN) if (x == t) return t;
        return NOOR;
    }

    static final String[] KEYS = {"th_aurora", "th_emerald", "th_dawn", "th_frost", "th_turquoise", "th_classic", "th_sunrise", "th_noor"};

    static int id = AURORA;
    static boolean dark, glass;
    /** page colour, three light spots behind the glass, and their strengths */
    static int base, spot1, spot2, spot3;
    /** see-through card fill (top and bottom) and its border */
    static int cardTop, cardBottom, border;

    private Theme() {}

    static int saved(Context c) {
        android.content.SharedPreferences sp = c.getSharedPreferences("zikr", Context.MODE_PRIVATE);
        if (!sp.getBoolean("noorMig2", false)) {
            sp.edit().putInt("theme", NOOR).putBoolean("noorMig2", true).apply();
            return NOOR;
        }
        return live(sp.getInt("theme", NOOR));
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
        a.getWindow().setBackgroundDrawable(new Lights(a.getResources()));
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

    /** Cream card with a gold border and a faint skyline at the bottom (Noor theme). */
    static final class NoorCard extends GradientDrawable {
        private final Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path sky = new Path(), clip = new Path();
        private final float rad;

        NoorCard(float radiusPx, float strokePx) {
            super(Orientation.TOP_BOTTOM, id == NOOR ? new int[]{0xFFFFFDF1, 0xFFF7F0CD}
                    : dark ? new int[]{0x38FFFFFF, 0x1CFFFFFF} : new int[]{0xF2FFFFFF, 0xCCFFFBEA});
            rad = radiusPx;
            setCornerRadius(radiusPx);
            int line = id == NOOR ? 0xFFE3B53A : Kit.GOLD_LINE;
            setStroke(Math.max(2, Math.round(strokePx * 1.9f)), line);
            sp.setColor((line & 0xFFFFFF) | (dark ? 0x26000000 : 0x2E000000));
        }

        @Override
        public void draw(Canvas c) {
            super.draw(c);
            Rect b = getBounds();
            if (b.width() < 60 || b.height() < 60) return;
            float w = b.width(), u = w / 100f, y0 = b.bottom - 3, x0 = b.left;
            clip.reset();
            clip.addRoundRect(new android.graphics.RectF(b), rad, rad, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            sky.reset();
            sky.moveTo(x0, y0);
            sky.lineTo(x0, y0 - 5 * u);
            sky.lineTo(x0 + 12 * u, y0 - 5 * u);
            sky.lineTo(x0 + 12 * u, y0 - 16 * u);
            sky.lineTo(x0 + 14 * u, y0 - 20 * u);
            sky.lineTo(x0 + 16 * u, y0 - 16 * u);
            sky.lineTo(x0 + 16 * u, y0 - 5 * u);
            sky.lineTo(x0 + 24 * u, y0 - 5 * u);
            sky.cubicTo(x0 + 24 * u, y0 - 14 * u, x0 + 42 * u, y0 - 14 * u, x0 + 42 * u, y0 - 5 * u);
            sky.lineTo(x0 + 58 * u, y0 - 5 * u);
            sky.cubicTo(x0 + 58 * u, y0 - 17 * u, x0 + 78 * u, y0 - 17 * u, x0 + 78 * u, y0 - 5 * u);
            sky.lineTo(x0 + 84 * u, y0 - 5 * u);
            sky.lineTo(x0 + 84 * u, y0 - 18 * u);
            sky.lineTo(x0 + 86 * u, y0 - 22 * u);
            sky.lineTo(x0 + 88 * u, y0 - 18 * u);
            sky.lineTo(x0 + 88 * u, y0 - 5 * u);
            sky.lineTo(x0 + w, y0 - 5 * u);
            sky.lineTo(x0 + w, y0);
            sky.close();
            c.drawPath(sky, sp);
            c.restore();
        }
    }

    /** See-through glass card. */
    static GradientDrawable card(float radiusPx, float strokePx) {
        return new NoorCard(radiusPx, strokePx);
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

        private final android.content.res.Resources res;

        Lights(android.content.res.Resources r0) {
            res = r0;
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
            return r;
        }

        private android.graphics.Bitmap header;

        private static int mix(int a, int b, float t) {
            int r = 0xFF000000;
            for (int sh = 0; sh <= 16; sh += 8) {
                int x = (a >> sh) & 255, y = (b >> sh) & 255;
                r |= Math.round(x + (y - x) * t) << sh;
            }
            return r;
        }

        private static android.graphics.ColorMatrixColorFilter hue(float deg) {
            double a = Math.toRadians(deg), cs = Math.cos(a), sn = Math.sin(a);
            float[] m = {
                (float) (0.213 + cs * 0.787 - sn * 0.213), (float) (0.715 - cs * 0.715 - sn * 0.715), (float) (0.072 - cs * 0.072 + sn * 0.928), 0, 0,
                (float) (0.213 - cs * 0.213 + sn * 0.143), (float) (0.715 + cs * 0.285 + sn * 0.140), (float) (0.072 - cs * 0.072 - sn * 0.283), 0, 0,
                (float) (0.213 - cs * 0.213 - sn * 0.787), (float) (0.715 - cs * 0.715 + sn * 0.715), (float) (0.072 + cs * 0.928 + sn * 0.072), 0, 0,
                0, 0, 0, 1, 0};
            return new android.graphics.ColorMatrixColorFilter(m);
        }

        /** The Noor header scene; other themes get the same scene tinted with their own colours. */
        private void noor(Canvas c, Rect b) {
            float w = b.width(), hh = b.height();
            int top = 0xFF1B8C70, bot = 0xFFCDEBD6;
            float shift = 0;
            switch (id) {
                case AURORA: top = 0xFF2B3C96; bot = base; shift = 85; break;
                case EMERALD: top = 0xFF168A4A; bot = base; shift = -18; break;
                case DAWN: top = 0xFFD9822B; bot = base; shift = -105; break;
                case FROST: top = 0xFF4A9FA3; bot = base; shift = 28; break;
                case TURQUOISE: top = 0xFF0E8F90; bot = base; shift = 12; break;
                case SUNRISE: top = 0xFF4BA3E3; bot = base; shift = 75; break;
                default: break;
            }
            int[] cols = id == NOOR ? new int[]{0xFF1B8C70, 0xFF55BB9F, 0xFF8EDBC3, 0xFFB7E7D2, 0xFFCDEBD6}
                    : new int[]{top, mix(top, bot, 0.35f), mix(top, bot, 0.7f), mix(top, bot, 0.92f), bot};
            p.setShader(new android.graphics.LinearGradient(0, 0, 0, hh,
                    cols, new float[]{0f, 0.2f, 0.45f, 0.8f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, hh, p);
            p.setShader(null);
            if (header == null) {
                try {
                    header = android.graphics.BitmapFactory.decodeResource(res, R.drawable.noor_header);
                } catch (RuntimeException e) {
                    header = null;
                }
            }
            if (header != null) {
                float s = w / header.getWidth();
                p.setColorFilter(shift == 0 ? null : hue(shift));
                c.drawBitmap(header, null, new android.graphics.RectF(0, 0, w, header.getHeight() * s), p);
                p.setColorFilter(null);
            }
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            if (glass) {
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
