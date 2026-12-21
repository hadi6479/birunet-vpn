package com.birunet.vpn.activities;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.birunet.vpn.Ads;
import com.birunet.vpn.Remote;

import org.json.JSONObject;

import de.blinkt.openvpn.R;

/**
 * Hidden admin panel (tap the app name 7× on the home screen).
 * Sign in with the Firebase admin account. Saved settings reach ALL users.
 */
public class AdminActivity extends Activity {

    private LinearLayout body;
    private float dp;

    private Switch adsOn, testMode, banAdmob, banMeta, intAdmob, intMeta, intLaunch, force, noticeOn;
    private RadioGroup rotation, primary;
    private EditText intEvery, intCool, amBanner, amInter, fbBanner, fbInter, latest, updUrl, updMsg, noticeTitle, noticeMsg;
    private Button saveBtn;
    private TextView status;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dp = getResources().getDisplayMetrics().density;
        scroll = new ScrollView(this);
        scroll.setBackgroundResource(R.drawable.bn_bg_gradient);
        scroll.setFitsSystemWindows(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(px(18), px(16), px(18), px(40));
        scroll.addView(body);
        setContentView(scroll);
        if (Remote.isSignedIn(this)) showPanel();
        else showLogin();
    }

    // ------------------------------------------------------------ login

    private void showLogin() {
        body.removeAllViews();
        header("Log masuk admin");
        note("Guna akaun admin Firebase (sama seperti TV Malaysia FreeView / Ovix Player). Tetapan yang disimpan terpakai untuk semua pengguna.");
        EditText email = input("Emel", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass = input("Kata laluan", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        TextView err = note("");
        err.setTextColor(getColor(R.color.bn_red));
        Button btn = button("Log masuk", true);
        btn.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String p = pass.getText().toString();
            if (e.isEmpty() || p.isEmpty()) {
                err.setText("Masukkan emel dan kata laluan.");
                return;
            }
            btn.setEnabled(false);
            err.setText("Sedang log masuk…");
            new Thread(() -> {
                try {
                    Remote.signIn(this, e, p);
                    runOnUiThread(this::showPanel);
                } catch (Exception ex) {
                    runOnUiThread(() -> {
                        btn.setEnabled(true);
                        err.setText(ex.getMessage());
                    });
                }
            }).start();
        });
        button("Tutup", false).setOnClickListener(v -> finish());
    }

    // ------------------------------------------------------------ panel

