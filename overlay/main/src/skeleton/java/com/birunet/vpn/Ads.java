package com.birunet.vpn;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * AdMob + Meta Audience Network (Facebook) banner and interstitial ads,
 * controlled from the admin panel. With both networks on they take turns;
 * if one fails the other is tried. Ads only start after the user has
 * answered Google's consent form (see MainActivity).
 */
public final class Ads {
    private static final String TAG = "BiruNet-Ads";
    private static final String ADMOB = "admob";
    private static final String META = "meta";

    // Google's official test units (used while "test mode" is on)
    private static final String TEST_BANNER = "ca-app-pub-3940256099942544/9214589741";
    private static final String TEST_INTER = "ca-app-pub-3940256099942544/1033173712";

    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static Context app;

    private static boolean allowed;          // consent flow finished
    private static boolean enabled, testMode = true, banAdmob, banMeta, intAdmob, intMeta, intOnLaunch;
    private static String rotation = "rotate", primary = ADMOB;
    private static int intEvery = 2, intCooldownSec = 90;
    private static String admobBanner = "", admobInter = "", metaBanner = "", metaInter = "";
    private static String lastJson = "";

    private static boolean admobInit, metaInit, launchDone;
    private static int turn, connects;
    private static long lastInterAt;

    private static InterstitialAd admobAd;
    private static boolean admobLoading;
    private static com.facebook.ads.InterstitialAd metaAd;
    private static boolean metaLoaded;
    private static Runnable pendingAfter;
    private static Activity launchActivity;

    private Ads() {
    }

    public static void init(Context ctx) {
        app = ctx.getApplicationContext();
        JSONObject a = Remote.config(app).optJSONObject("ads");
        apply(a != null ? a : new JSONObject());
    }

    /** Called once the consent form is done (or not required). */
    public static void allow() {
        allowed = true;
        if (enabled) ui.post(() -> {
            initSdks();
            preload();
        });
    }

    public static void apply(JSONObject a) {
        String json = a.toString();
        if (json.equals(lastJson)) return;
        lastJson = json;
        JSONObject ban = obj(a, "banner"), inter = obj(a, "interstitial"), am = obj(a, "admob"), me = obj(a, "meta");
        enabled = a.optBoolean("enabled", false);
        testMode = a.optBoolean("testMode", true);
        rotation = a.optString("rotation", "rotate");
        primary = a.optString("primary", ADMOB);
        banAdmob = ban.optBoolean("admob", false);
        banMeta = ban.optBoolean("meta", false);
        intAdmob = inter.optBoolean("admob", false);
        intMeta = inter.optBoolean("meta", false);
        intEvery = Math.max(1, inter.optInt("every", 2));
        intCooldownSec = Math.max(0, inter.optInt("cooldownSec", 90));
        intOnLaunch = inter.optBoolean("onLaunch", false);
        String ni = am.optString("interstitial"), mi = me.optString("interstitial");
        if (!ni.equals(admobInter)) admobAd = null;
        if (!mi.equals(metaInter)) destroyMeta();
        admobBanner = am.optString("banner");
        admobInter = ni;
        metaBanner = me.optString("banner");
        metaInter = mi;
        if (enabled && allowed) ui.post(() -> {
            initSdks();
            preload();
        });
    }

    private static JSONObject obj(JSONObject o, String k) {
        JSONObject r = o.optJSONObject(k);
        return r != null ? r : new JSONObject();
    }

    private static String bannerId() {
        return testMode ? TEST_BANNER : admobBanner;
    }

    private static String interId() {
        return testMode ? TEST_INTER : admobInter;
    }

    private static void initSdks() {
        if (app == null) return;
        try {
            com.facebook.ads.AdSettings.setTestMode(testMode);
        } catch (Throwable ignored) {
        }
        if ((banAdmob || intAdmob) && !admobInit) {
            admobInit = true;
            new Thread(() -> MobileAds.initialize(app, s -> ui.post(Ads::preload))).start();
        }
        if ((banMeta || intMeta) && !metaInit) {
            metaInit = true;
            try {
                com.facebook.ads.AudienceNetworkAds.buildInitSettings(app)
                        .withInitListener(r -> ui.post(Ads::preload))
                        .initialize();
            } catch (Throwable t) {
                Log.w(TAG, "Meta init failed", t);
            }
        }
    }

    private static List<String> order(boolean admobOn, boolean metaOn, int t) {
        List<String> l = new ArrayList<>();
        if (admobOn) l.add(ADMOB);
        if (metaOn) l.add(META);
        if (l.size() < 2) return l;
        switch (rotation) {
            case "random":
                Collections.shuffle(l);
                break;
            case "fallback":
                if (META.equals(primary)) Collections.reverse(l);
                break;
            default:
                if (t % 2 == 1) Collections.reverse(l);
        }
        return l;
    }

    // ------------------------------------------------------------ banner

    public static void banner(Activity act, FrameLayout box) {
        destroyBanner(box);
        box.setVisibility(View.GONE);
        if (!allowed || !enabled || !(banAdmob || banMeta)) return;
        initSdks();
        loadBanner(act, box, order(banAdmob, banMeta, turn++), 0);
    }

