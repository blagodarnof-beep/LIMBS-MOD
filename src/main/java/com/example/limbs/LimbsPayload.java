package com.example.limbs;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

// implants: записи через запятую, например "0:mantis,body:eyes"
public record LimbsPayload(int entityId, int mask, String implants) implements CustomPayload {
    public static final Id<LimbsPayload> ID = new Id<>(Identifier.of("limbs", "sync"));
    public static final PacketCodec<ByteBuf, LimbsPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, LimbsPayload::entityId,
            PacketCodecs.VAR_INT, LimbsPayload::mask,
            PacketCodecs.STRING, LimbsPayload::implants,
            LimbsPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
