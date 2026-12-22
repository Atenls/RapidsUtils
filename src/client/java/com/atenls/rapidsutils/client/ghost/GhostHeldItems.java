package com.atenls.rapidsutils.client.ghost;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.RenderCommandQueue;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.util.math.MatrixStack;

import java.util.List;

public final class GhostHeldItems {
    private static final ThreadLocal<Integer> ALPHA = ThreadLocal.withInitial(() -> 255);

    private GhostHeldItems() {}

    public static int alpha() {
        return ALPHA.get();
    }

    public static void submit(int alpha, Runnable submit) {
        int previous = alpha();
        ALPHA.set(alpha);
        try {
            submit.run();
        } finally {
            ALPHA.set(previous);
        }
    }

    // Capture opacity at submission. The queue draws later, after the scoped value is gone.
    // Vanilla skips tint entirely on uncolored faces, so changing tintLayers alone cannot fade them.
    public static void submitQuads(RenderCommandQueue queue, MatrixStack matrices, List<BakedQuad> quads,
                                   int[] tints, int light, int overlay, int alpha) {
        if (quads.isEmpty()) return;
        var layer = RenderLayers.itemEntityTranslucentCull(quads.getFirst().sprite().getAtlasId());
        queue.submitCustom(matrices, layer, (entry, vertices) -> {
            for (BakedQuad quad : quads) {
                int index = quad.tintIndex();
                int color = index >= 0 && index < tints.length ? tints[index] : -1;
                vertices.quad(entry, quad, (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f,
                        (color & 255) / 255f, (color >>> 24) * alpha / 65025f, light, overlay);
            }
        });
    }
}
