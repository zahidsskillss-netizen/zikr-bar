package com.ghora.zikrbar;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/**
 * A hanging arch card: ring, rope, a softly swaying arch with a thin inner border, a light that sweeps over it and
 * a small picture that moves in its own way (sun pulses, moon floats, mosque glows, beads turn, bell rings, book floats).
 */
final class ArchCard extends View {

    static final int SUN = 0, MOON = 1, MOSQUE = 2, BEADS = 3, BELL = 4, BOOK = 5;

    private final int icon, top, bottom, rim, ink;
    private final String title;
    private final float phase;
    private final Kit k;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path card = new Path(), tmp = new Path(), tmp2 = new Path();
    private ObjectAnimator sway;
    private ValueAnimator clock;
    private float t;
    private float press;

    ArchCard(Context c, Kit k, int icon, String title, int top, int bottom, int rim, int ink, float phase, OnClickListener open) {
        super(c);
        this.k = k;
        this.icon = icon;
        this.title = title;
        this.top = top;
        this.bottom = bottom;
        this.rim = rim;
        this.ink = ink;
        this.phase = phase;
        tp.setTypeface(k.strong);
        tp.setTextAlign(Paint.Align.LEFT);
        setOnClickListener(open);
        setClickable(true);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(k.dp(104), k.dp(186));
        setPivotX(k.dp(52));
        setPivotY(k.dp(10));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        sway = ObjectAnimator.ofFloat(this, View.ROTATION, -2.2f, 2.2f);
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
        float w = getWidth(), h = getHeight(), cx = w / 2f;
        float cw = w - k.dp(4), cl = cx - cw / 2f, ct = k.dp(34);
        // ring and rope
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(k.dp(3));
        p.setShader(null);
        p.setColor(0xFFB9C3CC);
        c.drawCircle(cx, k.dp(12), k.dp(9), p);
        p.setStrokeWidth(k.dp(1.6f));
        p.setColor(0xFF93A0AB);
        c.drawLine(cx, k.dp(21), cx, ct + k.dp(2), p);
        // card shape
        float r = cw / 2f, sm = k.dp(14);
        card.reset();
        card.addRoundRect(new RectF(cl, ct, cl + cw, h - k.dp(12)), new float[]{r, r, r, r, sm, sm, sm, sm}, Path.Direction.CW);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x14000000);
        c.save();
        c.translate(0, k.dp(9));
        c.drawPath(card, p);
        c.restore();
        p.setColor(0x24000000);
        c.save();
        c.translate(0, k.dp(5));
        c.drawPath(card, p);
        c.restore();
        p.setShader(new LinearGradient(0, ct, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawPath(card, p);
        p.setShader(null);
        // borders
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(k.dp(2));
        p.setColor(rim);
        c.drawPath(card, p);
        c.save();
        c.clipPath(card);
        p.setStrokeWidth(k.dp(1));
        p.setColor((rim & 0x00FFFFFF) | 0x8C000000);
        RectF in = new RectF(cl + k.dp(5), ct + k.dp(5), cl + cw - k.dp(5), h - k.dp(17));
        tmp.reset();
        float ri = r - k.dp(5), si = sm - k.dp(3);
        tmp.addRoundRect(in, new float[]{ri, ri, ri, ri, si, si, si, si}, Path.Direction.CW);
        c.drawPath(tmp, p);
        // light that sweeps across every few seconds
        float cyc = (t * 0.18f) % 1f;
        if (cyc < 0.34f) {
            float f = cyc / 0.34f, sx = cl - cw * 0.6f + f * cw * 2.2f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(sx - cw * 0.18f, 0, sx + cw * 0.18f, 0,
                    new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            c.save();
            c.rotate(16, cx, (ct + h) / 2f);
            c.drawRect(sx - cw * 0.2f, ct - k.dp(30), sx + cw * 0.2f, h + k.dp(30), p);
            c.restore();
            p.setShader(null);
        }
        c.restore();
        // picture
        float isz = k.dp(56), ix = cx - isz / 2f, iy = ct + (h - ct) * 0.2f;
        c.save();
        c.translate(ix, iy);
        c.scale(isz / 64f, isz / 64f);
        p.setStyle(Paint.Style.FILL);
        drawIcon(c);
        c.restore();
        // title
        tp.setColor(ink);
        tp.setTextSize(k.dp(13.5f));
        tp.setShadowLayer(k.dp(1.5f), 0, k.dp(1), 0x59000000);
        int lw = (int) (cw - k.dp(14));
        StaticLayout sl = StaticLayout.Builder.obtain(title, 0, title.length(), tp, lw)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(2).setLineSpacing(0, 1.0f)
                .setEllipsize(android.text.TextUtils.TruncateAt.END).build();
        c.save();
        c.translate(cx - lw / 2f, iy + isz + k.dp(14));
        sl.draw(c);
        c.restore();
        tp.setShadowLayer(0, 0, 0, 0);
    }

    private float s(float speed, float off) {
        return (float) Math.sin(t * speed + off);
    }

    private void drawIcon(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        switch (icon) {
            case SUN: {
                float sc = 1f + 0.07f * s(2.1f, 0);
                c.save();
                c.scale(sc, sc, 32, 32);
                p.setColor(0xFFFFB703);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(4);
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4 + t * 0.25;
                    c.drawLine(32 + (float) Math.cos(a) * 21, 32 + (float) Math.sin(a) * 21,
                            32 + (float) Math.cos(a) * 29, 32 + (float) Math.sin(a) * 29, p);
                }
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFD23F);
                c.drawCircle(32, 32, 14, p);
                c.restore();
                break;
            }
            case MOON: {
                c.save();
                c.translate(0, 2.5f * s(1.6f, 0));
                tmp.reset();
                tmp.addCircle(30, 32, 24, Path.Direction.CW);
                tmp2.reset();
                tmp2.addCircle(41, 25, 20, Path.Direction.CW);
                tmp.op(tmp2, Path.Op.DIFFERENCE);
                p.setColor(0xFFF4C95D);
                c.drawPath(tmp, p);
                c.restore();
                for (int i = 0; i < 3; i++) {
                    float a = 0.5f + 0.5f * s(2.6f, i * 1.4f);
                    p.setColor(((int) (70 + 185 * a) << 24) | 0xF4C95D);
                    c.drawCircle(i == 0 ? 50 : i == 1 ? 56 : 40, i == 0 ? 14 : i == 1 ? 32 : 8, 1.6f + 1.2f * a, p);
                }
                break;
            }
            case MOSQUE: {
                float sc = 1f + 0.05f * s(2f, 0);
                c.save();
                c.scale(sc, sc, 32, 58);
                p.setColor(0xFFF4D77A);
                c.drawRect(14, 32, 50, 58, p);
                c.drawRect(6, 20, 13, 58, p);
                c.drawRect(51, 20, 58, 58, p);
                p.setColor(0xFFFFE9A0);
                tmp.reset();
                tmp.moveTo(18, 32);
                tmp.cubicTo(18, 20, 26, 16, 32, 6);
                tmp.cubicTo(38, 16, 46, 20, 46, 32);
                tmp.close();
                c.drawPath(tmp, p);
                tmp.reset();
                tmp.moveTo(6, 20);
                tmp.lineTo(9.5f, 11);
                tmp.lineTo(13, 20);
                tmp.close();
                tmp.moveTo(51, 20);
                tmp.lineTo(54.5f, 11);
                tmp.lineTo(58, 20);
                tmp.close();
                c.drawPath(tmp, p);
                p.setColor(0xFF0B5A3F);
                tmp.reset();
                tmp.moveTo(26, 58);
                tmp.lineTo(26, 46);
                tmp.arcTo(new RectF(26, 40, 38, 52), 180, 180);
                tmp.lineTo(38, 58);
                tmp.close();
                c.drawPath(tmp, p);
                c.restore();
                break;
            }
            case BEADS: {
                c.save();
                c.rotate(t * 24f, 32, 32);
                p.setColor(0xFFFFFFFF);
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5;
                    c.drawCircle(32 + (float) Math.cos(a) * 25, 32 + (float) Math.sin(a) * 25, 5, p);
                }
                c.restore();
                float sc = 1f + 0.08f * s(2.2f, 0);
                p.setColor(0xFFFFD23F);
                c.drawCircle(32, 32, 12 * sc, p);
                p.setColor(0xFF0B5F8A);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(k.strong);
                p.setTextSize(14);
                c.drawText("33", 32, 37, p);
                break;
            }
            case BELL: {
                float cyc = (t % 3.2f) / 3.2f, ang = 0;
                if (cyc > 0.6f) {
                    float u = (cyc - 0.6f) / 0.4f;
                    ang = (float) (Math.sin(u * Math.PI * 4) * 16 * (1 - u));
                }
                c.save();
                c.rotate(ang, 32, 8);
                p.setColor(0xFFFFF3C4);
                c.drawCircle(32, 9, 4, p);
                tmp.reset();
                tmp.moveTo(14, 44);
                tmp.lineTo(14, 31);
                tmp.cubicTo(14, 21, 21, 13, 32, 13);
                tmp.cubicTo(43, 13, 50, 21, 50, 31);
                tmp.lineTo(50, 44);
                tmp.lineTo(57, 52);
                tmp.lineTo(7, 52);
                tmp.close();
                c.drawPath(tmp, p);
                p.setColor(0xFFFFD23F);
                c.drawArc(new RectF(26, 50, 38, 62), 0, 180, true, p);
                c.restore();
                break;
            }
            default: {
                c.save();
                c.translate(0, 3f * s(1.5f, 0));
                p.setColor(0xFFFFF3F6);
                tmp.reset();
                tmp.moveTo(32, 54);
                tmp.cubicTo(26, 46, 14, 46, 8, 48);
                tmp.lineTo(8, 16);
                tmp.cubicTo(15, 14, 26, 14, 32, 22);
                tmp.close();
                tmp.moveTo(32, 54);
                tmp.cubicTo(38, 46, 50, 46, 56, 48);
                tmp.lineTo(56, 16);
                tmp.cubicTo(49, 14, 38, 14, 32, 22);
                tmp.close();
                c.drawPath(tmp, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2);
                p.setColor(0x80E0527A);
                for (int i = 0; i < 2; i++) {
                    c.drawLine(13, 27 + i * 7, 26, 27 + i * 7, p);
                    c.drawLine(38, 27 + i * 7, 51, 27 + i * 7, p);
                }
                p.setStyle(Paint.Style.FILL);
                float a = 0.5f + 0.5f * s(2.4f, 0);
                p.setColor(0xFFFFD23F);
                tmp.reset();
                float sx = 32, sy = 6, sr = 4 + 3 * a;
                tmp.moveTo(sx, sy - sr);
                tmp.lineTo(sx + sr * 0.3f, sy - sr * 0.3f);
                tmp.lineTo(sx + sr, sy);
                tmp.lineTo(sx + sr * 0.3f, sy + sr * 0.3f);
                tmp.lineTo(sx, sy + sr);
                tmp.lineTo(sx - sr * 0.3f, sy + sr * 0.3f);
                tmp.lineTo(sx - sr, sy);
                tmp.lineTo(sx - sr * 0.3f, sy - sr * 0.3f);
                tmp.close();
                c.drawPath(tmp, p);
                c.restore();
            }
        }
        p.setTextAlign(Paint.Align.LEFT);
    }
}
