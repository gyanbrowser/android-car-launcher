package com.gyanbrowser.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

public class SettingsActivity extends Activity {

    private PrefsManager prefs;
    private LinearLayout rootSettings, cardSettingsLeft, cardSettingsRight, btnNotifAccess, btnDefaultHome;
    private TextView tvTitleSettings, tvNotifAccessLabel, tvNotifAccessBadge, tvDefaultHomeLabel, tvDefaultHomeBadge;
    private EditText etSpeedLimit, etTankCapacity, etAvgMileage, etFuelLeft, etWeatherLat, etWeatherLon;
    private Button btnBackSettings, btnPickMaps, btnPickMusic, btnPickBluetooth, btnPickRadio, btnPillSlot, btnVolumeMode;
    private Button btnSetPucService, btnAutoHideBar, btnCompactTopBar, btnKidsLockSound, btnLeftPanel, btnRightPanel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new PrefsManager(this);

        rootSettings = findViewById(R.id.rootSettings);
        cardSettingsLeft = findViewById(R.id.cardSettingsLeft);
        cardSettingsRight = findViewById(R.id.cardSettingsRight);
        tvTitleSettings = findViewById(R.id.tvTitleSettings);
        btnBackSettings = findViewById(R.id.btnBackSettings);

        etSpeedLimit = findViewById(R.id.etSpeedLimit);
        etTankCapacity = findViewById(R.id.etTankCapacity);
        etAvgMileage = findViewById(R.id.etAvgMileage);
        etFuelLeft = findViewById(R.id.etFuelLeft);
        etWeatherLat = findViewById(R.id.etWeatherLat);
        etWeatherLon = findViewById(R.id.etWeatherLon);

        btnPickMaps = findViewById(R.id.btnPickMaps);
        btnPickMusic = findViewById(R.id.btnPickMusic);
        btnPickBluetooth = findViewById(R.id.btnPickBluetooth);
        btnPickRadio = findViewById(R.id.btnPickRadio);
        btnPillSlot = findViewById(R.id.btnPillSlot);
        btnVolumeMode = findViewById(R.id.btnVolumeMode);
        btnLeftPanel = findViewById(R.id.btnLeftPanel);
        btnRightPanel = findViewById(R.id.btnRightPanel);
        btnSetPucService = findViewById(R.id.btnSetPucService);

        btnAutoHideBar = findViewById(R.id.btnAutoHideBar);
        btnCompactTopBar = findViewById(R.id.btnCompactTopBar);
        btnKidsLockSound = findViewById(R.id.btnKidsLockSound);

        btnNotifAccess = findViewById(R.id.btnNotifAccess);
        tvNotifAccessLabel = findViewById(R.id.tvNotifAccessLabel);
        tvNotifAccessBadge = findViewById(R.id.tvNotifAccessBadge);

        btnDefaultHome = findViewById(R.id.btnDefaultHome);
        tvDefaultHomeLabel = findViewById(R.id.tvDefaultHomeLabel);
        tvDefaultHomeBadge = findViewById(R.id.tvDefaultHomeBadge);

        btnBackSettings.setOnClickListener(v -> finish());
        findViewById(R.id.btnSaveSettings).setOnClickListener(v -> saveAndExit());

