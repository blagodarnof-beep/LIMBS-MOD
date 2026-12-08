package com.example.limbs;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

// mode: -1 призрака нет, 1 стоит, 2 машет рукой
public record GhostPayload(int mode, double x, double y, double z, float yaw) implements CustomPayload {
    public static final Id<GhostPayload> ID = new Id<>(Identifier.of("limbs", "ghost"));
    public static final PacketCodec<ByteBuf, GhostPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, GhostPayload::mode,
            PacketCodecs.DOUBLE, GhostPayload::x,
            PacketCodecs.DOUBLE, GhostPayload::y,
            PacketCodecs.DOUBLE, GhostPayload::z,
            PacketCodecs.FLOAT, GhostPayload::yaw,
            GhostPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
