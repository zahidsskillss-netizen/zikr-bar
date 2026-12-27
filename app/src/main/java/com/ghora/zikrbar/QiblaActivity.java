package com.ghora.zikrbar;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import static com.ghora.zikrbar.Kit.*;
import static com.ghora.zikrbar.TasbihActivity.*;

/** Qibla compass: bearing to the Kaaba from the chosen city or the phone's location, shown on a live compass. */
public class QiblaActivity extends Activity implements SensorEventListener {

    static final double KAABA_LAT = 21.422487, KAABA_LNG = 39.826206;

    private Kit k;
    private CompassView compass;
    private TextView place, angle, dist, status, help;
    private SensorManager sm;
    private Sensor rot, acc, mag;
    private final float[] rm = new float[9], R2 = new float[9], ori = new float[3];
    private final float[] gravity = new float[3], geo = new float[3];
    private boolean haveG, haveM, useRot;
    private double lat, lng, qibla, declination;
    private float azimuth;
    private boolean first = true, wasAligned, lowAcc;
    private long lastUi;
    private boolean waiting;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        L.init(this);
        k = new Kit(this);
        Theme.darkWindow(this);
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sm != null) {
            rot = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }
        useRot = rot != null;
        android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
        android.widget.ImageView bg = new android.widget.ImageView(this);
        bg.setImageResource(R.drawable.qibla_bg);
        bg.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        frame.addView(bg, new android.widget.FrameLayout.LayoutParams(-1, -1));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        frame.addView(sv, new android.widget.FrameLayout.LayoutParams(-1, -1));
        setContentView(frame);
        getWindow().setStatusBarColor(0xFF06353A);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int sh = getResources().getDisplayMetrics().heightPixels;
        root.setPadding(k.dp(16), Math.max(k.dp(40), (int) (sh * 0.075f)), k.dp(16), k.dp(24));
        sv.addView(root);

        TextView back = new TextView(this);
        back.setText(L.rtl() ? "→" : "←");
        back.setTextSize(24);
        back.setTextColor(0xFFFFF0B8);
        back.setGravity(Gravity.CENTER);
        back.setOnClickListener(v -> finish());
        frame.addView(back, new android.widget.FrameLayout.LayoutParams(k.dp(48), k.dp(48), Gravity.TOP | Gravity.START));

        TextView t = k.title(L.t("tile_qibla"), 30, 0xFFFFD86B);
        t.setGravity(Gravity.CENTER);
        t.setShadowLayer(k.dp(3), 0, k.dp(2), 0xAA000000);
        t.setBackground(panel(30, true));
        t.setPadding(k.dp(34), k.dp(14), k.dp(34), k.dp(16));
        root.addView(t, new LinearLayout.LayoutParams(-2, -2));

        place = k.strong("", 15, 0xFFFFF4D0);
        place.setGravity(Gravity.CENTER);
        place.setBackground(panel(22, false));
        place.setPadding(k.dp(18), k.dp(8), k.dp(18), k.dp(9));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
        plp.topMargin = k.dp(12);
        place.setOnClickListener(v -> useLocation());
        root.addView(place, plp);

        compass = new CompassView(this);
        int side = Math.min(getResources().getDisplayMetrics().widthPixels - k.dp(24), k.dp(360));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(side, side);
        cp.topMargin = k.dp(14);
        root.addView(compass, cp);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setGravity(Gravity.CENTER);
        info.setBackground(panel(28, true));
        info.setPadding(k.dp(18), k.dp(12), k.dp(18), k.dp(12));
        angle = k.title("", 24, 0xFFFFD86B);
        angle.setGravity(Gravity.CENTER);
        angle.setShadowLayer(k.dp(2), 0, k.dp(1), 0xAA000000);
        info.addView(angle);
        dist = k.strong("", 14, 0xFFFFF4D0);
        dist.setGravity(Gravity.CENTER);
        info.addView(dist);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
        ilp.topMargin = k.dp(14);
        root.addView(info, ilp);

        status = k.strong("", 18, 0xFFFFFFFF);
        status.setGravity(Gravity.CENTER);
        status.setBackground(panel(30, false));
        status.setPadding(k.dp(18), k.dp(13), k.dp(18), k.dp(14));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = k.dp(12);
        root.addView(status, slp);

        LinearLayout hb = new LinearLayout(this);
        hb.setOrientation(LinearLayout.HORIZONTAL);
        hb.setGravity(Gravity.CENTER_VERTICAL);
        hb.setBackground(panel(24, true));
        hb.setPadding(k.dp(16), k.dp(12), k.dp(16), k.dp(12));
        help = k.strong(L.t("q_help"), 13, 0xFFFFF4D0);
        hb.addView(help, new LinearLayout.LayoutParams(0, -2, 1));
        TextView ib = k.title("i", 20, 0xFFFFD86B);
        ib.setGravity(Gravity.CENTER);
        ib.setBackground(k.rounded(0x00000000, 18, 0xFFFFD86B));
        LinearLayout.LayoutParams ibl = new LinearLayout.LayoutParams(k.dp(36), k.dp(36));
        ibl.setMarginStart(k.dp(12));
        hb.addView(ib, ibl);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = k.dp(12);
        root.addView(hb, hlp);

        loadPlace();
    }

    /** A dark green panel with a gold frame, like the design reference. */
    private android.graphics.drawable.GradientDrawable panel(float radiusDp, boolean strong) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{strong ? 0xF0146B4A : 0xE60F5A40, strong ? 0xF00A3B2B : 0xE6083A2B});
        g.setCornerRadius(k.dp(radiusDp));
        g.setStroke(k.dp(strong ? 3 : 2.2f), 0xFFE3B341);
        return g;
    }

    private void loadPlace() {
        lat = PrayTimes.lat(this);
        lng = PrayTimes.lng(this);
        qibla = bearing(lat, lng);
        try {
            declination = new GeomagneticField((float) lat, (float) lng, 0f, System.currentTimeMillis()).getDeclination();
        } catch (RuntimeException e) {
            declination = 0;
        }
        place.setText("📍 " + PrayTimes.placeName(this) + "  ·  " + L.t("q_use_loc"));
        angle.setText(L.t("q_angle").replace("%s", L.num((int) Math.round(qibla)) + "°"));
        dist.setText(L.t("q_dist").replace("%s", L.num((int) Math.round(distanceKm(lat, lng)))));
        compass.invalidate();
    }

    /** Initial great-circle bearing from the place to the Kaaba, 0..360 degrees from true north. */
    static double bearing(double lat, double lng) {
        double p1 = Math.toRadians(lat), p2 = Math.toRadians(KAABA_LAT), dl = Math.toRadians(KAABA_LNG - lng);
        double y = Math.sin(dl) * Math.cos(p2);
        double x = Math.cos(p1) * Math.sin(p2) - Math.sin(p1) * Math.cos(p2) * Math.cos(dl);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }

    static double distanceKm(double lat, double lng) {
        double r = 6371.0;
        double p1 = Math.toRadians(lat), p2 = Math.toRadians(KAABA_LAT);
        double dp = p2 - p1, dl = Math.toRadians(KAABA_LNG - lng);
        double a = Math.sin(dp / 2) * Math.sin(dp / 2) + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 2 * r * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPlace();
        if (sm == null || (rot == null && (acc == null || mag == null))) {
            status.setText(L.t("q_nosensor"));
            status.setTextColor(D_MUTED);
            return;
        }
        if (useRot) sm.registerListener(this, rot, SensorManager.SENSOR_DELAY_GAME);
        else {
            sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_GAME);
            sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sm != null) sm.unregisterListener(this);
        waiting = false;
    }

    @Override
    public void onAccuracyChanged(Sensor s, int accuracy) {
        if (s.getType() == Sensor.TYPE_MAGNETIC_FIELD || s.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            lowAcc = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW;
        }
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        boolean ok = false;
        if (e.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rm, e.values);
            ok = true;
        } else if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(e.values, 0, gravity, 0, 3);
            haveG = true;
        } else if (e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(e.values, 0, geo, 0, 3);
            haveM = true;
        }
        if (!useRot && haveG && haveM) ok = SensorManager.getRotationMatrix(rm, null, gravity, geo);
        if (!ok) return;
        // Flat phone: use as is. Upright phone (camera-style hold): remap so the azimuth is that of the back of the phone.
        float[] m = rm;
        float pitchProbe = (float) Math.abs(Math.asin(Math.max(-1f, Math.min(1f, -rm[7]))));
        if (pitchProbe > 1.0f) {
            SensorManager.remapCoordinateSystem(rm, SensorManager.AXIS_X, SensorManager.AXIS_Z, R2);
            m = R2;
        }
        SensorManager.getOrientation(m, ori);
        float az = (float) ((Math.toDegrees(ori[0]) + declination + 360) % 360);
        if (first) {
            azimuth = az;
            first = false;
        } else {
            float d = ((az - azimuth + 540) % 360) - 180;
            azimuth = (azimuth + d * 0.18f + 360) % 360;
        }
        long now = System.currentTimeMillis();
        if (now - lastUi < 33) return;
        lastUi = now;
        float diff = (float) (((qibla - azimuth + 540) % 360) - 180);
        boolean aligned = Math.abs(diff) <= 4f;
        compass.setState(azimuth, aligned);
        if (aligned) {
            status.setText("✓ " + L.t("q_ok"));
            status.setTextColor(D_ACCENT);
            if (!wasAligned) buzz();
        } else if (lowAcc) {
            status.setText(L.t("q_cal"));
            status.setTextColor(D_GOLD);
        } else {
            status.setText(L.num(Math.round(Math.abs(diff))) + "° " + (diff > 0 ? (L.rtl() ? "←" : "→") : (L.rtl() ? "→" : "←")));
            status.setTextColor(D_MUTED);
        }
        wasAligned = aligned;
    }

    @SuppressWarnings("deprecation")
    private void buzz() {
        try {
            Vibrator v = getSystemService(Vibrator.class);
            if (v != null && v.hasVibrator()) v.vibrate(60);
        } catch (RuntimeException ignored) {
        }
    }

    // ------------------------------------------------------------ location
    private void useLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 9);
            return;
        }
        LocationManager lm = getSystemService(LocationManager.class);
        if (lm == null) return;
        Location best = null;
        try {
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
        } catch (SecurityException ignored) {
        }
        if (best != null && System.currentTimeMillis() - best.getTime() < 6 * 3_600_000L) {
            gotLocation(best);
            return;
        }
        Toast.makeText(this, L.t("finding_loc"), Toast.LENGTH_SHORT).show();
        try {
            String provider = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                    : LocationManager.GPS_PROVIDER;
            final Location fallback = best;
            requestOnce(lm, provider);
            h.postDelayed(() -> {
                if (waiting) {
                    waiting = false;
                    if (fallback != null) gotLocation(fallback);
                    else Toast.makeText(this, L.t("loc_fail"), Toast.LENGTH_LONG).show();
                }
            }, 15000);
        } catch (RuntimeException e) {
            if (best != null) gotLocation(best);
            else Toast.makeText(this, L.t("loc_fail"), Toast.LENGTH_LONG).show();
        }
    }

    @SuppressWarnings({"deprecation", "MissingPermission"})
    private void requestOnce(LocationManager lm, String provider) {
        waiting = true;
        lm.requestSingleUpdate(provider, new LocationListener() {
            @Override
            public void onLocationChanged(Location l) {
                if (waiting) gotLocation(l);
            }

            @Override
            public void onStatusChanged(String p, int s, Bundle b) {}

            @Override
            public void onProviderEnabled(String p) {}

            @Override
            public void onProviderDisabled(String p) {}
        }, Looper.getMainLooper());
    }

    private void gotLocation(Location l) {
        waiting = false;
        PrayTimes.setLocation(this, l.getLatitude(), l.getLongitude());
        loadPlace();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == 9) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) useLocation();
            else Toast.makeText(this, L.t("loc_fail"), Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------ the compass drawing
    private class CompassView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float az;
        private boolean aligned;

        CompassView(Context c) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        void setState(float azimuth, boolean al) {
            az = azimuth;
            aligned = al;
            invalidate();
        }

        private void kaaba(Canvas c, float cx, float cy, float s) {
            // glow
            p.setStyle(Paint.Style.FILL);
            p.setShader(new android.graphics.RadialGradient(cx, cy, s * 2.6f, new int[]{0xCCFFE9A0, 0x00FFE9A0}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, s * 2.6f, p);
            p.setShader(null);
            Path top = new Path();
            top.moveTo(cx - s, cy - s * 0.35f);
            top.lineTo(cx - s * 0.7f, cy - s * 0.95f);
            top.lineTo(cx + s * 1.0f, cy - s * 0.95f);
            top.lineTo(cx + s, cy - s * 0.35f);
            top.close();
            p.setShader(new android.graphics.LinearGradient(cx, cy - s, cx, cy - s * 0.3f, 0xFF555555, 0xFF222222, android.graphics.Shader.TileMode.CLAMP));
            c.drawPath(top, p);
            p.setShader(new android.graphics.LinearGradient(cx - s, cy, cx + s, cy + s, 0xFF2E2E2E, 0xFF060606, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(cx - s, cy - s * 0.35f, cx + s, cy + s * 0.9f, p);
            p.setShader(new android.graphics.LinearGradient(cx - s, 0, cx + s, 0, new int[]{0xFFF7D774, 0xFFD9A226, 0xFF9A6B10}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(cx - s, cy - s * 0.05f, cx + s, cy + s * 0.2f, p);
            c.drawRect(cx + s * 0.12f, cy + s * 0.3f, cx + s * 0.62f, cy + s * 0.9f, p);
            p.setShader(null);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), cx = w / 2f, cy = getHeight() / 2f, R = w / 2f - k.dp(6);
            int gold = aligned ? 0xFF7DFFB0 : 0xFFFFD86B;
            // soft ground shadow
            p.setStyle(Paint.Style.FILL);
            p.setShader(new android.graphics.RadialGradient(cx, cy + R * 0.96f, R * 0.9f, 0x66000000, 0x00000000, android.graphics.Shader.TileMode.CLAMP));
            c.drawOval(new RectF(cx - R, cy + R * 0.86f, cx + R, cy + R * 1.08f), p);
            p.setShader(null);
            // thick gold ring with bevel
            p.setShader(new android.graphics.LinearGradient(cx - R, cy - R, cx + R, cy + R,
                    new int[]{0xFFFFF3B0, 0xFFF0B83A, 0xFFC98A12, 0xFF8A5A08, 0xFFF0B83A}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, R, p);
            p.setShader(new android.graphics.LinearGradient(cx + R, cy + R, cx - R, cy - R,
                    new int[]{0xFFFFE9A0, 0xFFC98A12, 0xFF7A4E06}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, R * 0.93f, p);
            p.setShader(null);
            if (aligned) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(k.dp(3));
                p.setColor(0xFF7DFFB0);
                c.drawCircle(cx, cy, R * 0.93f, p);
                p.setStyle(Paint.Style.FILL);
            }
            float fr = R * 0.86f;
            p.setShader(new android.graphics.RadialGradient(cx - fr * 0.25f, cy - fr * 0.3f, fr * 1.2f,
                    new int[]{0xFF1E8A62, 0xFF0F5A40, 0xFF073626}, new float[]{0f, 0.65f, 1f}, android.graphics.Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, fr, p);
            p.setShader(null);

            // rotating dial
            c.save();
            c.clipPath(circle(cx, cy, fr));
            c.rotate(-az, cx, cy);
            // faint mosque silhouette
            p.setColor(0x18FFFFFF);
            c.drawArc(new RectF(cx - fr * 0.42f, cy - fr * 0.1f, cx + fr * 0.42f, cy + fr * 0.74f), 180, 180, true, p);
            c.drawRect(cx - fr * 0.42f, cy + fr * 0.32f, cx + fr * 0.42f, cy + fr * 0.8f, p);
            c.drawRect(cx - fr * 0.62f, cy - fr * 0.2f, cx - fr * 0.54f, cy + fr * 0.8f, p);
            c.drawRect(cx + fr * 0.54f, cy - fr * 0.2f, cx + fr * 0.62f, cy + fr * 0.8f, p);
            p.setStyle(Paint.Style.STROKE);
            for (int a = 0; a < 360; a += 5) {
                boolean major = a % 90 == 0, mid = a % 30 == 0;
                p.setColor(major ? 0xFFFFE9A0 : 0xFFE3B341);
                p.setStrokeWidth(k.dp(major ? 2.4f : 1.4f));
                float len = major ? k.dp(14) : (mid ? k.dp(10) : k.dp(5));
                c.save();
                c.rotate(a, cx, cy);
                c.drawLine(cx, cy - fr + k.dp(3), cx, cy - fr + k.dp(3) + len, p);
                c.restore();
            }
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            String[] dirs = {"N", "E", "S", "W"};
            String[] words = {L.t("dir_n"), L.t("dir_e"), L.t("dir_s"), L.t("dir_w")};
            for (int i = 0; i < 4; i++) {
                c.save();
                c.rotate(i * 90, cx, cy);
                p.setFakeBoldText(true);
                p.setTextSize(k.dp(22));
                p.setColor(i == 0 ? 0xFFFF5B4D : 0xFFFFD86B);
                p.setShadowLayer(k.dp(2), 0, k.dp(1), 0xAA000000);
                c.drawText(dirs[i], cx, cy - fr + k.dp(44), p);
                p.setShadowLayer(0, 0, 0, 0);
                p.setFakeBoldText(false);
                p.setTextSize(k.dp(10.5f));
                p.setColor(0xFFFFF4D0);
                c.drawText(words[i], cx, cy - fr + k.dp(60), p);
                c.restore();
            }
            // Qibla line and Kaaba
            c.save();
            c.rotate((float) qibla, cx, cy);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(k.dp(5));
            p.setShader(new android.graphics.LinearGradient(cx, cy, cx, cy - fr * 0.6f, 0xFF1CCB4F, 0xFF8BFF9E, android.graphics.Shader.TileMode.CLAMP));
            c.drawLine(cx, cy - k.dp(6), cx, cy - fr * 0.52f, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            kaaba(c, cx, cy - fr * 0.64f, k.dp(17));
            c.restore();
            c.restore();

            // fixed pointer: the direction the phone is facing
            Path tri = new Path();
            tri.moveTo(cx, cy - R + k.dp(2));
            tri.lineTo(cx - k.dp(9), cy - R + k.dp(20));
            tri.lineTo(cx + k.dp(9), cy - R + k.dp(20));
            tri.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(aligned ? 0xFF7DFFB0 : 0xFFFFFFFF);
            p.setShadowLayer(k.dp(3), 0, k.dp(1), 0xAA000000);
            c.drawPath(tri, p);
            p.setShadowLayer(0, 0, 0, 0);
            // centre hub
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF0A3B2B);
            c.drawCircle(cx, cy, k.dp(9), p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(k.dp(3.5f));
            p.setColor(aligned ? 0xFF7DFFB0 : 0xFF38E86B);
            c.drawCircle(cx, cy, k.dp(8), p);
            // glass highlight
            p.setStyle(Paint.Style.FILL);
            p.setShader(new android.graphics.LinearGradient(cx - fr, cy - fr, cx, cy, 0x55FFFFFF, 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP));
            c.drawArc(new RectF(cx - fr, cy - fr, cx + fr, cy + fr), 200, 80, true, p);
            p.setShader(null);
        }

        private Path circle(float cx, float cy, float r) {
            Path pa = new Path();
            pa.addCircle(cx, cy, r, Path.Direction.CW);
            return pa;
        }
    }
}
