package com.gyanbrowser.carlauncher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

public class PrefsManager {
    private static final String PREF_NAME = "gb_car_launcher_prefs";

    public static final int THEME_AUTO = 0;
    public static final int THEME_DARK = 1;
    public static final int THEME_LIGHT = 2;

    public static final int PILL_SLOT_BRIGHTNESS = 0;
    public static final int PILL_SLOT_TRIP = 1;
    public static final int PILL_SLOT_RAM = 2;

    public static final int VOL_MODE_AUTO = 0;
    public static final int VOL_MODE_STANDARD = 1;
    public static final int VOL_MODE_HARDWARE = 2;

    public static final int PANEL_DEFAULT = 0;
    public static final int PANEL_HYBRID_MAP = 1;

    public static final double DEFAULT_LAT = 30.3398;
    public static final double DEFAULT_LON = 76.3869;

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // Speed Limit
    public int getSpeedLimit() {
        return prefs.getInt("speed_limit", 80);
    }

    public void setSpeedLimit(int limit) {
        prefs.edit().putInt("speed_limit", Math.max(20, Math.min(180, limit))).apply();
    }

    // Fuel & Mileage
    public float getFuelRangeKm() {
        return prefs.getFloat("fuel_range_km", 240.0f);
    }

    public void setFuelRangeKm(float km) {
        prefs.edit().putFloat("fuel_range_km", Math.max(0f, km)).apply();
    }

    public void subtractFuelRangeKm(float deltaKm) {
        if (deltaKm <= 0f) return;
        float current = getFuelRangeKm();
        setFuelRangeKm(Math.max(0f, current - deltaKm));
    }

    public float getTankCapacityLitres() {
        return prefs.getFloat("tank_capacity_l", 45.0f);
    }

    public void setTankCapacityLitres(float litres) {
        prefs.edit().putFloat("tank_capacity_l", Math.max(5f, litres)).apply();
    }

    public float getFuelAverageKmPerL() {
        return prefs.getFloat("fuel_avg_kmpl", 16.5f);
    }

    public void setFuelAverageKmPerL(float avg) {
        prefs.edit().putFloat("fuel_avg_kmpl", Math.max(1f, Math.min(99f, avg))).apply();
    }

    public float getLastOdometerKm() {
        return prefs.getFloat("last_odometer_km", 0f);
    }

    public void setLastOdometerKm(float odo) {
        prefs.edit().putFloat("last_odometer_km", Math.max(0f, odo)).apply();
    }

    public void logRefuel(float litresAdded, float currentOdometerKm) {
        float lastOdo = getLastOdometerKm();
        if (lastOdo > 0f && currentOdometerKm > lastOdo && litresAdded > 0f) {
            float dist = currentOdometerKm - lastOdo;
            float computedAvg = dist / litresAdded;
            if (computedAvg >= 2f && computedAvg <= 50f) {
                // Smooth average with previous or update directly
                setFuelAverageKmPerL(computedAvg);
            }
        }
        if (currentOdometerKm > 0f) {
            setLastOdometerKm(currentOdometerKm);
        }
        float maxRange = getTankCapacityLitres() * getFuelAverageKmPerL();
        float addedRange = litresAdded * getFuelAverageKmPerL();
        float newRange = Math.min(maxRange, getFuelRangeKm() + addedRange);
        setFuelRangeKm(newRange);
    }

    // Trip
    public float getTripDistanceKm() {
        return prefs.getFloat("trip_distance_km", 0f);
    }

    public void addTripDistanceKm(float deltaKm) {
        if (deltaKm <= 0f) return;
        prefs.edit().putFloat("trip_distance_km", getTripDistanceKm() + deltaKm).apply();
    }

    public long getTripStartMs() {
        long start = prefs.getLong("trip_start_ms", 0L);
        if (start == 0L) {
            start = System.currentTimeMillis();
            prefs.edit().putLong("trip_start_ms", start).apply();
        }
        return start;
    }

    public long getTripActiveMs() {
        return prefs.getLong("trip_active_ms", 0L);
    }

