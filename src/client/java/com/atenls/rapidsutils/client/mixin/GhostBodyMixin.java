package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.ghost.GhostVisuals;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class GhostBodyMixin {
    @Shadow public abstract Identifier getTexture(LivingEntityRenderState state);

    @ModifyReturnValue(method = "getRenderLayer", at = @At("RETURN"))
    private RenderLayer rapids$layer(RenderLayer original, LivingEntityRenderState state, boolean visible,
                                     boolean translucent, boolean outline) {
        if (visible && original != null && state instanceof PlayerEntityRenderState player
                && GhostVisuals.bodyAlpha(player.id) < 255) {
            return RenderLayers.entityTranslucent(getTexture(state));
        }
        return original;
    }

    @ModifyReturnValue(method = "getMixColor", at = @At("RETURN"))
    private int rapids$color(int original, LivingEntityRenderState state) {
        return state instanceof PlayerEntityRenderState player
                ? GhostVisuals.tint(original, GhostVisuals.bodyAlpha(player.id)) : original;
    }
}