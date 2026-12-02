package com.lycoris.loconautics.content.trainlighting;

import com.lycoris.loconautics.network.packets.train.TrainLightingSyncPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-authoritative lighting controls, indexed by the Sable sub-level (one train body). */
public final class TrainLightingServerState {
    public record State(int headlightMode, int bufferMode) {
        public State {
            headlightMode = Math.max(0, Math.min(2, headlightMode));
            bufferMode = Math.max(0, Math.min(3, bufferMode));
        }
        public static State defaults() { return new State(0, 0); }
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private TrainLightingServerState() {}

    public static State get(UUID subLevelId) {
        return STATES.getOrDefault(subLevelId, State.defaults());
    }

    public static void set(UUID subLevelId, State state) {
        if (subLevelId == null || state == null) return;
        STATES.put(subLevelId, state);
        PacketDistributor.sendToAllPlayers(new TrainLightingSyncPacket(
                subLevelId, state.headlightMode(), state.bufferMode(), false));
    }

    public static void remove(UUID subLevelId) {
        if (subLevelId == null) return;
        STATES.remove(subLevelId);
        PacketDistributor.sendToAllPlayers(new TrainLightingSyncPacket(subLevelId, 0, 0, true));
    }

    public static void syncAllTo(ServerPlayer player) {
        STATES.forEach((id, state) -> PacketDistributor.sendToPlayer(player,
                new TrainLightingSyncPacket(id, state.headlightMode(), state.bufferMode(), false)));
    }

    public static void clear() { STATES.clear(); }
}
