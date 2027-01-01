package com.gyanbrowser.carlauncher;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;

import java.util.List;

public class MediaNotificationListener extends NotificationListenerService {

    public interface MediaUpdateListener {
        void onMediaChanged(MediaInfo info);
    }

    public interface NavUpdateListener {
        void onNavigationChanged(NavInfo info);
    }

    public static class NavInfo {
        public boolean active = false;
        public String instruction = "";
        public String distanceOrRoad = "";
        public String eta = "";
        public Bitmap icon = null;
    }

    public static class MediaInfo {
        public String title = "No Media Playing";
        public String artist = "Tap to open music app";
        public Bitmap albumArt = null;
        public boolean isPlaying = false;
        public long durationMs = 0L;
        public long positionMs = 0L;
        public String packageName = null;
    }

    private static MediaUpdateListener sListener;
    private static NavUpdateListener sNavListener;
    private static NavInfo sLastNavInfo = new NavInfo();
    private static MediaController sActiveController;
    private static MediaSessionManager sSessionManager;
    private static MediaSessionManager.OnActiveSessionsChangedListener sSessionsChangedListener;

    private static final MediaController.Callback CONTROLLER_CALLBACK = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            notifyCurrentController();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            notifyCurrentController();
        }
    };

    public static boolean isNotificationAccessEnabled(Context context) {
        String flat = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(flat)) return false;
        ComponentName cn = new ComponentName(context, MediaNotificationListener.class);
        return flat.contains(cn.flattenToString());
    }

    public static void registerListener(Context context, MediaUpdateListener listener) {
        sListener = listener;
        if (!isNotificationAccessEnabled(context)) {
            notifyEmpty();
            return;
        }
        try {
            if (sSessionManager == null) {
                sSessionManager = (MediaSessionManager) context.getApplicationContext().getSystemService(Context.MEDIA_SESSION_SERVICE);
            }
            if (sSessionManager == null) return;

            ComponentName comp = new ComponentName(context.getApplicationContext(), MediaNotificationListener.class);
            if (sSessionsChangedListener == null) {
                sSessionsChangedListener = controllers -> pickActiveController(controllers);
                sSessionManager.addOnActiveSessionsChangedListener(sSessionsChangedListener, comp);
            }
            List<MediaController> controllers = sSessionManager.getActiveSessions(comp);
            pickActiveController(controllers);
        } catch (SecurityException e) {
            notifyEmpty();
        }
    }

    public static void unregisterListener() {
        sListener = null;
    }

    public static void registerNavListener(NavUpdateListener listener) {
        sNavListener = listener;
        if (sNavListener != null) {
            sNavListener.onNavigationChanged(sLastNavInfo);
        }
    }

    public static void unregisterNavListener() {
        sNavListener = null;
    }

    private static void pickActiveController(List<MediaController> controllers) {
        MediaController chosen = null;
        if (controllers != null && !controllers.isEmpty()) {
            for (MediaController mc : controllers) {
                PlaybackState ps = mc.getPlaybackState();
                if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) {
                    chosen = mc;
                    break;
                }
            }
            if (chosen == null) {
                chosen = controllers.get(0);
            }
        }

        if (sActiveController != null && sActiveController != chosen) {
            try {
                sActiveController.unregisterCallback(CONTROLLER_CALLBACK);
            } catch (Exception ignored) {
            }
        }
        sActiveController = chosen;
        if (sActiveController != null) {
            try {
                sActiveController.registerCallback(CONTROLLER_CALLBACK);
            } catch (Exception ignored) {
            }
            notifyCurrentController();
        } else {
            notifyEmpty();
        }
    }

    public static void refreshCurrent() {
        if (sActiveController != null) {
            notifyCurrentController();
        }
    }

    private static void notifyCurrentController() {
        if (sListener == null) return;
        if (sActiveController == null) {
            notifyEmpty();
            return;
        }
        MediaInfo info = new MediaInfo();
        info.packageName = sActiveController.getPackageName();

        MediaMetadata meta = sActiveController.getMetadata();
        if (meta != null) {
            String t = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
            String a = meta.getString(MediaMetadata.METADATA_KEY_ARTIST);
            if (TextUtils.isEmpty(a)) a = meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
            if (!TextUtils.isEmpty(t)) info.title = t;
            if (!TextUtils.isEmpty(a)) info.artist = a;
            info.durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION);

            Bitmap art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (art == null) art = meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
            info.albumArt = art;
        }

        PlaybackState state = sActiveController.getPlaybackState();
        if (state != null) {
            info.isPlaying = state.getState() == PlaybackState.STATE_PLAYING;
            long pos = state.getPosition();
            if (info.isPlaying && state.getLastPositionUpdateTime() > 0) {
                long elapsed = android.os.SystemClock.elapsedRealtime() - state.getLastPositionUpdateTime();
                pos += (long) (elapsed * state.getPlaybackSpeed());
            }
            info.positionMs = Math.max(0L, pos);
        }

        sListener.onMediaChanged(info);
    }

    private static void notifyEmpty() {
        if (sListener != null) {
            sListener.onMediaChanged(new MediaInfo());
        }
    }

    public static void playPause() {
        if (sActiveController == null) return;
        PlaybackState state = sActiveController.getPlaybackState();
        MediaController.TransportControls tc = sActiveController.getTransportControls();
        if (state != null && state.getState() == PlaybackState.STATE_PLAYING) {
            tc.pause();
        } else {
            tc.play();
        }
    }

    public static void skipNext() {
        if (sActiveController != null) {
            sActiveController.getTransportControls().skipToNext();
        }
    }

    public static void skipPrevious() {
        if (sActiveController != null) {
            sActiveController.getTransportControls().skipToPrevious();
        }
    }

    public static String getActivePackageName() {
        return sActiveController != null ? sActiveController.getPackageName() : null;
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        try {
            StatusBarNotification[] active = getActiveNotifications();
            if (active != null) {
                for (StatusBarNotification sbn : active) {
                    if ("com.google.android.apps.maps".equals(sbn.getPackageName())) {
                        handleMapsNotification(sbn);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn != null && "com.google.android.apps.maps".equals(sbn.getPackageName())) {
            handleMapsNotification(sbn);
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null && "com.google.android.apps.maps".equals(sbn.getPackageName())) {
            Notification n = sbn.getNotification();
            if (n != null && Notification.CATEGORY_NAVIGATION.equals(n.category)) {
                sLastNavInfo = new NavInfo();
                if (sNavListener != null) {
                    sNavListener.onNavigationChanged(sLastNavInfo);
                }
            }
        }
    }

    private void handleMapsNotification(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        if (n == null || n.extras == null) return;
        // Only treat ongoing navigation notifications as turn-by-turn
        boolean isNav = Notification.CATEGORY_NAVIGATION.equals(n.category)
                || (n.flags & Notification.FLAG_ONGOING_EVENT) != 0;
        if (!isNav) return;

        Bundle ex = n.extras;
        CharSequence titleCs = ex.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textCs = ex.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence subCs = ex.getCharSequence(Notification.EXTRA_SUB_TEXT);
        CharSequence bigCs = ex.getCharSequence(Notification.EXTRA_BIG_TEXT);

        String title = titleCs != null ? titleCs.toString().trim() : "";
        String text = textCs != null ? textCs.toString().trim() : "";
        String sub = subCs != null ? subCs.toString().trim() : "";
        if (text.isEmpty() && bigCs != null) text = bigCs.toString().trim();

        if (title.isEmpty() && text.isEmpty()) return;

        NavInfo info = new NavInfo();
        info.active = true;
        info.instruction = !title.isEmpty() ? title : text;
        info.distanceOrRoad = !title.isEmpty() ? text : "";
        info.eta = sub;

        try {
            Icon largeIcon = n.getLargeIcon();
            if (largeIcon != null) {
                Drawable d = largeIcon.loadDrawable(this);
                info.icon = drawableToBitmap(d);
            }
        } catch (Exception ignored) {
        }

        sLastNavInfo = info;
        if (sNavListener != null) {
            sNavListener.onNavigationChanged(info);
        }
    }

    private Bitmap drawableToBitmap(Drawable drawable) {
        if (drawable == null) return null;
        if (drawable instanceof BitmapDrawable) {
            return ((BitmapDrawable) drawable).getBitmap();
        }
        int w = Math.max(1, drawable.getIntrinsicWidth());
        int h = Math.max(1, drawable.getIntrinsicHeight());
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawable.setBounds(0, 0, c.getWidth(), c.getHeight());
        drawable.draw(c);
        return bmp;
    }
}
