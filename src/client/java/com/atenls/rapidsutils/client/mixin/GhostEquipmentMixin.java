package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.ghost.GhostVisuals;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.entity.equipment.EquipmentModel;
import net.minecraft.registry.RegistryKey;
import net.minecraft.client.model.Model;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.RenderCommandQueue;
import net.minecraft.client.render.entity.equipment.EquipmentRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EquipmentRenderer.class)
public abstract class GhostEquipmentMixin {
    @WrapOperation(method = "render(Lnet/minecraft/client/render/entity/equipment/EquipmentModel$LayerType;Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/util/Identifier;II)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/RenderLayers;armorCutoutNoCull(Lnet/minecraft/util/Identifier;)Lnet/minecraft/client/render/RenderLayer;"))
    private RenderLayer rapidsutils$armorLayer(Identifier texture, Operation<RenderLayer> original,
                                              EquipmentModel.LayerType type, RegistryKey<?> key,
                                              Model<?> model, Object state) {
        return state instanceof PlayerEntityRenderState player && GhostVisuals.equipmentAlpha(player.id) < 255
                ? RenderLayers.armorTranslucent(texture) : original.call(texture);
    }

    @WrapOperation(method = "render(Lnet/minecraft/client/render/entity/equipment/EquipmentModel$LayerType;Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/util/Identifier;II)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/command/RenderCommandQueue;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/texture/Sprite;ILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V"))
    private void rapidsutils$armorColor(RenderCommandQueue queue, Model<?> model, Object state, MatrixStack matrices,
                                        RenderLayer layer, int light, int overlay, int color, Sprite sprite,
                                        int outline, ModelCommandRenderer.CrumblingOverlayCommand damage, Operation<Void> original) {
        if (state instanceof PlayerEntityRenderState player) {
            int alpha = GhostVisuals.equipmentAlpha(player.id);
            if (alpha < 255) {
                // Glint is a separate pass with no usable alpha. Trim sprites use their own atlas.
                if (alpha == 0 || layer == RenderLayers.armorEntityGlint()) return;
                if (sprite != null) layer = RenderLayers.armorTranslucent(sprite.getAtlasId());
                color = GhostVisuals.tint(color, alpha);
            }
        }
        original.call(queue, model, state, matrices, layer, light, overlay, color, sprite, outline, damage);
    }
}
