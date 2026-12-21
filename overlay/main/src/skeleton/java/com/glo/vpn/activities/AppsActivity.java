package com.glo.vpn.activities;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import de.blinkt.openvpn.R;

/** "Mod laju": choose which apps use the VPN; all others keep the normal fast connection. */
public class AppsActivity extends Activity {

    private static final class App {
        String pkg, label;
        Drawable icon;
    }

    private final List<App> all = new ArrayList<>();
    private final List<App> shown = new ArrayList<>();
    private Set<String> chosen;
    private SharedPreferences prefs;
    private Adapter adapter;
    private TextView modeAll, modeSel;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.glo.vpn.Ui.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.bn_activity_list);
        com.glo.vpn.Ui.edgeToEdge(this);
        prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);
        chosen = new HashSet<>(prefs.getStringSet("split_apps", new HashSet<>()));

        ((TextView) findViewById(R.id.bn_title)).setText(R.string.bn_fast_mode);
        findViewById(R.id.bn_back).setOnClickListener(v -> finish());

        LinearLayout header = findViewById(R.id.bn_header);
        TextView note = new TextView(this);
        note.setText(R.string.bn_fast_mode_note);
        note.setTextColor(getColor(R.color.bn_text2));
        note.setTextSize(13);
        note.setPadding(0, dp(8), 0, dp(10));
        header.addView(note);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        modeAll = pill(getString(R.string.bn_all_apps));
        modeSel = pill(getString(R.string.bn_selected_apps_only));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        lp.rightMargin = dp(6);
        row.addView(modeAll, lp);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, dp(42), 1f);
        lp2.leftMargin = dp(6);
        row.addView(modeSel, lp2);
        header.addView(row);
        modeAll.setOnClickListener(v -> setMode(0));
        modeSel.setOnClickListener(v -> setMode(1));
        renderMode();

        EditText search = findViewById(R.id.bn_search);
        search.setHint(R.string.bn_search_app);
        ListView list = findViewById(R.id.bn_list);
        adapter = new Adapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> {
            App a = shown.get(pos);
            if (!chosen.remove(a.pkg)) chosen.add(a.pkg);
            if (!chosen.isEmpty()) prefs.edit().putInt("split_mode", 1).apply();
            save();
            renderMode();
            adapter.notifyDataSetChanged();
        });
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
                filter(s.toString());
            }

            public void afterTextChanged(Editable s) {
            }
        });

        TextView empty = findViewById(R.id.bn_empty);
        empty.setVisibility(View.VISIBLE);
        Handler h = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            List<App> apps = loadApps();
            h.post(() -> {
                empty.setVisibility(View.GONE);
                all.addAll(apps);
                filter("");
            });
        }).start();
    }

    private List<App> loadApps() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(i, 0);
        Set<String> seen = new HashSet<>();
        List<App> out = new ArrayList<>();
        for (ResolveInfo ri : ris) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                App a = new App();
                a.pkg = pkg;
                a.label = String.valueOf(ai.loadLabel(pm));
                a.icon = ai.loadIcon(pm);
                out.add(a);
            } catch (Exception ignored) {
            }
        }
        Collections.sort(out, (x, y) -> {
            boolean cx = chosen.contains(x.pkg), cy = chosen.contains(y.pkg);
            if (cx != cy) return cx ? -1 : 1;
            return x.label.compareToIgnoreCase(y.label);
        });
        return out;
    }

    private void filter(String q) {
        q = q.trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (App a : all)
            if (q.isEmpty() || a.label.toLowerCase(Locale.ROOT).contains(q) || a.pkg.contains(q)) shown.add(a);
        adapter.notifyDataSetChanged();
    }

    private void setMode(int m) {
        prefs.edit().putInt("split_mode", m).apply();
        renderMode();
    }

    private void renderMode() {
        int m = prefs.getInt("split_mode", 0);
        if (m == 1 && chosen.isEmpty()) m = 0;
        style(modeAll, m == 0);
        style(modeSel, m == 1);
        modeSel.setText(chosen.isEmpty() ? getString(R.string.bn_selected_apps_only) : getString(R.string.bn_selected_n, chosen.size()));
    }

    private void save() {
        prefs.edit().putStringSet("split_apps", new HashSet<>(chosen)).apply();
        setResult(RESULT_OK);
    }

    private TextView pill(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setGravity(Gravity.CENTER);
        v.setTextSize(13);
        return v;
    }

    private void style(TextView v, boolean on) {
        v.setBackgroundResource(on ? R.drawable.bn_pill : R.drawable.bn_input);
        v.setTextColor(getColor(on ? R.color.bn_blue_light : R.color.bn_text2));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private class Adapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shown.size();
        }

        @Override
        public Object getItem(int i) {
            return shown.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int pos, View v, ViewGroup parent) {
            if (v == null)
                v = LayoutInflater.from(AppsActivity.this).inflate(R.layout.bn_row_app, parent, false);
            App a = shown.get(pos);
            ((ImageView) v.findViewById(R.id.bn_icon)).setImageDrawable(a.icon);
            ((TextView) v.findViewById(R.id.bn_name)).setText(a.label);
            ((CheckBox) v.findViewById(R.id.bn_check)).setChecked(chosen.contains(a.pkg));
            return v;
        }
    }
}
