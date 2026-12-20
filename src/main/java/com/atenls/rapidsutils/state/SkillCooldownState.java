package com.atenls.rapidsutils.state;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client-thread snapshots, keyed by the DPIM item UUID rather than a mutable slot. */
public final class SkillCooldownState {
    public static final int MAX_BYTES = 2 + 64 * 24;
    private record Timer(int total, int remaining, long received) {}
    private Map<String,Timer> items = Map.of();

    public boolean apply(byte[] bytes, long now) {
        if (bytes.length < 2 || bytes.length > MAX_BYTES) return false;
        var data = ByteBuffer.wrap(bytes);
        if (data.get() != 1) return false;
        int count = Byte.toUnsignedInt(data.get());
        if (data.remaining() != count * 24) return false;
        var next = new HashMap<String,Timer>();
        for (int i = 0; i < count; i++) {
            String uid = new UUID(data.getLong(), data.getLong()).toString();
            int total = data.getInt(), remaining = data.getInt();
            if (remaining <= 0 || remaining > total || next.containsKey(uid)) return false;
            next.put(uid, new Timer(total,remaining,now));
        }
        items = next;
        return true;
    }

    public void clear() { items = Map.of(); }
    public boolean empty() { return items.isEmpty(); }

    public double remaining(String uid, long now) {
        Timer timer = items.get(uid);
        // ZA refreshes running overlays every second. Expire stale sessions after a server-side disable.
        if (timer == null || now - timer.received > 5_000_000_000L) return 0;
        double elapsed = Math.max(0, now - timer.received) / 50_000_000d;
        return Math.max(0, timer.remaining - elapsed) / timer.total;
    }
}
