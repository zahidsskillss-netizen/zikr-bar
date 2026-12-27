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
    private final float[] R = new float[9], R2 = new float[9], ori = new float[3];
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
        ScrollView sv = new ScrollView(this);
        setContentView(sv);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(0, 0, 0, k.dp(28));
        sv.addView(root);

        LinearLayout hd = k.row();
        hd.setBackgroundColor(D_HEAD);
        hd.setPadding(k.dp(8), k.dp(10), k.dp(8), k.dp(10));
        TextView back = new TextView(this);
        back.setText(L.rtl() ? "→" : "←");
        back.setTextSize(22);
        back.setTextColor(D_TEXT);
        back.setGravity(Gravity.CENTER);
        back.setOnClickListener(v -> finish());
        hd.addView(back, new LinearLayout.LayoutParams(k.dp(44), k.dp(44)));
        TextView t = k.title(L.t("tile_qibla"), 21, D_TEXT);
        t.setPadding(k.dp(14), 0, k.dp(14), 0);
        hd.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(hd);

        place = k.title("", 18, D_TEXT);
        place.setGravity(Gravity.CENTER);
        place.setPadding(k.dp(16), k.dp(16), k.dp(16), k.dp(4));
        root.addView(place);
        TextView use = k.strong("📍 " + L.t("q_use_loc"), 14, D_ACCENT);
        use.setGravity(Gravity.CENTER);
        use.setPadding(k.dp(16), k.dp(6), k.dp(16), k.dp(10));
        use.setOnClickListener(v -> useLocation());
        root.addView(use);

        compass = new CompassView(this);
        int side = Math.min(getResources().getDisplayMetrics().widthPixels - k.dp(32), k.dp(340));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(side, side);
        cp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(compass, cp);

        angle = k.title("", 20, D_GOLD);
        angle.setGravity(Gravity.CENTER);
        angle.setPadding(k.dp(16), k.dp(12), k.dp(16), 0);
        root.addView(angle);
        dist = k.text("", 14, D_MUTED);
        dist.setGravity(Gravity.CENTER);
        root.addView(dist);
        status = k.strong("", 16, D_ACCENT);
        status.setGravity(Gravity.CENTER);
        status.setPadding(k.dp(16), k.dp(12), k.dp(16), 0);
        root.addView(status);
        help = k.text(L.t("q_help"), 13, D_MUTED);
        help.setGravity(Gravity.CENTER);
        help.setPadding(k.dp(24), k.dp(12), k.dp(24), 0);
        root.addView(help);

        loadPlace();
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
        place.setText("📍 " + PrayTimes.placeName(this));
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
            SensorManager.getRotationMatrixFromVector(R, e.values);
            ok = true;
        } else if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(e.values, 0, gravity, 0, 3);
            haveG = true;
        } else if (e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(e.values, 0, geo, 0, 3);
            haveM = true;
        }
        if (!useRot && haveG && haveM) ok = SensorManager.getRotationMatrix(R, null, gravity, geo);
        if (!ok) return;
        // Flat phone: use as is. Upright phone (camera-style hold): remap so the azimuth is that of the back of the phone.
        float[] m = R;
        float pitchProbe = (float) Math.abs(Math.asin(Math.max(-1f, Math.min(1f, -R[7]))));
        if (pitchProbe > 1.0f) {
            SensorManager.remapCoordinateSystem(R, SensorManager.AXIS_X, SensorManager.AXIS_Z, R2);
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
        }

        void setState(float azimuth, boolean al) {
            az = azimuth;
            aligned = al;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), cx = w / 2f, cy = getHeight() / 2f, r = w / 2f - k.dp(10);
            // outer ring
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x33000000);
            c.drawCircle(cx, cy, r + k.dp(6), p);
            p.setColor(D_CARD);
            c.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(k.dp(aligned ? 5 : 3));
            p.setColor(aligned ? D_ACCENT : D_GOLD);
            c.drawCircle(cx, cy, r, p);

            // rotating dial: north at the top when azimuth is 0
            c.save();
            c.rotate(-az, cx, cy);
            p.setStrokeWidth(k.dp(1.5f));
            for (int a = 0; a < 360; a += 10) {
                boolean major = a % 90 == 0;
                p.setColor(major ? D_TEXT : D_MUTED);
                float len = major ? k.dp(14) : (a % 30 == 0 ? k.dp(9) : k.dp(5));
                c.save();
                c.rotate(a, cx, cy);
                c.drawLine(cx, cy - r + k.dp(4), cx, cy - r + k.dp(4) + len, p);
                c.restore();
            }
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(k.dp(17));
            p.setFakeBoldText(true);
            String[] dirs = {"N", "E", "S", "W"};
            for (int i = 0; i < 4; i++) {
                c.save();
                c.rotate(i * 90, cx, cy);
                p.setColor(i == 0 ? 0xFFFF6B5E : D_TEXT);
                c.drawText(dirs[i], cx, cy - r + k.dp(40), p);
                c.restore();
            }
            p.setFakeBoldText(false);
            // Qibla line and Kaaba marker on the dial
            c.save();
            c.rotate((float) qibla, cx, cy);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(k.dp(3));
            p.setColor(aligned ? D_ACCENT : D_GOLD);
            c.drawLine(cx, cy - k.dp(8), cx, cy - r + k.dp(62), p);
            float ky = cy - r + k.dp(44), ks = k.dp(17);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF111111);
            c.drawRoundRect(new RectF(cx - ks, ky - ks, cx + ks, ky + ks), k.dp(3), k.dp(3), p);
            p.setColor(D_GOLD);
            c.drawRect(cx - ks, ky - ks * 0.35f, cx + ks, ky - ks * 0.05f, p);
            c.restore();
            c.restore();

            // fixed pointer at the top: the direction the phone is facing
            Path tri = new Path();
            tri.moveTo(cx, cy - r - k.dp(4));
            tri.lineTo(cx - k.dp(11), cy - r - k.dp(26));
            tri.lineTo(cx + k.dp(11), cy - r - k.dp(26));
            tri.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(aligned ? D_ACCENT : 0xFFFFFFFF);
            if (cy - r - k.dp(26) > 0) c.drawPath(tri, p);
            else {
                Path in = new Path();
                in.moveTo(cx, cy - r + k.dp(6));
                in.lineTo(cx - k.dp(9), cy - r + k.dp(24));
                in.lineTo(cx + k.dp(9), cy - r + k.dp(24));
                in.close();
                c.drawPath(in, p);
            }
            // centre
            p.setColor(aligned ? D_ACCENT : D_GOLD);
            c.drawCircle(cx, cy, k.dp(5), p);
        }
    }
}
