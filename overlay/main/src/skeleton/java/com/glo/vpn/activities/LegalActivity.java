package com.glo.vpn.activities;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

import de.blinkt.openvpn.R;

/** Privacy Policy and Terms of Use (bundled page, works offline). */
public class LegalActivity extends Activity {

    public static final String PRIVACY = "privacy";
    public static final String TERMS = "terms";

    public static void open(Context c, String section) {
        c.startActivity(new Intent(c, LegalActivity.class).putExtra("s", section));
    }

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.glo.vpn.Ui.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.bn_activity_list);
        com.glo.vpn.Ui.edgeToEdge(this);
        String s = getIntent().getStringExtra("s");
        if (s == null) s = PRIVACY;
        ((TextView) findViewById(R.id.bn_title)).setText(TERMS.equals(s) ? R.string.bn_terms : R.string.bn_privacy);
        findViewById(R.id.bn_back).setOnClickListener(v -> finish());
        findViewById(R.id.bn_search).setVisibility(View.GONE);
        findViewById(R.id.bn_list).setVisibility(View.GONE);

        WebView web = new WebView(this);
        web.setBackgroundColor(0xFF05070D);
        web.getSettings().setJavaScriptEnabled(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String u = req.getUrl().toString();
                if (u.startsWith("file:")) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
                } catch (Exception ignored) {
                }
                return true;
            }
        });
        LinearLayout root = (LinearLayout) findViewById(R.id.bn_list).getParent();
        root.addView(web, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        web.loadUrl("file:///android_asset/bn_legal.html#" + s);
    }
}
