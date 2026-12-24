package com.liskovsoft.smartyoutubetv2.common.beacon;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Build;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;

import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconTones.Tone;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * beacon: navigation sounds that match beacon's: a tick when the selection moves, a pop on OK, a falling tone on
 * Back and a chime when a menu opens. Quieter while something is playing. On/off and an 8-step volume are in
 * Settings &gt; User interface.
 *
 * MotherActivity hooks every screen in; dialogs and pop-ups have their own window and call {@link #watch}.
 */
public final class BeaconSounds {
    public static final int LEVELS = 8;

    private static final int DEFAULT_LEVEL = 5; // same as beacon
    private static final String PREFS = "beacon_ui";
    private static final String KEY_ON = "nav_sounds";
    private static final String KEY_LEVEL = "nav_sounds_level";
    /** The selection only ticks this soon after an arrow press, so pages filling in by themselves stay silent. */
    private static final long MOVE_WINDOW_MS = 500;
    private static final long OPEN_WINDOW_MS = 2_000;
    /** A held arrow key must not turn into a buzz. */
    private static final long MOVE_GAP_MS = 45;

    private static final Map<Tone, Integer> sIds = new EnumMap<>(Tone.class);
    private static SoundPool sPool;
    private static AudioManager sAudio;
    private static boolean sEnabled = true;
    private static int sLevel = DEFAULT_LEVEL;
    private static long sLastArrow = -MOVE_WINDOW_MS;
    private static long sLastOk = -OPEN_WINDOW_MS;
    private static long sLastMove;

    private BeaconSounds() {
    }

    // ---------------------------------------------------------------- hooks

    /** Ticks when the selection moves anywhere in this window, and keeps Android's own clicks out of the way. */
    public static void watch(Window window) {
        if (window != null) {
            watch(window.getDecorView());
            BeaconSystemClicks.quiet(window);
        }
    }

    /** For a pop-up, whose root view must also pass its keys through {@link BeaconSystemClicks#dispatch}. */
    public static void watch(View root) {
        init(root.getContext());
        root.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            if (oldFocus != null && newFocus != null && oldFocus != newFocus) {
                move();
            }
        });
    }

    /** Dialogs get their keys in their own window. Call once the dialog is showing. */
    public static void watch(Dialog dialog) {
        watch(dialog.getWindow());
        dialog.setOnKeyListener((d, keyCode, event) -> {
            key(event);
            return false;
        });
    }

    /** Every key press before the screen handles it. */
    public static void key(KeyEvent event) {
        int code = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (down) {
                    sLastArrow = SystemClock.elapsedRealtime();
                }
                break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (down && event.getRepeatCount() == 0) {
                    sLastOk = SystemClock.elapsedRealtime();
                    play(Tone.SELECT, 0.7f);
                }
                break;
            case KeyEvent.KEYCODE_BACK:
                if (!down && !event.isCanceled()) {
                    back();
                }
                break;
            default:
                break;
        }
    }

    /** A menu opened. Silent unless OK was just pressed: some dialogs show up by themselves during a video. */
    public static void open() {
        if (SystemClock.elapsedRealtime() - sLastOk < OPEN_WINDOW_MS) {
            play(Tone.OPEN, 0.6f);
        }
    }

    public static void back() {
        play(Tone.BACK, 0.6f);
    }

    /** A picked up item slid along: same tick as moving the selection, a little higher (as in beacon). */
    public static void slide() {
        move(1.3f);
    }

    private static void move() {
        move(1f);
    }

    private static void move(float pitch) {
        long now = SystemClock.elapsedRealtime();
        if (now - sLastArrow > MOVE_WINDOW_MS || now - sLastMove < MOVE_GAP_MS) {
            return;
        }
        sLastMove = now;
        play(Tone.MOVE, 0.55f, pitch);
    }

    // ---------------------------------------------------------------- settings

    /** The current state, without reading the saved setting: checked on every key press. */
    static boolean isOn() {
        return sEnabled;
    }

    public static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ON, true);
    }

    /** Plays its own rising or falling chime. */
    public static void setEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ON, enabled).apply();
        sEnabled = true; // so that switching off is heard too
        play(enabled ? Tone.ON : Tone.OFF, 0.65f);
        sEnabled = enabled;
    }

    public static int getLevel(Context context) {
        return clampLevel(prefs(context).getInt(KEY_LEVEL, DEFAULT_LEVEL));
    }

    /** Plays a tick at the new volume. */
    public static void setLevel(Context context, int level) {
        sLevel = clampLevel(level);
        prefs(context).edit().putInt(KEY_LEVEL, sLevel).apply();
        play(Tone.MOVE, 0.7f);
    }

    private static int clampLevel(int level) {
        return Math.max(1, Math.min(LEVELS, level));
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------- playing

    private static void play(Tone tone, float volume) {
        play(tone, volume, 1f);
    }

    private static void play(Tone tone, float volume, float pitch) {
        if (!sEnabled || sPool == null) {
            return;
        }
        Integer id;
        synchronized (sIds) {
            id = sIds.get(tone);
        }
        if (id == null) {
            return;
        }
        // a gentle curve, so the steps feel evenly spaced to the ear
        float gain = (float) Math.pow(sLevel / (float) LEVELS, 1.5);
        float duck = sAudio != null && sAudio.isMusicActive() ? 0.55f : 1f;
        float v = Math.min(1f, volume * 1.45f * gain * duck);
        sPool.play(id, v, v, 1, 0, pitch);
    }

    @SuppressWarnings("deprecation")
    private static void init(Context context) {
        if (sPool != null) {
            return;
        }
        Context app = context.getApplicationContext();
        sEnabled = isEnabled(app);
        sLevel = getLevel(app);
        sAudio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        SoundPool pool;
        if (Build.VERSION.SDK_INT >= 21) {
            pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        } else {
            pool = new SoundPool(4, AudioManager.STREAM_SYSTEM, 0);
        }
        sPool = pool;
        new Thread(() -> load(pool, new File(app.getCacheDir(), "beacon_sounds")), "beacon-sounds").start();
    }

    private static void load(SoundPool pool, File dir) {
        dir.mkdirs();
        for (Tone tone : Tone.values()) {
            File file = new File(dir, tone.name() + "_v" + BeaconTones.VERSION + ".wav");
            byte[] wav = BeaconTones.wav(BeaconTones.synth(tone));
            if (file.length() != wav.length) {
                try (FileOutputStream out = new FileOutputStream(file)) {
                    out.write(wav);
                } catch (IOException e) {
                    continue; // no room to save it: this one stays silent
                }
            }
            int id = pool.load(file.getPath(), 1);
            synchronized (sIds) {
                sIds.put(tone, id);
            }
        }
    }
}
