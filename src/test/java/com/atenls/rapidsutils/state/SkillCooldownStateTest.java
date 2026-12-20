package com.atenls.rapidsutils.state;

import com.atenls.rapidsutils.util.CooldownSector;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkillCooldownStateTest {
    @Test void readsZaSnapshotAndCorrectsTime() {
        var state = new SkillCooldownState();
        var uid = "00112233-4455-6677-8899-aabbccddeeff";
        byte[] packet = HexFormat.of().parseHex("010100112233445566778899aabbccddeeff000000640000003c");
        assertTrue(state.apply(packet,0));
        assertEquals(.6,state.remaining(uid,0),1e-8);
        assertEquals(.4,state.remaining(uid,1_000_000_000),1e-8);
        assertEquals(0,state.remaining("other",0));
        assertEquals(0,state.remaining(uid,3_000_000_000L));
        packet[25] = 5;
        assertTrue(state.apply(packet,1_000_000_000));
        packet[25] = 101;
        assertFalse(state.apply(packet,1_000_000_000));
        assertFalse(state.apply(new byte[]{1,1},0));
        assertFalse(state.apply(new byte[]{2,0},0));
        assertEquals(.05,state.remaining(uid,1_000_000_000),1e-8);
        java.nio.ByteBuffer.wrap(packet).putInt(18,400).putInt(22,350);
        assertTrue(state.apply(packet,0));
        assertEquals(0,state.remaining(uid,6_000_000_000L));
        assertTrue(state.apply(new byte[]{1,0},0));
        assertTrue(state.empty());
    }

    @Test void counterclockwiseWipeRemovesLeftHalfFirst() {
        assertTrue(CooldownSector.spans(0).isEmpty());
        int previous = 0;
        for (int step = 1; step <= 128; step++) {
            int pixels = 0;
            for (var span : CooldownSector.spans(step / 128d)) {
                assertTrue(span.x() >= 0 && span.end() <= 16 && span.end() > span.x());
                if (step == 96 && span.y() < 8) assertTrue(span.x() >= 8);
                if (step == 64) assertTrue(span.x() >= 8);
                if (step == 32) assertTrue(span.x() >= 8 && span.y() < 8);
                pixels += span.end() - span.x();
            }
            if (step % 32 == 0) assertEquals(step * 2, pixels);
            assertTrue(pixels >= previous);
            previous = pixels;
        }
        assertEquals(256,previous);
    }
}
