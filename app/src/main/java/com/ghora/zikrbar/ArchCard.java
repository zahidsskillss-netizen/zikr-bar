package com.ghora.zikrbar;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/**
 * A gold-framed arch card (picture from the design: purple sun, black moon, green mosque) with the title written on it.
 * It sways gently and a light sweeps across it every few seconds.
 */
final class ArchCard extends View {

    static final int SUN = 0, MOON = 1, MOSQUE = 2;
    private static final int[] RES = {R.drawable.arch_purple, R.drawable.arch_black, R.drawable.arch_green};

    private final int icon, ink;
    private final String title;
    private final float phase;
    private final Kit k;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap bmp;
    private ObjectAnimator sway;
    private ValueAnimator clock;
    private float t;

    ArchCard(Context c, Kit k, int icon, String title, int ink, float phase, OnClickListener open) {
        super(c);
        this.k = k;
        this.icon = icon;
        this.title = title;
        this.ink = ink;
        this.phase = phase;
        tp.setTypeface(k.strong);
        setOnClickListener(open);
        setClickable(true);
        try {
            bmp = BitmapFactory.decodeResource(c.getResources(), RES[icon]);
        } catch (RuntimeException e) {
            bmp = null;
        }
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(k.dp(106), k.dp(150));
        setPivotX(k.dp(53));
        setPivotY(k.dp(4));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        sway = ObjectAnimator.ofFloat(this, View.ROTATION, -1.6f, 1.6f);
        sway.setDuration(2500);
        sway.setRepeatMode(ValueAnimator.REVERSE);
        sway.setRepeatCount(ValueAnimator.INFINITE);
        sway.setInterpolator(new AccelerateDecelerateInterpolator());
        sway.start();
        sway.setCurrentPlayTime((long) (phase * 700));
        clock = ValueAnimator.ofFloat(0f, 1f);
        clock.setDuration(1000);
        clock.setRepeatCount(ValueAnimator.INFINITE);
        clock.addUpdateListener(a -> {
            t = (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000f + phase;
            invalidate();
        });
        clock.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (sway != null) sway.cancel();
        if (clock != null) clock.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start();
        else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) animate().scaleX(1f).scaleY(1f).setDuration(160).start();
        return super.onTouchEvent(e);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (bmp == null) return;
        float w = getWidth(), h = getHeight();
        RectF dst = new RectF(0, 0, w, h);
        int layer = c.saveLayer(dst, null);
        p.setAlpha(255);
        p.setShader(null);
        c.drawBitmap(bmp, null, dst, p);
        // a light that sweeps across now and then
        float cyc = (t * 0.18f) % 1f;
        if (cyc < 0.34f) {
            float f = cyc / 0.34f, sx = -w * 0.5f + f * w * 2.0f;
            p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
            p.setShader(new LinearGradient(sx - w * 0.18f, 0, sx + w * 0.18f, 0,
                    new int[]{0x00FFFFFF, 0x70FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            c.save();
            c.rotate(16, w / 2f, h / 2f);
            c.drawRect(sx - w * 0.2f, -h * 0.3f, sx + w * 0.2f, h * 1.3f, p);
            c.restore();
            p.setXfermode(null);
            p.setShader(null);
        }
        c.restoreToCount(layer);
        // the title
        tp.setColor(ink);
        tp.setTextSize(k.dp(13.5f));
        tp.setShadowLayer(k.dp(1.5f), 0, k.dp(1), 0x73000000);
        int lw = (int) (w - k.dp(16));
        StaticLayout sl = StaticLayout.Builder.obtain(title, 0, title.length(), tp, lw)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(2)
                .setEllipsize(android.text.TextUtils.TruncateAt.END).build();
        c.save();
        c.translate((w - lw) / 2f, h * 0.70f);
        sl.draw(c);
        c.restore();
        tp.setShadowLayer(0, 0, 0, 0);
    }
}
