package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.config.RapidsConfig;
import com.atenls.rapidsutils.client.render.HotbarRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.bar.ExperienceBar;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceBar.class)
abstract class ExperienceBarMixin {
    @Inject(method = "renderBar", at = @At("HEAD"), cancellable = true)
    private void rapidsutils$experience(DrawContext context, RenderTickCounter ticks, CallbackInfo ci) {
        var player = MinecraftClient.getInstance().player;
        if (player != null && player.getNextLevelExperience() > 0) {
            HotbarRenderer.experience(context, RapidsConfig.get().hotbarStyle, player.experienceProgress);
            ci.cancel();
        }
    }
}
