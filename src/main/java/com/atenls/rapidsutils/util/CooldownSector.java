package com.atenls.rapidsutils.util;

import java.util.ArrayList;
import java.util.List;

/** A 16px clockwise wipe. Precompute horizontal spans so rendering needs no trig or texture upload. */
public final class CooldownSector {
    public record Span(int x, int y, int end, boolean rim) {}
    private static final int STEPS = 128;
    private static final List<List<Span>> FRAMES = new ArrayList<>();

    static {
        for (int frame = 0; frame <= STEPS; frame++) {
            var spans = new ArrayList<Span>();
            for (int y = 0; y < 16; y++) {
                int start = 0, previous = 0;
                for (int x = 0; x <= 16; x++) {
                    double dx = x - 7.5, dy = y - 7.5;
                    double angle = Math.atan2(dx,-dy) / (2 * Math.PI);
                    if (angle < 0) angle++;
                    double radius = dx * dx + dy * dy;
                    int kind = radius > 64 || angle < 1 - frame / (double)STEPS ? 0 : radius >= 49 ? 2 : 1;
                    if (kind == previous) continue;
                    if (previous != 0) spans.add(new Span(start,y,x,previous == 2));
                    start = x;
                    previous = kind;
                }
            }
            FRAMES.add(List.copyOf(spans));
        }
    }

    private CooldownSector() {}
    public static List<Span> spans(double remaining) {
        return FRAMES.get((int)Math.ceil(Math.clamp(remaining,0,1) * STEPS));
    }
}
