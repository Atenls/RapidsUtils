package com.atenls.rapidsutils.equipment;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InventoryGainsTest {
    private final InventoryGains tracker = new InventoryGains();

    private void sample(int... counts) {
        tracker.begin(counts.length);
        for (int i = 0; i < counts.length; i++) tracker.sample(i, counts[i] == 0 ? "" : "ore", counts[i]);
        tracker.finish();
    }

    @Test
    void skipsInitialSyncSplitsAndCursorMovesThenFadesNewItems() {
        sample(10, 0, 0);
        assertEquals(0, tracker.strength(0, "ore"));
        sample(5, 0, 5);
        assertEquals(0, tracker.strength(2, "ore"));
        sample(5, 5, 0);
        assertEquals(0, tracker.strength(1, "ore"));
        sample(5, 7, 0);
        assertEquals(1, tracker.strength(1, "ore"));
        assertEquals(0, tracker.strength(1, "another"));
        for (int i = 0; i < 60; i++) sample(5, 7, 0);
        assertEquals(0, tracker.strength(1, "ore"));
        sample();
        sample(20, 0, 0);
        assertEquals(0, tracker.strength(0, "ore"));
    }
}
