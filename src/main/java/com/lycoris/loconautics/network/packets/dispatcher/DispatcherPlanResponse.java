package com.lycoris.loconautics.network.packets.dispatcher;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.content.dispatcher.DispatcherRoutePlannerScreen;
import com.lycoris.loconautics.content.dispatcher.DispatcherRoutes;
import com.lycoris.loconautics.content.dispatcher.DispatcherRoutes.*;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record DispatcherPlanResponse(UUID session, int serial, Reply reply) implements CustomPacketPayload {
    public static final Type<DispatcherPlanResponse> TYPE = new Type<>(LoconauticsConstants.id("dispatcher_plan_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DispatcherPlanResponse> STREAM_CODEC =
            StreamCodec.of(DispatcherPlanResponse::write, DispatcherPlanResponse::read);
    private static void write(RegistryFriendlyByteBuf buf, DispatcherPlanResponse packet) {
        Reply r = packet.reply();
        buf.writeUUID(packet.session()); buf.writeVarInt(packet.serial()); buf.writeUtf(r.status(), 32);
        DispatcherPlanRequest.writeId(buf, r.token());
        buf.writeDouble(r.distance()); buf.writeVarInt(r.sections()); buf.writeVarInt(r.switches());
        writeChoices(buf, r.signals()); writeChoices(buf, r.stations()); writeChoices(buf, r.active());
        buf.writeVarInt(r.notes().size());
        for (Note n : r.notes()) { buf.writeUtf(n.type(), 16); buf.writeBlockPos(n.pos()); buf.writeUtf(n.detail(), 72); }
        buf.writeBoolean(r.catalogLimited());
    }
    private static DispatcherPlanResponse read(RegistryFriendlyByteBuf buf) {
        UUID session = buf.readUUID(); int serial = buf.readVarInt(); String status = buf.readUtf(32);
        UUID token = DispatcherPlanRequest.readId(buf);
        double distance = buf.readDouble(); int sections = buf.readVarInt(); int switches = buf.readVarInt();
        if (!Double.isFinite(distance) || distance < 0 || sections < 0 || switches < 0) throw new DecoderException("route summary");
        List<Choice> signals = readChoices(buf), stations = readChoices(buf), active = readChoices(buf);
        int count = count(buf, DispatcherRoutes.MAX_NOTES);
        List<Note> notes = new ArrayList<>(count);
        for (int i = 0; i < count; i++) notes.add(new Note(buf.readUtf(16), buf.readBlockPos(), buf.readUtf(72)));
        return new DispatcherPlanResponse(session, serial, new Reply(status, token, distance, sections, switches,
                signals, stations, active, List.copyOf(notes), buf.readBoolean()));
    }
    private static void writeChoices(RegistryFriendlyByteBuf buf, List<Choice> choices) {
        buf.writeVarInt(choices.size());
        for (Choice c : choices) {
            buf.writeUUID(c.id()); buf.writeBoolean(c.side()); buf.writeBlockPos(c.pos()); buf.writeUtf(c.name(), 72);
        }
    }
    private static List<Choice> readChoices(RegistryFriendlyByteBuf buf) {
        int count = count(buf, DispatcherRoutes.MAX_OPTIONS);
        List<Choice> choices = new ArrayList<>(count);
        for (int i = 0; i < count; i++) choices.add(new Choice(buf.readUUID(), buf.readBoolean(), buf.readBlockPos(), buf.readUtf(72)));
        return List.copyOf(choices);
    }
    private static int count(RegistryFriendlyByteBuf buf, int max) {
        int count = buf.readVarInt();
        if (count < 0 || count > max) throw new DecoderException("route list: " + count);
        return count;
    }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(DispatcherPlanResponse packet, IPayloadContext context) {
        context.enqueueWork(() -> DispatcherRoutePlannerScreen.receive(packet));
    }
}
