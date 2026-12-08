package com.ghora.zikrbar;

import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.view.WindowManager;

import java.util.HashMap;
import java.util.Map;

/** Shared fonts, number formatting and helpers that keep the app working on Android 6 and 7. */
final class Ui {
    private static final Map<String, Typeface> fonts = new HashMap<>();

    private Ui() {}

    /** Loads a font from assets/fonts (works on every Android version). */
    static Typeface font(Context c, String name) {
        Typeface t = fonts.get(name);
        if (t == null) {
            try {
                t = Typeface.createFromAsset(c.getApplicationContext().getAssets(), "fonts/" + name + ".ttf");
            } catch (RuntimeException e) {
                t = Typeface.DEFAULT;
            }
            fonts.put(name, t);
        }
        return t;
    }

    static Typeface amiri(Context c) {
        return font(c, "amiri");
    }

    static Typeface amiriBold(Context c) {
        return font(c, "amiri_bold");
    }

    /** Starts the dhikr service: foreground-start on Android 8+, normal start on Android 6/7. */
    static void startZikrService(Context c, Intent i) {
        if (Build.VERSION.SDK_INT >= 26) {
            c.startForegroundService(i);
        } else {
            c.startService(i);
        }
    }

    /** Notification builder that uses channels only where Android supports them (8+). */
    @SuppressWarnings("deprecation")
    static Notification.Builder notif(Context c, String channel, boolean quiet) {
        if (Build.VERSION.SDK_INT >= 26) return new Notification.Builder(c, channel);
        Notification.Builder b = new Notification.Builder(c);
        b.setPriority(quiet ? Notification.PRIORITY_LOW : Notification.PRIORITY_DEFAULT);
        return b;
    }

    /** Window type for views drawn over other apps. */
    @SuppressWarnings("deprecation")
    static int overlayType() {
        return Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private static android.graphics.Bitmap allah;

    /** The name of Allah Ta'ala (ﷲ in the Amiri font), white on transparent, for notification icons. */
    static synchronized android.graphics.Bitmap allahIcon(Context c) {
        if (allah != null) return allah;
        int size = 128;
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
        // yellow disc, the name cut out of it (transparent), so it reads in the status bar
        android.graphics.Paint d = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        d.setColor(0xFFF4C442);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, d);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF000000);
        p.setTypeface(font(c, "ghora_lemonada"));
        p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
        p.setStyle(android.graphics.Paint.Style.FILL_AND_STROKE);
        p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
        String word = "\uFDF2";
        android.graphics.Rect b = new android.graphics.Rect();
        p.setTextSize(100f);
        p.setStrokeWidth(2f);
        p.getTextBounds(word, 0, word.length(), b);
        float target = size * 0.66f;
        float s = Math.min(target / b.width(), target / b.height());
        p.setTextSize(100f * s);
        p.setStrokeWidth(2f * s);
        p.getTextBounds(word, 0, word.length(), b);
        canvas.drawText(word, size / 2f - b.exactCenterX(), size / 2f - b.exactCenterY(), p);
        allah = bmp;
        return bmp;
    }

    /** Writes a number with the digits of the chosen language. */
    static String fa(int n) {
        return L.num(n);
    }
}
