package com.gyanbrowser.carlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class AllAppsActivity extends Activity {

    private static class AppEntry {
        String label;
        String packageName;
        Drawable icon;
        boolean hidden;
    }

    private PrefsManager prefs;
    private LinearLayout rootAllApps;
    private TextView tvTitleAllApps;
    private GridView gridApps;
    private Button btnBackApps, btnToggleHidden;
    private boolean manageMode = false;
    private boolean isDark = true;
    private final List<AppEntry> displayedApps = new ArrayList<>();
    private AppAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_apps);

        prefs = new PrefsManager(this);
        rootAllApps = findViewById(R.id.rootAllApps);
        tvTitleAllApps = findViewById(R.id.tvTitleAllApps);
        gridApps = findViewById(R.id.gridApps);
        btnBackApps = findViewById(R.id.btnBackApps);
        btnToggleHidden = findViewById(R.id.btnToggleHidden);
        btnBackApps.setOnClickListener(v -> finish());
        SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());

        btnToggleHidden.setOnClickListener(v -> {
            manageMode = !manageMode;
            btnToggleHidden.setText(manageMode ? "Done Managing" : "Manage Hidden");
            loadApps();
        });

        adapter = new AppAdapter();
        gridApps.setAdapter(adapter);

        gridApps.setOnItemClickListener((parent, view, position, id) -> {
            AppEntry entry = displayedApps.get(position);
            if (manageMode) {
                Set<String> hidden = prefs.getHiddenApps();
                if (hidden.contains(entry.packageName)) {
                    hidden.remove(entry.packageName);
                    Toast.makeText(this, "Shown: " + entry.label, Toast.LENGTH_SHORT).show();
                } else {
                    hidden.add(entry.packageName);
                    Toast.makeText(this, "Hidden: " + entry.label, Toast.LENGTH_SHORT).show();
                }
                prefs.setHiddenApps(hidden);
                loadApps();
            } else {
                Intent launch = getPackageManager().getLaunchIntentForPackage(entry.packageName);
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                    finish();
                }
            }
        });

        gridApps.setOnItemLongClickListener((parent, view, position, id) -> {
            AppEntry entry = displayedApps.get(position);
            Set<String> hidden = prefs.getHiddenApps();
            if (hidden.contains(entry.packageName)) {
                hidden.remove(entry.packageName);
            } else {
                hidden.add(entry.packageName);
                Toast.makeText(this, "Hidden: " + entry.label, Toast.LENGTH_SHORT).show();
            }
            prefs.setHiddenApps(hidden);
            loadApps();
            return true;
        });

        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());
        applyTheme();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());
        }
    }

    private void applyTheme() {
        isDark = prefs.isDarkActive();
        rootAllApps.setBackgroundColor(Color.parseColor(isDark ? "#0D1017" : "#E5EAF2"));
        int textPrimary = Color.parseColor(isDark ? "#FFFFFF" : "#0F172A");
        int btnBg = isDark ? R.drawable.bg_btn_dark : R.drawable.bg_btn_light;
        tvTitleAllApps.setTextColor(textPrimary);
        btnBackApps.setBackgroundResource(btnBg);
        btnBackApps.setTextColor(textPrimary);
        btnToggleHidden.setBackgroundResource(btnBg);
        btnToggleHidden.setTextColor(textPrimary);
        adapter.notifyDataSetChanged();
    }

    private void loadApps() {
        displayedApps.clear();
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> infos = pm.queryIntentActivities(mainIntent, 0);
        Set<String> hidden = prefs.getHiddenApps();
        String selfPkg = getPackageName();

        for (ResolveInfo ri : infos) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(selfPkg)) continue;
            boolean isHidden = hidden.contains(pkg);
            if (!manageMode && isHidden) continue;

            AppEntry entry = new AppEntry();
            entry.label = ri.loadLabel(pm).toString();
            entry.packageName = pkg;
            entry.icon = ri.loadIcon(pm);
            entry.hidden = isHidden;
            displayedApps.add(entry);
        }

        Collections.sort(displayedApps, (a, b) -> a.label.compareToIgnoreCase(b.label));
        adapter.notifyDataSetChanged();
    }

    private class AppAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return displayedApps.size();
        }

        @Override
        public Object getItem(int position) {
            return displayedApps.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                v = LayoutInflater.from(AllAppsActivity.this).inflate(R.layout.item_app, parent, false);
            }
            AppEntry entry = displayedApps.get(position);
            ImageView iv = v.findViewById(R.id.ivAppIcon);
            TextView tv = v.findViewById(R.id.tvAppName);

            iv.setImageDrawable(entry.icon);
            tv.setText(entry.hidden ? "[Hidden] " + entry.label : entry.label);
            v.setBackgroundResource(isDark ? R.drawable.bg_btn_dark : R.drawable.bg_btn_light);
            tv.setTextColor(Color.parseColor(isDark ? "#FFFFFF" : "#0F172A"));
            v.setAlpha(entry.hidden ? 0.45f : 1.0f);
            return v;
        }
    }
}
