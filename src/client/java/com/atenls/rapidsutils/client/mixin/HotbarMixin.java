package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.render.HotbarRenderer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InGameHud.class)
abstract class HotbarMixin {
    @Shadow @Final private static Identifier HOTBAR_TEXTURE;
    @Shadow @Final private static Identifier HOTBAR_SELECTION_TEXTURE;
    @Shadow @Final private static Identifier HOTBAR_OFFHAND_LEFT_TEXTURE;
    @Shadow @Final private static Identifier HOTBAR_OFFHAND_RIGHT_TEXTURE;

    @WrapOperation(method = "renderHotbar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"))
    private void rapidsutils$frame(DrawContext context, RenderPipeline pipeline, Identifier texture,
                                   int x, int y, int width, int height, Operation<Void> original) {
        if (HOTBAR_TEXTURE.equals(texture)) {
            HotbarRenderer.panel(context, x, y, 9);
        } else if (HOTBAR_SELECTION_TEXTURE.equals(texture)) {
            HotbarRenderer.selection(context, x + 1, y + 1);
        } else if (HOTBAR_OFFHAND_LEFT_TEXTURE.equals(texture)) {
            HotbarRenderer.panel(context, x, y + 1, 1);
        } else if (HOTBAR_OFFHAND_RIGHT_TEXTURE.equals(texture)) {
            HotbarRenderer.panel(context, x + 7, y + 1, 1);
        } else {
            original.call(context, pipeline, texture, x, y, width, height);
        }
    }
}
