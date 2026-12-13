package com.carvinyl.player;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.util.Base64;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class MediaBridgeService extends NotificationListenerService {

    public interface Listener {
        void onExternalMediaChanged(JSONObject state);
    }

    private static volatile MediaBridgeService instance;
    private static volatile Listener uiListener;

    private MediaSessionManager sessionManager;
    private MediaController activeController;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String cachedArtKey = "";
    private String cachedArtUrl = "";

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            controllers -> pickController(controllers);

    private final MediaController.Callback controllerCallback = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            emitCurrent();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            emitCurrent();
        }

        @Override
        public void onSessionDestroyed() {
            refreshSessions();
        }
    };

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (activeController != null) {
                PlaybackState st = activeController.getPlaybackState();
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                    emitCurrent();
                }
            }
            handler.postDelayed(this, 800);
        }
    };

    public static void setUiListener(Listener listener) {
        uiListener = listener;
        MediaBridgeService svc = instance;
        if (svc != null && listener != null) {
            svc.handler.post(svc::emitCurrent);
        }
    }

    public static boolean isNotificationAccessEnabled(Context context) {
        String flat = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        if (flat == null || flat.isEmpty()) return false;
        ComponentName cn = new ComponentName(context, MediaBridgeService.class);
        return flat.contains(cn.flattenToString()) || flat.contains(context.getPackageName());
    }

    public static JSONObject getSnapshot(Context context) {
        MediaBridgeService svc = instance;
        if (svc != null) {
            return svc.buildSnapshot(context);
        }
        return emptySnapshot(isNotificationAccessEnabled(context));
    }

    public static void sendCommand(String action, double seekSeconds) {
        MediaBridgeService svc = instance;
        if (svc == null) return;
        svc.handler.post(() -> svc.executeCommand(action, seekSeconds));
    }

    public static void triggerRefresh() {
        MediaBridgeService svc = instance;
        if (svc != null) {
            svc.handler.post(svc::refreshSessions);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        handler.postDelayed(ticker, 800);
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        setupSessionManager();
        refreshSessions();
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        detachController();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(ticker);
        detachController();
        if (sessionManager != null) {
            try {
                sessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
            } catch (Exception ignored) {
            }
        }
        if (instance == this) instance = null;
        super.onDestroy();
    }

    private void setupSessionManager() {
        if (sessionManager != null) return;
        try {
            sessionManager = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (sessionManager != null) {
                ComponentName cn = new ComponentName(this, MediaBridgeService.class);
                sessionManager.addOnActiveSessionsChangedListener(sessionsListener, cn, handler);
            }
        } catch (SecurityException ignored) {
        }
    }

    private void refreshSessions() {
        if (sessionManager == null) setupSessionManager();
        if (sessionManager == null) {
            emitCurrent();
            return;
        }
        try {
            ComponentName cn = new ComponentName(this, MediaBridgeService.class);
            List<MediaController> list = sessionManager.getActiveSessions(cn);
            pickController(list);
        } catch (SecurityException e) {
            detachController();
            emitCurrent();
        }
    }

    private void pickController(List<MediaController> controllers) {
        List<MediaController> external = new ArrayList<>();
        String selfPkg = getPackageName();
        if (controllers != null) {
            for (MediaController c : controllers) {
                if (c == null) continue;
                String pkg = c.getPackageName();
                if (selfPkg.equals(pkg)) continue;
                external.add(c);
            }
        }

        MediaController chosen = null;
        for (MediaController c : external) {
            PlaybackState st = c.getPlaybackState();
            if (st != null && st.getState() == PlaybackState.STATE_PLAYING && hasTitle(c)) {
                chosen = c;
                break;
            }
        }
        if (chosen == null) {
            for (MediaController c : external) {
                PlaybackState st = c.getPlaybackState();
                int s = st != null ? st.getState() : PlaybackState.STATE_NONE;
                if ((s == PlaybackState.STATE_PAUSED || s == PlaybackState.STATE_BUFFERING || s == PlaybackState.STATE_PLAYING) && hasTitle(c)) {
                    chosen = c;
                    break;
                }
            }
        }

        if (activeController != chosen) {
            detachController();
            activeController = chosen;
            if (activeController != null) {
                activeController.registerCallback(controllerCallback, handler);
            }
        }
        emitCurrent();
    }

    private boolean hasTitle(MediaController c) {
        MediaMetadata m = c.getMetadata();
        if (m == null) return false;
        String t = m.getString(MediaMetadata.METADATA_KEY_TITLE);
        return t != null && !t.trim().isEmpty();
    }

    private void detachController() {
        if (activeController != null) {
            try {
                activeController.unregisterCallback(controllerCallback);
            } catch (Exception ignored) {
            }
            activeController = null;
        }
    }

    private void executeCommand(String action, double seekSeconds) {
        MediaController c = activeController;
        if (c == null) return;
        MediaController.TransportControls tc = c.getTransportControls();
        if (tc == null) return;
        PlaybackState st = c.getPlaybackState();
        switch (action) {
            case "playPause":
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                    tc.pause();
                } else {
                    tc.play();
                }
                break;
            case "next":
                tc.skipToNext();
                break;
            case "prev":
                tc.skipToPrevious();
                break;
            case "seek":
                tc.seekTo(Math.max(0L, Math.round(seekSeconds * 1000.0)));
                break;
        }
        handler.postDelayed(this::emitCurrent, 150);
    }

    private void emitCurrent() {
        Listener listener = uiListener;
        if (listener != null) {
            listener.onExternalMediaChanged(buildSnapshot(this));
        }
    }

    private JSONObject buildSnapshot(Context context) {
        boolean perm = isNotificationAccessEnabled(context);
        MediaController c = activeController;
        if (c == null) {
            return emptySnapshot(perm);
        }
        MediaMetadata meta = c.getMetadata();
        PlaybackState state = c.getPlaybackState();
        if (meta == null || state == null) {
            return emptySnapshot(perm);
        }
        int pb = state.getState();
        if (pb == PlaybackState.STATE_NONE || pb == PlaybackState.STATE_STOPPED) {
            return emptySnapshot(perm);
        }

        String title = safeStr(meta.getString(MediaMetadata.METADATA_KEY_TITLE));
        if (title.isEmpty()) {
            return emptySnapshot(perm);
        }
        String artist = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ARTIST));
        if (artist.isEmpty()) artist = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST));
        if (artist.isEmpty()) artist = "Unknown Artist";
        String album = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ALBUM));

        long durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION);
        double durationSec = durationMs > 0 ? durationMs / 1000.0 : 0.0;

        long rawPos = state.getPosition();
        if (rawPos < 0) rawPos = 0;
        if (pb == PlaybackState.STATE_PLAYING && state.getLastPositionUpdateTime() > 0) {
            long elapsed = Math.max(0L, SystemClock.elapsedRealtime() - state.getLastPositionUpdateTime());
            float speed = state.getPlaybackSpeed() > 0 ? state.getPlaybackSpeed() : 1.0f;
            rawPos += Math.round(elapsed * speed);
        }
        double positionSec = rawPos / 1000.0;
        if (durationSec > 0 && positionSec > durationSec) {
            positionSec = durationSec;
        }

        String pkg = c.getPackageName();
        String artUrl = resolveArtwork(context, pkg, title, artist, album, meta);
        boolean canSeek = (state.getActions() & PlaybackState.ACTION_SEEK_TO) != 0 || durationSec > 0;

        JSONObject obj = new JSONObject();
        try {
            obj.put("hasPermission", perm);
            obj.put("active", true);
            obj.put("sourcePackage", pkg);
            obj.put("sourceName", friendlyAppName(context, pkg));
            obj.put("title", title);
            obj.put("artist", artist);
            obj.put("album", album);
            obj.put("isPlaying", pb == PlaybackState.STATE_PLAYING);
            obj.put("position", positionSec);
            obj.put("duration", durationSec);
            obj.put("canSeek", canSeek);
            obj.put("artworkUrl", artUrl);
        } catch (Exception ignored) {
        }
        return obj;
    }

    private String resolveArtwork(Context context, String pkg, String title, String artist, String album, MediaMetadata meta) {
        String key = pkg + "|" + title + "|" + artist + "|" + album;
        if (key.equals(cachedArtKey) && !cachedArtUrl.isEmpty()) {
            return cachedArtUrl;
        }
        String result = "";
        Bitmap bmp = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (bmp == null) bmp = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (bmp != null) {
            result = encodeBitmap(bmp);
        } else {
            String uriStr = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI));
            if (uriStr.isEmpty()) uriStr = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ART_URI));
            if (uriStr.startsWith("https://") || uriStr.startsWith("http://")) {
                result = uriStr;
            } else if (uriStr.startsWith("content://") || uriStr.startsWith("file://")) {
                try (InputStream is = context.getContentResolver().openInputStream(Uri.parse(uriStr))) {
                    if (is != null) {
                        Bitmap decoded = BitmapFactory.decodeStream(is);
                        if (decoded != null) {
                            result = encodeBitmap(decoded);
                            decoded.recycle();
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }
        cachedArtKey = key;
        cachedArtUrl = result;
        return result;
    }

    private static String encodeBitmap(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int maxDim = 480;
        Bitmap scaled = bmp;
        if (w > maxDim || h > maxDim) {
            float scale = Math.min((float) maxDim / w, (float) maxDim / h);
            scaled = Bitmap.createScaledBitmap(bmp, Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), true);
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos);
        if (scaled != bmp) scaled.recycle();
        return "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
    }

    private static String friendlyAppName(Context context, String pkg) {
        if (pkg == null) return "Player";
        String low = pkg.toLowerCase();
        if (low.contains("tidal")) return "TIDAL";
        if (low.contains("opentune")) return "OpenTune";
        if (low.contains("spotify")) return "Spotify";
        if (low.contains("youtube.music")) return "YouTube Music";
        if (low.contains("apple.android.music")) return "Apple Music";
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence label = pm.getApplicationLabel(ai);
            if (label != null && label.length() > 0) return label.toString();
        } catch (Exception ignored) {
        }
        return pkg;
    }

    private static JSONObject emptySnapshot(boolean hasPerm) {
        JSONObject obj = new JSONObject();
        try {
            obj.put("hasPermission", hasPerm);
            obj.put("active", false);
        } catch (Exception ignored) {
        }
        return obj;
    }

    private static String safeStr(String s) {
        return s == null ? "" : s.trim();
    }
}
