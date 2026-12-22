package com.atenls.rapidsutils.client;

import com.atenls.rapidsutils.client.network.RapidsDataReceiver;
import com.atenls.rapidsutils.client.config.RapidsConfig;
import com.atenls.rapidsutils.client.equipment.EquipmentAttributeDisplays;
import com.atenls.rapidsutils.client.equipment.DpimEquipmentReader;
import com.atenls.rapidsutils.client.render.PlayerVitalsHudRenderer;
import com.atenls.rapidsutils.client.render.HotbarRenderer;
import com.atenls.rapidsutils.client.render.ItemSlotTintRenderer;
import com.atenls.rapidsutils.client.render.RapidsHudRenderer;
import com.atenls.rapidsutils.state.PlayerVitalsState;
import com.atenls.rapidsutils.state.TopicSnapshotStore;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicLong;

public final class RapidsUtilsClient implements ClientModInitializer {
    public static final String MOD_ID = "rapidsutils";
    public static final String VERSION = FabricLoader.getInstance()
            .getModContainer(MOD_ID)
            .orElseThrow()
            .getMetadata()
            .getVersion()
            .getFriendlyString();
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static int textRevision;

    public static int textRevision() {
        return textRevision;
    }

    @Override
    public void onInitializeClient() {
        ResourceLoader.get(ResourceType.CLIENT_RESOURCES).registerReloader(
                Identifier.of(MOD_ID, "text_cache"), (SynchronousResourceReloader) manager -> textRevision++);
        RapidsConfig config = RapidsConfig.load();
        EquipmentAttributeDisplays.load();
        ItemSlotTintRenderer.load();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            DpimEquipmentReader.clear();
            ItemSlotTintRenderer.clear();
        });
        AtomicLong clientTicks = new AtomicLong();
        TopicSnapshotStore store = new TopicSnapshotStore(
                clientTicks::get,
                topic -> BigDecimal.valueOf(config.displaySeconds(topic)).multiply(BigDecimal.valueOf(20L))
        );
        PlayerVitalsState playerVitals = new PlayerVitalsState();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            clientTicks.incrementAndGet();
            store.expireCompleted();
            ItemSlotTintRenderer.tick(client);
        });
        RapidsDataReceiver.register(store, playerVitals);
        registerKeyBindings(config);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.of(MOD_ID,"skill_cooldowns"),
                com.atenls.rapidsutils.client.render.SkillCooldownRenderer::hotbar);
        HudElementRegistry.replaceElement(
                VanillaHudElements.ARMOR_BAR,
                vanilla -> (context, tickCounter) -> {
                }
        );
        HudElementRegistry.replaceElement(
                VanillaHudElements.FOOD_BAR,
                vanilla -> (context, tickCounter) -> {
                }
        );
        HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, vanilla -> (context, ticks) -> {
            var client = MinecraftClient.getInstance();
            var player = client.player;
            if (playerVitals.snapshot().isEmpty() || player == null) {
                vanilla.render(context, ticks);
            } else if (player.experienceLevel > 0 && client.interactionManager != null
                    && client.interactionManager.hasExperienceBar()) {
                HotbarRenderer.level(context, config.hotbarStyle, player.experienceLevel);
            }
        });
        PlayerVitalsHudRenderer playerVitalsRenderer = new PlayerVitalsHudRenderer(playerVitals, config);
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.HEALTH_BAR,
                PlayerVitalsHudRenderer.ID,
                playerVitalsRenderer::render
        );
        HudStatusBarHeightRegistry.addLeft(
                PlayerVitalsHudRenderer.ID,
                player -> playerVitals.snapshot().isPresent() ? PlayerVitalsHudRenderer.STATUS_BAR_HEIGHT : 0
        );
        HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, vanilla -> (context, tickCounter) -> {
            if (playerVitals.snapshot().isEmpty()) {
                vanilla.render(context, tickCounter);
            }
        });
        RapidsHudRenderer renderer = new RapidsHudRenderer(store, config);
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.of(MOD_ID, "data_hud"),
                renderer::render
        );
        LOGGER.info("RapidsUtils client initialized");
    }

    private static void registerKeyBindings(RapidsConfig config) {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "general"));
        KeyBinding toggleHud = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.rapidsutils.toggle_hud",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                category
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.currentScreen != null) {
                return;
            }
            while (toggleHud.wasPressed()) {
                config.enabled = !config.enabled;
                config.save();
            }
        });
    }
}
