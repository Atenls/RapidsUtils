package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.ghost.GhostHeldItems;
import com.atenls.rapidsutils.client.ghost.GhostVisuals;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.BatchingRenderCommandQueue;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.RenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(BatchingRenderCommandQueue.class)
public abstract class GhostItemQueueMixin {
    @Inject(method = "submitItem", at = @At("HEAD"), cancellable = true)
    private void rapidsutils$quads(MatrixStack matrices, ItemDisplayContext context, int light, int overlay, int outline,
                                   int[] tints, List<BakedQuad> quads, RenderLayer layer,
                                   ItemRenderState.Glint glint, CallbackInfo ci) {
        int alpha = GhostHeldItems.alpha();
        if (alpha < 255) {
            GhostHeldItems.submitQuads((RenderCommandQueue) this, matrices, quads, tints, light, overlay, alpha);
            ci.cancel();
        }
    }

    // Special models such as shields submit individual textured model parts.
    @WrapMethod(method = "submitModelPart")
    private void rapidsutils$part(ModelPart part, MatrixStack matrices, RenderLayer layer, int light, int overlay,
                                  Sprite sprite, boolean sheeted, boolean glint, int color,
                                  ModelCommandRenderer.CrumblingOverlayCommand damage, int outline, Operation<Void> original) {
        int alpha = GhostHeldItems.alpha();
        if (alpha < 255 && sprite != null) {
            layer = RenderLayers.entityTranslucent(sprite.getAtlasId());
            color = GhostVisuals.tint(color, alpha);
            glint = false;
        }
        original.call(part, matrices, layer, light, overlay, sprite, sheeted, glint, color, damage, outline);
    }
}
