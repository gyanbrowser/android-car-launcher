package com.gyanbrowser.carlauncher;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Outline;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class HybridMapCardView extends FrameLayout {

    private final WebView webView;
    private final LinearLayout navBanner;
    private final ImageView ivNavIcon;
    private final TextView tvNavInstruction, tvNavDistanceRoad, tvNavEta;
    private final Button btnRecenter;

    private boolean pageLoaded = false;
    private boolean pendingDark = true;
    private boolean pendingOnline = true;
    private boolean pendingPermissionGranted = true;
    private boolean hasPendingLoc = false;
    private double pendingLat, pendingLon;
    private float pendingSpeed, pendingBearing;

    @SuppressLint("SetJavaScriptEnabled")
    public HybridMapCardView(Context context) {
        super(context);
        LayoutInflater.from(context).inflate(R.layout.view_hybrid_map, this, true);

        setClipToOutline(true);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 26f);
            }
        });

        webView = findViewById(R.id.mapWebView);
        navBanner = findViewById(R.id.navBanner);
        ivNavIcon = findViewById(R.id.ivNavIcon);
        tvNavInstruction = findViewById(R.id.tvNavInstruction);
        tvNavDistanceRoad = findViewById(R.id.tvNavDistanceRoad);
        tvNavEta = findViewById(R.id.tvNavEta);
        btnRecenter = findViewById(R.id.btnMapRecenter);
        Button btnOpenGmaps = findViewById(R.id.btnOpenGmaps);

        webView.setBackgroundColor(Color.parseColor("#141822"));
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(false);
        ws.setCacheMode(WebSettings.LOAD_DEFAULT);
        ws.setUserAgentString("GBCarLauncher/1.5 (Android; https://github.com/gyanbrowser/android-car-launcher)");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                pageLoaded = true;
                setTheme(pendingDark);
                setOnline(pendingOnline);
                setLocationPermissionGranted(pendingPermissionGranted);
                if (hasPendingLoc) {
                    updateLocation(pendingLat, pendingLon, pendingSpeed, pendingBearing);
                }
            }
        });
        String html = readAssetHtml(context, "map.html");
        webView.loadDataWithBaseURL("https://gyanbrowser.github.io/", html, "text/html", "UTF-8", null);

        btnRecenter.setOnClickListener(v -> {
            if (pageLoaded) webView.evaluateJavascript("recenter()", null);
        });

        btnOpenGmaps.setOnClickListener(v -> openGoogleMaps(context));
    }

    private String readAssetHtml(Context context, String fileName) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = context.getAssets().open(fileName);
             BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (Exception ignored) {
        }
        return sb.toString();
    }

    private void openGoogleMaps(Context context) {
        try {
            Intent launch = context.getPackageManager().getLaunchIntentForPackage("com.google.android.apps.maps");
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(launch);
                return;
            }
        } catch (Exception ignored) {
        }
        try {
            Intent geo = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="));
            geo.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(geo);
        } catch (Exception ignored) {
        }
    }

    public void updateLocation(double lat, double lon, float speedKmh, float bearing) {
        pendingLat = lat;
        pendingLon = lon;
        pendingSpeed = speedKmh;
        pendingBearing = bearing;
        hasPendingLoc = true;
        if (pageLoaded) {
            String js = String.format(Locale.US, "updateLocation(%.6f, %.6f, %.1f, %.1f)",
                    lat, lon, speedKmh, bearing);
            webView.evaluateJavascript(js, null);
        }
    }

    public void setTheme(boolean dark) {
        pendingDark = dark;
        webView.setBackgroundColor(Color.parseColor(dark ? "#141822" : "#E2E8F0"));
        btnRecenter.setBackgroundResource(dark ? R.drawable.bg_pill_dark : R.drawable.bg_pill_light);
        btnRecenter.setTextColor(Color.parseColor(dark ? "#FFFFFF" : "#0F172A"));
        if (pageLoaded) {
            webView.evaluateJavascript("setTheme(" + dark + ")", null);
        }
    }

    public void setOnline(boolean online) {
        pendingOnline = online;
        if (pageLoaded) {
            webView.evaluateJavascript("setOnline(" + online + ")", null);
        }
    }

    public void setLocationPermissionGranted(boolean granted) {
        pendingPermissionGranted = granted;
        if (pageLoaded) {
            webView.evaluateJavascript("setPermissionGranted(" + granted + ")", null);
        }
    }

    public void updateNavigation(MediaNotificationListener.NavInfo nav) {
        if (nav == null || !nav.active) {
            navBanner.setVisibility(View.GONE);
            return;
        }
        navBanner.setVisibility(View.VISIBLE);
        tvNavInstruction.setText(nav.instruction);
        tvNavDistanceRoad.setText(nav.distanceOrRoad);
        tvNavEta.setText(nav.eta);
        if (nav.icon != null) {
            ivNavIcon.setImageBitmap(nav.icon);
        } else {
            ivNavIcon.setImageResource(R.drawable.ic_maps);
        }
    }

    public void destroyMap() {
        webView.stopLoading();
        webView.destroy();
    }
}
