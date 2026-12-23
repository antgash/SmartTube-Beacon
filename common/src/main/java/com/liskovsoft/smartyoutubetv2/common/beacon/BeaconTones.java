package com.liskovsoft.smartyoutubetv2.common.beacon;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * beacon: the interface sounds' waveforms, the same notes as beacon's own (Sfx.java in BeaconHome), so moving
 * between the two apps sounds alike. Synthesised from soft sine tones; no audio files are bundled.
 */
final class BeaconTones {
    enum Tone { MOVE, SELECT, OPEN, BACK, ON, OFF }

    static final int VERSION = 1; // bump when a sound changes, so saved copies are made again
    static final int RATE = 44100;

    private BeaconTones() {
    }

    static float[] synth(Tone tone) {
        switch (tone) {
            case MOVE: { // soft tick
                float[] b = buffer(60);
                note(b, 0, 1180, 1180, 55, 9, 0.32f);
                return b;
            }
            case SELECT: { // pop
                float[] b = buffer(110);
                note(b, 0, 520, 780, 90, 26, 0.42f);
                note(b, 0, 2600, 2600, 8, 2, 0.08f);
                return b;
            }
            case OPEN: { // chime
                float[] b = buffer(260);
                note(b, 0, 880, 880, 200, 55, 0.32f);
                note(b, 45, 1318.5, 1318.5, 200, 60, 0.28f);
                return b;
            }
            case BACK: { // falling
                float[] b = buffer(120);
                note(b, 0, 700, 460, 110, 32, 0.38f);
                return b;
            }
            case ON: { // up
                float[] b = buffer(260);
                note(b, 0, 784, 784, 110, 32, 0.34f);
                note(b, 60, 1046.5, 1046.5, 160, 45, 0.34f);
                return b;
            }
            default: { // OFF: down
                float[] b = buffer(260);
                note(b, 0, 1046.5, 1046.5, 110, 32, 0.34f);
                note(b, 60, 784, 784, 160, 45, 0.34f);
                return b;
            }
        }
    }

    /** 16-bit mono WAV file. */
    static byte[] wav(float[] samples) {
        int size = samples.length * 2;
        ByteBuffer out = ByteBuffer.allocate(44 + size).order(ByteOrder.LITTLE_ENDIAN);
        ascii(out, "RIFF");
        out.putInt(36 + size);
        ascii(out, "WAVE");
        ascii(out, "fmt ");
        out.putInt(16);
        out.putShort((short) 1); // PCM
        out.putShort((short) 1); // mono
        out.putInt(RATE);
        out.putInt(RATE * 2);
        out.putShort((short) 2);
        out.putShort((short) 16);
        ascii(out, "data");
        out.putInt(size);
        for (float sample : samples) {
            out.putShort((short) (Math.max(-1f, Math.min(1f, sample)) * 32767));
        }
        return out.array();
    }

    private static void ascii(ByteBuffer out, String s) {
        for (int i = 0; i < s.length(); i++) {
            out.put((byte) s.charAt(i));
        }
    }

    private static float[] buffer(int ms) {
        return new float[ms * RATE / 1000];
    }

    /** A soft sine "glass" note: quick attack, exponential decay, a touch of 2nd harmonic for warmth. */
    private static void note(float[] buf, int startMs, double from, double to, int durMs, double tauMs, float amp) {
        int start = startMs * RATE / 1000;
        int n = durMs * RATE / 1000;
        double phase = 0;
        for (int i = 0; i < n && start + i < buf.length; i++) {
            double t = (double) i / RATE;
            phase += 2 * Math.PI * (from + (to - from) * i / n) / RATE;
            double env = Math.min(t / 0.003, 1.0) * Math.exp(-t * 1000.0 / tauMs);
            buf[start + i] += (float) (amp * env * (Math.sin(phase) + 0.15 * Math.sin(2 * phase)));
        }
    }
}
