package com.ghora.zikrbar;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;

/** The 3D counter designs: a picture with a live 7-segment count drawn on its screen (follows the screen's tilt). */
final class BtnDesigns {
    static final int N = 9;
    static final int[] RES = {R.drawable.btn_d1, R.drawable.btn_d2, R.drawable.btn_d3, R.drawable.btn_d4, R.drawable.btn_d5, R.drawable.btn_d6, R.drawable.btn_d7, R.drawable.btn_d8, R.drawable.btn_d9};
    /** The counter screen in each picture (TL, TR, BR, BL; fractions of the picture). */
    static final float[][] Q = {
            {0.4583f, 0.4526f, 0.8228f, 0.4526f, 0.8228f, 0.5229f, 0.4583f, 0.5229f},
            {0.4583f, 0.4632f, 0.7946f, 0.4632f, 0.7946f, 0.5255f, 0.4583f, 0.5255f},
            {0.2863f, 0.1299f, 0.6510f, 0.1499f, 0.6187f, 0.2388f, 0.2463f, 0.2097f},
            {0.3506f, 0.0829f, 0.6672f, 0.1153f, 0.6289f, 0.1981f, 0.2953f, 0.1536f},
            {0.3377f, 0.1137f, 0.6869f, 0.1552f, 0.6464f, 0.2349f, 0.2935f, 0.1866f},
            {0.4791f, 0.2152f, 0.8495f, 0.2062f, 0.8576f, 0.3029f, 0.4852f, 0.3171f},
            {0.4969f, 0.0588f, 0.7724f, 0.1067f, 0.6951f, 0.1738f, 0.4238f, 0.1131f},
            {0.5215f, 0.4559f, 0.8319f, 0.4569f, 0.8207f, 0.5178f, 0.5098f, 0.5172f},
            {0.4482f, 0.2047f, 0.8415f, 0.1927f, 0.8495f, 0.2964f, 0.4562f, 0.3120f}};
    static final int[] COL = {0xFF46FF82, 0xFFFFBE19, 0xFFFFFFFF, 0xFF5AFF96, 0xFF50FF8C, 0xFF46FF78, 0xFF6EFFAF, 0xFF96FFD7, 0xFF64FFAA};
    static final float[] AR = {0.5580f, 0.5432f, 0.8146f, 0.8007f, 0.7811f, 0.8071f, 0.7310f, 0.5158f, 0.8604f};
    static final String[] NAME_PS = {"سپینه ګونډه", "تور او زرین ګونډه", "تورې او مسي کړۍ", "شنه او زرینه کړۍ", "شنه کړۍ (هلال)", "سپینه کړۍ (CH/LED)", "شنه او تور کړۍ", "شنه ګونډه", "شنه کړۍ (CH/LED)"};

    private static final Bitmap[] BMP = new Bitmap[N];
    private static final boolean[][] SEG = {
            {true, true, true, true, true, true, false}, {false, true, true, false, false, false, false},
            {true, true, false, true, true, false, true}, {true, true, true, true, false, false, true},
            {false, true, true, false, false, true, true}, {true, false, true, true, false, true, true},
            {true, false, true, true, true, true, true}, {true, true, true, false, false, false, false},
            {true, true, true, true, true, true, true}, {true, true, true, true, false, true, true}};

    static int valid(int d) {
        return d < 0 || d >= N ? 0 : d;
    }

    static Bitmap bmp(android.content.res.Resources r, int i) {
        if (BMP[i] == null) BMP[i] = android.graphics.BitmapFactory.decodeResource(r, RES[i]);
        return BMP[i];
    }

    /** Draws design i into the box (ox, oy, bw, bh) with the number on its screen. */
    static void draw(Canvas c, android.content.res.Resources res, int i, float ox, float oy, float bw, float bh, int count, Paint bp) {
        Bitmap b = bmp(res, i);
        if (b == null) return;
        bp.setStyle(Paint.Style.FILL);
        bp.setShader(null);
        bp.setFilterBitmap(true);
        c.drawBitmap(b, null, new RectF(ox, oy, ox + bw, oy + bh), bp);
        float[] q = Q[i], dst = new float[8];
        for (int k = 0; k < 4; k++) {
            dst[k * 2] = ox + q[k * 2] * bw;
            dst[k * 2 + 1] = oy + q[k * 2 + 1] * bh;
        }
        Matrix mx = new Matrix();
        mx.setPolyToPoly(new float[]{0, 0, 260, 0, 260, 100, 0, 100}, 0, dst, 0, 4);
        c.save();
        c.concat(mx);
        seg(c, String.format(java.util.Locale.US, "%04d", count), 260f, 100f, COL[i]);
        c.restore();
    }

    /** 7-segment digits in a 260 x 100 box (same geometry as the one used to find the screens). */
    static void seg(Canvas c, String t, float W, float H, int col) {
        int n = t.length();
        float cw = W / n, pad = cw * 0.14f, th = H * 0.115f, g = th * 0.9f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int pass = 0; pass < 3; pass++) {
            for (int i = 0; i < n; i++) {
                int d = t.charAt(i) - '0';
                float x0 = i * cw + pad, x1 = (i + 1) * cw - pad, y0 = th / 2, y1 = H - th / 2, ym = H / 2;
                float[][] sl = {
                        {x0 + g, y0, x1 - g, y0}, {x1, y0 + g, x1, ym - g / 2}, {x1, ym + g / 2, x1, y1 - g},
                        {x0 + g, y1, x1 - g, y1}, {x0, ym + g / 2, x0, y1 - g}, {x0, y0 + g, x0, ym - g / 2},
                        {x0 + g, ym, x1 - g, ym}};
                for (int q = 0; q < 7; q++) {
                    boolean on = SEG[d][q];
                    if (pass < 2 && !on) continue;
                    if (pass == 2 && on) continue;
                    p.setStrokeWidth(pass == 0 ? th * 2.4f : th);
                    int a = pass == 0 ? 0x40 : pass == 1 ? 0xFF : 0x14;
                    p.setColor((col & 0x00FFFFFF) | (a << 24));
                    c.drawLine(sl[q][0], sl[q][1], sl[q][2], sl[q][3], p);
                }
            }
        }
    }

    private BtnDesigns() {}
}