    private void showPanel() {
        body.removeAllViews();
        header("Panel admin");
        note("Log masuk sebagai " + Remote.adminEmail(this) + ". Tekan SIMPAN untuk hantar ke semua pengguna (dikemas kini bila app dibuka semula).");
        status = note("Memuatkan tetapan terkini…");

        section("IKLAN");
        adsOn = toggle("Papar iklan (ON / OFF utama)");
        testMode = toggle("Mod ujian (iklan ujian Google — matikan untuk pendapatan sebenar)");
        label("Giliran bila kedua-dua rangkaian hidup");
        rotation = radio(new String[][]{{"rotate", "Bergilir"}, {"random", "Rawak"}, {"fallback", "Utama dulu"}});
        label("Rangkaian utama (untuk “Utama dulu”)");
        primary = radio(new String[][]{{"admob", "AdMob"}, {"meta", "Facebook"}});
        sub("Banner (bawah skrin utama)");
        banAdmob = toggle("Banner AdMob");
        banMeta = toggle("Banner Facebook");
        sub("Interstitial (skrin penuh, selepas VPN bersambung)");
        intAdmob = toggle("Interstitial AdMob");
        intMeta = toggle("Interstitial Facebook");
        intLaunch = toggle("Juga papar sekali bila app dibuka");
        intEvery = input("Papar setiap N sambungan (cth. 2)", InputType.TYPE_CLASS_NUMBER);
        intCool = input("Minimum saat antara interstitial (cth. 90)", InputType.TYPE_CLASS_NUMBER);
        sub("ID unit AdMob");
        String appId = admobAppId();
        note("AdMob App ID dalam build ini: " + appId
                + (appId.contains("3940256099942544") ? "  (ID UJIAN Google — tetapkan ID sendiri sebelum terbit, lihat README)" : ""));
        amBanner = input("Banner unit ID  ca-app-pub-xxx/yyy", InputType.TYPE_CLASS_TEXT);
        amInter = input("Interstitial unit ID  ca-app-pub-xxx/yyy", InputType.TYPE_CLASS_TEXT);
        sub("ID placement Facebook (Meta Audience Network)");
        fbBanner = input("Banner placement ID  123_456", InputType.TYPE_CLASS_TEXT);
        fbInter = input("Interstitial placement ID  123_456", InputType.TYPE_CLASS_TEXT);

        section("KEMAS KINI APP");
        long code = versionCode();
        note("Build ini: versi " + versionName() + " (kod " + code + "). Pengguna dengan kod lebih rendah daripada “Kod versi terkini” akan diminta kemas kini.");
        latest = input("Kod versi terkini (0 = tiada gesaan)", InputType.TYPE_CLASS_NUMBER);
        button("Guna kod build ini (" + code + ")", false).setOnClickListener(v -> latest.setText(String.valueOf(code)));
        force = toggle("PAKSA kemas kini (pengguna tidak boleh guna app sehingga kemas kini)");
        updUrl = input("Pautan kemas kini (Google Play atau APK luar). Kosong = Google Play", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        updMsg = input("Mesej (pilihan)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        section("NOTIS KEPADA PENGGUNA");
        noticeOn = toggle("Papar notis sekali kepada setiap pengguna");
        noticeTitle = input("Tajuk", InputType.TYPE_CLASS_TEXT);
        noticeMsg = input("Mesej", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        saveBtn = button("SIMPAN UNTUK SEMUA PENGGUNA", true);
        saveBtn.setOnClickListener(v -> save());
        button("Log keluar", false).setOnClickListener(v -> {
            Remote.signOut(this);
            showLogin();
        });

        fill(Remote.config(this));
        Remote.refresh(this, 0, ok -> {
            if (ok) fill(Remote.config(this));
            status.setText(ok ? "Memaparkan tetapan semasa dari awan." : "Tidak dapat muat tetapan awan — memaparkan salinan terakhir.");
        });
    }

    private static JSONObject obj(JSONObject o, String k) {
        JSONObject r = o.optJSONObject(k);
        return r != null ? r : new JSONObject();
    }

    private void fill(JSONObject c) {
        JSONObject a = obj(c, "ads"), ban = obj(a, "banner"), inter = obj(a, "interstitial"), am = obj(a, "admob"), me = obj(a, "meta");
        adsOn.setChecked(a.optBoolean("enabled", false));
        testMode.setChecked(a.optBoolean("testMode", true));
        check(rotation, a.optString("rotation", "rotate"));
        check(primary, a.optString("primary", "admob"));
        banAdmob.setChecked(ban.optBoolean("admob", true));
        banMeta.setChecked(ban.optBoolean("meta", false));
        intAdmob.setChecked(inter.optBoolean("admob", true));
        intMeta.setChecked(inter.optBoolean("meta", false));
        intLaunch.setChecked(inter.optBoolean("onLaunch", false));
        intEvery.setText(String.valueOf(inter.optInt("every", 2)));
        intCool.setText(String.valueOf(inter.optInt("cooldownSec", 90)));
        amBanner.setText(am.optString("banner"));
        amInter.setText(am.optString("interstitial"));
        fbBanner.setText(me.optString("banner"));
        fbInter.setText(me.optString("interstitial"));
        JSONObject u = obj(c, "update");
        latest.setText(String.valueOf(u.optInt("latestCode", 0)));
        force.setChecked(u.optBoolean("force", false));
        updUrl.setText(u.optString("url"));
        updMsg.setText(u.optString("message"));
        JSONObject n = obj(c, "notice");
        noticeOn.setChecked(n.optBoolean("enabled", false));
        noticeTitle.setText(n.optString("title"));
        noticeMsg.setText(n.optString("message"));
    }

    private void save() {
        try {
            JSONObject old = Remote.config(this);
            JSONObject oldNotice = obj(old, "notice");
            String nTitle = noticeTitle.getText().toString().trim();
            String nMsg = noticeMsg.getText().toString().trim();
            boolean noticeChanged = !nTitle.equals(oldNotice.optString("title")) || !nMsg.equals(oldNotice.optString("message"))
                    || (noticeOn.isChecked() && !oldNotice.optBoolean("enabled"));
            JSONObject cfg = new JSONObject(old.toString());   // keep keys this panel doesn't edit
            cfg.put("ads", new JSONObject()
                    .put("enabled", adsOn.isChecked())
                    .put("testMode", testMode.isChecked())
                    .put("rotation", selected(rotation, "rotate"))
                    .put("primary", selected(primary, "admob"))
                    .put("banner", new JSONObject().put("admob", banAdmob.isChecked()).put("meta", banMeta.isChecked()))
                    .put("interstitial", new JSONObject()
                            .put("admob", intAdmob.isChecked()).put("meta", intMeta.isChecked())
                            .put("every", Math.max(1, num(intEvery, 2)))
                            .put("cooldownSec", Math.max(0, num(intCool, 90)))
                            .put("onLaunch", intLaunch.isChecked()))
                    .put("admob", new JSONObject().put("banner", txt(amBanner)).put("interstitial", txt(amInter)))
                    .put("meta", new JSONObject().put("banner", txt(fbBanner)).put("interstitial", txt(fbInter))));
            cfg.put("update", new JSONObject()
                    .put("latestCode", num(latest, 0))
                    .put("force", force.isChecked())
                    .put("url", txt(updUrl))
                    .put("message", txt(updMsg)));
            cfg.put("notice", new JSONObject()
                    .put("enabled", noticeOn.isChecked())
                    .put("id", noticeChanged ? System.currentTimeMillis() : oldNotice.optLong("id", 0))
                    .put("title", nTitle)
                    .put("message", nMsg));
            if (force.isChecked() && num(latest, 0) <= 0) {
                status.setText("Tetapkan “Kod versi terkini” sebelum hidupkan paksa kemas kini.");
                return;
            }
            saveBtn.setEnabled(false);
            status.setText("Menyimpan…");
            new Thread(() -> {
                try {
                    Remote.save(this, cfg);
                    runOnUiThread(() -> {
                        Ads.apply(obj(cfg, "ads"));
                        saveBtn.setEnabled(true);
                        status.setText("✓ Disimpan. Semua pengguna dapat tetapan ini bila app dibuka semula.");
                        Toast.makeText(this, "Disimpan untuk semua pengguna", Toast.LENGTH_SHORT).show();
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        saveBtn.setEnabled(true);
                        status.setText("✗ " + e.getMessage());
                    });
                }
            }).start();
            scroll.smoothScrollTo(0, 0);
        } catch (Exception e) {
            status.setText("✗ " + e.getMessage());
        }
    }

    // ------------------------------------------------------------ helpers

    private String admobAppId() {
        try {
            ApplicationInfo ai = getPackageManager().getApplicationInfo(getPackageName(), PackageManager.GET_META_DATA);
            return String.valueOf(ai.metaData.getString("com.google.android.gms.ads.APPLICATION_ID"));
        } catch (Exception e) {
            return "-";
        }
    }

    private PackageInfo pkg() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0);
        } catch (Exception e) {
            return null;
        }
    }

