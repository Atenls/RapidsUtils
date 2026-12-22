package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.ghost.GhostVisuals;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PlayerEntityRenderer.class)
abstract class GhostNameMixin {
    @WrapMethod(method = "renderLabelIfPresent(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V")
    private void rapids$label(PlayerEntityRenderState player, MatrixStack matrices,
                              OrderedRenderCommandQueue queue, CameraRenderState camera, Operation<Void> original) {
        int previous = GhostVisuals.labelAlpha;
        GhostVisuals.labelAlpha = GhostVisuals.nameAlpha(player.id);
        try {
            original.call(player, matrices, queue, camera);
        } finally {
            GhostVisuals.labelAlpha = previous;
        }
    }
}