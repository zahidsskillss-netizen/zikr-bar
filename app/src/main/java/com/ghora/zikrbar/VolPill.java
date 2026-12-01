package com.ghora.zikrbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * A small bar on the left edge of the screen (like the volume / brightness bar) that shows the dhikr count
 * while it is counted with the volume-down key. The green fill shows how far the goal is.
 */
final class VolPill extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;
    private int count;
    private float fraction;

    VolPill(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    void set(int count, float fraction) {
        this.count = count;
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(Math.round(46 * d), Math.round(160 * d));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        // rounded dark body, flat on the screen-edge side
        r.set(-w * 0.5f, 0, w, h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xE6102418);
        c.drawRoundRect(r, 22 * d, 22 * d, p);

        // vertical bar with green fill
        float bx = w * 0.5f - 5 * d, bw = 10 * d;
        float top = 46 * d, bottom = h - 14 * d;
        r.set(bx, top, bx + bw, bottom);
        p.setColor(0x33FFFFFF);
        c.drawRoundRect(r, 5 * d, 5 * d, p);
        float fillTop = bottom - (bottom - top) * fraction;
        if (fraction > 0f) {
            r.set(bx, fillTop, bx + bw, bottom);
            p.setColor(0xFF2ECC71);
            c.drawRoundRect(r, 5 * d, 5 * d, p);
        }

        // the count on top
        p.setColor(0xFFFFF3C4);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        String s = String.valueOf(count);
        p.setTextSize((s.length() > 3 ? 13 : 17) * d);
        c.drawText(s, w * 0.5f + 2 * d, 29 * d, p);
    }
}
