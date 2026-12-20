package com.atenls.rapidsutils.client.network;

import com.atenls.rapidsutils.state.SkillCooldownState;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SkillCooldownPayload(byte[] bytes) implements CustomPayload {
    public static final Id<SkillCooldownPayload> ID = new Id<>(Identifier.of("rapidsclientdata","skill_cooldowns"));
    public static final PacketCodec<RegistryByteBuf, SkillCooldownPayload> CODEC =
            PacketCodec.of(SkillCooldownPayload::write, SkillCooldownPayload::read);

    private static SkillCooldownPayload read(RegistryByteBuf buffer) {
        int size = buffer.readableBytes();
        if (size > SkillCooldownState.MAX_BYTES) {
            buffer.skipBytes(size);
            return new SkillCooldownPayload(new byte[0]);
        }
        byte[] bytes = new byte[size];
        buffer.readBytes(bytes);
        return new SkillCooldownPayload(bytes);
    }
    private void write(RegistryByteBuf buffer) { buffer.writeBytes(bytes); }
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
