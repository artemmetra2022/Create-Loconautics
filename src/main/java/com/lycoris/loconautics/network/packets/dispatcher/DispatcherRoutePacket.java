package com.lycoris.loconautics.network.packets.dispatcher;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.content.dispatcher.DispatcherService;
import com.lycoris.loconautics.content.dispatcher.DispatcherJournal;
import com.lycoris.loconautics.content.trackswitch.TrackSwitchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A remote dispatcher command for a loaded track-switch stand. */
public record DispatcherRoutePacket(BlockPos terminalPos, String dimension,
                                    BlockPos switchPos, boolean automatic) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DispatcherRoutePacket> TYPE =
            new CustomPacketPayload.Type<>(LoconauticsConstants.id("dispatcher_route"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DispatcherRoutePacket> STREAM_CODEC =
            StreamCodec.of(DispatcherRoutePacket::write, DispatcherRoutePacket::read);

    private static void write(RegistryFriendlyByteBuf buf, DispatcherRoutePacket packet) {
        BlockPos.STREAM_CODEC.encode(buf, packet.terminalPos);
        buf.writeUtf(packet.dimension, 128);
        BlockPos.STREAM_CODEC.encode(buf, packet.switchPos);
        buf.writeBoolean(packet.automatic);
    }

    private static DispatcherRoutePacket read(RegistryFriendlyByteBuf buf) {
        return new DispatcherRoutePacket(BlockPos.STREAM_CODEC.decode(buf), buf.readUtf(128),
                BlockPos.STREAM_CODEC.decode(buf), buf.readBoolean());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(DispatcherRoutePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
            if (!player.serverLevel().hasChunkAt(packet.terminalPos())
                    || !DispatcherService.isTerminal(player.serverLevel(), packet.terminalPos())
                    || !player.position().closerThan(Vec3.atCenterOf(packet.terminalPos()), 16.0)) return;
            ResourceLocation dimension = ResourceLocation.tryParse(packet.dimension());
            if (dimension == null) return;
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dimension);
            ServerLevel targetLevel = player.getServer().getLevel(key);
            if (targetLevel == null || !targetLevel.hasChunkAt(packet.switchPos())) return;
            if (!(targetLevel.getBlockEntity(packet.switchPos()) instanceof TrackSwitchBlockEntity stand)) return;
            boolean success = packet.automatic() ? stand.setDispatcherBranch(-1)
                    : stand.advanceDispatcherBranch();
            if (!success) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "gui.loconautics.dispatcher.route_failed"), true);
            } else {
                DispatcherJournal.record(DispatcherJournal.ROUTE_CHANGED,
                        "Switch " + packet.switchPos().toShortString(), player.serverLevel().getGameTime());
            }
            PacketDistributor.sendToPlayer(player, DispatcherSnapshotPacket.of(packet.terminalPos(),
                    DispatcherService.snapshot(player.getServer()), false));
        });
    }
}
