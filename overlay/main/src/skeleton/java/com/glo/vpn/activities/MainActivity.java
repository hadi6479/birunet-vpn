package com.glo.vpn.activities;

import android.Manifest;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.provider.Settings;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.net.Uri;
import android.widget.TextView;
import android.widget.Toast;

import com.glo.vpn.Ads;
import com.glo.vpn.MockLocationService;
import com.glo.vpn.Remote;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;
import com.glo.vpn.VpnGate;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.blinkt.openvpn.R;
import de.blinkt.openvpn.VpnProfile;
import de.blinkt.openvpn.core.ConfigParser;
import de.blinkt.openvpn.core.ConnectionStatus;
import de.blinkt.openvpn.core.IOpenVPNServiceInternal;
import de.blinkt.openvpn.core.OpenVPNService;
import de.blinkt.openvpn.core.ProfileManager;
import de.blinkt.openvpn.core.VPNLaunchHelper;
import de.blinkt.openvpn.core.VpnStatus;

public class MainActivity extends Activity implements VpnStatus.StateListener, VpnStatus.ByteCountListener {

    public static final String PREFS = "glovpn";
    public static final String AUTO = "AUTO";
    private static final int REQ_VPN = 101;
    private static final int REQ_COUNTRY = 102;
    private static final int REQ_APPS = 103;
    private static final long WATCHDOG_MS = 22000;

    private enum UiState {IDLE, CONNECTING, CONNECTED}

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService bg = Executors.newCachedThreadPool();

    private TextView status, timer, down, up, serverFlag, serverName, serverInfo, locFlag, locName, locIp, appsInfo, gpsInfo, gpsSwitch;
    private com.glo.vpn.RocketView rocket;
    private com.glo.vpn.StarfieldView stars;
    private TextView hint;
    private FrameLayout adBanner;
    private int titleTaps;
    private long firstTap;
    private boolean adsStarted;
    private final Runnable remoteChanged = () -> {
        Ads.apply(remoteAds());
        if (adsStarted) Ads.banner(this, adBanner);
        checkUpdateAndNotice();
    };

    private SharedPreferences prefs;
    private static List<VpnGate.Server> servers = new ArrayList<>();
    private static List<VpnGate.Country> countries = new ArrayList<>();
    private boolean loading;

    private UiState state = UiState.IDLE;
    private boolean userWantsVpn;
    private List<VpnGate.Server> candidates = new ArrayList<>();
    private int candidateIdx;
    private VpnGate.Server current;
    private long lastByteTime;

