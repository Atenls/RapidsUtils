package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.ghost.GhostVisuals;
import net.minecraft.client.render.command.LabelCommandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LabelCommandRenderer.Commands.class)
abstract class GhostLabelCommandMixin {
    @ModifyArg(method = "add", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/render/command/OrderedRenderCommandQueueImpl$LabelCommand;<init>(Lorg/joml/Matrix4f;FFLnet/minecraft/text/Text;IIID)V"), index = 5)
    private int rapids$labelColor(int color) {
        return GhostVisuals.tint(color, GhostVisuals.labelAlpha);
    }
}