    private static void loadBanner(Activity act, FrameLayout box, List<String> l, int i) {
        if (i >= l.size() || act.isFinishing()) return;
        Runnable next = () -> ui.post(() -> loadBanner(act, box, l, i + 1));
        String net = l.get(i);
        if (ADMOB.equals(net) && !bannerId().isEmpty()) {
            AdView v = new AdView(act);
            v.setAdUnitId(bannerId());
            DisplayMetrics m = act.getResources().getDisplayMetrics();
            v.setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(act, (int) (m.widthPixels / m.density)));
            v.setAdListener(new AdListener() {
                @Override
                public void onAdLoaded() {
                    show(box, v);
                }

                @Override
                public void onAdFailedToLoad(LoadAdError e) {
                    v.destroy();
                    next.run();
                }
            });
            v.loadAd(new AdRequest.Builder().build());
        } else if (META.equals(net) && !metaBanner.isEmpty()) {
            com.facebook.ads.AdView v = new com.facebook.ads.AdView(act, metaBanner, com.facebook.ads.AdSize.BANNER_HEIGHT_50);
            v.loadAd(v.buildLoadAdConfig().withAdListener(new com.facebook.ads.AdListener() {
                @Override
                public void onError(com.facebook.ads.Ad ad, com.facebook.ads.AdError e) {
                    v.destroy();
                    next.run();
                }

                @Override
                public void onAdLoaded(com.facebook.ads.Ad ad) {
                    show(box, v);
                }

                @Override
                public void onAdClicked(com.facebook.ads.Ad ad) {
                }

                @Override
                public void onLoggingImpression(com.facebook.ads.Ad ad) {
                }
            }).build());
        } else {
            next.run();
        }
    }

    private static void show(FrameLayout box, View v) {
        if (!enabled) return;
        box.removeAllViews();
        box.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.setVisibility(View.VISIBLE);
    }

    public static void destroyBanner(FrameLayout box) {
        for (int i = 0; i < box.getChildCount(); i++) {
            View v = box.getChildAt(i);
            if (v instanceof AdView) ((AdView) v).destroy();
            else if (v instanceof com.facebook.ads.AdView) ((com.facebook.ads.AdView) v).destroy();
        }
        box.removeAllViews();
    }

    // ------------------------------------------------------------ interstitial

    private static void preload() {
        if (!enabled || !allowed || app == null) return;
        if (intAdmob && admobInit && admobAd == null && !admobLoading && !interId().isEmpty()) {
            admobLoading = true;
            InterstitialAd.load(app, interId(), new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
                @Override
                public void onAdLoaded(InterstitialAd ad) {
                    admobLoading = false;
                    admobAd = ad;
                    launchCheck();
                }

                @Override
                public void onAdFailedToLoad(LoadAdError e) {
                    admobLoading = false;
                    Log.w(TAG, "AdMob interstitial failed: " + e.getMessage());
                }
            });
        }
        if (intMeta && metaInit && metaAd == null && !metaInter.isEmpty()) {
            com.facebook.ads.InterstitialAd ad = new com.facebook.ads.InterstitialAd(app, metaInter);
            metaAd = ad;
            metaLoaded = false;
            ad.loadAd(ad.buildLoadAdConfig().withAdListener(new com.facebook.ads.InterstitialAdListener() {
                @Override
                public void onInterstitialDisplayed(com.facebook.ads.Ad a) {
                }

                @Override
                public void onInterstitialDismissed(com.facebook.ads.Ad a) {
                    destroyMeta();
                    runPending();
                    ui.post(Ads::preload);
                }

                @Override
                public void onError(com.facebook.ads.Ad a, com.facebook.ads.AdError e) {
                    destroyMeta();
                }

                @Override
                public void onAdLoaded(com.facebook.ads.Ad a) {
                    metaLoaded = true;
                    launchCheck();
                }

                @Override
                public void onAdClicked(com.facebook.ads.Ad a) {
                }

                @Override
                public void onLoggingImpression(com.facebook.ads.Ad a) {
                }
            }).build());
        }
    }

    private static void destroyMeta() {
        try {
            if (metaAd != null) metaAd.destroy();
        } catch (Throwable ignored) {
        }
        metaAd = null;
        metaLoaded = false;
    }

    private static void runPending() {
        Runnable p = pendingAfter;
        pendingAfter = null;
        if (p != null) ui.post(p);
    }

    /** Shows the "on launch" interstitial once per app start, when ready. */
    public static void onLaunch(Activity act) {
        if (!enabled || !intOnLaunch || launchDone) return;
        launchActivity = act;
        launchCheck();
        ui.postDelayed(() -> launchActivity = null, 8000);
    }

    private static void launchCheck() {
        Activity a = launchActivity;
        if (a == null || launchDone || a.isFinishing()) return;
        if (showInter(a, null)) {
            launchDone = true;
            launchActivity = null;
        }
    }

    /** Called after the VPN connects: interstitial every N connections (with cool-down). */
    public static void afterConnect(Activity act) {
        if (!allowed || !enabled || !(intAdmob || intMeta)) return;
        connects++;
        boolean cooled = SystemClock.elapsedRealtime() - lastInterAt >= intCooldownSec * 1000L || lastInterAt == 0;
        if (connects >= intEvery && cooled && showInter(act, null)) connects = 0;
        preload();
    }

    private static boolean showInter(Activity act, Runnable then) {
        for (String net : order(intAdmob, intMeta, turn)) {
            if (ADMOB.equals(net)) {
                InterstitialAd ad = admobAd;
                if (ad == null) continue;
                admobAd = null;
                pendingAfter = then;
                ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        runPending();
                        preload();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(AdError e) {
                        runPending();
                        preload();
                    }
                });
                ad.show(act);
                turn++;
                lastInterAt = SystemClock.elapsedRealtime();
                return true;
            }
            if (META.equals(net)) {
                com.facebook.ads.InterstitialAd ad = metaAd;
                if (ad == null || !metaLoaded || ad.isAdInvalidated()) continue;
                pendingAfter = then;
                ad.show();
                turn++;
                lastInterAt = SystemClock.elapsedRealtime();
                return true;
            }
        }
        return false;
    }
}
