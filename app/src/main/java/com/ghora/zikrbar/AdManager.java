package com.ghora.zikrbar;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.unity3d.ads.IUnityAdsInitializationListener;
import com.unity3d.ads.IUnityAdsLoadListener;
import com.unity3d.ads.IUnityAdsShowListener;
import com.unity3d.ads.UnityAds;
import com.unity3d.ads.UnityAdsShowOptions;
import com.unity3d.services.banners.BannerErrorInfo;
import com.unity3d.services.banners.BannerView;
import com.unity3d.services.banners.UnityBannerSize;

/**
 * Unity Ads (optional ads). LIVE ads (TEST_MODE = false). Set to true only for testing.
 * Rules: banner only on settings/info pages (never on dhikr, adhkar, dua, tasbih or Quran pages),
 * interstitial only when leaving after a long stay, after finishing the morning/evening adhkar, or on exit (max 3 a day, 5 minutes apart), always after a short support message, rewarded only when the user taps the button.
 */
final class AdManager {

    static final boolean TEST_MODE = false;
    static final String GAME_ID = "800459445";
    static final String BANNER = "BP_Banner_Android";
    static final String INTERSTITIAL = "BP_Interstitial_Android";
    static final String REWARDED = "BP_Rewarded_Android";

    static final int MAX_INTERSTITIAL_PER_DAY = 12;
    private static final long MIN_GAP_MS = 2 * 60 * 60 * 1000L; // after one ad, none for 2 hours
    /** staying this long on one page, or this long in the app, earns one ad when the user leaves */
    static final long SESSION_MS = 2 * 60_000L;
    static long sessionStart = System.currentTimeMillis(), lastStop = System.currentTimeMillis();

    private static boolean initStarted, ready, intLoaded, rewLoaded, intLoading, rewLoading;

    private AdManager() {}

    // ---------------------------------------------------------------- init

    static void init(Context c) {
        if (initStarted) return;
        initStarted = true;
        try {
            UnityAds.initialize(c.getApplicationContext(), GAME_ID, TEST_MODE, new IUnityAdsInitializationListener() {
                @Override public void onInitializationComplete() {
                    ready = true;
                    loadInterstitial();
                    loadRewarded();
                }
                @Override public void onInitializationFailed(UnityAds.UnityAdsInitializationError e, String m) {
                    initStarted = false;
                }
            });
        } catch (Throwable t) {
            initStarted = false;
        }
    }

    // ---------------------------------------------------------------- banner

