package com.ghora.zikrbar;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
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
 * interstitial at most twice a day (and not closer than 5 minutes apart), rewarded only when the user taps the button.
 */
final class AdManager {

    static final boolean TEST_MODE = false;
    static final String GAME_ID = "800459445";
    static final String BANNER = "BP_Banner_Android";
    static final String INTERSTITIAL = "BP_Interstitial_Android";
    static final String REWARDED = "BP_Rewarded_Android";

    static final int MAX_INTERSTITIAL_PER_DAY = 2;
    private static final long MIN_GAP_MS = 5 * 60 * 1000L;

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

    /** Shows an interstitial if allowed (max twice a day, 5 minutes apart). Call when the user leaves a settings page. */
    static void maybeInterstitial(Activity a) {
        if (!ready || !intLoaded) { loadInterstitial(); return; }
        android.content.SharedPreferences sp = Prefs.sp(a);
        String day = today();
        int n = day.equals(sp.getString("adIntDay", "")) ? sp.getInt("adIntCount", 0) : 0;
        long last = sp.getLong("adIntLast", 0);
        long now = System.currentTimeMillis();
        if (n >= MAX_INTERSTITIAL_PER_DAY || now - last < MIN_GAP_MS) return;
        sp.edit().putString("adIntDay", day).putInt("adIntCount", n + 1).putLong("adIntLast", now).apply();
        intLoaded = false;
        try {
            UnityAds.show(a, INTERSTITIAL, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
                @Override public void onUnityAdsShowFailure(String id, UnityAds.UnityAdsShowError e, String m) { loadInterstitial(); }
                @Override public void onUnityAdsShowStart(String id) { }
                @Override public void onUnityAdsShowClick(String id) { }
                @Override public void onUnityAdsShowComplete(String id, UnityAds.UnityAdsShowCompletionState s) { loadInterstitial(); }
            });
        } catch (Throwable t) { loadInterstitial(); }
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
