package com.gyanbrowser.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Outline;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity implements LocationListener,
        MediaNotificationListener.MediaUpdateListener,
        MediaNotificationListener.NavUpdateListener {

    private static final int REQ_LOCATION = 101;

    private PrefsManager prefs;
    private LocationManager locationManager;
    private AudioManager audioManager;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    // Views
    private LinearLayout rootLayout, llTimeDate, centerPill, leftCard, rightCard, btnThemeToggle;
    private LinearLayout btnParkingTimer, btnPucService, btnMute;
    private LinearLayout dockMaps, dockMusic, dockBluetooth, dockRadio, dockSettings, dockAllApps;
    private FrameLayout leftSlotContainer, rightSlotContainer, albumArtContainer, kidsLockOverlay;
    private HybridMapCardView hybridMapView;
    private int activeMapSlot = 0; // 0=none, 1=left, 2=right
    private TextView tvTime, tvDate, tvWeather, tvCompass, tvVoltage, tvThemeLabel, tvKidsLockPill;
    private TextView tvSpeedHeader, tvFuelLeft, btnAddFuel, tvAvgMileage, tvAvgLabel, tvParkingTimer, tvPucStatus;
    private TextView tvNowPlayingHeader, tvSongTitle, tvArtist, tvMediaTime, tvMute;
    private TextView tvDockMaps, tvDockMusic, tvDockBluetooth, tvDockRadio, tvDockSettings, tvDockAllApps;
    private ImageView ivWeather, ivVoltage, ivWifi, ivBluetooth, ivThemeMoon, ivPucIcon, ivAlbumArt, btnKidsLock;
    private ImageView ivDockMusic, ivDockBluetooth, ivDockRadio, ivDockSettings, ivDockAllApps;
    private ImageButton btnPrev, btnPlayPause, btnNext, btnVolDown, btnVolUp;
    private ProgressBar progressFuel, progressMedia;
    private SpeedometerView speedometerView;
    private KidsLockMascotView kidsLockMascot;
    private HoldUnlockButtonView btnHoldUnlock;

    // State
    private Location lastLocation = null;
    private float currentSpeedKmh = 0f;
    private boolean isKidsLocked = false;
    private boolean isMuted = false;
    private int lastBatteryMv = -1;
    private MediaNotificationListener.MediaInfo currentMedia = new MediaNotificationListener.MediaInfo();

    private final SimpleDateFormat timeFmt = new SimpleDateFormat("h:mm a", Locale.US);
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("EEE, MMM d", Locale.US);

    private final Runnable tickerRunnable = new Runnable() {
        @Override
        public void run() {
            updateClockAndTimers();
            updateVoltageOrFallback();
            if (currentMedia != null && currentMedia.isPlaying && currentMedia.durationMs > 0) {
                currentMedia.positionMs += 1000L;
                updateMediaProgressUI();
            }
            uiHandler.postDelayed(this, 1000L);
        }
    };

    private final Runnable weatherFallbackRunnable = new Runnable() {
        @Override
        public void run() {
            if (lastLocation == null) {
                fetchWeatherWithFallback(false, false);
            }
        }
    };

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            lastBatteryMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
            updateVoltageOrFallback();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new PrefsManager(this);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        bindViews();
        setupListeners();
        applyTheme();
        refreshAllUI();
        requestLocationUpdates();
        SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());
        }
    }

    private void bindViews() {
        rootLayout = findViewById(R.id.rootLayout);
        llTimeDate = findViewById(R.id.llTimeDate);
        centerPill = findViewById(R.id.centerPill);
        leftSlotContainer = findViewById(R.id.leftSlotContainer);
        rightSlotContainer = findViewById(R.id.rightSlotContainer);
        leftCard = findViewById(R.id.leftCard);
        rightCard = findViewById(R.id.rightCard);
        btnThemeToggle = findViewById(R.id.btnThemeToggle);
        btnKidsLock = findViewById(R.id.btnKidsLock);

        kidsLockOverlay = findViewById(R.id.kidsLockOverlay);
        tvKidsLockPill = findViewById(R.id.tvKidsLockPill);
        kidsLockMascot = findViewById(R.id.kidsLockMascot);
        btnHoldUnlock = findViewById(R.id.btnHoldUnlock);

        tvTime = findViewById(R.id.tvTime);
        tvDate = findViewById(R.id.tvDate);
        tvWeather = findViewById(R.id.tvWeather);
        tvCompass = findViewById(R.id.tvCompass);
        tvVoltage = findViewById(R.id.tvVoltage);
        tvThemeLabel = findViewById(R.id.tvThemeLabel);

        ivWeather = findViewById(R.id.ivWeather);
        ivVoltage = findViewById(R.id.ivVoltage);
        ivWifi = findViewById(R.id.ivWifi);
        ivBluetooth = findViewById(R.id.ivBluetooth);
        ivThemeMoon = findViewById(R.id.ivThemeMoon);

        tvSpeedHeader = findViewById(R.id.tvSpeedHeader);
        speedometerView = findViewById(R.id.speedometerView);
        tvFuelLeft = findViewById(R.id.tvFuelLeft);
        btnAddFuel = findViewById(R.id.btnAddFuel);
        progressFuel = findViewById(R.id.progressFuel);
        tvAvgMileage = findViewById(R.id.tvAvgMileage);
        tvAvgLabel = findViewById(R.id.tvAvgLabel);

        btnParkingTimer = findViewById(R.id.btnParkingTimer);
        tvParkingTimer = findViewById(R.id.tvParkingTimer);
        btnPucService = findViewById(R.id.btnPucService);
        ivPucIcon = findViewById(R.id.ivPucIcon);
        tvPucStatus = findViewById(R.id.tvPucStatus);

        tvNowPlayingHeader = findViewById(R.id.tvNowPlayingHeader);
        albumArtContainer = findViewById(R.id.albumArtContainer);
        ivAlbumArt = findViewById(R.id.ivAlbumArt);
        tvSongTitle = findViewById(R.id.tvSongTitle);
        tvArtist = findViewById(R.id.tvArtist);
        progressMedia = findViewById(R.id.progressMedia);
        tvMediaTime = findViewById(R.id.tvMediaTime);

        btnPrev = findViewById(R.id.btnPrev);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnNext = findViewById(R.id.btnNext);

        btnVolDown = findViewById(R.id.btnVolDown);
        btnMute = findViewById(R.id.btnMute);
        tvMute = findViewById(R.id.tvMute);
        btnVolUp = findViewById(R.id.btnVolUp);

        dockMaps = findViewById(R.id.dockMaps);
        dockMusic = findViewById(R.id.dockMusic);
        dockBluetooth = findViewById(R.id.dockBluetooth);
        dockRadio = findViewById(R.id.dockRadio);
        dockSettings = findViewById(R.id.dockSettings);
        dockAllApps = findViewById(R.id.dockAllApps);

        tvDockMaps = findViewById(R.id.tvDockMaps);
        tvDockMusic = findViewById(R.id.tvDockMusic);
        tvDockBluetooth = findViewById(R.id.tvDockBluetooth);
        tvDockRadio = findViewById(R.id.tvDockRadio);
        tvDockSettings = findViewById(R.id.tvDockSettings);
        tvDockAllApps = findViewById(R.id.tvDockAllApps);

        ivDockMusic = findViewById(R.id.ivDockMusic);
        ivDockBluetooth = findViewById(R.id.ivDockBluetooth);
        ivDockRadio = findViewById(R.id.ivDockRadio);
        ivDockSettings = findViewById(R.id.ivDockSettings);
        ivDockAllApps = findViewById(R.id.ivDockAllApps);

        // Rounded corners on album art container
        albumArtContainer.setClipToOutline(true);
        albumArtContainer.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 22f);
            }
        });
    }

    private void setupListeners() {
        btnThemeToggle.setOnClickListener(v -> {
            int next = (prefs.getThemeMode() + 1) % 3;
            prefs.setThemeMode(next);
            applyTheme();
            String label = next == PrefsManager.THEME_AUTO ? "Auto (Sunset)"
                    : (next == PrefsManager.THEME_DARK ? "Dark Mode" : "Light Mode");
            Toast.makeText(this, label, Toast.LENGTH_SHORT).show();
        });

        ivWifi.setOnClickListener(v -> startActivitySafe(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        ivBluetooth.setOnClickListener(v -> startActivitySafe(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));

        View.OnClickListener weatherRefreshClick = v -> {
            Toast.makeText(this, "Refreshing weather...", Toast.LENGTH_SHORT).show();
            fetchWeatherWithFallback(true, true);
        };
        tvWeather.setOnClickListener(weatherRefreshClick);
        ivWeather.setOnClickListener(weatherRefreshClick);

        speedometerView.setOnClickListener(v -> showTripResetDialog());
        btnAddFuel.setOnClickListener(v -> showAddFuelDialog());
        btnParkingTimer.setOnClickListener(v -> {
            prefs.toggleParkingTimer();
            updateClockAndTimers();
        });
        btnPucService.setOnClickListener(v -> showPucServiceDialog());

        btnKidsLock.setOnClickListener(v -> enterKidsLock());
        btnHoldUnlock.setOnUnlockedListener(this::exitKidsLock);

        ivAlbumArt.setOnClickListener(v -> openActiveOrDefaultMusicApp());
        albumArtContainer.setOnClickListener(v -> openActiveOrDefaultMusicApp());
        btnPrev.setOnClickListener(v -> MediaNotificationListener.skipPrevious());
        btnPlayPause.setOnClickListener(v -> {
            if (!MediaNotificationListener.isNotificationAccessEnabled(this)) {
                promptNotificationAccess();
            } else {
                MediaNotificationListener.playPause();
            }
        });
        btnNext.setOnClickListener(v -> MediaNotificationListener.skipNext());

        btnVolDown.setOnClickListener(v -> adjustVolume(false));
        btnVolUp.setOnClickListener(v -> adjustVolume(true));
        btnMute.setOnClickListener(v -> toggleMute());

        dockMaps.setOnClickListener(v -> launchConfiguredOrFallback("maps",
                new String[]{"com.google.android.apps.maps", "com.waze"},
                new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="))));

        dockMusic.setOnClickListener(v -> openActiveOrDefaultMusicApp());

        dockBluetooth.setOnClickListener(v -> launchConfiguredOrFallback("bluetooth",
                new String[]{"com.android.bluetooth", "com.tw.bt", "com.syu.bt"},
                new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));

        dockRadio.setOnClickListener(v -> launchConfiguredOrFallback("radio",
                new String[]{"com.tw.radio", "com.android.fmradio", "com.syu.radio", "com.microntek.radio"},
                null));

        dockSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        dockAllApps.setOnClickListener(v -> startActivity(new Intent(this, AllAppsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        SystemUiHelper.applyImmersive(this, prefs.isAutoHideSystemBar());
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        MediaNotificationListener.registerListener(this, this);
        MediaNotificationListener.registerNavListener(this);
        syncPanelLayout();
        refreshAllUI();
        applyTheme();
        uiHandler.removeCallbacks(tickerRunnable);
        uiHandler.post(tickerRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(batteryReceiver);
        } catch (Exception ignored) {
        }
        MediaNotificationListener.unregisterListener();
        MediaNotificationListener.unregisterNavListener();
        uiHandler.removeCallbacks(tickerRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (hybridMapView != null) {
            hybridMapView.destroyMap();
            hybridMapView = null;
        }
    }

    private void syncPanelLayout() {
        boolean leftMap = prefs.getLeftPanelMode() == PrefsManager.PANEL_HYBRID_MAP;
        boolean rightMap = !leftMap && prefs.getRightPanelMode() == PrefsManager.PANEL_HYBRID_MAP;
        int desiredSlot = leftMap ? 1 : (rightMap ? 2 : 0);

        leftCard.setVisibility(leftMap ? View.GONE : View.VISIBLE);
        rightCard.setVisibility(rightMap ? View.GONE : View.VISIBLE);

        if (desiredSlot == 0) {
            if (hybridMapView != null) {
                if (hybridMapView.getParent() instanceof FrameLayout) {
                    ((FrameLayout) hybridMapView.getParent()).removeView(hybridMapView);
                }
                hybridMapView.destroyMap();
                hybridMapView = null;
            }
            activeMapSlot = 0;
            return;
        }

        if (hybridMapView == null) {
            hybridMapView = new HybridMapCardView(this);
        }
        if (activeMapSlot != desiredSlot) {
            if (hybridMapView.getParent() instanceof FrameLayout) {
                ((FrameLayout) hybridMapView.getParent()).removeView(hybridMapView);
            }
            FrameLayout target = (desiredSlot == 1) ? leftSlotContainer : rightSlotContainer;
            target.addView(hybridMapView, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            activeMapSlot = desiredSlot;
        }
        hybridMapView.setLocationPermissionGranted(hasLocationPermission());
        seedMapLocation();
    }

    private void seedMapLocation() {
        if (hybridMapView == null) return;
        Location seed = lastLocation != null ? lastLocation : getBestLastKnownLocation();
        if (seed != null) {
            lastLocation = seed;
            hybridMapView.updateLocation(seed.getLatitude(), seed.getLongitude(),
                    currentSpeedKmh, seed.getBearing());
        } else {
            hybridMapView.updateLocation(prefs.getLastGpsLat(), prefs.getLastGpsLon(), 0f, 0f);
        }
    }

    @Override
    public void onBackPressed() {
        // Home launcher should not exit on back press
    }

    private void refreshAllUI() {
        boolean compact = prefs.isCompactTopBar();
        llTimeDate.setVisibility(compact ? View.GONE : View.VISIBLE);
        ivWifi.setVisibility(compact ? View.GONE : View.VISIBLE);
        ivBluetooth.setVisibility(compact ? View.GONE : View.VISIBLE);

        speedometerView.setSpeedLimit(prefs.getSpeedLimit());
        updateTripDisplay();
        updateFuelUI();
        updatePucServiceUI();
        updateConnectivityIcons();
        updateVoltageOrFallback();
        updateWeatherUI(prefs.getWeatherTemp(), prefs.getWeatherCondition(), prefs.getWeatherCode());
        if (audioManager != null) {
            isMuted = audioManager.isStreamMute(AudioManager.STREAM_MUSIC);
            tvMute.setText(isMuted ? "MUTED" : "MUTE");
        }
    }

    private void updateClockAndTimers() {
        Date now = new Date();
        String timeStr = timeFmt.format(now);
        tvTime.setText(timeStr);
        tvDate.setText(dateFmt.format(now).toUpperCase(Locale.US));
        if (isKidsLocked) {
            tvKidsLockPill.setText(String.format(Locale.US, "KIDS LOCK  |  %s  •  %d km/h",
                    timeStr, Math.round(currentSpeedKmh)));
        }

        if (prefs.isParkingRunning()) {
            long elapsedSec = Math.max(0L, (System.currentTimeMillis() - prefs.getParkingStartMs()) / 1000L);
            long hrs = elapsedSec / 3600;
            long mins = (elapsedSec % 3600) / 60;
            long secs = elapsedSec % 60;
            if (hrs > 0) {
                tvParkingTimer.setText(String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs));
            } else {
                tvParkingTimer.setText(String.format(Locale.US, "%02d:%02d", mins, secs));
            }
        } else {
            tvParkingTimer.setText("Parking Timer");
        }

        prefs.onTripTick(currentSpeedKmh);
        updateTripDisplay();
    }

    private void updateTripDisplay() {
        float dist = prefs.getTripDistanceKm();
        long totalMins = Math.max(0L, prefs.getTripActiveMs() / 60000L);
        String durStr;
        if (totalMins >= 60L) {
            durStr = (totalMins / 60L) + "h " + (totalMins % 60L) + "m";
        } else {
            durStr = totalMins + "m";
        }
        speedometerView.setTripText(String.format(Locale.US, "Trip: %.1f km • %s", dist, durStr));
    }

    private void updateFuelUI() {
        float fuelLeft = prefs.getFuelRangeKm();
        float avg = prefs.getFuelAverageKmPerL();
        float maxRange = prefs.getTankCapacityLitres() * avg;
        int pct = maxRange > 0 ? Math.min(100, Math.max(0, Math.round((fuelLeft / maxRange) * 100f))) : 0;

        tvFuelLeft.setText(Math.round(fuelLeft) + " km left");
        progressFuel.setProgress(pct);
        tvAvgMileage.setText(String.format(Locale.US, "%.1f km/L", avg));
    }

    private void updatePucServiceUI() {
        long now = System.currentTimeMillis();
        long puc = prefs.getPucExpiryMs();
        long srv = prefs.getServiceExpiryMs();
        long fifteenDays = 15L * 24L * 3600L * 1000L;

        long nearest = Long.MAX_VALUE;
        if (puc > 0) nearest = Math.min(nearest, puc);
        if (srv > 0) nearest = Math.min(nearest, srv);

        if (nearest == Long.MAX_VALUE || (nearest - now) > fifteenDays) {
            btnPucService.setBackgroundResource(R.drawable.bg_badge_ok);
            tvPucStatus.setText("PUC & Service OK");
            tvPucStatus.setTextColor(Color.parseColor("#4ADE80"));
            ivPucIcon.setColorFilter(Color.parseColor("#22C55E"));
        } else if (nearest > now) {
            long days = Math.max(1L, (nearest - now) / (24L * 3600L * 1000L));
            btnPucService.setBackgroundResource(R.drawable.bg_badge_warn);
            tvPucStatus.setText("Due in " + days + "d");
            tvPucStatus.setTextColor(Color.parseColor("#FBBF24"));
            ivPucIcon.setColorFilter(Color.parseColor("#F59E0B"));
        } else {
            btnPucService.setBackgroundResource(R.drawable.bg_badge_danger);
            tvPucStatus.setText("PUC / Service Due!");
            tvPucStatus.setTextColor(Color.parseColor("#F87171"));
            ivPucIcon.setColorFilter(Color.parseColor("#EF4444"));
        }
    }

    private void updateVoltageOrFallback() {
        if (lastBatteryMv >= 8000 && lastBatteryMv <= 16000) {
            float volts = lastBatteryMv / 1000f;
            tvVoltage.setText(String.format(Locale.US, "%.1fV", volts));
            if (volts < 12.0f) {
                tvVoltage.setTextColor(Color.parseColor("#FF3B40"));
                ivVoltage.setColorFilter(Color.parseColor("#FF3B40"));
            } else {
                tvVoltage.setTextColor(prefs.isDarkActive() ? Color.parseColor("#E2E8F0") : Color.parseColor("#1E293B"));
                ivVoltage.setColorFilter(Color.parseColor("#8E97AB"));
            }
        } else {
            int slotMode = prefs.getPillSlotMode();
            if (slotMode == PrefsManager.PILL_SLOT_TRIP) {
                tvVoltage.setText(String.format(Locale.US, "%.1f km", prefs.getTripDistanceKm()));
            } else if (slotMode == PrefsManager.PILL_SLOT_RAM) {
                long freeMb = 0;
                ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null) {
                    ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(mi);
                    freeMb = mi.availMem / (1024L * 1024L);
                }
                tvVoltage.setText(freeMb + " MB");
            } else {
                int bright = 128;
                try {
                    bright = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
                } catch (Exception ignored) {
                }
                int pct = Math.round((bright / 255f) * 100f);
                tvVoltage.setText("Bri " + pct + "%");
            }
            tvVoltage.setTextColor(prefs.isDarkActive() ? Color.parseColor("#E2E8F0") : Color.parseColor("#1E293B"));
            ivVoltage.setColorFilter(Color.parseColor("#8E97AB"));
        }
    }

    private void updateConnectivityIcons() {
        boolean wifiConnected = false;
        boolean hasInternet = false;
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
            wifiConnected = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
            hasInternet = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        }
        ivWifi.setAlpha(wifiConnected ? 1.0f : 0.35f);
        if (hybridMapView != null) {
            hybridMapView.setOnline(hasInternet);
        }

        boolean btOn = false;
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            btOn = adapter != null && adapter.isEnabled();
        } catch (SecurityException ignored) {
        }
        ivBluetooth.setAlpha(btOn ? 1.0f : 0.35f);
    }

    private void updateWeatherUI(String temp, String cond, int code) {
        tvWeather.setText(temp + " • " + cond);
        if (code == 0 || code == 1) {
            ivWeather.setImageResource(R.drawable.ic_sun);
        } else if ((code >= 51 && code <= 67) || (code >= 80 && code <= 99)) {
            ivWeather.setImageResource(R.drawable.ic_rain);
        } else {
            ivWeather.setImageResource(R.drawable.ic_cloud);
        }
    }

    private void adjustVolume(boolean raise) {
        if (audioManager == null) return;
        int mode = prefs.getVolumeControlMode();
        if (mode == PrefsManager.VOL_MODE_STANDARD || mode == PrefsManager.VOL_MODE_AUTO) {
            audioManager.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    raise ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI
            );
        }
        if (mode == PrefsManager.VOL_MODE_HARDWARE || mode == PrefsManager.VOL_MODE_AUTO) {
            dispatchVolumeKey(raise ? KeyEvent.KEYCODE_VOLUME_UP : KeyEvent.KEYCODE_VOLUME_DOWN);
        }
        if (isMuted && raise) {
            isMuted = false;
            tvMute.setText("MUTE");
        }
    }

    private void dispatchVolumeKey(int keyCode) {
        long now = SystemClock.uptimeMillis();
        audioManager.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0));
        audioManager.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
    }

    private void toggleMute() {
        if (audioManager == null) return;
        int mode = prefs.getVolumeControlMode();
        isMuted = !isMuted;

        if (isMuted) {
            int curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
            if (curVol > 0) {
                prefs.setSavedPreMuteVolume(curVol);
            }
            if (mode == PrefsManager.VOL_MODE_STANDARD || mode == PrefsManager.VOL_MODE_AUTO) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI);
                if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0) {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);
                }
            }
            if (mode == PrefsManager.VOL_MODE_HARDWARE || mode == PrefsManager.VOL_MODE_AUTO) {
                dispatchVolumeKey(KeyEvent.KEYCODE_VOLUME_MUTE);
            }
        } else {
            if (mode == PrefsManager.VOL_MODE_STANDARD || mode == PrefsManager.VOL_MODE_AUTO) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI);
                if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
                    int saved = prefs.getSavedPreMuteVolume();
                    if (saved <= 0) {
                        saved = Math.max(1, audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) / 2);
                    }
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, saved, 0);
                }
            }
            if (mode == PrefsManager.VOL_MODE_HARDWARE || mode == PrefsManager.VOL_MODE_AUTO) {
                dispatchVolumeKey(KeyEvent.KEYCODE_VOLUME_MUTE);
            }
        }
        tvMute.setText(isMuted ? "MUTED" : "MUTE");
    }

    private void applyTheme() {
        boolean dark = prefs.isDarkActive();
        int mode = prefs.getThemeMode();
        tvThemeLabel.setText(mode == PrefsManager.THEME_AUTO ? "AUTO" : (dark ? "DARK" : "LIGHT"));

        rootLayout.setBackgroundColor(Color.parseColor(dark ? "#0D1017" : "#E5EAF2"));
        centerPill.setBackgroundResource(dark ? R.drawable.bg_pill_dark : R.drawable.bg_pill_light);
        btnThemeToggle.setBackgroundResource(dark ? R.drawable.bg_pill_dark : R.drawable.bg_pill_light);
        btnKidsLock.setBackgroundResource(dark ? R.drawable.bg_pill_dark : R.drawable.bg_pill_light);
        leftCard.setBackgroundResource(dark ? R.drawable.bg_card_dark : R.drawable.bg_card_light);
        rightCard.setBackgroundResource(dark ? R.drawable.bg_card_dark : R.drawable.bg_card_light);

        int textPrimary = Color.parseColor(dark ? "#FFFFFF" : "#0F172A");
        int textSecondary = Color.parseColor(dark ? "#8E97AB" : "#334155");
        int btnBg = dark ? R.drawable.bg_btn_dark : R.drawable.bg_btn_light;
        int iconTint = dark ? Color.WHITE : Color.parseColor("#0F172A");

        tvTime.setTextColor(textPrimary);
        tvDate.setTextColor(textSecondary);
        tvWeather.setTextColor(textPrimary);
        tvCompass.setTextColor(textPrimary);
        tvThemeLabel.setTextColor(textSecondary);

        ivThemeMoon.setColorFilter(iconTint);
        btnKidsLock.setColorFilter(iconTint);

        tvSpeedHeader.setTextColor(textSecondary);
        tvFuelLeft.setTextColor(textPrimary);
        tvAvgMileage.setTextColor(textPrimary);
        tvAvgLabel.setTextColor(textSecondary);
        btnAddFuel.setBackgroundResource(dark ? R.drawable.bg_pill_dark : R.drawable.bg_pill_light);
        btnAddFuel.setTextColor(textPrimary);
        btnParkingTimer.setBackgroundResource(dark ? R.drawable.bg_pill_dark : R.drawable.bg_pill_light);
        tvParkingTimer.setTextColor(textPrimary);

        tvNowPlayingHeader.setTextColor(textSecondary);
        albumArtContainer.setBackgroundResource(btnBg);

        btnPrev.setBackgroundResource(btnBg);
        btnPlayPause.setBackgroundResource(btnBg);
        btnNext.setBackgroundResource(btnBg);
        btnVolDown.setBackgroundResource(btnBg);
        btnVolUp.setBackgroundResource(btnBg);

        btnPrev.setColorFilter(iconTint);
        btnPlayPause.setColorFilter(iconTint);
        btnNext.setColorFilter(iconTint);
        btnVolDown.setColorFilter(iconTint);
        btnVolUp.setColorFilter(iconTint);
        ivWifi.setColorFilter(iconTint);
        ivBluetooth.setColorFilter(iconTint);

        dockMaps.setBackgroundResource(btnBg);
        dockMusic.setBackgroundResource(btnBg);
        dockBluetooth.setBackgroundResource(btnBg);
        dockRadio.setBackgroundResource(btnBg);
        dockSettings.setBackgroundResource(btnBg);
        dockAllApps.setBackgroundResource(btnBg);

        int dockText = Color.parseColor(dark ? "#F8FAFC" : "#0F172A");
        tvDockMaps.setTextColor(dockText);
        tvDockMusic.setTextColor(dockText);
        tvDockBluetooth.setTextColor(dockText);
        tvDockRadio.setTextColor(dockText);
        tvDockSettings.setTextColor(dockText);
        tvDockAllApps.setTextColor(dockText);

        ivDockMusic.setColorFilter(dockText);
        ivDockBluetooth.setColorFilter(dockText);
        ivDockRadio.setColorFilter(dockText);
        ivDockSettings.setColorFilter(dockText);
        ivDockAllApps.setColorFilter(dockText);

        speedometerView.setDarkMode(dark);
        if (hybridMapView != null) {
            hybridMapView.setTheme(dark);
        }
        updateVoltageOrFallback();
    }

    private void enterKidsLock() {
        isKidsLocked = true;
        kidsLockMascot.setSoundEnabled(prefs.isKidsLockSoundEnabled());
        kidsLockOverlay.setVisibility(View.VISIBLE);
        kidsLockMascot.startAnimation();
        updateClockAndTimers();
    }

    private void exitKidsLock() {
        isKidsLocked = false;
        kidsLockMascot.stopAnimation();
        kidsLockOverlay.setVisibility(View.GONE);
    }

    // Location & Weather
    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationUpdates() {
        if (!hasLocationPermission()) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            if (hybridMapView != null) {
                hybridMapView.setLocationPermissionGranted(false);
                seedMapLocation();
            }
            uiHandler.postDelayed(weatherFallbackRunnable, 5000L);
            return;
        }

        if (hybridMapView != null) {
            hybridMapView.setLocationPermissionGranted(true);
        }

        String[] providers = {
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
        };
        for (String provider : providers) {
            try {
                if (locationManager.isProviderEnabled(provider)) {
                    locationManager.requestLocationUpdates(provider, 2000L, 0f, this);
                }
            } catch (SecurityException | IllegalArgumentException ignored) {
            }
        }

        Location best = getBestLastKnownLocation();
        if (best != null) {
            lastLocation = best;
            prefs.saveLastGpsLatLon(best.getLatitude(), best.getLongitude());
            if (hybridMapView != null) {
                hybridMapView.updateLocation(best.getLatitude(), best.getLongitude(),
                        best.hasSpeed() ? best.getSpeed() * 3.6f : 0f, best.getBearing());
            }
            fetchWeather(best.getLatitude(), best.getLongitude(), false, false);
        } else {
            if (hybridMapView != null) {
                seedMapLocation();
            }
            uiHandler.removeCallbacks(weatherFallbackRunnable);
            uiHandler.postDelayed(weatherFallbackRunnable, 5000L);
        }
    }

    private Location getBestLastKnownLocation() {
        if (!hasLocationPermission()) return null;
        Location best = null;
        try {
            java.util.List<String> providers = locationManager.getProviders(true);
            for (String p : providers) {
                try {
                    Location l = locationManager.getLastKnownLocation(p);
                    if (l != null && (best == null || l.getTime() > best.getTime())) {
                        best = l;
                    }
                } catch (SecurityException | IllegalArgumentException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return best;
    }

    private void fetchWeatherWithFallback(boolean force, boolean showToastFeedback) {
        Location loc = lastLocation != null ? lastLocation : getBestLastKnownLocation();
        double lat = loc != null ? loc.getLatitude() : prefs.getManualLat();
        double lon = loc != null ? loc.getLongitude() : prefs.getManualLon();
        fetchWeather(lat, lon, force, showToastFeedback);
    }

    private void fetchWeather(double lat, double lon, boolean force, boolean showToastFeedback) {
        WeatherHelper.fetchIfNeeded(prefs, lat, lon, force, new WeatherHelper.Callback() {
            @Override
            public void onWeatherUpdated(String temp, String condition, int code) {
                updateWeatherUI(temp, condition, code);
                if (showToastFeedback) {
                    Toast.makeText(MainActivity.this, "Weather: " + temp + " • " + condition, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onWeatherError(String error) {
                if (showToastFeedback || prefs.getWeatherTemp().equals("--°C")) {
                    Toast.makeText(MainActivity.this, "Weather err: " + error, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_LOCATION && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            requestLocationUpdates();
        }
    }

    @Override
    public void onLocationChanged(Location location) {
        if (location == null) return;
        // Prefer GPS_PROVIDER when we have a fresh GPS fix (< 5s old)
        if (lastLocation != null
                && LocationManager.GPS_PROVIDER.equals(lastLocation.getProvider())
                && !LocationManager.GPS_PROVIDER.equals(location.getProvider())
                && (System.currentTimeMillis() - lastLocation.getTime()) < 5000L) {
            return;
        }

        uiHandler.removeCallbacks(weatherFallbackRunnable);
        float speedKmh = location.hasSpeed() ? (location.getSpeed() * 3.6f) : 0f;
        if (speedKmh < 1.5f) speedKmh = 0f;
        currentSpeedKmh = speedKmh;
        speedometerView.setSpeed(speedKmh);

        if (location.hasBearing() && speedKmh > 2f) {
            tvCompass.setText(bearingToCardinal(location.getBearing()));
        }

        if (lastLocation != null && speedKmh > 1.5f && location.getAccuracy() < 60f) {
            float deltaKm = lastLocation.distanceTo(location) / 1000f;
            if (deltaKm > 0.002f && deltaKm < 2.0f) {
                prefs.addTripDistanceKm(deltaKm);
                prefs.subtractFuelRangeKm(deltaKm);
                updateTripDisplay();
                updateFuelUI();
            }
        }
        lastLocation = location;
        prefs.saveLastGpsLatLon(location.getLatitude(), location.getLongitude());
        if (hybridMapView != null) {
            hybridMapView.updateLocation(location.getLatitude(), location.getLongitude(),
                    speedKmh, location.getBearing());
        }
        fetchWeather(location.getLatitude(), location.getLongitude(), false, false);
    }

    @Override
    public void onNavigationChanged(MediaNotificationListener.NavInfo info) {
        uiHandler.post(() -> {
            if (hybridMapView != null) {
                hybridMapView.updateNavigation(info);
            }
        });
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}

    private String bearingToCardinal(float bearing) {
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int idx = Math.round(((bearing % 360f) + 360f) % 360f / 45f) % 8;
        return dirs[idx];
    }

    // Media Listener Callback
    @Override
    public void onMediaChanged(MediaNotificationListener.MediaInfo info) {
        uiHandler.post(() -> {
            currentMedia = info;
            tvSongTitle.setText(info.title);
            tvArtist.setText(info.artist);
            if (info.albumArt != null) {
                ivAlbumArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ivAlbumArt.setImageBitmap(info.albumArt);
                ivAlbumArt.setPadding(0, 0, 0, 0);
            } else {
                ivAlbumArt.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                ivAlbumArt.setImageResource(R.drawable.ic_music_note);
                ivAlbumArt.setPadding(48, 48, 48, 84);
            }
            btnPlayPause.setImageResource(info.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
            updateMediaProgressUI();
        });
    }

    private void updateMediaProgressUI() {
        if (currentMedia.durationMs > 0) {
            long pos = Math.min(currentMedia.positionMs, currentMedia.durationMs);
            int progress = (int) ((pos * 1000L) / currentMedia.durationMs);
            progressMedia.setProgress(progress);
            tvMediaTime.setText(formatMs(pos) + " / " + formatMs(currentMedia.durationMs));
        } else {
            progressMedia.setProgress(0);
            tvMediaTime.setText("0:00 / 0:00");
        }
    }

    private String formatMs(long ms) {
        long sec = Math.max(0L, ms / 1000L);
        return String.format(Locale.US, "%d:%02d", sec / 60, sec % 60);
    }

    // Popups & Dialogs
    private void showTripResetDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Reset Trip Meter?")
                .setMessage("Reset current trip distance and duration to 0?")
                .setPositiveButton("Reset", (d, w) -> {
                    prefs.resetTrip();
                    updateTripDisplay();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddFuelDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 12);

        EditText etLitres = new EditText(this);
        etLitres.setHint("Litres added (e.g. 20)");
        etLitres.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etLitres);

        EditText etOdo = new EditText(this);
        etOdo.setHint("Current Odometer km (optional)");
        etOdo.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (prefs.getLastOdometerKm() > 0) {
            etOdo.setText(String.valueOf(Math.round(prefs.getLastOdometerKm())));
        }
        layout.addView(etOdo);

        new AlertDialog.Builder(this)
                .setTitle("Log Refuel")
                .setView(layout)
                .setPositiveButton("Save", (d, w) -> {
                    try {
                        float litres = Float.parseFloat(etLitres.getText().toString().trim());
                        String odoStr = etOdo.getText().toString().trim();
                        float odo = odoStr.isEmpty() ? 0f : Float.parseFloat(odoStr);
                        prefs.logRefuel(litres, odo);
                        updateFuelUI();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Enter valid litres", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showPucServiceDialog() {
        String[] opts = {"Set PUC Expiry Date", "Set Service Due Date"};
        new AlertDialog.Builder(this)
                .setTitle("PUC & Service Reminders")
                .setItems(opts, (d, which) -> pickExpiryDate(which == 0))
                .show();
    }

    private void pickExpiryDate(boolean isPuc) {
        Calendar cal = Calendar.getInstance();
        long existing = isPuc ? prefs.getPucExpiryMs() : prefs.getServiceExpiryMs();
        if (existing > 0) cal.setTimeInMillis(existing);

        new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar chosen = Calendar.getInstance();
            chosen.set(year, month, day, 23, 59, 59);
            if (isPuc) {
                prefs.setPucExpiryMs(chosen.getTimeInMillis());
            } else {
                prefs.setServiceExpiryMs(chosen.getTimeInMillis());
            }
            updatePucServiceUI();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void promptNotificationAccess() {
        new AlertDialog.Builder(this)
                .setTitle("Enable Media Controls")
                .setMessage("Allow Notification Access for GB Car Launcher so Now Playing can read song info and control any music app.")
                .setPositiveButton("Open Settings", (d, w) ->
                        startActivitySafe(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // App Launching
    private void openActiveOrDefaultMusicApp() {
        String active = MediaNotificationListener.getActivePackageName();
        if (active != null && launchPackage(active)) return;
        launchConfiguredOrFallback("music",
                new String[]{"com.spotify.music", "com.google.android.apps.youtube.music", "org.oxycblt.auxio", "com.metrolist.music"},
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC));
    }

    private void launchConfiguredOrFallback(String dockKey, String[] candidates, Intent fallbackIntent) {
        String configured = prefs.getDockPackage(dockKey, "");
        if (!configured.isEmpty() && launchPackage(configured)) return;
        for (String pkg : candidates) {
            if (launchPackage(pkg)) return;
        }
        if (fallbackIntent != null && startActivitySafe(fallbackIntent)) return;
        Toast.makeText(this, "App not found. Set shortcut in Settings.", Toast.LENGTH_SHORT).show();
    }

    private boolean launchPackage(String pkg) {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private boolean startActivitySafe(Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
