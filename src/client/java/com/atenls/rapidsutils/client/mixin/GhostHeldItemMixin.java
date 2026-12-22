package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.ghost.GhostHeldItems;
import com.atenls.rapidsutils.client.ghost.GhostVisuals;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.PlayerHeldItemFeatureRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PlayerHeldItemFeatureRenderer.class)
public abstract class GhostHeldItemMixin {
    @WrapMethod(method = "renderItem(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/render/item/ItemRenderState;Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/Arm;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V")
    private void rapidsutils$held(PlayerEntityRenderState player, ItemRenderState item, ItemStack stack, Arm arm,
                                  MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Operation<Void> original) {
        int alpha = GhostVisuals.heldItemAlpha(player.id);
        if (alpha == 255) {
            original.call(player, item, stack, arm, matrices, queue, light);
        } else if (alpha != 0) {
            GhostHeldItems.submit(alpha, () -> original.call(player, item, stack, arm, matrices, queue, light));
        }
    }
}
