package com.atenls.rapidsutils.client.render;

import com.atenls.rapidsutils.client.config.RapidsConfig;
import com.atenls.rapidsutils.state.SkillCooldownState;
import com.atenls.rapidsutils.util.CooldownSector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

import java.util.List;

public final class SkillCooldownRenderer {
    public static final SkillCooldownState STATE = new SkillCooldownState();

    private SkillCooldownRenderer() {}

    public static void hotbar(DrawContext context, RenderTickCounter counter) {
        if (STATE.empty() || !RapidsConfig.get().skillCooldowns) return;
        var client = MinecraftClient.getInstance();
        var player = client.player;
        if (player == null || player.isSpectator() || client.getCameraEntity() != player) return;
        int x = context.getScaledWindowWidth()/2 - 88;
        int y = context.getScaledWindowHeight() - 19;
        long now = System.nanoTime();
        for (int i = 0; i < 9; i++)
            draw(context,player.getInventory().getStack(i),x + 20*i,y,now);
    }

    public static void inventory(DrawContext context, List<Slot> slots) {
        if (STATE.empty() || !RapidsConfig.get().skillCooldowns) return;
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        long now = System.nanoTime();
        for (var slot : slots) if (slot.inventory == player.getInventory() && slot.isEnabled())
            draw(context,slot.getStack(),slot.x,slot.y,now);
    }

    private static void draw(DrawContext context, ItemStack stack, int x, int y, long now) {
        if (stack.isEmpty()) return;
        String uid = ItemSlotTintRenderer.details(stack).uid();
        if (uid.isEmpty()) return;
        double remaining = STATE.remaining(uid,now);
        if (remaining <= 0) return;
        for (var span : CooldownSector.spans(remaining)) {
            context.fill(x + span.x(),y + span.y(),x + span.end(),y + span.y() + 1,
                    span.rim() ? 0xD858F4FF : 0x8022A6CE);
        }
    }
}
