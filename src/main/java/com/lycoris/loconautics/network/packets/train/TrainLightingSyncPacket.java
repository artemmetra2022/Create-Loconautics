package com.lycoris.loconautics.network.packets.train;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.content.trainlighting.TrainLightingClientState;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record TrainLightingSyncPacket(UUID subLevelId, int headlightMode, int bufferMode, boolean removed)
        implements CustomPacketPayload {
    public static final Type<TrainLightingSyncPacket> TYPE =
            new Type<>(LoconauticsConstants.id("train_lighting_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TrainLightingSyncPacket> STREAM_CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, TrainLightingSyncPacket::subLevelId,
                    ByteBufCodecs.VAR_INT, TrainLightingSyncPacket::headlightMode,
                    ByteBufCodecs.VAR_INT, TrainLightingSyncPacket::bufferMode,
                    ByteBufCodecs.BOOL, TrainLightingSyncPacket::removed,
                    TrainLightingSyncPacket::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(TrainLightingSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (packet.removed()) TrainLightingClientState.remove(packet.subLevelId());
            else TrainLightingClientState.put(packet.subLevelId(), packet.headlightMode(), packet.bufferMode());
        });
    }
}