    private long versionCode() {
        PackageInfo p = pkg();
        if (p == null) return 0;
        return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
    }

    private String versionName() {
        PackageInfo p = pkg();
        return p == null ? "-" : p.versionName;
    }

    private static String txt(EditText e) {
        return e.getText().toString().trim();
    }

    private static int num(EditText e, int def) {
        try {
            return Integer.parseInt(e.getText().toString().trim());
        } catch (Exception ex) {
            return def;
        }
    }

    private int px(int v) {
        return Math.round(v * dp);
    }

    private LinearLayout.LayoutParams lp(int top) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        l.topMargin = px(top);
        return l;
    }

    private TextView text(String t, int sp, int color, boolean bold, int top) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(getColor(color));
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        body.addView(v, lp(top));
        return v;
    }

    private void header(String t) {
        text(t, 22, R.color.bn_text, true, 4);
    }

    private void section(String t) {
        text(t, 13, R.color.bn_cyan, true, 26);
    }

    private void sub(String t) {
        text(t, 15, R.color.bn_text, true, 16);
    }

    private void label(String t) {
        text(t, 13, R.color.bn_text2, false, 12);
    }

    private TextView note(String t) {
        return text(t, 13, R.color.bn_text2, false, 8);
    }

    private Switch toggle(String t) {
        Switch s = new Switch(this);
        s.setText(t);
        s.setTextColor(getColor(R.color.bn_text));
        s.setTextSize(14);
        s.setPadding(0, px(6), 0, px(6));
        int[][] st = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(st, new int[]{getColor(R.color.bn_blue_light), 0xFF8EA0C4}));
        s.setTrackTintList(new ColorStateList(st, new int[]{0x801E7BFF, 0x40FFFFFF}));
        body.addView(s, lp(4));
        return s;
    }

    private EditText input(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextColor(getColor(R.color.bn_text));
        e.setHintTextColor(getColor(R.color.bn_text2));
        e.setTextSize(14);
        e.setBackgroundResource(R.drawable.bn_input);
        e.setPadding(px(14), px(12), px(14), px(12));
        body.addView(e, lp(8));
        return e;
    }

    private Button button(String t, boolean primaryStyle) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(getColor(primaryStyle ? R.color.bn_text : R.color.bn_blue_light));
        b.setBackgroundResource(primaryStyle ? R.drawable.bn_btn_primary : R.drawable.bn_pill);
        b.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams l = lp(14);
        l.height = px(48);
        body.addView(b, l);
        return b;
    }

    private RadioGroup radio(String[][] opts) {
        RadioGroup g = new RadioGroup(this);
        g.setOrientation(RadioGroup.HORIZONTAL);
        int[][] st = {{android.R.attr.state_checked}, {}};
        for (String[] o : opts) {
            RadioButton r = new RadioButton(this);
            r.setText(o[1]);
            r.setTag(o[0]);
            r.setId(android.view.View.generateViewId());
            r.setTextColor(getColor(R.color.bn_text));
            r.setButtonTintList(new ColorStateList(st, new int[]{getColor(R.color.bn_blue_light), 0xFF8EA0C4}));
            g.addView(r);
        }
        body.addView(g, lp(4));
        return g;
    }

    private static void check(RadioGroup g, String tag) {
        for (int i = 0; i < g.getChildCount(); i++) {
            RadioButton r = (RadioButton) g.getChildAt(i);
            if (tag.equals(r.getTag())) r.setChecked(true);
        }
    }

    private static String selected(RadioGroup g, String def) {
        int id = g.getCheckedRadioButtonId();
        if (id == -1) return def;
        Object t = g.findViewById(id).getTag();
        return t == null ? def : t.toString();
    }
}
