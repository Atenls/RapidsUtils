package com.atenls.rapidsutils.client.ghost;

import com.atenls.rapidsutils.client.config.RapidsConfig;
import com.atenls.rapidsutils.state.GhostMarkers;

public final class GhostVisuals {
    public static final GhostMarkers MARKERS = new GhostMarkers();
    // Render-thread scope while vanilla records both name-tag passes.
    public static int labelAlpha = 255;
    private GhostVisuals() {}

    private static RapidsConfig.GhostSettings settings(int id) {
        if (!MARKERS.contains(id)) return null;
        var settings = RapidsConfig.get().ghostPlayers;
        return settings.enabled ? settings : null;
    }

    public static int bodyAlpha(int id) {
        var s = settings(id);
        return s == null ? 255 : Math.round(255 * s.opacity);
    }

    public static int equipmentAlpha(int id) {
        var s = settings(id);
        return s == null ? 255 : Math.round(255 * s.equipmentOpacity);
    }

    public static int heldItemAlpha(int id) {
        var s = settings(id);
        return s == null ? 255 : Math.round(255 * s.heldItemOpacity);
    }

    public static int nameAlpha(int id) {
        var s = settings(id);
        return s == null ? 255 : Math.round(255 * s.nameTagOpacity);
    }

    public static int tint(int color, int alpha) {
        return (color & 0xffffff) | (((color >>> 24) * alpha + 127) / 255 << 24);
    }
}