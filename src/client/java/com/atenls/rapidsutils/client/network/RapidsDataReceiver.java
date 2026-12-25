package com.atenls.rapidsutils.client.network;

import com.atenls.rapidsutils.client.RapidsUtilsClient;
import com.atenls.rapidsutils.client.ghost.GhostVisuals;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.minecraft.client.network.OtherClientPlayerEntity;
import com.atenls.rapidsutils.client.render.SkillCooldownRenderer;
import com.atenls.rapidsutils.protocol.DataEnvelopeParser;
import com.atenls.rapidsutils.protocol.PlayerVitalsParser;
import com.atenls.rapidsutils.state.PlayerVitalsState;
import com.atenls.rapidsutils.state.TopicSnapshotStore;
import com.atenls.rapidsutils.state.VersionReportState;
import net.fabricmc.fabric.api.client.networking.v1.C2SPlayChannelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class RapidsDataReceiver {
    private RapidsDataReceiver() {
    }

    public static void register(TopicSnapshotStore store, PlayerVitalsState playerVitals) {
        PayloadTypeRegistry.playS2C().register(GhostPayload.ID, GhostPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(GhostPayload.ID, (payload, context) ->
                GhostVisuals.MARKERS.apply(payload.bytes(), id -> {
                    var world = context.client().world;
                    return world != null && world.getEntityById(id) instanceof OtherClientPlayerEntity player
                            ? player.getUuid() : null;
                }));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof OtherClientPlayerEntity) GhostVisuals.MARKERS.unload(entity.getId());
        });
        PayloadTypeRegistry.playS2C().register(SkillCooldownPayload.ID, SkillCooldownPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(SkillCooldownPayload.ID, (payload, context) ->
                SkillCooldownRenderer.STATE.apply(payload.bytes(), System.nanoTime()));
        VersionReportState versionReport = new VersionReportState();
        PayloadTypeRegistry.playC2S().register(MenuScrollPayload.ID, MenuScrollPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RapidsVersionPayload.ID, RapidsVersionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RapidsDataPayload.ID, RapidsDataPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RapidsPlayerPayload.ID, RapidsPlayerPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(RapidsDataPayload.ID, (payload, context) ->
                DataEnvelopeParser.parse(payload.json()).ifPresentOrElse(
                        envelope -> {
                            if (store.apply(envelope) == TopicSnapshotStore.UpdateResult.CAPACITY_REACHED) {
                                RapidsUtilsClient.LOGGER.debug(
                                        "Ignored new rapidsclientdata:data topic: session topic limit ({}) reached",
                                        TopicSnapshotStore.MAX_TRACKED_TOPICS
                                );
                            }
                        },
                        () -> RapidsUtilsClient.LOGGER.debug("Ignored invalid rapidsclientdata:data payload")
                ));
        ClientPlayNetworking.registerGlobalReceiver(RapidsPlayerPayload.ID, (payload, context) ->
                PlayerVitalsParser.parse(payload.json()).ifPresentOrElse(
                        playerVitals::update,
                        () -> RapidsUtilsClient.LOGGER.debug("Ignored invalid rapidsclientdata:player payload")
                ));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (versionReport.onBackendJoin(ClientPlayNetworking.canSend(RapidsVersionPayload.ID))) {
                sendVersion(sender);
            }
        });
        C2SPlayChannelEvents.REGISTER.register((handler, sender, client, channels) -> {
            if (channels.contains(RapidsVersionPayload.ID.id()) && versionReport.onChannelRegistered()) {
                sendVersion(sender);
            }
        });
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, world) -> {
            GhostVisuals.MARKERS.clear();
            store.clear();
            playerVitals.clear();
            SkillCooldownRenderer.STATE.clear();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            versionReport.onDisconnect();
            GhostVisuals.MARKERS.clear();
            store.clear();
            playerVitals.clear();
            SkillCooldownRenderer.STATE.clear();
        });
    }

    private static void sendVersion(PacketSender sender) {
        sender.sendPacket(new RapidsVersionPayload(RapidsUtilsClient.VERSION));
    }
}
