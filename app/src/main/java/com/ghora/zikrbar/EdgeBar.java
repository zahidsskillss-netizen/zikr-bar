package com.ghora.zikrbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * A long horizontal button on the left or right edge of the screen. Tap it to count one dhikr.
 * The green part shows how far the goal is: one end is full, the other end is still empty.
 * Drag it up or down to move it.
 */
final class EdgeBar extends View {

    interface Host {
        void onTap();
        void onMove(float dy);
        void onMoved();
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;
    private final int slop;
    private final boolean right;
    private final Host host;
    private int count;
    private float fraction;
    private float downY, lastY;
    private boolean moving, pressed;

    EdgeBar(Context c, boolean right, Host host) {
        super(c);
        this.right = right;
        this.host = host;
        d = c.getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    void set(int count, float fraction) {
        this.count = count;
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(Math.round(150 * d), Math.round(40 * d));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float rad = h / 2f;
        // body (flat on the screen-edge side)
        r.set(right ? 0 : -rad, 0, right ? w + rad : w, h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(pressed ? 0xF0183828 : 0xE6102418);
        c.drawRoundRect(r, rad, rad, p);

        // progress: starts at the screen edge, empty at the other end
        float pad = 5 * d;
        float x0 = pad, x1 = w - pad;
        r.set(x0, pad, x1, h - pad);
        p.setColor(0x33FFFFFF);
        c.drawRoundRect(r, rad - pad, rad - pad, p);
        if (fraction > 0f) {
            float len = (x1 - x0) * fraction;
            if (right) r.set(x1 - len, pad, x1, h - pad); else r.set(x0, pad, x0 + len, h - pad);
            p.setColor(0xFF2ECC71);
            c.drawRoundRect(r, rad - pad, rad - pad, p);
        }

        // border
        r.set(right ? 1.5f * d : -rad, 1.5f * d, right ? w + rad : w - 1.5f * d, h - 1.5f * d);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        p.setColor(0x99F3E3A5);
        c.drawRoundRect(r, rad, rad, p);

        // the count
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        p.setShadowLayer(3 * d, 0, d, 0xAA000000);
        p.setTextSize(19 * d);
        c.drawText(String.valueOf(count), w / 2f, h / 2f + 7 * d, p);
        p.clearShadowLayer();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downY = lastY = e.getRawY();
                moving = false;
                pressed = true;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!moving && Math.abs(e.getRawY() - downY) > slop * 2) moving = true;
                if (moving) {
                    host.onMove(e.getRawY() - lastY);
                    lastY = e.getRawY();
                }
                return true;
            case MotionEvent.ACTION_UP:
                pressed = false;
                invalidate();
                if (moving) host.onMoved(); else host.onTap();
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressed = false;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }
}
