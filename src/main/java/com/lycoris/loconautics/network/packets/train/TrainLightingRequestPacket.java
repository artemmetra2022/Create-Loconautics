package com.lycoris.loconautics.network.packets.train;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.content.trainlighting.TrainLightingServerState;
import com.lycoris.loconautics.content.trainlighting.TrainLightingBlocks;
import com.lycoris.loconautics.content.trainlighting.TrainLightBlock;
import com.lycoris.loconautics.content.trainlighting.TrainLightBlockEntity;
import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.state.SableTrainRegistry;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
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
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        var blockEntities = SubLevelBlocks.blockEntities(sub);
        for (var be : blockEntities) {
            if (!(be instanceof TrainLightBlockEntity)) continue;
            var pos = be.getBlockPos();
            if (pos.getX() < plotBounds.minX() || pos.getX() > plotBounds.maxX()
                    || pos.getY() < plotBounds.minY() || pos.getY() > plotBounds.maxY()
                    || pos.getZ() < plotBounds.minZ() || pos.getZ() > plotBounds.maxZ()) continue;
            minX = Math.min(minX, pos.getX());
            maxX = Math.max(maxX, pos.getX());
            minZ = Math.min(minZ, pos.getZ());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        boolean alongX = maxX != Integer.MIN_VALUE && maxZ != Integer.MIN_VALUE
                && (maxX - minX) > (maxZ - minZ);
        double centerX = minX == Integer.MAX_VALUE ? 0 : (minX + maxX + 1.0) * 0.5;
        double centerZ = minZ == Integer.MAX_VALUE ? 0 : (minZ + maxZ + 1.0) * 0.5;
        SableTrain train = SableTrainRegistry.bySubLevel(sub.getUniqueId());
        boolean reverse = train != null && train.speed() < -0.001;

        for (var be : blockEntities) {
            if (!(be instanceof TrainLightBlockEntity)) continue;
            var pos = be.getBlockPos();
            if (pos.getX() < plotBounds.minX() || pos.getX() > plotBounds.maxX()
                    || pos.getY() < plotBounds.minY() || pos.getY() > plotBounds.maxY()
                    || pos.getZ() < plotBounds.minZ() || pos.getZ() > plotBounds.maxZ()) continue;
            BlockState state = be.getBlockState();
            if (!(state.getBlock() instanceof TrainLightBlock)) continue;

            boolean lit;
            if (state.is(TrainLightingBlocks.HEADLIGHT.get())) {
                lit = headlightMode != 0 || state.getValue(TrainLightBlock.MANUAL)
                        || state.getValue(TrainLightBlock.POWERED);
            } else {
                lit = bufferMode != 1 || state.getValue(TrainLightBlock.MANUAL)
                        || state.getValue(TrainLightBlock.POWERED);
            }

            BlockState updated = state.setValue(TrainLightBlock.LIT, lit);
            if (state.is(TrainLightingBlocks.MARKER_LIGHT.get())
                    && !state.getValue(TrainLightBlock.MANUAL_RED)) {
                boolean red = switch (bufferMode) {
                    case 1, 2 -> false;
                    case 3 -> true;
                    default -> {
                        boolean positiveEnd = alongX
                                ? pos.getX() + 0.5 >= centerX
                                : pos.getZ() + 0.5 >= centerZ;
                        yield positiveEnd == reverse;
                    }
                };
                updated = updated.setValue(TrainLightBlock.RED, red);
            }
            if (!updated.equals(state)) {
                sub.getLevel().setBlock(pos, updated, Block.UPDATE_ALL);
            }
        }
    }
}
