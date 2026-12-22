package com.atenls.rapidsutils.state;

import org.junit.jupiter.api.Test;

import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GhostMarkersTest {
    private static final int ID = 2_000_000_000;
    private static final UUID UUID_A = UUID.fromString("11223344-5566-7788-99aa-bbccddeeff00");
    private final GhostMarkers markers = new GhostMarkers();
    private final byte[] add = HexFormat.of().parseHex("010177359400112233445566778899aabbccddeeff00");

    @Test
    void requiresLiveRemotePlayerAndMatchingUuid() {
        markers.apply(add, id -> null);
        markers.apply(add, id -> new UUID(0, 0));
        assertFalse(markers.contains(ID));
        markers.apply(add, id -> id == ID ? UUID_A : null);
        assertTrue(markers.contains(ID));
        byte[] remove = add.clone();
        remove[1] = 2;
        remove[21]++;
        markers.apply(remove, id -> null);
        assertTrue(markers.contains(ID));
        remove[21]--;
        markers.apply(remove, id -> null);
        assertFalse(markers.contains(ID));
    }

    @Test
    void clearsOnUnloadAndResyncAndIgnoresMalformedMessages() {
        markers.apply(add, id -> UUID_A);
        markers.unload(ID);
        assertFalse(markers.contains(ID));
        markers.apply(add, id -> UUID_A);
        for (byte[] invalid : new byte[][]{{}, {1}, {2, 0}, {1, 0, 0}, {1, 1}, {1, 2}}) {
            markers.apply(invalid, id -> fail());
            assertTrue(markers.contains(ID));
        }
        markers.apply(new byte[]{1, 0}, id -> null);
        assertFalse(markers.contains(ID));
    }
}