        btnSetPucService.setOnClickListener(v -> showPucServicePicker());
        btnNotifAccess.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        btnDefaultHome.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_HOME_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });

        btnPickMaps.setOnClickListener(v -> pickDockApp("maps", "Maps", btnPickMaps));
        btnPickMusic.setOnClickListener(v -> pickDockApp("music", "Music", btnPickMusic));
        btnPickBluetooth.setOnClickListener(v -> pickDockApp("bluetooth", "Bluetooth", btnPickBluetooth));
        btnPickRadio.setOnClickListener(v -> pickDockApp("radio", "Radio", btnPickRadio));
        btnPillSlot.setOnClickListener(v -> pickPillSlot());
        btnVolumeMode.setOnClickListener(v -> pickVolumeMode());
        btnLeftPanel.setOnClickListener(v -> pickLeftPanel());
        btnRightPanel.setOnClickListener(v -> pickRightPanel());

        btnAutoHideBar.setOnClickListener(v -> {
            boolean next = !prefs.isAutoHideSystemBar();
            prefs.setAutoHideSystemBar(next);
            updateToggleTexts();
            SystemUiHelper.applyImmersive(this, next);
        });

        btnCompactTopBar.setOnClickListener(v -> {
            prefs.setCompactTopBar(!prefs.isCompactTopBar());
            updateToggleTexts();
        });

        btnKidsLockSound.setOnClickListener(v -> {
            prefs.setKidsLockSoundEnabled(!prefs.isKidsLockSoundEnabled());
            updateToggleTexts();
        });

        loadValues();
        SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());
    }

    @Override
    protected void onResume() {
        super.onResume();
        SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());
        applyTheme();
        updatePermissionBadges();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());
        }
    }

    private void applyTheme() {
        boolean dark = prefs.isDarkActive();
        int bgColor = Color.parseColor(dark ? "#0D1017" : "#D8E0EA");
        int textPrimary = Color.parseColor(dark ? "#FFFFFF" : "#0F172A");
        int textSecondary = Color.parseColor(dark ? "#8E97AB" : "#1E293B");
        int cardBg = dark ? R.drawable.bg_card_dark : R.drawable.bg_card_light;
        int rowBg = dark ? R.drawable.bg_btn_dark : R.drawable.bg_input_light;
        int backBg = dark ? R.drawable.bg_btn_dark : R.drawable.bg_btn_light;

        rootSettings.setBackgroundColor(bgColor);
        tvTitleSettings.setTextColor(textPrimary);
        btnBackSettings.setBackgroundResource(backBg);
        btnBackSettings.setTextColor(textPrimary);

        cardSettingsLeft.setBackgroundResource(cardBg);
        cardSettingsRight.setBackgroundResource(cardBg);

        styleCardChildren(cardSettingsLeft, textPrimary, textSecondary, rowBg, dark);
        styleCardChildren(cardSettingsRight, textPrimary, textSecondary, rowBg, dark);

        btnSetPucService.setTextColor(Color.parseColor(dark ? "#4ADE80" : "#15803D"));
        btnNotifAccess.setBackgroundResource(rowBg);
        tvNotifAccessLabel.setTextColor(textPrimary);
        btnDefaultHome.setBackgroundResource(rowBg);
        tvDefaultHomeLabel.setTextColor(textPrimary);
    }

    private void styleCardChildren(ViewGroup group, int textPrimary, int textSecondary, int rowBg, boolean dark) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof EditText || child instanceof Button) {
                child.setBackgroundResource(rowBg);
                TextView tv = (TextView) child;
                tv.setTextColor(textPrimary);
                if (!dark && child instanceof Button) {
                    tv.setTypeface(null, android.graphics.Typeface.BOLD);
                }
            } else if (child instanceof TextView) {
                TextView tv = (TextView) child;
                if (tv.getTypeface() != null && tv.getTypeface().isBold()) {
                    tv.setTextColor(textSecondary);
                } else {
                    tv.setTextColor(textPrimary);
                }
            } else if (child instanceof LinearLayout && child != btnNotifAccess && child != btnDefaultHome) {
                styleCardChildren((ViewGroup) child, textPrimary, textSecondary, rowBg, dark);
            }
        }
    }

    private void updatePermissionBadges() {
        boolean notifOn = MediaNotificationListener.isNotificationAccessEnabled(this);
        setBadge(tvNotifAccessBadge, notifOn);

        boolean isHome = isDefaultHomeLauncher();
        setBadge(tvDefaultHomeBadge, isHome);
    }

    private void setBadge(TextView badge, boolean on) {
        badge.setText(on ? "ON" : "OFF");
        badge.setBackgroundResource(on ? R.drawable.bg_badge_ok : R.drawable.bg_badge_danger);
        badge.setTextColor(Color.parseColor(on ? "#4ADE80" : "#F87171"));
    }

    private boolean isDefaultHomeLauncher() {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = getPackageManager().resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
            return ri != null && ri.activityInfo != null && getPackageName().equals(ri.activityInfo.packageName);
        } catch (Exception e) {
            return false;
        }
    }

    private void loadValues() {
        etSpeedLimit.setText(String.valueOf(prefs.getSpeedLimit()));
        etTankCapacity.setText(String.valueOf(prefs.getTankCapacityLitres()));
        etAvgMileage.setText(String.valueOf(prefs.getFuelAverageKmPerL()));
        etFuelLeft.setText(String.valueOf(Math.round(prefs.getFuelRangeKm())));
        etWeatherLat.setText(String.valueOf(prefs.getManualLat()));
        etWeatherLon.setText(String.valueOf(prefs.getManualLon()));
        updatePillSlotText();
        updateVolumeModeText();
        updatePanelLayoutTexts();
        updateToggleTexts();

        updateDockButtonText(btnPickMaps, "Maps", prefs.getDockPackage("maps", ""));
        updateDockButtonText(btnPickMusic, "Music", prefs.getDockPackage("music", ""));
        updateDockButtonText(btnPickBluetooth, "Bluetooth", prefs.getDockPackage("bluetooth", ""));
        updateDockButtonText(btnPickRadio, "Radio", prefs.getDockPackage("radio", ""));
    }

    private void updateToggleTexts() {
        btnAutoHideBar.setText("Auto-Hide System Bar: " + (prefs.isAutoHideSystemBar() ? "ON" : "OFF"));
        btnCompactTopBar.setText("Compact Top Bar (Hide Time/Wi-Fi/BT): " + (prefs.isCompactTopBar() ? "ON" : "OFF"));
        btnKidsLockSound.setText("Kids Lock Sound/Voice: " + (prefs.isKidsLockSoundEnabled() ? "ON" : "OFF"));
    }

    private void updatePillSlotText() {
        int mode = prefs.getPillSlotMode();
        String label = mode == PrefsManager.PILL_SLOT_TRIP ? "Trip km"
                : (mode == PrefsManager.PILL_SLOT_RAM ? "Free RAM MB" : "Brightness %");
        btnPillSlot.setText("Top Pill 3rd Slot: " + label);
    }

    private void pickPillSlot() {
        String[] opts = {"Brightness %", "Trip km", "Free RAM MB"};
        new AlertDialog.Builder(this)
                .setTitle("Top Pill 3rd Slot (Fallback)")
                .setItems(opts, (d, which) -> {
                    prefs.setPillSlotMode(which);
                    updatePillSlotText();
                })
                .show();
    }

    private void updatePanelLayoutTexts() {
        boolean leftMap = prefs.getLeftPanelMode() == PrefsManager.PANEL_HYBRID_MAP;
        boolean rightMap = prefs.getRightPanelMode() == PrefsManager.PANEL_HYBRID_MAP;
        btnLeftPanel.setText("Left Panel: " + (leftMap ? "Smart Hybrid Map" : "Speedometer (Default)"));
        btnRightPanel.setText("Right Panel: " + (rightMap ? "Smart Hybrid Map" : "Now Playing (Default)"));
    }

    private void pickLeftPanel() {
        String[] opts = {"Speedometer (Default)", "Smart Hybrid Map"};
        new AlertDialog.Builder(this)
                .setTitle("Left Panel")
                .setItems(opts, (d, which) -> {
                    prefs.setLeftPanelMode(which);
                    updatePanelLayoutTexts();
                })
                .show();
    }

    private void pickRightPanel() {
        String[] opts = {"Now Playing (Default)", "Smart Hybrid Map"};
        new AlertDialog.Builder(this)
                .setTitle("Right Panel")
                .setItems(opts, (d, which) -> {
                    prefs.setRightPanelMode(which);
                    updatePanelLayoutTexts();
                })
                .show();
    }

    private void updateVolumeModeText() {
        int mode = prefs.getVolumeControlMode();
        String label = mode == PrefsManager.VOL_MODE_STANDARD ? "Standard Android Audio"
                : (mode == PrefsManager.VOL_MODE_HARDWARE ? "Hardware Volume Keys" : "Auto (Standard + Key)");
        btnVolumeMode.setText("Volume Control Mode: " + label);
    }

    private void pickVolumeMode() {
        String[] opts = {
                "Auto (Standard + Hardware Key)",
                "Standard Android Audio",
                "Hardware Volume Keys"
        };
        new AlertDialog.Builder(this)
                .setTitle("Volume Control Mode")
                .setItems(opts, (d, which) -> {
                    prefs.setVolumeControlMode(which);
                    updateVolumeModeText();
                })
                .show();
    }

    private void updateDockButtonText(Button btn, String label, String pkg) {
        if (pkg == null || pkg.isEmpty()) {
            btn.setText(label + " Shortcut: Auto");
        } else {
            btn.setText(label + ": " + pkg);
        }
    }

    private void saveAndExit() {
        try {
            int limit = Integer.parseInt(etSpeedLimit.getText().toString().trim());
            float tank = Float.parseFloat(etTankCapacity.getText().toString().trim());
            float avg = Float.parseFloat(etAvgMileage.getText().toString().trim());
            float left = Float.parseFloat(etFuelLeft.getText().toString().trim());
            double lat = Double.parseDouble(etWeatherLat.getText().toString().trim());
            double lon = Double.parseDouble(etWeatherLon.getText().toString().trim());

            prefs.setSpeedLimit(limit);
            prefs.setTankCapacityLitres(tank);
            prefs.setFuelAverageKmPerL(avg);
            prefs.setFuelRangeKm(left);
            prefs.setManualLatLon(lat, lon);

            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
            finish();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid numbers", Toast.LENGTH_SHORT).show();
        }
    }

    private void pickDockApp(String dockKey, String title, Button targetBtn) {
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = pm.queryIntentActivities(mainIntent, 0);

        List<String> labels = new ArrayList<>();
        List<String> pkgs = new ArrayList<>();
        labels.add("Auto (System Default)");
        pkgs.add("");

        List<ResolveInfo> sorted = new ArrayList<>(infos);
        Collections.sort(sorted, (a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));

        for (ResolveInfo ri : sorted) {
            labels.add(ri.loadLabel(pm).toString());
            pkgs.add(ri.activityInfo.packageName);
        }

        new AlertDialog.Builder(this)
                .setTitle("Select " + title + " App")
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    String chosenPkg = pkgs.get(which);
                    prefs.setDockPackage(dockKey, chosenPkg);
                    updateDockButtonText(targetBtn, title, chosenPkg);
                })
                .show();
    }

    private void showPucServicePicker() {
        String[] opts = {"Set PUC Expiry Date", "Set Service Due Date"};
        new AlertDialog.Builder(this)
                .setTitle("PUC & Service Reminders")
                .setItems(opts, (d, which) -> {
                    boolean isPuc = (which == 0);
                    Calendar cal = Calendar.getInstance();
                    long existing = isPuc ? prefs.getPucExpiryMs() : prefs.getServiceExpiryMs();
                    if (existing > 0) cal.setTimeInMillis(existing);
                    new DatePickerDialog(this, (view, y, m, day) -> {
                        Calendar chosen = Calendar.getInstance();
                        chosen.set(y, m, day, 23, 59, 59);
                        if (isPuc) prefs.setPucExpiryMs(chosen.getTimeInMillis());
                        else prefs.setServiceExpiryMs(chosen.getTimeInMillis());
                        Toast.makeText(this, "Reminder updated", Toast.LENGTH_SHORT).show();
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
                })
                .show();
    }
}
