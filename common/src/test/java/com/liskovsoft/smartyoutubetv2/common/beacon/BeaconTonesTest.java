package com.liskovsoft.smartyoutubetv2.common.beacon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class BeaconTonesTest {
    @Test
    public void everyToneIsAudibleAndDoesNotClip() {
        for (BeaconTones.Tone tone : BeaconTones.Tone.values()) {
            float peak = 0;
            for (float s : BeaconTones.synth(tone)) {
                peak = Math.max(peak, Math.abs(s));
            }
            assertTrue(tone + " peak " + peak, peak > 0.1f && peak < 1f);
        }
    }

    @Test
    public void wavHeaderMatchesTheSamples() {
        float[] samples = BeaconTones.synth(BeaconTones.Tone.MOVE);
        ByteBuffer wav = ByteBuffer.wrap(BeaconTones.wav(samples)).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(44 + samples.length * 2, wav.capacity());
        assertEquals(wav.capacity() - 8, wav.getInt(4));
        assertEquals(BeaconTones.RATE, wav.getInt(24));
        assertEquals(samples.length * 2, wav.getInt(40));
    }
}
