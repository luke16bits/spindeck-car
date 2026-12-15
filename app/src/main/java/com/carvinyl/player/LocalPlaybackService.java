package com.carvinyl.player;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LocalPlaybackService extends Service {

    public interface Listener {
        void onLocalPlaybackChanged(JSONObject state);
    }

    private static final String TAG = "SpinDeckPlayback";
    private static final String CHANNEL_ID = "spindeck_playback";
    private static final int NOTIF_ID = 4701;
    private static final String RESUME_FILE = "last_playback.json";
    private static final Object RESUME_LOCK = new Object();
    private static JSONObject cachedResumeJson;

    private static volatile LocalPlaybackService instance;
    private static volatile Listener uiListener;
    private long lastResumeSaveMs = 0L;

    private MediaPlayer player;
    private ParcelFileDescriptor activePfd;
    private MediaSession mediaSession;
    private AudioManager audioManager;
    private AudioFocusRequest focusRequest;
    private TidalService tidalService;
    private YouTubeMusicService ytmService;
    private SpotifyService spotifyService;
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private JSONObject currentAlbum;
    private JSONArray currentTracks = new JSONArray();
    private int currentIndex = 0;
    private int loadGeneration = 0;
    private boolean isPlaying = false;
    private boolean isPrepared = false;
    private boolean isBufferingTrack = false;
    private float pitchFactor = 1.0f;
    private long pendingSeekMs = 0L;
    private static volatile boolean autoAdvanceAlbum = true;
    private String lastError = "";
    private String currentCoverUrl = "";
    private String sourceLabel = "Local SD";

    public interface YtmWebBridge {
        void load(int gen, String videoId, long seekMs, float pitch);
        void play();
        void pause();
        void seekTo(long ms);
        void setPitch(float pitch);
        void stop();
    }

    private static volatile YtmWebBridge ytmWebBridge;
    private boolean isYtmWebMode = false;
    private boolean isYtmUserPaused = false;
    private long ytmWebPosMs = 0L;
    private long ytmWebDurMs = 0L;
    private int ytmWebGen = 0;

    private final Runnable idleCacheCleanup = () -> bgExecutor.execute(() -> {
        if (isPlaying) return;
        try {
            File cache = getCacheDir();
            File[] list = cache.listFiles();
            if (list != null) {
                for (File f : list) {
                    String n = f.getName();
                    if (n.startsWith("ytm") && (n.endsWith(".m4a") || n.endsWith(".part"))) {
                        f.delete();
                    }
                }
            }
            // Keep album_covers cache under 20 MB by trimming oldest
            File covDir = new File(cache, "album_covers");
            File[] covs = covDir.listFiles();
            if (covs != null && covs.length > 60) {
                java.util.Arrays.sort(covs, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
                for (int i = 0; i < covs.length - 60; i++) covs[i].delete();
            }
        } catch (Exception ignored) {
        }
        if (isYtmWebMode && !isPlaying && ytmWebBridge != null) {
            ytmWebBridge.stop();
        }
    });

    private void scheduleIdleCacheCleanup() {
        handler.removeCallbacks(idleCacheCleanup);
        handler.postDelayed(idleCacheCleanup, 3 * 60 * 1000L);
    }

    private void cancelIdleCacheCleanup() {
        handler.removeCallbacks(idleCacheCleanup);
    }

    private void prefetchNextTrackIfStreaming() {
        if (currentIndex + 1 >= currentTracks.length()) return;
        JSONObject next = currentTracks.optJSONObject(currentIndex + 1);
        if (next == null) return;
        String nextTidalId = next.optString("tidalTrackId");
        if (!nextTidalId.isEmpty()) {
            bgExecutor.execute(() -> tidalService.prefetchStreamUrl(nextTidalId));
        }
    }

    public static void setYtmWebBridge(YtmWebBridge b) {
        ytmWebBridge = b;
    }

    public static void reportYtmWebTick(int gen, long posMs, long durMs, boolean playing, boolean ended) {
        LocalPlaybackService svc = instance;
        if (svc == null) return;
        svc.handler.post(() -> {
            if (!svc.isYtmWebMode || gen != svc.ytmWebGen) return;
            if (svc.isYtmUserPaused) {
                if (playing && ytmWebBridge != null) ytmWebBridge.pause();
                svc.isPlaying = false;
                svc.isBufferingTrack = false;
                svc.emitState();
                return;
            }
            svc.ytmWebPosMs = Math.max(0L, posMs);
            if (durMs > 0) svc.ytmWebDurMs = durMs;
            boolean stateChanged = (svc.isPlaying != playing) || !svc.isPrepared || svc.isBufferingTrack;
            svc.isPrepared = true;
            svc.isBufferingTrack = false;
            svc.isPlaying = playing;
            if (ended) {
                svc.handleTrackCompleted();
                return;
            }
            if (stateChanged) {
                svc.updateSystemSession();
            }
            svc.emitState();
        });
    }

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (isPlaying && player != null && isPrepared) {
                emitState();
                long now = System.currentTimeMillis();
                if (now - lastResumeSaveMs >= 5000L) {
                    lastResumeSaveMs = now;
                    saveResumeStateAsync();
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    private final AudioManager.OnAudioFocusChangeListener focusListener = focusChange -> {
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS || focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            pauseInternal();
        } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            if (player != null && isPrepared) {
                try {
                    player.setVolume(0.25f, 0.25f);
                } catch (Exception ignored) {
                }
            }
        } else if (focusChange == AudioManager.AUDIOFOCUS_GAIN) {
            if (player != null && isPrepared) {
                try {
                    player.setVolume(1.0f, 1.0f);
                } catch (Exception ignored) {
                }
            }
        }
    };

    public static void setUiListener(Listener listener) {
        uiListener = listener;
        LocalPlaybackService svc = instance;
        if (svc != null && listener != null) {
            svc.handler.post(svc::emitState);
        }
    }

    public static JSONObject getSnapshot(Context ctx) {
        LocalPlaybackService svc = instance;
        if (svc != null) {
            return svc.buildSnapshot();
        }
        return buildRestoredSnapshot(ctx);
    }

    public static void flushResumeState() {
        LocalPlaybackService svc = instance;
        if (svc != null) {
            svc.handler.post(svc::saveResumeStateSync);
        }
    }

    public static float getPitchFactor() {
        LocalPlaybackService svc = instance;
        return svc != null ? svc.pitchFactor : 1.0f;
    }

    public static void playAlbum(Context ctx, JSONObject album, int trackIndex, String coverDataUrl, String label) {
        playAlbumAtMs(ctx, album, trackIndex, 0L, coverDataUrl, label);
    }

    public static void playAlbumAtMs(Context ctx, JSONObject album, int trackIndex, long seekMs, String coverDataUrl, String label) {
        Intent i = new Intent(ctx, LocalPlaybackService.class);
        if (Build.VERSION.SDK_INT >= 26) {
            ctx.startForegroundService(i);
        } else {
            ctx.startService(i);
        }
        LocalPlaybackService svc = instance;
        if (svc != null) {
            svc.handler.post(() -> svc.startAlbum(album, trackIndex, seekMs, coverDataUrl, label));
        } else {
            pendingAlbum = album;
            pendingIndex = trackIndex;
            pendingSeekOnStartMs = seekMs;
            pendingCover = coverDataUrl;
            pendingLabel = label;
        }
    }

    public static void setAutoAdvanceAlbum(boolean enabled) {
        autoAdvanceAlbum = enabled;
    }

    public static boolean isServicePlaying() {
        LocalPlaybackService svc = instance;
        return svc != null && svc.isPlaying;
    }

    public static void setPitch(float speed) {
        float clamped = Math.max(0.90f, Math.min(1.10f, speed));
        LocalPlaybackService svc = instance;
        if (svc != null) {
            svc.handler.post(() -> svc.applyPitch(clamped));
        }
    }

    public static void control(Context ctx, String action, double seekSeconds) {
        LocalPlaybackService svc = instance;
        if (svc == null) {
            handleControlFromResume(ctx, action, seekSeconds);
            return;
        }
        svc.handler.post(() -> {
            switch (action) {
                case "playPause":
                    svc.togglePlayPause();
                    break;
                case "next":
                    svc.nextTrack();
                    break;
                case "prev":
                    svc.prevTrack();
                    break;
                case "seek":
                    svc.seekToMs(Math.round(seekSeconds * 1000.0));
                    break;
                case "playIndex": {
                    int idx = (int) Math.round(seekSeconds);
                    if (svc.currentTracks.length() > 0 && idx >= 0 && idx < svc.currentTracks.length()) {
                        svc.currentIndex = idx;
                        svc.pendingSeekMs = 0L;
                        svc.playCurrentTrack();
                    }
                    break;
                }
                case "stop":
                    svc.stopLocal();
                    break;
            }
        });
    }

    private static JSONObject pendingAlbum;
    private static int pendingIndex = 0;
    private static long pendingSeekOnStartMs = 0L;
    private static String pendingCover = "";
    private static String pendingLabel = "Local SD";

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        tidalService = new TidalService(this);
        ytmService = new YouTubeMusicService(this);
        spotifyService = new SpotifyService(this);
        createChannel();

        mediaSession = new MediaSession(this, "SpinDeckLocal");
        mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                resumeInternal();
            }

            @Override
            public void onPause() {
                pauseInternal();
            }

            @Override
            public void onSkipToNext() {
                nextTrack();
            }

            @Override
            public void onSkipToPrevious() {
                prevTrack();
            }

            @Override
            public void onSeekTo(long pos) {
                seekToMs(pos);
            }

            @Override
            public void onStop() {
                stopLocal();
            }
        });
        mediaSession.setActive(true);
        AmbientAudioEngine.initFromPrefs(this);
        handler.postDelayed(ticker, 1000);

        if (pendingAlbum != null) {
            JSONObject a = pendingAlbum;
            int idx = pendingIndex;
            long seekMs = pendingSeekOnStartMs;
            String cov = pendingCover;
            String lbl = pendingLabel;
            pendingAlbum = null;
            pendingSeekOnStartMs = 0L;
            handler.post(() -> startAlbum(a, idx, seekMs, cov, lbl));
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!isPlaying && currentAlbum == null) {
            startForeground(NOTIF_ID, buildNotification("SpinDeck", "Pronto"));
        }
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        saveResumeStateSync();
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        saveResumeStateSync();
        handler.removeCallbacks(ticker);
        bgExecutor.shutdownNow();
        releasePlayer();
        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
        }
        abandonFocus();
        AmbientAudioEngine.setPlaybackActive(this, false);
        AmbientAudioEngine.releaseAll();
        if (instance == this) instance = null;
        super.onDestroy();
    }

    private void startAlbum(JSONObject album, int index, long seekMs, String coverUrl, String label) {
        if (album == null) return;
        currentAlbum = album;
        currentTracks = album.optJSONArray("tracks");
        if (currentTracks == null || currentTracks.length() == 0) return;
        currentCoverUrl = coverUrl != null ? coverUrl : "";
        sourceLabel = (label != null && !label.isEmpty()) ? label : "Local SD";
        currentIndex = Math.max(0, Math.min(index, currentTracks.length() - 1));
        pendingSeekMs = Math.max(0L, seekMs);
        saveResumeStateAsync();
        playCurrentTrack();
    }

    private void playCurrentTrack() {
        cancelIdleCacheCleanup();
        if (currentTracks == null || currentIndex < 0 || currentIndex >= currentTracks.length()) return;
        JSONObject track = currentTracks.optJSONObject(currentIndex);
        if (track == null) return;

        final int gen = ++loadGeneration;
        releasePlayer();
        lastError = "";
        isPrepared = false;
        isPlaying = false;
        isBufferingTrack = true;
        saveResumeStateAsync();

        String tidalTrackId = track.optString("tidalTrackId");
        String ytmVideoId = track.optString("ytmVideoId");
        String spotifyTrackId = track.optString("spotifyTrackId");
        String uriStr = track.optString("uri");

        if (!spotifyTrackId.isEmpty() && ytmVideoId.isEmpty()) {
            updateSystemSession();
            emitState();
            bgExecutor.execute(() -> {
                try {
                    String resolvedVid = spotifyService.resolveFallbackYtmVideoId(
                            ytmService, track.optString("title"), track.optString("artist"));
                    track.put("ytmVideoId", resolvedVid);
                    handler.post(() -> {
                        if (gen != loadGeneration) return;
                        YtmWebBridge wb = ytmWebBridge;
                        if (wb != null) {
                            abandonFocus();
                            isYtmWebMode = true;
                            isYtmUserPaused = false;
                            ytmWebGen++;
                            final int webGen = ytmWebGen;
                            ytmWebPosMs = pendingSeekMs;
                            ytmWebDurMs = Math.round(track.optDouble("durationSec", 0) * 1000.0);
                            updateSystemSession();
                            emitState();
                            wb.load(webGen, resolvedVid, pendingSeekMs, pitchFactor);
                        }
                    });
                } catch (Exception e) {
                    handler.post(() -> {
                        if (gen == loadGeneration) {
                            isBufferingTrack = false;
                            lastError = e.getMessage() != null ? e.getMessage() : "Erro ao tocar faixa do Spotify";
                            emitState();
                        }
                    });
                }
            });
            return;
        }

        if (!tidalTrackId.isEmpty()) {
            requestFocus();
            updateSystemSession();
            emitState();
            bgExecutor.execute(() -> {
                try {
                    String streamUrl = tidalService.resolveStreamUrl(tidalTrackId);
                    handler.post(() -> {
                        if (gen == loadGeneration) {
                            openAndPrepareSource(streamUrl, true, null);
                        }
                    });
                } catch (Exception e) {
                    handler.post(() -> {
                        if (gen == loadGeneration) {
                            isBufferingTrack = false;
                            lastError = e.getMessage() != null ? e.getMessage() : "Erro ao carregar stream TIDAL";
                            emitState();
                        }
                    });
                }
            });
            return;
        }

        if (!ytmVideoId.isEmpty()) {
            YtmWebBridge wb = ytmWebBridge;
            if (wb != null) {
                abandonFocus();
                isYtmWebMode = true;
                isYtmUserPaused = false;
                ytmWebGen++;
                final int webGen = ytmWebGen;
                ytmWebPosMs = pendingSeekMs;
                ytmWebDurMs = Math.round(track.optDouble("durationSec", 0) * 1000.0);
                updateSystemSession();
                emitState();
                wb.load(webGen, ytmVideoId, pendingSeekMs, pitchFactor);
                return;
            }
            updateSystemSession();
            emitState();
            bgExecutor.execute(() -> {
                try {
                    String streamUrl = ytmService.resolveStreamUrl(ytmVideoId);
                    handler.post(() -> {
                        if (gen == loadGeneration) {
                            openAndPrepareSource(streamUrl, true, YouTubeMusicService.IOS_USER_AGENT);
                        }
                    });
                } catch (Exception e) {
                    handler.post(() -> {
                        if (gen == loadGeneration) {
                            isBufferingTrack = false;
                            lastError = e.getMessage() != null ? e.getMessage() : "Erro ao carregar stream YT Music";
                            emitState();
                        }
                    });
                }
            });
            return;
        }

        if (uriStr.isEmpty()) return;
        requestFocus();
        openAndPrepareSource(uriStr, false, null);
    }

    private void openAndPrepareSource(String sourceStr, boolean isHttpStream, String httpUserAgent) {
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build());

            if (isHttpStream) {
                if (httpUserAgent != null && !httpUserAgent.isEmpty()) {
                    Map<String, String> hdrs = new HashMap<>();
                    hdrs.put("User-Agent", httpUserAgent);
                    player.setDataSource(this, Uri.parse(sourceStr), hdrs);
                } else {
                    player.setDataSource(sourceStr);
                }
            } else {
                Uri uri = Uri.parse(sourceStr);
                File directFile = resolveSafFile(uri);
                if (directFile != null && directFile.canRead()) {
                    try (FileInputStream fis = new FileInputStream(directFile)) {
                        player.setDataSource(fis.getFD());
                    }
                } else if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
                    try (FileInputStream fis = new FileInputStream(uri.getPath())) {
                        player.setDataSource(fis.getFD());
                    }
                } else if ("content".equals(uri.getScheme())) {
                    activePfd = getContentResolver().openFileDescriptor(uri, "r");
                    if (activePfd == null) {
                        throw new IllegalStateException("Não foi possível abrir o arquivo de áudio.");
                    }
                    player.setDataSource(activePfd.getFileDescriptor());
                } else {
                    player.setDataSource(this, uri);
                }
            }

            player.setOnPreparedListener(mp -> {
                isPrepared = true;
                isBufferingTrack = false;
                try {
                    if (pendingSeekMs > 0L) {
                        int d = mp.getDuration();
                        long target = d > 0 ? Math.min(pendingSeekMs, Math.max(0, d - 500L)) : pendingSeekMs;
                        mp.seekTo((int) target);
                    }
                    pendingSeekMs = 0L;
                    applyPlaybackParams(mp);
                    mp.start();
                    isPlaying = true;
                } catch (Exception e) {
                    lastError = "Falha ao iniciar reprodução: " + e.getMessage();
                    isPlaying = false;
                }
                updateSystemSession();
                emitState();
                saveResumeStateAsync();
                prefetchNextTrackIfStreaming();
            });
            player.setOnCompletionListener(mp -> handleTrackCompleted());
            player.setOnErrorListener((mp, what, extra) -> {
                Log.e(TAG, "MediaPlayer error what=" + what + " extra=" + extra + " src=" + sourceStr);
                isPrepared = false;
                isPlaying = false;
                lastError = "Erro de áudio (" + what + "/" + extra + ")";
                emitState();
                return true;
            });

            updateSystemSession();
            emitState();
            player.prepareAsync();
        } catch (Exception e) {
            Log.e(TAG, "Failed to open audio src=" + sourceStr, e);
            releasePlayer();
            isPrepared = false;
            isPlaying = false;
            lastError = "Erro ao abrir faixa: " + e.getMessage();
            emitState();
        }
    }

    private void handleTrackCompleted() {
        if (currentIndex + 1 < currentTracks.length()) {
            currentIndex++;
            pendingSeekMs = 0L;
            playCurrentTrack();
        } else if (autoAdvanceAlbum && currentAlbum != null && !"tidal-queue".equals(currentAlbum.optString("id")) && !"ytm-queue".equals(currentAlbum.optString("id")) && !"spotify-queue".equals(currentAlbum.optString("id"))) {
            LocalLibraryManager lm = new LocalLibraryManager(this);
            JSONObject nextAlb = lm.findNextAlbum(currentAlbum.optString("id"));
            if (nextAlb != null) {
                String nextCover = lm.getCoverDataUrl(nextAlb.optString("id"));
                startAlbum(nextAlb, 0, 0L, nextCover, "Local SD");
                return;
            }
            isPlaying = false;
            updateSystemSession();
            emitState();
        } else {
            isPlaying = false;
            updateSystemSession();
            emitState();
        }
    }

    private void applyPitch(float speed) {
        pitchFactor = speed;
        if (isYtmWebMode && ytmWebBridge != null) {
            ytmWebBridge.setPitch(pitchFactor);
        } else if (player != null && isPrepared) {
            applyPlaybackParams(player);
        }
        updateSystemSession();
        emitState();
    }

    private void applyPlaybackParams(MediaPlayer mp) {
        if (Build.VERSION.SDK_INT < 23) return;
        try {
            PlaybackParams pp = mp.getPlaybackParams();
            pp.setSpeed(pitchFactor);
            pp.setPitch(pitchFactor);
            mp.setPlaybackParams(pp);
        } catch (Throwable ignored) {
        }
    }

    private void togglePlayPause() {
        if ((!isYtmWebMode && player == null) || !isPrepared) {
            if (currentTracks.length() > 0) playCurrentTrack();
            return;
        }
        if (isPlaying) pauseInternal();
        else resumeInternal();
    }

    private void pauseInternal() {
        if (isYtmWebMode && ytmWebBridge != null) {
            isYtmUserPaused = true;
            ytmWebBridge.pause();
            isPlaying = false;
            isBufferingTrack = false;
            saveResumeStateSync();
            updateSystemSession();
            emitState();
            scheduleIdleCacheCleanup();
        } else if (player != null && isPrepared && isPlaying) {
            try {
                player.pause();
            } catch (Exception ignored) {
            }
            isPlaying = false;
            isBufferingTrack = false;
            saveResumeStateSync();
            updateSystemSession();
            emitState();
            scheduleIdleCacheCleanup();
        } else if (isBufferingTrack) {
            loadGeneration++;
            isBufferingTrack = false;
            isPlaying = false;
            saveResumeStateSync();
            emitState();
        }
    }

    private void resumeInternal() {
        cancelIdleCacheCleanup();
        if (isYtmWebMode && ytmWebBridge != null) {
            isYtmUserPaused = false;
            ytmWebBridge.play();
            isPlaying = true;
            updateSystemSession();
            emitState();
        } else if (player != null && isPrepared && !isPlaying) {
            requestFocus();
            try {
                applyPlaybackParams(player);
                player.start();
                isPlaying = true;
            } catch (Exception ignored) {
            }
            updateSystemSession();
            emitState();
        }
    }

    private void nextTrack() {
        if (currentTracks.length() == 0) return;
        currentIndex = (currentIndex + 1) % currentTracks.length();
        playCurrentTrack();
    }

    private void prevTrack() {
        if (currentTracks.length() == 0) return;
        if (isYtmWebMode && isPrepared && ytmWebPosMs > 4000) {
            seekToMs(0);
            return;
        }
        if (player != null && isPrepared) {
            try {
                if (player.getCurrentPosition() > 4000) {
                    seekToMs(0);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        currentIndex = (currentIndex - 1 + currentTracks.length()) % currentTracks.length();
        playCurrentTrack();
    }

    private void seekToMs(long ms) {
        if (isYtmWebMode && ytmWebBridge != null) {
            ytmWebPosMs = Math.max(0L, ms);
            ytmWebBridge.seekTo(ytmWebPosMs);
            saveResumeStateAsync();
            updateSystemSession();
            emitState();
            return;
        }
        if (player == null || !isPrepared) return;
        try {
            player.seekTo((int) Math.max(0L, ms));
            saveResumeStateAsync();
            updateSystemSession();
            emitState();
        } catch (Exception ignored) {
        }
    }

    private void stopLocal() {
        saveResumeStateSync();
        loadGeneration++;
        isPlaying = false;
        isPrepared = false;
        isBufferingTrack = false;
        releasePlayer();
        abandonFocus();
        currentAlbum = null;
        currentTracks = new JSONArray();
        updateSystemSession();
        emitState();
        stopForeground(true);
        scheduleIdleCacheCleanup();
        stopSelf();
    }

    private static File resolveSafFile(Uri uri) {
        if (uri == null || !"content".equals(uri.getScheme())) return null;
        if (!"com.android.externalstorage.documents".equals(uri.getAuthority())) return null;
        try {
            String docId = DocumentsContract.getDocumentId(uri);
            int colon = docId.indexOf(':');
            if (colon < 0) return null;
            String vol = docId.substring(0, colon);
            String rel = docId.substring(colon + 1);
            File base = "primary".equalsIgnoreCase(vol)
                    ? Environment.getExternalStorageDirectory()
                    : new File("/storage/" + vol);
            File f = rel.isEmpty() ? base : new File(base, rel);
            return f.exists() ? f : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void releasePlayer() {
        isPrepared = false;
        if (isYtmWebMode && ytmWebBridge != null) {
            ytmWebBridge.stop();
        }
        isYtmWebMode = false;
        if (player != null) {
            try {
                player.reset();
            } catch (Exception ignored) {
            }
            try {
                player.release();
            } catch (Exception ignored) {
            }
            player = null;
        }
        if (activePfd != null) {
            try {
                activePfd.close();
            } catch (Exception ignored) {
            }
            activePfd = null;
        }
    }

    private void requestFocus() {
        if (audioManager == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setOnAudioFocusChangeListener(focusListener)
                    .build();
            audioManager.requestAudioFocus(focusRequest);
        } else {
            audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        }
    }

    private void abandonFocus() {
        if (audioManager == null) return;
        if (Build.VERSION.SDK_INT >= 26 && focusRequest != null) {
            audioManager.abandonAudioFocusRequest(focusRequest);
        } else {
            audioManager.abandonAudioFocus(focusListener);
        }
    }

    private void updateSystemSession() {
        if (mediaSession == null) return;
        JSONObject track = currentTracks.optJSONObject(currentIndex);
        long pos = 0;
        long dur = 0;
        if (isYtmWebMode) {
            pos = ytmWebPosMs;
            dur = ytmWebDurMs;
        } else if (player != null && isPrepared) {
            try {
                pos = Math.max(0, player.getCurrentPosition());
                int d = player.getDuration();
                if (d > 0) dur = d;
            } catch (Exception ignored) {
            }
        }
        PlaybackState state = new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE |
                        PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT |
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO)
                .setState(isPlaying ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, pos, pitchFactor)
                .build();
        mediaSession.setPlaybackState(state);

        if (track != null && currentAlbum != null) {
            String title = track.optString("title");
            String artist = track.optString("artist", currentAlbum.optString("artist"));
            String album = track.optString("album", currentAlbum.optString("title"));
            MediaMetadata.Builder mb = new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, album)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, dur > 0 ? dur : Math.round(track.optDouble("duration", 0) * 1000));
            File covFile = new File(new File(getCacheDir(), "album_covers"), currentAlbum.optString("id") + ".jpg");
            if (covFile.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(covFile.getAbsolutePath());
                if (bmp != null) {
                    mb.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bmp);
                }
            }
            mediaSession.setMetadata(mb.build());
            startForeground(NOTIF_ID, buildNotification(title, artist));
        }
    }

    private void emitState() {
        AmbientAudioEngine.setPlaybackActive(this, isPlaying || isBufferingTrack);
        Listener l = uiListener;
        if (l != null) {
            l.onLocalPlaybackChanged(buildSnapshot());
        }
    }

    private JSONObject buildSnapshot() {
        if (currentAlbum == null || currentTracks.length() == 0) {
            return emptySnapshot();
        }
        JSONObject track = currentTracks.optJSONObject(currentIndex);
        if (track == null) return emptySnapshot();

        double posSec = 0;
        double durSec = track.optDouble("duration", 0);
        if (isYtmWebMode) {
            posSec = Math.max(0, ytmWebPosMs / 1000.0);
            if (ytmWebDurMs > 0) durSec = ytmWebDurMs / 1000.0;
        } else if (player != null && isPrepared) {
            try {
                posSec = Math.max(0, player.getCurrentPosition() / 1000.0);
                int d = player.getDuration();
                if (d > 0) durSec = d / 1000.0;
            } catch (Exception ignored) {
            }
        }

        String art = track.optString("artworkUrl");
        if (art.isEmpty()) art = track.optString("coverUrl");
        if (art.isEmpty()) art = currentCoverUrl;
        String albName = track.optString("album");
        if (albName.isEmpty()) albName = currentAlbum.optString("title");

        JSONObject obj = new JSONObject();
        try {
            obj.put("active", true);
            obj.put("sourceName", sourceLabel);
            obj.put("albumId", currentAlbum.optString("id"));
            obj.put("album", albName);
            obj.put("title", track.optString("title"));
            obj.put("artist", track.optString("artist", currentAlbum.optString("artist")));
            obj.put("artistId", track.optString("artistId", currentAlbum.optString("artistId")));
            obj.put("tidalAlbumId", track.optString("albumId", currentAlbum.optString("tidalAlbumId")));
            obj.put("trackIndex", currentIndex);
            obj.put("tracks", currentTracks);
            obj.put("isPlaying", isPlaying);
            obj.put("loading", isBufferingTrack);
            obj.put("position", posSec);
            obj.put("duration", durSec);
            obj.put("canSeek", isPrepared);
            obj.put("pitch", pitchFactor);
            obj.put("artworkUrl", art);
            obj.put("error", lastError);
        } catch (Exception ignored) {
        }
        return obj;
    }

    private JSONObject createResumePayload() {
        if (currentAlbum == null || currentTracks == null || currentTracks.length() == 0) {
            return null;
        }
        long posMs = pendingSeekMs;
        long durMs = 0L;
        if (isYtmWebMode) {
            posMs = ytmWebPosMs;
            durMs = ytmWebDurMs;
        } else if (player != null && isPrepared) {
            try {
                posMs = Math.max(0L, player.getCurrentPosition());
                int d = player.getDuration();
                if (d > 0) durMs = d;
            } catch (Exception ignored) {
            }
        }
        JSONObject obj = new JSONObject();
        try {
            obj.put("album", currentAlbum);
            obj.put("trackIndex", currentIndex);
            obj.put("positionMs", posMs);
            obj.put("durationMs", durMs);
            obj.put("sourceLabel", sourceLabel);
            obj.put("pitch", pitchFactor);
            if (currentCoverUrl != null && currentCoverUrl.length() < 4096) {
                obj.put("coverUrl", currentCoverUrl);
            }
        } catch (Exception ignored) {
            return null;
        }
        return obj;
    }

    private void saveResumeStateAsync() {
        final JSONObject payload = createResumePayload();
        if (payload == null) return;
        synchronized (RESUME_LOCK) {
            cachedResumeJson = payload;
        }
        lastResumeSaveMs = System.currentTimeMillis();
        bgExecutor.execute(() -> writeResumeFile(this, payload));
    }

    private void saveResumeStateSync() {
        final JSONObject payload = createResumePayload();
        if (payload == null) return;
        synchronized (RESUME_LOCK) {
            cachedResumeJson = payload;
            writeResumeFile(this, payload);
        }
        lastResumeSaveMs = System.currentTimeMillis();
    }

    private static void writeResumeFile(Context ctx, JSONObject payload) {
        synchronized (RESUME_LOCK) {
            try {
                File tmp = new File(ctx.getFilesDir(), RESUME_FILE + ".tmp");
                File target = new File(ctx.getFilesDir(), RESUME_FILE);
                try (FileOutputStream fos = new FileOutputStream(tmp)) {
                    fos.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                }
                if (!tmp.renameTo(target)) {
                    try (FileOutputStream fos = new FileOutputStream(target)) {
                        fos.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                    }
                    tmp.delete();
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static JSONObject loadResumeJson(Context ctx) {
        synchronized (RESUME_LOCK) {
            if (cachedResumeJson != null) return cachedResumeJson;
            if (ctx == null) return null;
            File f = new File(ctx.getFilesDir(), RESUME_FILE);
            if (!f.exists()) return null;
            try (FileInputStream fis = new FileInputStream(f)) {
                byte[] buf = new byte[(int) f.length()];
                int read = fis.read(buf);
                if (read > 0) {
                    cachedResumeJson = new JSONObject(new String(buf, 0, read, StandardCharsets.UTF_8));
                    return cachedResumeJson;
                }
            } catch (Exception ignored) {
            }
            return null;
        }
    }

    private static String resolveSavedCover(Context ctx, JSONObject saved, JSONObject album) {
        String cover = saved.optString("coverUrl", "");
        if (!cover.isEmpty() || ctx == null || album == null) return cover;
        String albumId = album.optString("id", "");
        if (albumId.isEmpty() || "tidal-queue".equals(albumId) || "ytm-queue".equals(albumId) || "spotify-queue".equals(albumId)) return "";
        File cov = new File(new File(ctx.getCacheDir(), "album_covers"), albumId + ".jpg");
        if (!cov.exists()) return "";
        try (FileInputStream fis = new FileInputStream(cov)) {
            byte[] bytes = new byte[(int) cov.length()];
            int read = fis.read(bytes);
            if (read > 0) {
                return "data:image/jpeg;base64," + Base64.encodeToString(bytes, 0, read, Base64.NO_WRAP);
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private static JSONObject buildRestoredSnapshot(Context ctx) {
        JSONObject saved = loadResumeJson(ctx);
        if (saved == null) return emptySnapshot();
        JSONObject album = saved.optJSONObject("album");
        if (album == null) return emptySnapshot();
        JSONArray tracks = album.optJSONArray("tracks");
        if (tracks == null || tracks.length() == 0) return emptySnapshot();

        int idx = Math.max(0, Math.min(saved.optInt("trackIndex", 0), tracks.length() - 1));
        JSONObject track = tracks.optJSONObject(idx);
        if (track == null) return emptySnapshot();

        double posSec = Math.max(0.0, saved.optLong("positionMs", 0L) / 1000.0);
        double durSec = track.optDouble("duration", 0.0);
        long savedDurMs = saved.optLong("durationMs", 0L);
        if (durSec <= 0 && savedDurMs > 0) durSec = savedDurMs / 1000.0;

        String art = track.optString("artworkUrl", "");
        if (art.isEmpty()) art = resolveSavedCover(ctx, saved, album);

        String albName = track.optString("album", "");
        if (albName.isEmpty()) albName = album.optString("title", "");

        JSONObject obj = new JSONObject();
        try {
            obj.put("active", true);
            obj.put("sourceName", saved.optString("sourceLabel", "Local SD"));
            obj.put("albumId", album.optString("id", ""));
            obj.put("album", albName);
            obj.put("title", track.optString("title", ""));
            obj.put("artist", track.optString("artist", album.optString("artist", "")));
            obj.put("trackIndex", idx);
            obj.put("tracks", tracks);
            obj.put("isPlaying", false);
            obj.put("loading", false);
            obj.put("position", posSec);
            obj.put("duration", durSec);
            obj.put("canSeek", true);
            obj.put("pitch", saved.optDouble("pitch", 1.0));
            obj.put("artworkUrl", art);
            obj.put("error", "");
        } catch (Exception ignored) {
            return emptySnapshot();
        }
        return obj;
    }

    private static void handleControlFromResume(Context ctx, String action, double seekSeconds) {
        if (ctx == null || "stop".equals(action)) return;
        JSONObject saved = loadResumeJson(ctx);
        if (saved == null) return;
        JSONObject album = saved.optJSONObject("album");
        if (album == null) return;
        JSONArray tracks = album.optJSONArray("tracks");
        if (tracks == null || tracks.length() == 0) return;

        int len = tracks.length();
        int idx = Math.max(0, Math.min(saved.optInt("trackIndex", 0), len - 1));
        long posMs = Math.max(0L, saved.optLong("positionMs", 0L));
        String label = saved.optString("sourceLabel", "Local SD");
        String cover = resolveSavedCover(ctx, saved, album);

        if ("playPause".equals(action)) {
            new Handler(Looper.getMainLooper()).post(() -> playAlbumAtMs(ctx, album, idx, posMs, cover, label));
        } else if ("next".equals(action)) {
            new Handler(Looper.getMainLooper()).post(() -> playAlbumAtMs(ctx, album, (idx + 1) % len, 0L, cover, label));
        } else if ("prev".equals(action)) {
            int prevIdx = posMs > 4000L ? idx : (idx - 1 + len) % len;
            new Handler(Looper.getMainLooper()).post(() -> playAlbumAtMs(ctx, album, prevIdx, 0L, cover, label));
        } else if ("seek".equals(action)) {
            long targetMs = Math.max(0L, Math.round(seekSeconds * 1000.0));
            new Handler(Looper.getMainLooper()).post(() -> playAlbumAtMs(ctx, album, idx, targetMs, cover, label));
        }
    }

    private static JSONObject emptySnapshot() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("active", false);
            obj.put("pitch", 1.0);
        } catch (Exception ignored) {
        }
        return obj;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "SpinDeck Playback", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String title, String subtitle) {
        Intent launch = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, launch,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        nb.setContentTitle(title)
                .setContentText(subtitle)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(pi)
                .setOngoing(isPlaying);
        if (mediaSession != null) {
            nb.setStyle(new Notification.MediaStyle().setMediaSession(mediaSession.getSessionToken()));
        }
        return nb.build();
    }
}
