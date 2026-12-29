package com.gyanbrowser.carlauncher;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeatherHelper {
    private static final long CACHE_DURATION_MS = 30 * 60 * 1000L; // 30 minutes
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onWeatherUpdated(String temp, String condition, int code);
        void onWeatherError(String error);
    }

    public static void fetchIfNeeded(PrefsManager prefs, double lat, double lon, boolean force, Callback callback) {
        long now = System.currentTimeMillis();
        if (!force && (now - prefs.getWeatherTimestamp()) < CACHE_DURATION_MS && !prefs.getWeatherTemp().equals("--°C")) {
            if (callback != null) {
                MAIN_HANDLER.post(() -> callback.onWeatherUpdated(
                        prefs.getWeatherTemp(), prefs.getWeatherCondition(), prefs.getWeatherCode()));
            }
            return;
        }

        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                String urlStr = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code&daily=sunrise,sunset&timezone=auto",
                        lat, lon);
                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "GBCarLauncher/1.1 (Android)");

                int status = conn.getResponseCode();
                if (status == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                    br.close();

                    JSONObject root = new JSONObject(sb.toString());
                    JSONObject current = root.getJSONObject("current");
                    double tempVal = current.getDouble("temperature_2m");
                    int code = current.getInt("weather_code");
                    String tempStr = Math.round(tempVal) + "°C";
                    String condStr = mapWeatherCode(code);

                    long sunriseMs = 0L;
                    long sunsetMs = 0L;
                    if (root.has("daily")) {
                        JSONObject daily = root.getJSONObject("daily");
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
                        JSONArray srArr = daily.optJSONArray("sunrise");
                        JSONArray ssArr = daily.optJSONArray("sunset");
                        if (srArr != null && srArr.length() > 0) {
                            Date d = sdf.parse(srArr.getString(0));
                            if (d != null) sunriseMs = d.getTime();
                        }
                        if (ssArr != null && ssArr.length() > 0) {
                            Date d = sdf.parse(ssArr.getString(0));
                            if (d != null) sunsetMs = d.getTime();
                        }
                    }

                    prefs.saveWeather(tempStr, condStr, code, sunriseMs, sunsetMs);
                    if (callback != null) {
                        MAIN_HANDLER.post(() -> callback.onWeatherUpdated(tempStr, condStr, code));
                    }
                } else {
                    notifyError(callback, "HTTP " + status);
                }
            } catch (SocketTimeoutException e) {
                notifyError(callback, "Timeout");
            } catch (JSONException e) {
                notifyError(callback, "JSON Err");
            } catch (Exception e) {
                String msg = e.getClass().getSimpleName();
                if (e.getMessage() != null && !e.getMessage().isEmpty()) {
                    msg = e.getMessage();
                    if (msg.length() > 40) msg = msg.substring(0, 40);
                }
                notifyError(callback, msg);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void notifyError(Callback callback, String error) {
        if (callback != null) {
            MAIN_HANDLER.post(() -> callback.onWeatherError(error));
        }
    }

    public static String mapWeatherCode(int code) {
        if (code == 0) return "Clear";
        if (code == 1 || code == 2) return "Partly Cloudy";
        if (code == 3) return "Cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 57) return "Drizzle";
        if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) return "Rain";
        if ((code >= 71 && code <= 77) || (code == 85 || code == 86)) return "Snow";
        if (code >= 95) return "Storm";
        return "Clear";
    }
}
