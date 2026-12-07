package com.lycoris.loconautics.network.packets.dispatcher;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.content.dispatcher.DispatcherRoutes;
import com.lycoris.loconautics.content.dispatcher.DispatcherService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record DispatcherPlanRequest(BlockPos terminal, UUID session, int serial, DispatcherRoutes.Action action,
                                    UUID signal, boolean side, UUID station, UUID proof) implements CustomPacketPayload {
    public static final Type<DispatcherPlanRequest> TYPE = new Type<>(LoconauticsConstants.id("dispatcher_plan_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DispatcherPlanRequest> STREAM_CODEC =
            StreamCodec.of(DispatcherPlanRequest::write, DispatcherPlanRequest::read);
    private static void write(RegistryFriendlyByteBuf buf, DispatcherPlanRequest p) {
        buf.writeBlockPos(p.terminal()); buf.writeUUID(p.session()); buf.writeVarInt(p.serial());
        buf.writeEnum(p.action()); writeId(buf, p.signal()); buf.writeBoolean(p.side());
        writeId(buf, p.station()); writeId(buf, p.proof());
    }
    private static DispatcherPlanRequest read(RegistryFriendlyByteBuf buf) {
        return new DispatcherPlanRequest(buf.readBlockPos(), buf.readUUID(), buf.readVarInt(),
                buf.readEnum(DispatcherRoutes.Action.class), readId(buf), buf.readBoolean(), readId(buf), readId(buf));
    }
    static void writeId(RegistryFriendlyByteBuf buf, UUID id) {
        buf.writeBoolean(id != null);
        if (id != null) buf.writeUUID(id);
    }
    static UUID readId(RegistryFriendlyByteBuf buf) { return buf.readBoolean() ? buf.readUUID() : null; }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(DispatcherPlanRequest packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
            var level = player.serverLevel();
            if (!level.hasChunkAt(packet.terminal()) || !DispatcherService.isTerminal(level, packet.terminal())
                    || !player.position().closerThan(Vec3.atCenterOf(packet.terminal()), 16)) return;
            var reply = DispatcherRoutes.execute(player, packet.terminal(), packet.session(), packet.action(),
                    packet.signal(), packet.side(), packet.station(), packet.proof());
            PacketDistributor.sendToPlayer(player, new DispatcherPlanResponse(packet.session(), packet.serial(), reply));
        });
    }
}
