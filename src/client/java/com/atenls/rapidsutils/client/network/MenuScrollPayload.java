package com.atenls.rapidsutils.client.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record MenuScrollPayload(long session, int slot, int step) implements CustomPayload {
    public static final Id<MenuScrollPayload> ID = new Id<>(Identifier.of("rapids", "menu_scroll"));
    public static final PacketCodec<RegistryByteBuf, MenuScrollPayload> CODEC =
            PacketCodec.of(MenuScrollPayload::write, MenuScrollPayload::read);

    private static MenuScrollPayload read(RegistryByteBuf buffer) {
        if (buffer.readableBytes() != 11 || buffer.readByte() != 1) {
            throw new IllegalArgumentException("Invalid menu scroll payload");
        }
        return new MenuScrollPayload(buffer.readLong(), buffer.readUnsignedByte(), buffer.readByte());
    }

    private void write(RegistryByteBuf buffer) {
        buffer.writeByte(1).writeLong(session).writeByte(slot).writeByte(step);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
