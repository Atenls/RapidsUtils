package com.atenls.rapidsutils.state;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Connection-local, main thread only. ADD must refer to an already spawned player. */
public final class GhostMarkers {
    public static final int MAX_BYTES = 22;
    private final Map<Integer, UUID> players = new HashMap<>();

    public void apply(byte[] bytes, java.util.function.IntFunction<UUID> playerLookup) {
        if (bytes.length < 2 || bytes[0] != 1) return;
        if (bytes[1] == 0 && bytes.length == 2) {
            clear();
            return;
        }
        if (bytes.length != MAX_BYTES) return;
        ByteBuffer in = ByteBuffer.wrap(bytes, 2, 20);
        int id = in.getInt();
        UUID uuid = new UUID(in.getLong(), in.getLong());
        if (bytes[1] == 1 && uuid.equals(playerLookup.apply(id))) {
            players.put(id, uuid);
        } else if (bytes[1] == 2) {
            players.remove(id, uuid);
        }
    }

    public boolean contains(int id) {
        return !players.isEmpty() && players.containsKey(id);
    }

    public void unload(int id) {
        players.remove(id);
    }

    public void clear() {
        players.clear();
    }
}