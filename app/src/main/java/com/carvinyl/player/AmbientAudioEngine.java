package com.carvinyl.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Native hardware-looped PCM mixer for vinyl needle crackle, rain, and fireplace ambience.
 * Runs via AudioTrack.MODE_STATIC so Chromium WebView AudioFocus changes never mute it.
 */
public final class AmbientAudioEngine {

    private static final int SAMPLE_RATE = 44100;
    private static final String PREFS = "spindeck_prefs";
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();

    private static AudioTrack crackleTrack;
    private static AudioTrack rainTrack;
    private static AudioTrack fireTrack;

    private static int cracklePct = 20;
    private static int rainPct = 0;
    private static int firePct = 0;
    private static boolean playbackActive = false;
    private static boolean previewCrackle = false;
    private static boolean keepExternal = false;
    private static boolean initializedFromPrefs = false;
    private static volatile Context appContext;

    private AmbientAudioEngine() {}

    public static synchronized void initFromPrefs(Context ctx) {
        if (ctx != null && appContext == null) {
            appContext = ctx.getApplicationContext();
        }
        if (initializedFromPrefs || ctx == null) return;
        initializedFromPrefs = true;
        SharedPreferences sp = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        cracklePct = clampPct(sp.getInt("amb_crackle", 20));
        rainPct = clampPct(sp.getInt("amb_rain", 0));
        firePct = clampPct(sp.getInt("amb_fire", 0));
        keepExternal = sp.getBoolean("amb_ext", false);
    }

    public static void setMixer(Context ctx, int crackle, int rain, int fire, boolean preview, boolean external) {
        Context appCtx = ctx.getApplicationContext();
        appContext = appCtx;
        int c = clampPct(crackle);
        int r = clampPct(rain);
        int f = clampPct(fire);
        synchronized (AmbientAudioEngine.class) {
            initializedFromPrefs = true;
            cracklePct = c;
            rainPct = r;
            firePct = f;
            previewCrackle = preview;
            keepExternal = external;
        }
        SharedPreferences sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit()
                .putInt("amb_crackle", c)
                .putInt("amb_rain", r)
                .putInt("amb_fire", f)
                .putBoolean("amb_ext", external)
                .apply();
        scheduleSync();
    }

    public static void setPlaybackActive(Context ctx, boolean playing) {
        initFromPrefs(ctx);
        synchronized (AmbientAudioEngine.class) {
            if (playbackActive == playing) return;
            playbackActive = playing;
        }
        scheduleSync();
    }

    public static void releaseAll() {
        EXEC.execute(() -> {
            synchronized (AmbientAudioEngine.class) {
                releaseTrack(crackleTrack);
                crackleTrack = null;
                releaseTrack(rainTrack);
                rainTrack = null;
                releaseTrack(fireTrack);
                fireTrack = null;
            }
        });
    }

    private static void scheduleSync() {
        EXEC.execute(AmbientAudioEngine::syncNow);
    }

    private static void syncNow() {
        int c, r, f;
        boolean play, prev, ext;
        synchronized (AmbientAudioEngine.class) {
            c = cracklePct;
            r = rainPct;
            f = firePct;
            play = playbackActive;
            prev = previewCrackle;
            ext = keepExternal;
        }

        float cVol = (c > 0 && (play || prev || ext)) ? (float) Math.pow(c / 100.0, 0.95) * 0.85f : 0f;
        float rVol = r > 0 ? (float) Math.pow(r / 100.0, 1.1) * 0.82f : 0f;
        float fVol = f > 0 ? (float) Math.pow(f / 100.0, 1.2) * 0.62f : 0f;

        if (cVol > 0f && crackleTrack == null) {
            short[] pcm = loadPcmAsset("audio/crackle_loop.pcm");
            crackleTrack = createLoopedTrack(pcm != null ? pcm : buildCracklePcm(4));
        }
        if (rVol > 0f && rainTrack == null) {
            short[] pcm = loadPcmAsset("audio/rain_loop.pcm");
            rainTrack = createLoopedTrack(pcm != null ? pcm : buildRainPcm(3));
        }
        if (fVol > 0f && fireTrack == null) {
            fireTrack = createLoopedTrack(buildFirePcm(3));
        }

        applyTrackState(crackleTrack, cVol);
        applyTrackState(rainTrack, rVol);
        applyTrackState(fireTrack, fVol);
    }

