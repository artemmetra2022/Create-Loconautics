package com.lycoris.loconautics.network.packets.train;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.content.trainlighting.TrainLightingServerState;
import com.lycoris.loconautics.content.trainlighting.TrainLightBlock;
import com.lycoris.loconautics.content.trainlighting.TrainLightBlockEntity;
import com.lycoris.loconautics.common.sable.SubLevelBlocks;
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
            syncPhysicalLights(sub, packet.headlightMode(), packet.bufferMode());
        });
    }

    private static void syncPhysicalLights(SubLevel sub, int headlightMode, int bufferMode) {
        var plotBounds = sub.getPlot().getBoundingBox();
        for (var be : SubLevelBlocks.blockEntities(sub)) {
            if (!(be instanceof TrainLightBlockEntity light)) continue;
            var pos = be.getBlockPos();
            if (pos.getX() < plotBounds.minX() || pos.getX() > plotBounds.maxX()
                    || pos.getY() < plotBounds.minY() || pos.getY() > plotBounds.maxY()
                    || pos.getZ() < plotBounds.minZ() || pos.getZ() > plotBounds.maxZ()) continue;
            if (!(light.getBlockState().getBlock() instanceof TrainLightBlock)) continue;

            // The plate drives the lit state only; which lamp sits in a socket, and whether
            // it is white or red, is the player's choice and is never overwritten here.
            for (int socket = 0; socket < TrainLightBlockEntity.SOCKETS; socket++) {
                TrainLightBlockEntity.Lamp lamp = light.lamp(socket);
                if (lamp == TrainLightBlockEntity.Lamp.EMPTY) continue;
                boolean lit = lamp == TrainLightBlockEntity.Lamp.HEADLIGHT
                        ? headlightMode != 0
                        : bufferMode != 1;
                light.setLit(socket, lit);
            }
        }
    }
}
