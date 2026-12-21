package com.birunet.vpn;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Cloud settings shared by every user (ads, update prompt, notice).
 * The hidden admin panel writes them to Firebase Realtime Database
 * (same project as TV Malaysia FreeView / Live Player / Ovix, node "birunet").
 */
public final class Remote {

    public static final String DB_URL = "https://tv-malaysia-freeview-default-rtdb.asia-southeast1.firebasedatabase.app";
    public static final String API_KEY = "AIzaSyC-mBni9oTxDjNxnQGXwrXekqwmKYDx21k";
    public static final String NODE = "birunet";

    private static final String PREFS = "remote";
    private static final String KEY_CFG = "cfg";

    private static volatile JSONObject cached;
    private static volatile long lastFetch;
    private static final List<Runnable> listeners = new ArrayList<>();

    public interface Done {
        void done(boolean ok);
    }

    public static class AdminError extends Exception {
        public AdminError(String m) {
            super(m);
        }
    }

    private Remote() {
    }

    public static JSONObject config(Context ctx) {
        JSONObject c = cached;
        if (c != null) return c;
        String s = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CFG, null);
        try {
            c = s != null ? new JSONObject(s) : defaults();
        } catch (Exception e) {
            c = defaults();
        }
        cached = c;
        return c;
    }

    public static void addListener(Runnable r) {
        synchronized (listeners) {
            listeners.add(r);
        }
    }

    public static void removeListener(Runnable r) {
        synchronized (listeners) {
            listeners.remove(r);
        }
    }

    /** Fetches the latest settings in the background; [done] runs on the main thread. */
    public static void refresh(Context ctx, long minIntervalMs, Done done) {
        Context app = ctx.getApplicationContext();
        Handler ui = new Handler(Looper.getMainLooper());
        if (System.currentTimeMillis() - lastFetch < minIntervalMs) {
            if (done != null) ui.post(() -> done.done(false));
            return;
        }
        lastFetch = System.currentTimeMillis();
        new Thread(() -> {
            boolean ok = false;
            boolean changed = false;
            try {
                String body = http("GET", DB_URL + "/" + NODE + ".json", null, null);
                if (body != null && body.trim().startsWith("{")) {
                    JSONObject o = new JSONObject(body);
                    changed = !config(app).toString().equals(o.toString());
                    store(app, o);
                    ok = true;
                }
            } catch (Exception ignored) {
            }
            final boolean fOk = ok, fChanged = changed;
            ui.post(() -> {
                if (fChanged) notifyListeners();
                if (done != null) done.done(fOk);
            });
        }).start();
    }

    public static void store(Context ctx, JSONObject o) {
        cached = o;
        ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_CFG, o.toString()).apply();
    }

    private static void notifyListeners() {
        List<Runnable> copy;
        synchronized (listeners) {
            copy = new ArrayList<>(listeners);
        }
        for (Runnable r : copy) r.run();
    }

    public static JSONObject defaults() {
        try {
            return new JSONObject("{"
                    + "\"ads\":{\"enabled\":false,\"testMode\":true,\"rotation\":\"rotate\",\"primary\":\"admob\","
                    + "\"banner\":{\"admob\":true,\"meta\":false},"
                    + "\"interstitial\":{\"admob\":true,\"meta\":false,\"every\":2,\"cooldownSec\":90,\"onLaunch\":false},"
                    + "\"admob\":{\"banner\":\"\",\"interstitial\":\"\"},"
                    + "\"meta\":{\"banner\":\"\",\"interstitial\":\"\"}},"
                    + "\"update\":{\"latestCode\":0,\"force\":false,\"url\":\"\",\"message\":\"\"},"
                    + "\"notice\":{\"enabled\":false,\"id\":0,\"title\":\"\",\"message\":\"\"}}");
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    // ------------------------------------------------------------ admin (Firebase Auth REST)

    private static SharedPreferences auth(Context c) {
        return c.getSharedPreferences("admin", Context.MODE_PRIVATE);
    }

    public static String adminEmail(Context c) {
        return auth(c).getString("email", null);
    }

    public static boolean isSignedIn(Context c) {
        return auth(c).getString("refresh", null) != null;
    }

    public static void signOut(Context c) {
        auth(c).edit().clear().apply();
    }

    /** Blocking — call from a background thread. */
    public static void signIn(Context c, String email, String password) throws Exception {
        JSONObject body = new JSONObject().put("email", email).put("password", password).put("returnSecureToken", true);
        int[] code = new int[1];
        String res = http("POST", "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=" + API_KEY,
                body.toString(), "application/json", code);
        JSONObject d = new JSONObject(res == null || res.isEmpty() ? "{}" : res);
        if (code[0] != 200) {
            JSONObject err = d.optJSONObject("error");
            String m = err != null ? err.optString("message") : ("HTTP " + code[0]);
            if (m.contains("INVALID") || m.contains("EMAIL_NOT_FOUND")) throw new AdminError("Emel atau kata laluan salah.");
            if (m.contains("TOO_MANY")) throw new AdminError("Terlalu banyak cubaan. Cuba lagi nanti.");
            if (m.contains("DISABLED")) throw new AdminError("Akaun ini dinyahaktifkan.");
            throw new AdminError("Log masuk gagal: " + m);
        }
        long exp = System.currentTimeMillis() + (Long.parseLong(d.optString("expiresIn", "3600")) - 60) * 1000;
        auth(c).edit().putString("email", d.optString("email")).putString("id", d.optString("idToken"))
                .putString("refresh", d.optString("refreshToken")).putLong("exp", exp).apply();
    }

    private static String token(Context c) throws Exception {
        SharedPreferences p = auth(c);
        String id = p.getString("id", null);
        if (id != null && p.getLong("exp", 0) > System.currentTimeMillis()) return id;
        String refresh = p.getString("refresh", null);
        if (refresh == null) throw new AdminError("Sila log masuk semula.");
        int[] code = new int[1];
        String res = http("POST", "https://securetoken.googleapis.com/v1/token?key=" + API_KEY,
                "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(refresh, "UTF-8"),
                "application/x-www-form-urlencoded", code);
        if (code[0] != 200) {
            signOut(c);
            throw new AdminError("Sesi tamat. Sila log masuk semula.");
        }
        JSONObject d = new JSONObject(res);
        String nid = d.optString("id_token");
        long exp = System.currentTimeMillis() + (Long.parseLong(d.optString("expires_in", "3600")) - 60) * 1000;
        p.edit().putString("id", nid).putString("refresh", d.optString("refresh_token", refresh)).putLong("exp", exp).apply();
        return nid;
    }

    /** Blocking. Saves the settings for ALL users. */
    public static void save(Context c, JSONObject cfg) throws Exception {
        cfg.put("ver", System.currentTimeMillis());
        int[] code = new int[1];
        String res = http("PUT", DB_URL + "/" + NODE + ".json?auth=" + token(c), cfg.toString(), "application/json", code);
        if (code[0] != 200) {
            if (code[0] == 401 || (res != null && res.contains("Permission denied")))
                throw new AdminError("Tiada kebenaran. Tambah peraturan \"" + NODE
                        + "\" di Firebase › Realtime Database › Rules (lihat README).");
            throw new AdminError("Gagal simpan (HTTP " + code[0] + ") " + (res == null ? "" : res));
        }
        store(c, cfg);
        new Handler(Looper.getMainLooper()).post(Remote::notifyListeners);
    }

    // ------------------------------------------------------------ http

    private static String http(String method, String url, String body, String type) throws Exception {
        return http(method, url, body, type, new int[1]);
    }

    private static String http(String method, String url, String body, String type, int[] code) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestMethod(method);
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", type + "; charset=utf-8");
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        try {
            code[0] = c.getResponseCode();
            InputStream in = code[0] < 400 ? c.getInputStream() : c.getErrorStream();
            if (in == null) return "";
            try (InputStream i = in) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                int n;
                while ((n = i.read(b)) > 0) bo.write(b, 0, n);
                return new String(bo.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            c.disconnect();
        }
    }
}
