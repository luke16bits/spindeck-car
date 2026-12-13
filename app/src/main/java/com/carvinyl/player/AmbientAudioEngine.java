package com.carvinyl.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Native hardware-looped PCM mixer for vinyl needle crackle, rain, and fireplace ambience.
 * Runs via AudioTrack.MODE_STATIC so Chromium WebView AudioFocus changes never mute it.
 */
public final class AmbientAudioEngine {

    private static final int SAMPLE_RATE = 22050;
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
    private static boolean initializedFromPrefs = false;

    private AmbientAudioEngine() {}

    public static synchronized void initFromPrefs(Context ctx) {
        if (initializedFromPrefs || ctx == null) return;
        initializedFromPrefs = true;
        SharedPreferences sp = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        cracklePct = clampPct(sp.getInt("amb_crackle", 20));
        rainPct = clampPct(sp.getInt("amb_rain", 0));
        firePct = clampPct(sp.getInt("amb_fire", 0));
    }

    public static void setMixer(Context ctx, int crackle, int rain, int fire, boolean preview) {
        Context appCtx = ctx.getApplicationContext();
        int c = clampPct(crackle);
        int r = clampPct(rain);
        int f = clampPct(fire);
        synchronized (AmbientAudioEngine.class) {
            initializedFromPrefs = true;
            cracklePct = c;
            rainPct = r;
            firePct = f;
            previewCrackle = preview;
        }
        SharedPreferences sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putInt("amb_crackle", c).putInt("amb_rain", r).putInt("amb_fire", f).apply();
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
        boolean play, prev;
        synchronized (AmbientAudioEngine.class) {
            c = cracklePct;
            r = rainPct;
            f = firePct;
            play = playbackActive;
            prev = previewCrackle;
        }

        float cVol = (c > 0 && (play || prev)) ? (c / 100f) * 0.48f : 0f;
        float rVol = r > 0 ? (r / 100f) * 0.36f : 0f;
        float fVol = f > 0 ? (f / 100f) * 0.42f : 0f;

        if (cVol > 0f && crackleTrack == null) {
            crackleTrack = createLoopedTrack(buildCracklePcm(4));
        }
        if (rVol > 0f && rainTrack == null) {
            rainTrack = createLoopedTrack(buildRainPcm(3));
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

    private static AudioTrack createLoopedTrack(short[] pcm) {
        try {
            int bytes = pcm.length * 2;
            AudioTrack track = new AudioTrack.Builder()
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
            track.write(pcm, 0, pcm.length);
            track.setLoopPoints(0, pcm.length, -1);
            track.setVolume(0f);
            return track;
        } catch (Exception e) {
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
        double popDecay = 0.89;

        for (int i = 0; i < n; i++) {
            double w = rng.nextDouble() * 2.0 - 1.0;
            // Warm band-limited vinyl groove surface floor
            lp = lp * 0.72 + w * 0.28;
            double hp = 0.90 * (hpPrevY + lp - hpPrevX);
            hpPrevX = lp;
            hpPrevY = hp;

            // Occasional crisp analog dust ticks (1-3ms decay, never muddy thumps)
            double r = rng.nextDouble();
            if (r < 0.00032 && popEnv < 0.04) {
                popEnv = 0.45 + rng.nextDouble() * 0.50;
                popSign = rng.nextBoolean() ? 1 : -1;
                popDecay = 0.86 + rng.nextDouble() * 0.05;
            } else if (r < 0.0014 && popEnv < 0.03) {
                popEnv = 0.14 + rng.nextDouble() * 0.20;
                popSign = rng.nextBoolean() ? 1 : -1;
                popDecay = 0.82 + rng.nextDouble() * 0.06;
            }
            popEnv *= popDecay;

            double tick = popSign * popEnv * (0.55 + rng.nextDouble() * 0.45);
            f[i] = (float) Math.max(-0.95, Math.min(0.95, hp * 0.19 + tick * 0.72));
        }
        return crossfadeToShort(f);
    }

    private static short[] buildRainPcm(int seconds) {
        int n = SAMPLE_RATE * seconds;
        float[] f = new float[n];
        Random rng = new Random(2024L);
        double b0 = 0, b1 = 0, b2 = 0, lp = 0;
        for (int i = 0; i < n; i++) {
            double w = rng.nextDouble() * 2.0 - 1.0;
            b0 = 0.996 * b0 + w * 0.030;
            b1 = 0.980 * b1 + w * 0.036;
            b2 = 0.935 * b2 + w * 0.052;
            double pink = (b0 + b1 + b2 + w * 0.06) * 0.34;
            lp = lp * 0.65 + pink * 0.35;
            f[i] = (float) Math.max(-0.92, Math.min(0.92, lp));
        }
        return crossfadeToShort(f);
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
            rumble = (rumble + 0.035 * w) / 1.035;
            if (rng.nextDouble() < 0.00045 && snapEnv < 0.05) {
                snapEnv = 0.35 + rng.nextDouble() * 0.50;
                snapSign = rng.nextBoolean() ? 1 : -1;
            }
            snapEnv *= 0.91;
            double val = rumble * 1.45 + snapSign * snapEnv * 0.48;
            f[i] = (float) Math.max(-0.92, Math.min(0.92, val));
        }
        return crossfadeToShort(f);
    }

    private static short[] crossfadeToShort(float[] f) {
        int n = f.length;
        int fade = Math.min(1024, n / 8);
        for (int i = 0; i < fade; i++) {
            float t = i / (float) fade;
            int tailIdx = n - fade + i;
            f[i] = f[i] * t + f[tailIdx] * (1f - t);
        }
        short[] out = new short[n - fade];
        for (int i = 0; i < out.length; i++) {
            out[i] = (short) Math.max(-32767, Math.min(32767, Math.round(f[i] * 32767f)));
        }
        return out;
    }

    private static int clampPct(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
