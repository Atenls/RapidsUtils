package com.atenls.rapidsutils.client.network;

import com.atenls.rapidsutils.state.GhostMarkers;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record GhostPayload(byte[] bytes) implements CustomPayload {
    public static final Id<GhostPayload> ID = new Id<>(Identifier.of("rapids", "ghosts"));
    public static final PacketCodec<RegistryByteBuf, GhostPayload> CODEC =
            PacketCodec.of(GhostPayload::write, GhostPayload::read);

    private static GhostPayload read(RegistryByteBuf buffer) {
        int size = buffer.readableBytes();
        if (size > GhostMarkers.MAX_BYTES) {
            buffer.skipBytes(size);
            return new GhostPayload(new byte[0]);
        }
        byte[] bytes = new byte[size];
        buffer.readBytes(bytes);
        return new GhostPayload(bytes);
    }
    private void write(RegistryByteBuf buffer) { buffer.writeBytes(bytes); }
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
