package com.lycoris.loconautics.network.packets.train;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.content.trainlighting.TrainLightingServerState;
import com.lycoris.loconautics.trainphysics.state.SableTrainRegistry;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client request; the server resolves the player's actual train and never trusts an arbitrary target id. */
public record TrainLightingRequestPacket(UUID subLevelId, int headlightMode, int bufferMode)
        implements CustomPacketPayload {
    public static final Type<TrainLightingRequestPacket> TYPE =
            new Type<>(LoconauticsConstants.id("train_lighting_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TrainLightingRequestPacket> STREAM_CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, TrainLightingRequestPacket::subLevelId,
                    ByteBufCodecs.VAR_INT, TrainLightingRequestPacket::headlightMode,
                    ByteBufCodecs.VAR_INT, TrainLightingRequestPacket::bufferMode,
                    TrainLightingRequestPacket::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(TrainLightingRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
            if (packet.headlightMode() < 0 || packet.headlightMode() > 2
                    || packet.bufferMode() < 0 || packet.bufferMode() > 3) return;
            SubLevel sub = Sable.HELPER.getContaining(player.level(), player.blockPosition());
            if (sub == null || sub.isRemoved() || sub.getUniqueId() == null
                    || !sub.getUniqueId().equals(packet.subLevelId())
                    || SableTrainRegistry.bySubLevel(sub.getUniqueId()) == null) return;
            TrainLightingServerState.set(sub.getUniqueId(),
                    new TrainLightingServerState.State(packet.headlightMode(), packet.bufferMode()));
        });
    }
}