    private IOpenVPNServiceInternal service;
    private final ServiceConnection conn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            service = IOpenVPNServiceInternal.Stub.asInterface(binder);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            service = null;
        }
    };

    private final Runnable watchdog = () -> {
        if (userWantsVpn && state != UiState.CONNECTED) tryNextServer(getString(R.string.bn_server_slow));
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long since = prefs.getLong("since", 0);
            if (state == UiState.CONNECTED && since > 0) {
                long s = (System.currentTimeMillis() - since) / 1000;
                timer.setText(String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60));
            }
            ui.postDelayed(this, 1000);
        }
    };

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(com.glo.vpn.Ui.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.bn_activity_main);
        com.glo.vpn.Ui.edgeToEdge(this);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        status = findViewById(R.id.bn_status);
        timer = findViewById(R.id.bn_timer);
        down = findViewById(R.id.bn_down);
        up = findViewById(R.id.bn_up);
        serverFlag = findViewById(R.id.bn_server_flag);
        serverName = findViewById(R.id.bn_server_name);
        serverInfo = findViewById(R.id.bn_server_info);
        locFlag = findViewById(R.id.bn_loc_flag);
        locName = findViewById(R.id.bn_loc_name);
        locIp = findViewById(R.id.bn_loc_ip);
        appsInfo = findViewById(R.id.bn_apps_info);
        gpsInfo = findViewById(R.id.bn_gps_info);
        gpsSwitch = findViewById(R.id.bn_gps_switch);
        findViewById(R.id.bn_gps_card).setOnClickListener(v -> toggleGps());
        rocket = findViewById(R.id.bn_connect);
        stars = findViewById(R.id.bn_stars);
        hint = findViewById(R.id.bn_hint);

        rocket.setOnClickListener(v -> {
            v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(90)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();
            onConnectClicked();
        });
        findViewById(R.id.bn_server_card).setOnClickListener(v ->
                startActivityForResult(new Intent(this, CountryActivity.class), REQ_COUNTRY));
        findViewById(R.id.bn_apps_card).setOnClickListener(v ->
                startActivityForResult(new Intent(this, AppsActivity.class), REQ_APPS));
        findViewById(R.id.bn_refresh).setOnClickListener(v -> {
            loadServers(true);
            refreshLocation(0);
        });

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        }

        updateAppsInfo();
        updateServerCard();
        loadServers(false);
        refreshLocation(300);
        ui.post(tick);

        adBanner = findViewById(R.id.bn_ad_banner);
        findViewById(R.id.bn_menu).setOnClickListener(v -> showMenu());
        findViewById(R.id.bn_title_main).setOnClickListener(v -> {
            long now = System.currentTimeMillis();
            if (now - firstTap > 4000) {
                firstTap = now;
                titleTaps = 0;
            }
            if (++titleTaps >= 7) {
                titleTaps = 0;
                startActivity(new Intent(this, AdminActivity.class));
            }
        });
        Ads.init(this);
        Remote.addListener(remoteChanged);
        Remote.refresh(this, 0, ok -> checkUpdateAndNotice());
        if (prefs.getBoolean("disclosure_ok", false)) startConsent();
        else showDisclosure();
    }

    private org.json.JSONObject remoteAds() {
        org.json.JSONObject a = Remote.config(this).optJSONObject("ads");
        return a != null ? a : new org.json.JSONObject();
    }

    // ------------------------------------------------------------------ disclosure, consent, menu

    /** Prominent disclosure required by Google Play for apps using VpnService. */
    private void showDisclosure() {
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        TextView t = new TextView(this);
        int p = Math.round(20 * getResources().getDisplayMetrics().density);
        t.setPadding(p, p / 2, p, 0);
        t.setTextColor(getColor(R.color.bn_text));
        t.setTextSize(14);
        t.setText(R.string.bn_disclosure_body);
        sv.addView(t);
        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.bn_disclosure_title)
                .setView(sv)
                .setCancelable(false)
                .setPositiveButton(R.string.bn_agree, (d, w) -> {
                    prefs.edit().putBoolean("disclosure_ok", true).apply();
                    startConsent();
                })
                .setNegativeButton(R.string.bn_exit, (d, w) -> finish())
                .setNeutralButton(R.string.bn_privacy_terms, null)
                .create();
        dlg.setOnShowListener(d -> dlg.getButton(android.app.AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(v -> LegalActivity.open(this, LegalActivity.PRIVACY)));
        dlg.show();
    }

    /** Google UMP consent (GDPR) before any ad loads. */
    private void startConsent() {
        ConsentInformation ci = UserMessagingPlatform.getConsentInformation(this);
        ci.requestConsentInfoUpdate(this, new ConsentRequestParameters.Builder().build(),
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(this, err -> {
                    if (ci.canRequestAds()) startAds();
                }),
                err -> {
                    if (ci.canRequestAds()) startAds();
                });
        if (ci.canRequestAds()) startAds();
    }

    private void startAds() {
        if (adsStarted || isFinishing()) return;
        adsStarted = true;
        Ads.allow();
        Ads.banner(this, adBanner);
        Ads.onLaunch(this);
    }

    private void showMenu() {
        ConsentInformation ci = UserMessagingPlatform.getConsentInformation(this);
        boolean privacyOpts = ci.getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
        List<Integer> keys = new ArrayList<>();
        keys.add(R.string.bn_language);
        keys.add(R.string.bn_privacy);
        keys.add(R.string.bn_terms);
        if (privacyOpts) keys.add(R.string.bn_privacy_options);
        keys.add(R.string.bn_share_app);
        keys.add(R.string.bn_rate);
        keys.add(R.string.bn_contact);
        keys.add(R.string.bn_about);
        String[] labels = new String[keys.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = getString(keys.get(i));
        labels[0] = "🌐 " + labels[0];
        new android.app.AlertDialog.Builder(this)
                .setItems(labels, (d, w) -> {
                    int k = keys.get(w);
                    if (k == R.string.bn_language) {
                        showLanguage();
                    } else if (k == R.string.bn_privacy) {
                        LegalActivity.open(this, LegalActivity.PRIVACY);
                    } else if (k == R.string.bn_terms) {
                        LegalActivity.open(this, LegalActivity.TERMS);
                    } else if (k == R.string.bn_privacy_options) {
                        UserMessagingPlatform.showPrivacyOptionsForm(this, e -> {
                        });
                    } else if (k == R.string.bn_share_app) {
                        Intent sh = new Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, getString(R.string.bn_share_text,
                                        "https://play.google.com/store/apps/details?id=" + getPackageName()));
                        startActivity(Intent.createChooser(sh, getString(R.string.bn_share_app)));
                    } else if (k == R.string.bn_rate) {
                        openPlay();
                    } else if (k == R.string.bn_contact) {
                        try {
                            startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:appsxsoftdev@gmail.com"))
                                    .putExtra(Intent.EXTRA_SUBJECT, "Glo VPN"));
                        } catch (Exception ignored) {
                        }
                    } else {
                        showAbout();
                    }
                })
                .show();
    }

    private void showLanguage() {
        String[] names = getResources().getStringArray(R.array.bn_lang_names);
        String[] codes = getResources().getStringArray(R.array.bn_lang_codes);
        String cur = com.glo.vpn.Ui.lang(this);
        int sel = 0;
        for (int i = 0; i < codes.length; i++) if (codes[i].equals(cur)) sel = i;
        new android.app.AlertDialog.Builder(this)
                .setTitle("🌐 " + getString(R.string.bn_language))
                .setSingleChoiceItems(names, sel, (d, w) -> {
                    d.dismiss();
                    if (!codes[w].equals(cur)) {
                        com.glo.vpn.Ui.setLang(this, codes[w]);
                        recreate();
                    }
                })
                .show();
    }

    private void showAbout() {
        String v = "";
        try {
            v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("Glo VPN " + v)
                .setMessage(R.string.bn_about_body)
                .setPositiveButton(R.string.bn_ok, null)
                .show();
    }

    private void openPlay() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + getPackageName())));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + getPackageName())));
            } catch (Exception ignored) {
            }
        }
    }

    private android.app.AlertDialog updateDlg;

    private void checkUpdateAndNotice() {
        if (isFinishing()) return;
        org.json.JSONObject c = Remote.config(this);
        org.json.JSONObject u = c.optJSONObject("update");
        long code = 0;
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            code = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception ignored) {
        }
        if (u != null && u.optLong("latestCode", 0) > code && (updateDlg == null || !updateDlg.isShowing())) {
            boolean force = u.optBoolean("force", false);
            String url = u.optString("url");
            if (!force && prefs.getLong("upd_skip", 0) == u.optLong("latestCode")) {
                // user already dismissed this version
            } else {
                String msg = u.optString("message");
                android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this)
                        .setTitle(R.string.bn_update_title)
                        .setMessage(TextUtils.isEmpty(msg) ? getString(R.string.bn_update_default) : msg)
                        .setCancelable(!force)
                        .setPositiveButton(R.string.bn_update_btn, null);
                long latest = u.optLong("latestCode");
                if (!force) b.setNegativeButton(R.string.bn_later, (d, w) -> prefs.edit().putLong("upd_skip", latest).apply());
                updateDlg = b.create();
                updateDlg.setOnShowListener(d -> updateDlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    if (TextUtils.isEmpty(url)) openPlay();
                    else try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Exception ignored) {
                    }
                    if (!force) updateDlg.dismiss();
                }));
                updateDlg.show();
                return;
            }
        }
        org.json.JSONObject n = c.optJSONObject("notice");
        if (n != null && n.optBoolean("enabled") && n.optLong("id") != prefs.getLong("notice_seen", 0)
                && prefs.getBoolean("disclosure_ok", false)) {
            prefs.edit().putLong("notice_seen", n.optLong("id")).apply();
            new android.app.AlertDialog.Builder(this)
                    .setTitle(n.optString("title"))
                    .setMessage(n.optString("message"))
                    .setPositiveButton(R.string.bn_ok, null)
                    .show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGpsUi();
        Remote.refresh(this, 60000, null);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Intent i = new Intent(this, OpenVPNService.class);
        i.setAction(OpenVPNService.START_SERVICE);
        bindService(i, conn, Context.BIND_AUTO_CREATE);
        VpnStatus.addStateListener(this);
        VpnStatus.addByteCountListener(this);
    }

    @Override
    protected void onStop() {
        VpnStatus.removeStateListener(this);
        VpnStatus.removeByteCountListener(this);
        try {
            unbindService(conn);
        } catch (Exception ignored) {
        }
        service = null;
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        bg.shutdownNow();
        Remote.removeListener(remoteChanged);
        if (adBanner != null) Ads.destroyBanner(adBanner);
        super.onDestroy();
    }

    // ------------------------------------------------------------------ servers

    private void loadServers(boolean force) {
        if (loading) return;
        loading = true;
        serverInfo.setText(R.string.bn_loading_servers);
        bg.execute(() -> {
            List<VpnGate.Server> list = VpnGate.load(getApplicationContext(), force);
            List<VpnGate.Country> cs = VpnGate.byCountry(list);
            ui.post(() -> {
                loading = false;
                if (list.isEmpty()) {
                    serverInfo.setText(R.string.bn_load_fail);
                    return;
                }
                servers = list;
                countries = cs;
                updateServerCard();
            });
        });
    }

    static List<VpnGate.Country> countries() {
        return countries;
    }

    static void reloadFromCache(Context c) {
        if (servers.isEmpty()) {
            servers = VpnGate.load(c, false);
            countries = VpnGate.byCountry(servers);
        }
    }

    private VpnGate.Country selectedCountry() {
        String code = prefs.getString("country", AUTO);
        for (VpnGate.Country c : countries) if (c.code.equals(code)) return c;
        return null;
    }

    private void updateServerCard() {
        String code = prefs.getString("country", AUTO);
        if (AUTO.equals(code)) {
            serverFlag.setText("⚡");
            serverName.setText(R.string.bn_fastest_auto);
            if (!countries.isEmpty())
                serverInfo.setText(getString(R.string.bn_countries_servers, countries.size(), servers.size()));
            return;
        }
        VpnGate.Country c = selectedCountry();
        serverFlag.setText(VpnGate.flag(code));
        serverName.setText(c != null ? c.name : prefs.getString("country_name", code));
        if (c != null && c.best() != null) {
            VpnGate.Server b = c.best();
            serverInfo.setText(getString(R.string.bn_ping_info,
                    Math.max(1, b.ping), VpnGate.speedText(b.mbps()), c.servers.size()));
        } else if (!countries.isEmpty()) {
            serverInfo.setText(R.string.bn_no_servers_now);
        }
    }

    private void updateAppsInfo() {
        int mode = prefs.getInt("split_mode", 0);
        Set<String> apps = prefs.getStringSet("split_apps", new HashSet<>());
        if (mode == 1 && !apps.isEmpty())
            appsInfo.setText(getString(R.string.bn_apps_selected_info, apps.size()));
        else
            appsInfo.setText(R.string.bn_all_apps_info);
    }

    // ------------------------------------------------------------------ connect flow

    private void onConnectClicked() {
        if (state == UiState.IDLE) startConnect();
        else disconnect();
    }

    private void startConnect() {
        if (!prefs.getBoolean("disclosure_ok", false)) {
            showDisclosure();
            return;
        }
        if (servers.isEmpty()) {
            Toast.makeText(this, getString(R.string.bn_list_not_ready), Toast.LENGTH_SHORT).show();
            loadServers(true);
            return;
        }
        String code = prefs.getString("country", AUTO);
        final List<VpnGate.Server> pool;
        if (AUTO.equals(code)) {
            pool = new ArrayList<>(servers);
            Collections.sort(pool, VpnGate::compareQuality);
        } else {
            VpnGate.Country c = selectedCountry();
            if (c == null || c.servers.isEmpty()) {
                Toast.makeText(this, getString(R.string.bn_no_servers_pick), Toast.LENGTH_LONG).show();
                return;
            }
            pool = new ArrayList<>(c.servers);
        }
        userWantsVpn = true;
        setUi(UiState.CONNECTING, getString(R.string.bn_finding_fastest));
        bg.execute(() -> {
            List<VpnGate.Server> ranked = VpnGate.rankByLatency(pool, AUTO.equals(code) ? 10 : 6);
            ui.post(() -> {
                if (!userWantsVpn) return;
                candidates = ranked;
                candidateIdx = 0;
                Intent prep = VpnService.prepare(this);
                if (prep != null) startActivityForResult(prep, REQ_VPN);
                else launchCurrent();
            });
        });
    }

    private void launchCurrent() {
        if (candidateIdx >= candidates.size()) {
            failAll();
            return;
        }
        current = candidates.get(candidateIdx);
        status.setText(getString(R.string.bn_connecting_to,
                VpnGate.flag(current.countryShort), current.countryLong, candidateIdx + 1, candidates.size()));
        try {
            VpnProfile vp = buildProfile(current);
            int err = vp.checkProfile(this);
            if (err != R.string.no_error_found) {
                tryNextServer(null);
                return;
            }
            ProfileManager.setTemporaryProfile(this, vp);
            VPNLaunchHelper.startOpenVpn(vp, getBaseContext(), "GloVPN", true);
            ui.removeCallbacks(watchdog);
            ui.postDelayed(watchdog, WATCHDOG_MS);
        } catch (Exception e) {
            tryNextServer(null);
        }
    }

    private VpnProfile buildProfile(VpnGate.Server s) throws Exception {
        ConfigParser cp = new ConfigParser();
        cp.parseConfig(new StringReader(s.config()));
        VpnProfile vp = cp.convertProfile();
        vp.mName = "Glo VPN " + s.countryLong;

        // VPN Gate (SoftEther) servers use classic CBC ciphers without negotiation.
        if (TextUtils.isEmpty(vp.mCipher)) vp.mCipher = "AES-128-CBC";
        vp.mDataCiphers = "AES-256-GCM:AES-128-GCM:CHACHA20-POLY1305:" + vp.mCipher;
        vp.mCompatMode = 20400;
        if (vp.mCipher.toUpperCase(Locale.ROOT).contains("BF-")) vp.mUseLegacyProvider = true;
        vp.mAuthRetry = VpnProfile.AUTH_RETRY_NOINTERACT;
        if (vp.isUserPWAuth()) {
            vp.mUsername = "vpn";
            vp.mPassword = "vpn";
        }

        // Split tunnel: only chosen apps go through the VPN, the rest stay on the normal (fast) line.
        int mode = prefs.getInt("split_mode", 0);
        Set<String> apps = prefs.getStringSet("split_apps", new HashSet<>());
        if (mode == 1 && !apps.isEmpty()) {
            vp.mAllowedAppsVpnAreDisallowed = false;
            vp.mAllowedAppsVpn = new HashSet<>(apps);
            vp.mAllowedAppsVpn.add(getPackageName());
        } else {
            vp.mAllowedAppsVpnAreDisallowed = true;
            vp.mAllowedAppsVpn = new HashSet<>();
        }
        vp.mAllowAppVpnBypass = false;
        return vp;
    }

    private void tryNextServer(String msg) {
        if (!userWantsVpn) return;
        ui.removeCallbacks(watchdog);
        if (msg != null) status.setText(msg);
        candidateIdx++;
        if (candidateIdx < candidates.size()) launchCurrent();
        else failAll();
    }

    private void failAll() {
        userWantsVpn = false;
        stopVpn();
        setUi(UiState.IDLE, getString(R.string.bn_connect_failed));
        Toast.makeText(this, getString(R.string.bn_all_busy),
                Toast.LENGTH_LONG).show();
    }

    private void disconnect() {
        userWantsVpn = false;
        ui.removeCallbacks(watchdog);
        stopVpn();
        setUi(UiState.IDLE, getString(R.string.bn_not_connected));
        refreshLocation(2500);
    }

    private void stopVpn() {
        try {
            if (service != null) service.stopVPN(false);
        } catch (Exception ignored) {
        }
        ProfileManager.setConnectedVpnProfileDisconnected(this);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VPN) {
            if (resultCode == RESULT_OK) launchCurrent();
            else {
                userWantsVpn = false;
                setUi(UiState.IDLE, getString(R.string.bn_vpn_denied));
            }
        } else if (requestCode == REQ_COUNTRY && resultCode == RESULT_OK && data != null) {
            prefs.edit().putString("country", data.getStringExtra("code"))
                    .putString("country_name", data.getStringExtra("name")).apply();
            updateServerCard();
            if (state != UiState.IDLE) {          // switch country straight away
                userWantsVpn = false;
                ui.removeCallbacks(watchdog);
                setUi(UiState.IDLE, getString(R.string.bn_switching));
                ui.postDelayed(this::startConnect, 300);
            }
        } else if (requestCode == REQ_APPS) {
            updateAppsInfo();
            if (state == UiState.CONNECTED)
                Toast.makeText(this, getString(R.string.bn_reconnect_apps), Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------------ status from OpenVPN

    @Override
    public void updateState(String st, String logmessage, int localizedResId, ConnectionStatus level, Intent intent) {
        ui.post(() -> onVpnState(level));
    }

    @Override
    public void setConnectedVPN(String uuid) {
    }

    private void onVpnState(ConnectionStatus level) {
        switch (level) {
            case LEVEL_CONNECTED:
                ui.removeCallbacks(watchdog);
                userWantsVpn = true;
                if (state != UiState.CONNECTED) {
                    if (prefs.getLong("since", 0) == 0)
                        prefs.edit().putLong("since", System.currentTimeMillis()).apply();
                    String where = current != null ? current.countryLong : "";
                    boolean userStarted = !candidates.isEmpty();
                    setUi(UiState.CONNECTED, getString(R.string.bn_connected_to, where));
                    refreshLocation(1500);
                    if (userStarted) ui.postDelayed(() -> {
                        if (!isFinishing()) Ads.afterConnect(this);
                    }, 1200);
                }
                break;
            case LEVEL_AUTH_FAILED:
                tryNextServer(getString(R.string.bn_server_rejected));
                break;
            case LEVEL_NOTCONNECTED:
                // While we are hopping between candidate servers this is transient.
                if (state == UiState.CONNECTING && userWantsVpn && !candidates.isEmpty()) break;
                if (state != UiState.IDLE) {
                    userWantsVpn = false;
                    setUi(UiState.IDLE, getString(R.string.bn_not_connected));
                    refreshLocation(2000);
                }
                break;
            case LEVEL_NONETWORK:
                if (state != UiState.IDLE) status.setText(R.string.bn_no_internet);
                break;
            case LEVEL_VPNPAUSED:
                if (state != UiState.IDLE) status.setText(R.string.bn_paused);
                break;
            case LEVEL_START:
            case LEVEL_CONNECTING_NO_SERVER_REPLY_YET:
            case LEVEL_CONNECTING_SERVER_REPLIED:
            case LEVEL_WAITING_FOR_USER_INPUT:
                if (state == UiState.IDLE && VpnStatus.isVPNActive()) {
                    userWantsVpn = true;
                    setUi(UiState.CONNECTING, getString(R.string.bn_connecting));
                } else if (state == UiState.CONNECTED) {
                    status.setText(R.string.bn_reconnecting);
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void updateByteCount(long in, long out, long diffIn, long diffOut) {
        long now = System.currentTimeMillis();
        double secs = lastByteTime == 0 ? 2.0 : Math.max(0.5, (now - lastByteTime) / 1000.0);
        lastByteTime = now;
        final String d = rate(diffIn / secs), u = rate(diffOut / secs);
        ui.post(() -> {
            if (state == UiState.CONNECTED) {
                down.setText(d);
                up.setText(u);
            }
        });
    }

    private static String rate(double bps) {
        if (bps >= 1024 * 1024) return String.format(Locale.US, "%.1f MB/s", bps / 1048576.0);
        return String.format(Locale.US, "%.0f KB/s", bps / 1024.0);
    }

    // ------------------------------------------------------------------ UI

    private void setUi(UiState s, String text) {
        state = s;
        status.setText(text);
        switch (s) {
            case IDLE:
                status.setTextColor(getColor(R.color.bn_text2));
                rocket.setState(com.glo.vpn.RocketView.IDLE);
                stars.setMode(0);
                hint.setText(R.string.bn_hint_idle);
                hint.setTextColor(getColor(R.color.bn_blue_light));
                prefs.edit().putLong("since", 0).apply();
                MockLocationService.stop(this);
                ui.postDelayed(this::updateGpsUi, 500);
                timer.setText("00:00:00");
                down.setText("0 KB/s");
                up.setText("0 KB/s");
                lastByteTime = 0;
                break;
            case CONNECTING:
                status.setTextColor(getColor(R.color.bn_orange));
                rocket.setState(com.glo.vpn.RocketView.CONNECTING);
                stars.setMode(1);
                hint.setText(R.string.bn_hint_connecting);
                hint.setTextColor(getColor(R.color.bn_orange));
                break;
            case CONNECTED:
                status.setTextColor(getColor(R.color.bn_green));
                rocket.setState(com.glo.vpn.RocketView.CONNECTED);
                stars.setMode(2);
                hint.setText(R.string.bn_hint_connected);
                hint.setTextColor(getColor(R.color.bn_cyan));
                break;
        }
    }


    // ------------------------------------------------------------------ public IP / location

    private void refreshLocation(long delay) {
        ui.postDelayed(() -> {
            locName.setText(R.string.bn_checking);
            bg.execute(() -> {
                String[] r = lookupIp();
                ui.post(() -> {
                    if (r == null) {
                        locFlag.setText("📍");
                        locName.setText(R.string.bn_cant_check);
                        locIp.setText("IP: -");
                    } else {
                        locFlag.setText(VpnGate.flag(r[1]));
                        locName.setText(TextUtils.isEmpty(r[3]) ? r[2] : r[2] + ", " + r[3]);
                        locIp.setText("IP: " + r[0]);
                        if (state == UiState.CONNECTED && !TextUtils.isEmpty(r[4])) {
                            String place = TextUtils.isEmpty(r[3]) ? r[2] : r[3] + ", " + r[2];
                            prefs.edit().putString("gps_lat", r[4]).putString("gps_lon", r[5])
                                    .putString("gps_place", place).apply();
                            applyGps();
                        }
                    }
                });
            });
        }, delay);
    }

    // ------------------------------------------------------------------ fake GPS

    private void toggleGps() {
        if (prefs.getBoolean("gps_on", false)) {
            prefs.edit().putBoolean("gps_on", false).apply();
            MockLocationService.stop(this);
            ui.postDelayed(this::updateGpsUi, 400);
            return;
        }
        if (!MockLocationService.canMock(this)) {
            showMockHelp();
            return;
        }
        prefs.edit().putBoolean("gps_on", true).apply();
        applyGps();
        updateGpsUi();
    }

    /** Starts fake GPS at the VPN server's location when enabled and connected. */
    private void applyGps() {
        if (!prefs.getBoolean("gps_on", false) || state != UiState.CONNECTED) return;
        try {
            double lat = Double.parseDouble(prefs.getString("gps_lat", ""));
            double lon = Double.parseDouble(prefs.getString("gps_lon", ""));
            if (!MockLocationService.canMock(this)) {
                prefs.edit().putBoolean("gps_on", false).apply();
                showMockHelp();
            } else {
                MockLocationService.start(this, lat, lon, prefs.getString("gps_place", ""));
            }
        } catch (Exception ignored) {
        }
        ui.postDelayed(this::updateGpsUi, 600);
    }

    private void updateGpsUi() {
        boolean on = prefs.getBoolean("gps_on", false);
        gpsSwitch.setText(on ? R.string.bn_on_upper : R.string.bn_off_upper);
        gpsSwitch.setBackgroundResource(on ? R.drawable.bn_pill : R.drawable.bn_input);
        gpsSwitch.setTextColor(getColor(on ? R.color.bn_blue_light : R.color.bn_text2));
        if (!on) gpsInfo.setText(R.string.bn_gps_off_info);
        else if (MockLocationService.isRunning())
            gpsInfo.setText(getString(R.string.bn_gps_active_info, prefs.getString("gps_place", "")));
        else gpsInfo.setText(R.string.bn_gps_pending_info);
    }

    private void showMockHelp() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.bn_mock_help_title)
                .setMessage(R.string.bn_mock_help_body)
                .setPositiveButton(R.string.bn_open_dev, (d, w) -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
                    } catch (Exception e) {
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                    }
                })
                .setNegativeButton(R.string.bn_close, null)
                .show();
    }

    /** @return {ip, countryCode, country, city, latitude, longitude} */
    private static String[] lookupIp() {
        try {
            JSONObject j = new JSONObject(get("https://ipwho.is/"));
            if (j.optBoolean("success", false))
                return new String[]{j.optString("ip"), j.optString("country_code"), j.optString("country"), j.optString("city"),
                        j.optString("latitude"), j.optString("longitude")};
        } catch (Exception ignored) {
        }
        try {
            JSONObject j = new JSONObject(get("https://ipapi.co/json/"));
            return new String[]{j.optString("ip"), j.optString("country_code"), j.optString("country_name"), j.optString("city"),
                    j.optString("latitude"), j.optString("longitude")};
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String get(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestProperty("User-Agent", "GloVPN/1.0");
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            return new String(bo.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            c.disconnect();
        }
    }
}
