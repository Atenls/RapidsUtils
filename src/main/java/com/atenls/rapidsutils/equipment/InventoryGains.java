package com.atenls.rapidsutils.equipment;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Inventory plus cursor. Only total increases count, never moves or stack splits. */
public final class InventoryGains {
    private static final int DURATION = 60;
    private final Map<String, Integer> changes = new HashMap<>();
    private String[] ids = new String[0];
    private int[] counts = new int[0];
    private int[] remaining = new int[0];
    private boolean baseline;

    public void begin(int size) {
        if (ids.length != size) {
            ids = new String[size];
            Arrays.fill(ids, "");
            counts = new int[size];
            remaining = new int[size];
            baseline = false;
        }
        changes.clear();
    }

    public void sample(int index, String id, int count) {
        if (remaining[index] > 0) remaining[index]--;
        if (ids[index].equals(id) && counts[index] == count) return;
        if (!ids[index].isEmpty()) changes.merge(ids[index], -counts[index], Integer::sum);
        if (!id.isEmpty()) changes.merge(id, count, Integer::sum);
        // Negative values mark potential gains until the entire inventory is known.
        remaining[index] = baseline && !id.isEmpty() && (!id.equals(ids[index]) || count > counts[index]) ? -1 : 0;
        ids[index] = id;
        counts[index] = count;
    }

    public void finish() {
        for (int i = 0; i < ids.length; i++) {
            if (remaining[i] < 0) remaining[i] = changes.getOrDefault(ids[i], 0) > 0 ? DURATION : 0;
        }
        baseline = true;
    }

    public float strength(int index, String id) {
        return index >= 0 && index < ids.length && id.equals(ids[index]) ? remaining[index] / (float) DURATION : 0;
    }
}
