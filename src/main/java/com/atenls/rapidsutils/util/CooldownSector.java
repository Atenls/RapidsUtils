package com.atenls.rapidsutils.util;

import java.util.ArrayList;
import java.util.List;

/** A full-slot counterclockwise wipe. Precompute horizontal spans so rendering needs no trig or texture upload. */
public final class CooldownSector {
    public record Span(int x, int y, int end) {}
    private static final int STEPS = 128;
    private static final List<List<Span>> FRAMES = new ArrayList<>();

    static {
        for (int frame = 0; frame <= STEPS; frame++) {
            var spans = new ArrayList<Span>();
            for (int y = 0; y < 16; y++) {
                int start = -1;
                for (int x = 0; x < 16; x++) {
                    double angle = Math.atan2(7.5 - x, 7.5 - y) / (2 * Math.PI);
                    if (angle < 0) angle++;
                    if (angle >= 1 - frame / (double) STEPS) {
                        if (start < 0) start = x;
                    } else if (start >= 0) {
                        spans.add(new Span(start, y, x));
                        start = -1;
                    }
                }
                if (start >= 0) spans.add(new Span(start, y, 16));
            }
            FRAMES.add(List.copyOf(spans));
        }
    }

    private CooldownSector() {}
    public static List<Span> spans(double remaining) {
        return FRAMES.get((int)Math.ceil(Math.clamp(remaining,0,1) * STEPS));
    }
}
