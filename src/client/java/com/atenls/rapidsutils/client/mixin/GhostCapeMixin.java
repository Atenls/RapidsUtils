package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.ghost.GhostVisuals;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.Model;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.CapeFeatureRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CapeFeatureRenderer.class)
public abstract class GhostCapeMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V"))
    private void rapidsutils$cape(OrderedRenderCommandQueue queue, Model<?> model, Object state, MatrixStack matrices,
                                  RenderLayer layer, int light, int overlay, int outline,
                                  ModelCommandRenderer.CrumblingOverlayCommand damage, Operation<Void> original) {
        if (state instanceof PlayerEntityRenderState player) {
            int alpha = GhostVisuals.equipmentAlpha(player.id);
            if (alpha < 255) {
                if (alpha != 0) {
                    RenderLayer translucent = RenderLayers.entityTranslucent(player.skinTextures.cape().texturePath());
                    rapidsutils$submit(queue, model, state, matrices, translucent, light, overlay, alpha, outline, damage);
                }
                return;
            }
        }
        original.call(queue, model, state, matrices, layer, light, overlay, outline, damage);
    }

    @SuppressWarnings("unchecked")
    private static void rapidsutils$submit(OrderedRenderCommandQueue queue, Model<?> model, Object state, MatrixStack matrices,
                                           RenderLayer layer, int light, int overlay, int alpha, int outline,
                                           ModelCommandRenderer.CrumblingOverlayCommand damage) {
        queue.submitModel((Model<Object>) model, state, matrices, layer, light, overlay,
                (alpha << 24) | 0xffffff, null, outline, damage);
    }
}