    public void onTripTick(float speedKmh) {
        long now = System.currentTimeMillis();
        long lastTick = prefs.getLong("trip_last_tick_ms", 0L);
        long lastMoving = prefs.getLong("trip_last_moving_ms", 0L);
        long activeMs = prefs.getLong("trip_active_ms", 0L);

        if (lastTick == 0L) {
            prefs.edit()
                    .putLong("trip_last_tick_ms", now)
                    .putLong("trip_last_moving_ms", speedKmh >= 2.0f ? now : 0L)
                    .apply();
            return;
        }

        long delta = Math.max(0L, Math.min(10000L, now - lastTick));
        SharedPreferences.Editor ed = prefs.edit().putLong("trip_last_tick_ms", now);

        if (speedKmh >= 2.0f) {
            ed.putLong("trip_last_moving_ms", now);
            ed.putLong("trip_active_ms", activeMs + delta);
        } else if (lastMoving > 0L && (now - lastMoving) <= 120_000L) {
            // Keep counting for up to 2 minutes after stopping, then auto-pause
            ed.putLong("trip_active_ms", activeMs + delta);
        }
        ed.apply();
    }

    public void resetTrip() {
        long now = System.currentTimeMillis();
        prefs.edit()
                .putFloat("trip_distance_km", 0f)
                .putLong("trip_start_ms", now)
                .putLong("trip_active_ms", 0L)
                .putLong("trip_last_tick_ms", now)
                .putLong("trip_last_moving_ms", 0L)
                .apply();
    }

    // Parking Timer
    public boolean isParkingRunning() {
        return prefs.getBoolean("parking_running", false);
    }

    public long getParkingStartMs() {
        return prefs.getLong("parking_start_ms", 0L);
    }

    public void toggleParkingTimer() {
        if (isParkingRunning()) {
            prefs.edit().putBoolean("parking_running", false).putLong("parking_start_ms", 0L).apply();
        } else {
            prefs.edit().putBoolean("parking_running", true).putLong("parking_start_ms", System.currentTimeMillis()).apply();
        }
    }

    // PUC & Service Expiry
    public long getPucExpiryMs() {
        return prefs.getLong("puc_expiry_ms", 0L);
    }

    public void setPucExpiryMs(long ms) {
        prefs.edit().putLong("puc_expiry_ms", ms).apply();
    }

    public long getServiceExpiryMs() {
        return prefs.getLong("service_expiry_ms", 0L);
    }

    public void setServiceExpiryMs(long ms) {
        prefs.edit().putLong("service_expiry_ms", ms).apply();
    }

    // Theme
    public int getThemeMode() {
        return prefs.getInt("theme_mode", THEME_DARK);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt("theme_mode", mode).apply();
    }

    public boolean isDarkActive() {
        int mode = getThemeMode();
        if (mode == THEME_DARK) return true;
        if (mode == THEME_LIGHT) return false;
        // Auto after sunset
        long now = System.currentTimeMillis();
        long sunrise = prefs.getLong("weather_sunrise_ms", 0L);
        long sunset = prefs.getLong("weather_sunset_ms", 0L);
        if (sunrise > 0 && sunset > 0 && sunset > sunrise) {
            return now < sunrise || now >= sunset;
        }
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 18 || hour < 6;
    }

    // Weather cache
    public String getWeatherTemp() {
        return prefs.getString("weather_temp", "--°C");
    }

    public String getWeatherCondition() {
        return prefs.getString("weather_cond", "Clear");
    }

    public int getWeatherCode() {
        return prefs.getInt("weather_code", 0);
    }

    public long getWeatherTimestamp() {
        return prefs.getLong("weather_ts", 0L);
    }

    public void saveWeather(String temp, String cond, int code, long sunriseMs, long sunsetMs) {
        SharedPreferences.Editor ed = prefs.edit()
                .putString("weather_temp", temp)
                .putString("weather_cond", cond)
                .putInt("weather_code", code)
                .putLong("weather_ts", System.currentTimeMillis());
        if (sunriseMs > 0) ed.putLong("weather_sunrise_ms", sunriseMs);
        if (sunsetMs > 0) ed.putLong("weather_sunset_ms", sunsetMs);
        ed.apply();
    }

    // Dock shortcuts
    public String getDockPackage(String key, String defaultPkg) {
        return prefs.getString("dock_" + key, defaultPkg);
    }

    public void setDockPackage(String key, String pkg) {
        prefs.edit().putString("dock_" + key, pkg).apply();
    }

    // Hidden apps in All Apps drawer
    public Set<String> getHiddenApps() {
        return new HashSet<>(prefs.getStringSet("hidden_apps", new HashSet<>()));
    }

    public void setHiddenApps(Set<String> hidden) {
        prefs.edit().putStringSet("hidden_apps", new HashSet<>(hidden)).apply();
    }