    private static void applyTrackState(AudioTrack track, float vol) {
        if (track == null) return;
        try {
            if (vol <= 0.001f) {
                if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                    track.setVolume(0f);
                    track.pause();
                }
            } else {
                track.setVolume(vol);
                if (track.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play();
                }
            }
        } catch (Exception ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private static AudioTrack createLoopedTrack(short[] pcm) {
        try {
            int bytes = pcm.length * 2;
            AudioTrack track;
            if (Build.VERSION.SDK_INT >= 23) {
                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(bytes)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
            } else {
                track = new AudioTrack(
                        AudioManager.STREAM_MUSIC,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bytes,
                        AudioTrack.MODE_STATIC);
            }
            track.write(pcm, 0, pcm.length);
            track.setLoopPoints(0, pcm.length, -1);
            track.setVolume(0f);
            return track;
        } catch (Throwable e) {
            return null;
        }
    }

    private static void releaseTrack(AudioTrack t) {
        if (t == null) return;
        try {
            t.pause();
            t.flush();
            t.release();
        } catch (Exception ignored) {
        }
    }

    private static short[] buildCracklePcm(int seconds) {
        int n = SAMPLE_RATE * seconds;
        float[] f = new float[n];
        Random rng = new Random(1973L);
        double lp = 0, hpPrevX = 0, hpPrevY = 0;
        double popEnv = 0;
        int popSign = 1;
        double popDecay = 0.945;

        for (int i = 0; i < n; i++) {
            double w = rng.nextDouble() * 2.0 - 1.0;
            // Audible warm vinyl surface hiss (~450Hz..4kHz at 44.1kHz)
            lp = lp * 0.62 + w * 0.38;
            double hp = 0.92 * (hpPrevY + lp - hpPrevX);
            hpPrevX = lp;
            hpPrevY = hp;

            // Fuller analog dust ticks & needle crackles (~18/sec, 2-5ms body)
            double r = rng.nextDouble();
            if (r < 0.00024 && popEnv < 0.05) {
                popEnv = 0.62 + rng.nextDouble() * 0.38;
                popSign = rng.nextBoolean() ? 1 : -1;
                popDecay = 0.935 + rng.nextDouble() * 0.025;
            } else if (r < 0.0011 && popEnv < 0.04) {
                popEnv = 0.28 + rng.nextDouble() * 0.32;
                popSign = rng.nextBoolean() ? 1 : -1;
                popDecay = 0.91 + rng.nextDouble() * 0.03;
            }
            popEnv *= popDecay;

            double tick = popSign * popEnv * (0.65 + rng.nextDouble() * 0.35);
            f[i] = (float) (hp * 0.52 + tick * 0.95);
        }
        return normalizeAndCrossfade(f, 0.90f);
    }

    private static short[] buildRainPcm(int seconds) {
        int n = SAMPLE_RATE * seconds;
        float[] f = new float[n];
        Random rng = new Random(2024L);
        double b0 = 0, b1 = 0, b2 = 0, lp = 0;
        for (int i = 0; i < n; i++) {
            double w = rng.nextDouble() * 2.0 - 1.0;
            b0 = 0.997 * b0 + w * 0.032;
            b1 = 0.985 * b1 + w * 0.038;
            b2 = 0.945 * b2 + w * 0.055;
            double pink = (b0 + b1 + b2 + w * 0.07) * 0.42;
            lp = lp * 0.58 + pink * 0.42;
            f[i] = (float) lp;
        }
        return normalizeAndCrossfade(f, 0.82f);
    }

    private static short[] buildFirePcm(int seconds) {
        int n = SAMPLE_RATE * seconds;
        float[] f = new float[n];
        Random rng = new Random(8811L);
        double rumble = 0;
        double snapEnv = 0;
        int snapSign = 1;
        for (int i = 0; i < n; i++) {
            double w = rng.nextDouble() * 2.0 - 1.0;
            rumble = (rumble + 0.032 * w) / 1.032;
            if (rng.nextDouble() < 0.00035 && snapEnv < 0.05) {
                snapEnv = 0.55 + rng.nextDouble() * 0.45;
                snapSign = rng.nextBoolean() ? 1 : -1;
            }
            snapEnv *= 0.945;
            f[i] = (float) (rumble * 2.1 + snapSign * snapEnv * 0.72);
        }
        return normalizeAndCrossfade(f, 0.55f);
    }

    private static short[] loadPcmAsset(String assetPath) {
        Context ctx = appContext;
        if (ctx == null) return null;
        try (InputStream in = ctx.getAssets().open(assetPath)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(768 * 1024);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            byte[] raw = bos.toByteArray();
            int sampleCount = raw.length / 2;
            if (sampleCount < SAMPLE_RATE) return null;
            short[] pcm = new short[sampleCount];
            ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm);
            return pcm;
        } catch (Exception e) {
            return null;
        }
    }

    private static short[] normalizeAndCrossfade(float[] f, float targetPeak) {
        int n = f.length;
        int fade = Math.min(2048, n / 8);
        for (int i = 0; i < fade; i++) {
            float t = i / (float) fade;
            int tailIdx = n - fade + i;
            f[i] = f[i] * t + f[tailIdx] * (1f - t);
        }
        float peak = 0.001f;
        int outLen = n - fade;
        for (int i = 0; i < outLen; i++) {
            float a = Math.abs(f[i]);
            if (a > peak) peak = a;
        }
        float scale = Math.min(4.0f, targetPeak / peak);
        short[] out = new short[outLen];
        for (int i = 0; i < outLen; i++) {
            float v = Math.max(-0.98f, Math.min(0.98f, f[i] * scale));
            out[i] = (short) Math.round(v * 32767f);
        }
        return out;
    }

    private static int clampPct(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
