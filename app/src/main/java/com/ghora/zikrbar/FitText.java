package com.ghora.zikrbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextPaint;
import android.view.View;

/** A dhikr that is always shown whole: on as many lines as fit, in smaller letters when it is long (see LabelFit). */
final class FitText extends View {

    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final float big;
    private String text = "";
    private LabelFit fit;

    /** @param bigPx the text size for a short dhikr */
    FitText(Context c, float bigPx, int color) {
        super(c);
        big = bigPx;
        tp.setTypeface(Ui.amiriBold(c));
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setColor(color);
    }

    void setText(String s) {
        text = s;
        fit = null;
        setContentDescription(s);
        invalidate();
    }

    void setTextColor(int color) {
        tp.setColor(color);
        invalidate();
    }

    void setShadow(float radius, int color) {
        tp.setShadowLayer(radius, 0, 0, color);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        fit = null;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth() - getPaddingLeft() - getPaddingRight(), h = getHeight() - getPaddingTop() - getPaddingBottom();
        if (w <= 0 || h <= 0 || text.isEmpty()) return;
        if (fit == null) {
            fit = LabelFit.fit(text, w, h, big, (s, size) -> {
                tp.setTextSize(size);
                return tp.measureText(s);
            });
        }
        tp.setTextSize(fit.size);
        Paint.FontMetrics fm = tp.getFontMetrics();
        float pitch = fit.size * LabelFit.PITCH;
        float y = getPaddingTop() + h / 2 - pitch * (fit.lines.size() - 1) / 2 - (fm.ascent + fm.descent) / 2;
        for (String line : fit.lines) {
            c.drawText(line, getPaddingLeft() + w / 2, y, tp);
            y += pitch;
        }
    }
}