    /** Puts a banner under the page. Call only for settings / info pages. */
    static View withBanner(Activity a, View content) {
        init(a);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(SupportActivity.withFab(a, content), new LinearLayout.LayoutParams(-1, 0, 1f));
        final FrameLayout slot = new FrameLayout(a);
        slot.setVisibility(View.GONE);
        col.addView(slot, new LinearLayout.LayoutParams(-1, -2));
        try {
            final BannerView bv = new BannerView(a, BANNER, new UnityBannerSize(320, 50));
            bv.setListener(new BannerView.IListener() {
                @Override public void onBannerLoaded(BannerView b) { slot.setVisibility(View.VISIBLE); }
                @Override public void onBannerShown(BannerView b) { }
                @Override public void onBannerClick(BannerView b) { }
                @Override public void onBannerFailedToLoad(BannerView b, BannerErrorInfo e) { slot.setVisibility(View.GONE); }
                @Override public void onBannerLeftApplication(BannerView b) { }
            });
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL);
            slot.addView(bv, lp);
            // wait until the SDK is ready, then load
            slot.postDelayed(new Runnable() {
                int tries;
                @Override public void run() {
                    if (ready) { try { bv.load(); } catch (Throwable ignored) { } }
                    else if (tries++ < 20) slot.postDelayed(this, 1000);
                }
            }, 500);
        } catch (Throwable ignored) { }
        return col;
    }

    // ---------------------------------------------------------------- interstitial

    private static void loadInterstitial() {
        if (!ready || intLoaded || intLoading) return;
        intLoading = true;
        try {
            UnityAds.load(INTERSTITIAL, new IUnityAdsLoadListener() {
                @Override public void onUnityAdsAdLoaded(String id) { intLoading = false; intLoaded = true; }
                @Override public void onUnityAdsFailedToLoad(String id, UnityAds.UnityAdsLoadError e, String m) { intLoading = false; }
            });
        } catch (Throwable t) { intLoading = false; }
    }

    private static String today() {
        return new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date());
    }

    /** Why no ad can be shown right now: null = it can; otherwise a short reason (for the "no ad" note). */
    private static String why(Activity a) {
        android.content.SharedPreferences sp = Prefs.sp(a);
        String day = today();
        int n = day.equals(sp.getString("adIntDay", "")) ? sp.getInt("adIntCount", 0) : 0;
        long wait = MIN_GAP_MS - (System.currentTimeMillis() - sp.getLong("adIntLast", 0));
        if (n >= MAX_INTERSTITIAL_PER_DAY) return L.t("ad_no_cap");
        if (wait > 0) return L.f("ad_no_wait", L.num((int) Math.max(1, wait / 60000)));
        if (!ready || !intLoaded) { loadInterstitial(); return L.t("ad_no_load"); }
        return null;
    }

    private static boolean canShow(Activity a) { return why(a) == null; }

    /** A finished task or adhkar list: the next time the user leaves the app, an ad may show (even before 2 minutes). */
    static void markPending(Context c) { Prefs.sp(c).edit().putBoolean("adPending", true).apply(); }

    private static void show(final Activity a, final Runnable after) {
        android.content.SharedPreferences sp = Prefs.sp(a);
        String day = today();
        int n = day.equals(sp.getString("adIntDay", "")) ? sp.getInt("adIntCount", 0) : 0;
        sp.edit().putString("adIntDay", day).putInt("adIntCount", n + 1).putLong("adIntLast", System.currentTimeMillis()).apply();
        intLoaded = false;
        final Runnable next = () -> a.runOnUiThread(() -> { loadInterstitial(); if (after != null) after.run(); });
        try {
            UnityAds.show(a, INTERSTITIAL, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
                @Override public void onUnityAdsShowFailure(String id, UnityAds.UnityAdsShowError e, String m) { next.run(); }
                @Override public void onUnityAdsShowStart(String id) { }
                @Override public void onUnityAdsShowClick(String id) { }
                @Override public void onUnityAdsShowComplete(String id, UnityAds.UnityAdsShowCompletionState s) { next.run(); }
            });
        } catch (Throwable t) { next.run(); }
    }

    /**
     * Asks politely first (a short support message), then shows one ad. Returns true when it took over;
     * "after" then runs once the ad (or the message) is closed. Returns false (nothing shown) when no ad is allowed now.
     */
    static boolean offer(final Activity a, String msg, final Runnable after) {
        if (a.isDestroyed() || !canShow(a)) return false;
        Kit k = new Kit(a);
        TextView t = k.text(msg, 15.5f, 0xFF2B2B2B);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.25f);
        t.setPadding(k.dp(22), k.dp(22), k.dp(22), k.dp(6));
        final boolean[] went = {false};
        try {
            new android.app.AlertDialog.Builder(a)
                    .setView(t)
                    .setPositiveButton(L.t("ad_ok"), (d, w) -> { went[0] = true; show(a, after); })
                    .setOnDismissListener(d -> { if (!went[0] && after != null) after.run(); })
                    .show();
        } catch (Throwable e) { return false; }
        return true;
    }

    /**
     * Leaving the app from the home page. An ad is due after 2 minutes in the app, or after a finished task / adhkar list.
     * If it is due but cannot show (no ad loaded, or the 2-hour pause), a short note says why, so we know the system works.
     */
    static boolean offerOnExit(Activity a, Runnable after) {
        android.content.SharedPreferences sp = Prefs.sp(a);
        boolean pending = sp.getBoolean("adPending", false);
        boolean longVisit = System.currentTimeMillis() - sessionStart >= SESSION_MS;
        if (!pending && !longVisit) return false;
        String reason = why(a);
        if (reason != null) {
            try { Toast.makeText(a.getApplicationContext(), reason, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { }
            return false;
        }
        sp.edit().putBoolean("adPending", false).apply();
        sessionStart = System.currentTimeMillis();
        return offer(a, L.t(pending ? "ad_done" : "ad_msg"), after);
    }

    // ---------------------------------------------------------------- rewarded

    private static void loadRewarded() {
        if (!ready || rewLoaded || rewLoading) return;
        rewLoading = true;
        try {
            UnityAds.load(REWARDED, new IUnityAdsLoadListener() {
                @Override public void onUnityAdsAdLoaded(String id) { rewLoading = false; rewLoaded = true; }
                @Override public void onUnityAdsFailedToLoad(String id, UnityAds.UnityAdsLoadError e, String m) { rewLoading = false; }
            });
        } catch (Throwable t) { rewLoading = false; }
    }

    interface Done { void onDone(boolean watched, boolean shown); }

    /**
     * Shows one rewarded ad when the user asked for it. If the ad is still loading we wait up to ~10 seconds.
     * done.onDone(watched, shown): shown = an ad really appeared; watched = it was watched to the end.
     */
    static void showRewarded(final Activity a, final Done done) {
        init(a);
        final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        final long end = System.currentTimeMillis() + 10_000;
        h.post(new Runnable() {
            @Override public void run() {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (ready && rewLoaded) { go(a, done); return; }
                loadRewarded();
                if (System.currentTimeMillis() < end) h.postDelayed(this, 400);
                else if (done != null) done.onDone(false, false);
            }
        });
    }

    private static void go(final Activity a, final Done done) {
        rewLoaded = false;
        try {
            UnityAds.show(a, REWARDED, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
                @Override public void onUnityAdsShowFailure(String id, UnityAds.UnityAdsShowError e, String m) {
                    loadRewarded();
                    if (done != null) done.onDone(false, false);
                }
                @Override public void onUnityAdsShowStart(String id) { }
                @Override public void onUnityAdsShowClick(String id) { }
                @Override public void onUnityAdsShowComplete(String id, UnityAds.UnityAdsShowCompletionState s) {
                    loadRewarded();
                    if (done != null) done.onDone(s == UnityAds.UnityAdsShowCompletionState.COMPLETED, true);
                }
            });
        } catch (Throwable t) {
            loadRewarded();
            if (done != null) done.onDone(false, false);
        }
    }

    /** Warms the SDK up so the first support ad is ready. */
    static void preload(Context c) { init(c); loadRewarded(); }
}