    // Manual Weather Coordinates (Default: Patiala)
    public double getManualLat() {
        return Double.longBitsToDouble(prefs.getLong("manual_lat", Double.doubleToLongBits(DEFAULT_LAT)));
    }

    public double getManualLon() {
        return Double.longBitsToDouble(prefs.getLong("manual_lon", Double.doubleToLongBits(DEFAULT_LON)));
    }

    public void setManualLatLon(double lat, double lon) {
        prefs.edit()
                .putLong("manual_lat", Double.doubleToLongBits(lat))
                .putLong("manual_lon", Double.doubleToLongBits(lon))
                .apply();
    }

    public void saveLastGpsLatLon(double lat, double lon) {
        prefs.edit()
                .putLong("last_gps_lat", Double.doubleToLongBits(lat))
                .putLong("last_gps_lon", Double.doubleToLongBits(lon))
                .apply();
    }

    public double getLastGpsLat() {
        if (!prefs.contains("last_gps_lat")) return getManualLat();
        return Double.longBitsToDouble(prefs.getLong("last_gps_lat", Double.doubleToLongBits(DEFAULT_LAT)));
    }

    public double getLastGpsLon() {
        if (!prefs.contains("last_gps_lon")) return getManualLon();
        return Double.longBitsToDouble(prefs.getLong("last_gps_lon", Double.doubleToLongBits(DEFAULT_LON)));
    }

    // 3rd Top-Pill Slot Fallback Mode
    public int getPillSlotMode() {
        return prefs.getInt("pill_slot_mode", PILL_SLOT_BRIGHTNESS);
    }

    public void setPillSlotMode(int mode) {
        prefs.edit().putInt("pill_slot_mode", mode).apply();
    }

    // Auto-Hide System Bar (Immersive Sticky)
    public boolean isAutoHideSystemBar() {
        return prefs.getBoolean("auto_hide_system_bar", true);
    }

    public void setAutoHideSystemBar(boolean enabled) {
        prefs.edit().putBoolean("auto_hide_system_bar", enabled).apply();
    }

    // Compact Top Bar (Hide duplicate Time/Wi-Fi/BT)
    public boolean isCompactTopBar() {
        return prefs.getBoolean("compact_top_bar", false);
    }

    public void setCompactTopBar(boolean compact) {
        prefs.edit().putBoolean("compact_top_bar", compact).apply();
    }

    // Kids Lock Sound/Voice
    public boolean isKidsLockSoundEnabled() {
        return prefs.getBoolean("kids_lock_sound", false);
    }

    public void setKidsLockSoundEnabled(boolean enabled) {
        prefs.edit().putBoolean("kids_lock_sound", enabled).apply();
    }

    // Volume Control Mode & Pre-Mute Level
    public int getVolumeControlMode() {
        return prefs.getInt("volume_control_mode", VOL_MODE_AUTO);
    }

    public void setVolumeControlMode(int mode) {
        prefs.edit().putInt("volume_control_mode", mode).apply();
    }

    public int getSavedPreMuteVolume() {
        return prefs.getInt("saved_pre_mute_vol", -1);
    }

    public void setSavedPreMuteVolume(int vol) {
        prefs.edit().putInt("saved_pre_mute_vol", vol).apply();
    }

    // Panel Layout (0 = Default, 1 = Smart Hybrid Map; only one map active at a time)
    public int getLeftPanelMode() {
        return prefs.getInt("left_panel_mode", PANEL_DEFAULT);
    }

    public void setLeftPanelMode(int mode) {
        SharedPreferences.Editor ed = prefs.edit().putInt("left_panel_mode", mode);
        if (mode == PANEL_HYBRID_MAP) {
            ed.putInt("right_panel_mode", PANEL_DEFAULT);
        }
        ed.apply();
    }

    public int getRightPanelMode() {
        return prefs.getInt("right_panel_mode", PANEL_DEFAULT);
    }

    public void setRightPanelMode(int mode) {
        SharedPreferences.Editor ed = prefs.edit().putInt("right_panel_mode", mode);
        if (mode == PANEL_HYBRID_MAP) {
            ed.putInt("left_panel_mode", PANEL_DEFAULT);
        }
        ed.apply();
    }

    public boolean isAnyMapEnabled() {
        return getLeftPanelMode() == PANEL_HYBRID_MAP || getRightPanelMode() == PANEL_HYBRID_MAP;
    }
}
