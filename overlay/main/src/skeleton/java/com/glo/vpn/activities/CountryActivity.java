package com.glo.vpn.activities;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import com.glo.vpn.VpnGate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.blinkt.openvpn.R;

public class CountryActivity extends Activity {

    private final List<VpnGate.Country> all = new ArrayList<>();
    private final List<VpnGate.Country> shown = new ArrayList<>();
    private Adapter adapter;
    private String selected;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.glo.vpn.Ui.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.bn_activity_list);
        com.glo.vpn.Ui.edgeToEdge(this);
        selected = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).getString("country", MainActivity.AUTO);

        ((TextView) findViewById(R.id.bn_title)).setText(R.string.bn_choose_country);
        findViewById(R.id.bn_back).setOnClickListener(v -> finish());
        EditText search = findViewById(R.id.bn_search);
        search.setHint(R.string.bn_search_country);
        TextView empty = findViewById(R.id.bn_empty);
        ListView list = findViewById(R.id.bn_list);
        adapter = new Adapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> {
            Intent r = new Intent();
            if (pos == 0) {
                r.putExtra("code", MainActivity.AUTO);
                r.putExtra("name", getString(R.string.bn_fastest_auto));
            } else {
                VpnGate.Country c = shown.get(pos - 1);
                r.putExtra("code", c.code);
                r.putExtra("name", c.name);
            }
            setResult(RESULT_OK, r);
            finish();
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

        if (MainActivity.countries().isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            Handler h = new Handler(Looper.getMainLooper());
            new Thread(() -> {
                MainActivity.reloadFromCache(getApplicationContext());
                h.post(() -> {
                    empty.setVisibility(MainActivity.countries().isEmpty() ? View.VISIBLE : View.GONE);
                    empty.setText(R.string.bn_empty_servers);
                    all.addAll(MainActivity.countries());
                    filter(search.getText().toString());
                });
            }).start();
        } else {
            all.addAll(MainActivity.countries());
            filter("");
        }
    }

    private void filter(String q) {
        q = q.trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (VpnGate.Country c : all) {
            if (q.isEmpty() || c.name.toLowerCase(Locale.ROOT).contains(q) || c.code.toLowerCase(Locale.ROOT).equals(q))
                shown.add(c);
        }
        adapter.notifyDataSetChanged();
    }

    private class Adapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shown.size() + 1;
        }

        @Override
        public Object getItem(int i) {
            return i == 0 ? null : shown.get(i - 1);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int pos, View v, ViewGroup parent) {
            if (v == null)
                v = LayoutInflater.from(CountryActivity.this).inflate(R.layout.bn_row_country, parent, false);
            TextView flag = v.findViewById(R.id.bn_flag);
            TextView name = v.findViewById(R.id.bn_name);
            TextView sub = v.findViewById(R.id.bn_sub);
            TextView badge = v.findViewById(R.id.bn_badge);
            boolean isSel;
            if (pos == 0) {
                flag.setText("⚡");
                name.setText(R.string.bn_fastest_auto);
                sub.setText(R.string.bn_auto_sub);
                badge.setText(R.string.bn_best);
                badge.setTextColor(getColor(R.color.bn_cyan));
                isSel = MainActivity.AUTO.equals(selected);
            } else {
                VpnGate.Country c = shown.get(pos - 1);
                VpnGate.Server b = c.best();
                flag.setText(VpnGate.flag(c.code));
                name.setText(c.name);
                sub.setText(getString(R.string.bn_n_servers_free, c.servers.size()));
                double mbps = b != null ? b.mbps() : 0;
                badge.setText(b != null ? VpnGate.speedText(mbps) : "–");
                badge.setTextColor(getColor(mbps >= 50 ? R.color.bn_green
                        : mbps >= 15 ? R.color.bn_orange : R.color.bn_red));
                isSel = c.code.equals(selected);
            }
            v.setAlpha(1f);
            name.setTextColor(getColor(isSel ? R.color.bn_blue_light : R.color.bn_text));
            return v;
        }
    }
}
