package com.glo.vpn;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

import java.util.Locale;

/** Language (default English) and edge-to-edge insets helpers. */
public final class Ui {

    public static final String PREFS = "glovpn";
    private static final String KEY_LANG = "lang";

    private Ui() {
    }

    public static String lang(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return p.getString(KEY_LANG, "en");
    }

    public static void setLang(Context c, String code) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LANG, code).apply();
    }

    /** Wraps a base context so resources use the chosen app language. */
    public static Context wrap(Context base) {
        String code = lang(base);
        Locale l = new Locale(code);
        Locale.setDefault(l);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(l);
        cfg.setLayoutDirection(l);
        return base.createConfigurationContext(cfg);
    }

    /**
     * Android 15+ draws apps edge-to-edge: pad the content so nothing hides
     * under the status bar, camera cut-out, navigation bar or keyboard.
     */
    public static void edgeToEdge(Activity a) {
        if (Build.VERSION.SDK_INT < 35) return;   // older versions are not edge-to-edge
        View content = a.findViewById(android.R.id.content);
        content.setOnApplyWindowInsetsListener((v, ins) -> {
            Insets b = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            Insets ime = ins.getInsets(WindowInsets.Type.ime());
            v.setPadding(b.left, b.top, b.right, Math.max(b.bottom, ime.bottom));
            return WindowInsets.CONSUMED;
        });
        content.requestApplyInsets();
    }
}
