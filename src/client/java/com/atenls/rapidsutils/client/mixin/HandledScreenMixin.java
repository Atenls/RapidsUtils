package com.atenls.rapidsutils.client.mixin;

import com.atenls.rapidsutils.client.RapidsUtilsClient;
import com.atenls.rapidsutils.client.equipment.EquipmentComparisonTooltip;
import com.atenls.rapidsutils.client.equipment.TooltipScrollHandler;
import com.atenls.rapidsutils.client.render.ItemSlotTintRenderer;
import com.atenls.rapidsutils.client.network.MenuScrollPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin implements TooltipScrollHandler {
    @Shadow protected Slot focusedSlot;
    @Unique private Runnable rapidsutils$previousDrawer;
    @Unique private boolean rapidsutils$warnedMissingScrollChannel;
    @Unique private final EquipmentComparisonTooltip.ScrollState rapidsutils$scroll = new EquipmentComparisonTooltip.ScrollState();

    @Shadow
    private Slot getSlotAt(double x, double y) {
        throw new AssertionError();
    }

    @Override
    public boolean rapidsutils$scrollTooltip(double mouseX, double mouseY, double vertical) {
        Slot slot = getSlotAt(mouseX, mouseY);
        if (rapidsutils$scroll.scroll(slot, vertical)) return true;
        if (vertical == 0 || slot == null || slot.inventory instanceof PlayerInventory
                || !slot.hasStack()) return false;
        var window = MinecraftClient.getInstance().getWindow();
        if (InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_LEFT_ALT)
                || InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_RIGHT_ALT)
                || InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_LEFT_SHIFT)
                || InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_RIGHT_SHIFT)
                || InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_LEFT_CONTROL)
                || InputUtil.isKeyPressed(window, InputUtil.GLFW_KEY_RIGHT_CONTROL)) return false;
        var custom = slot.getStack().get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null) return false;
        long session = custom.copyNbt().getCompoundOrEmpty("PublicBukkitValues")
                .getLong("rapidsdeluxemenus:scroll", 0L);
        if (session == 0) return false;
        // A marked slot owns the gesture even while channel registration is pending.
        // Passing it on would let inventory mods synthesize a click.
        if (ClientPlayNetworking.canSend(MenuScrollPayload.ID)) {
            ClientPlayNetworking.send(new MenuScrollPayload(session, slot.id, vertical > 0 ? -1 : 1));
        } else if (!rapidsutils$warnedMissingScrollChannel) {
            rapidsutils$warnedMissingScrollChannel = true;
            RapidsUtilsClient.LOGGER.warn("Ignored menu wheel input: server has not advertised rapids:menu_scroll");
        }
        return true;
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void rapidsutils$clearTooltipScroll(CallbackInfo ci) {
        rapidsutils$scroll.clear();
    }

    @Inject(method = "drawSlots", at = @At("HEAD"))
    private void rapidsutils$tintSlots(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        ItemSlotTintRenderer.drawSlots(context, ((HandledScreen<?>) (Object) this).getScreenHandler().slots);
    }

    @Inject(method = "drawSlots", at = @At("TAIL"))
    private void rapidsutils$badges(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        com.atenls.rapidsutils.client.render.SkillCooldownRenderer.inventory(context,
                ((HandledScreen<?>) (Object) this).getScreenHandler().slots);
        ItemSlotTintRenderer.drawBadges(context, ((HandledScreen<?>) (Object) this).getScreenHandler().slots);
    }

    @Inject(method = "getTooltipFromItem", at = @At("RETURN"), cancellable = true)
    private void rapidsutils$styleTitle(ItemStack stack, CallbackInfoReturnable<List<Text>> cir) {
        if (cir.getReturnValue().isEmpty() || ItemSlotTintRenderer.details(stack).key().isEmpty()) return;
        Text title = cir.getReturnValue().getFirst();
        Text cleaned = EquipmentComparisonTooltip.cleanTitle(title);
        if (cleaned == title) return;
        var lines = new ArrayList<>(cir.getReturnValue());
        lines.set(0, cleaned);
        cir.setReturnValue(lines);
    }

    @Inject(method = "drawMouseoverTooltip", at = @At("HEAD"))
    private void rapidsutils$rememberDrawer(DrawContext context, int x, int y, CallbackInfo ci) {
        rapidsutils$scroll.beginFrame(focusedSlot);
        rapidsutils$previousDrawer = ((DrawContextAccessor) context).rapidsutils$getTooltipDrawer();
    }

    @Inject(method = "drawMouseoverTooltip", at = @At("TAIL"))
    private void rapidsutils$compare(DrawContext context, int x, int y, CallbackInfo ci) {
        Runnable drawer = ((DrawContextAccessor) context).rapidsutils$getTooltipDrawer();
        if (drawer != null && drawer != rapidsutils$previousDrawer) {
            EquipmentComparisonTooltip.append(context, focusedSlot, rapidsutils$scroll);
        }
    }
}
