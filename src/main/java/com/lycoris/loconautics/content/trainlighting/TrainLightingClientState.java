package com.lycoris.loconautics.content.trainlighting;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TrainLightingClientState {
    public record State(int headlightMode, int bufferMode) {}
    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private TrainLightingClientState() {}

    public static void put(UUID id, int headlightMode, int bufferMode) {
        if (id == null) return;
        STATES.put(id, new State(Math.max(0, Math.min(2, headlightMode)), Math.max(0, Math.min(3, bufferMode))));
    }
    public static State get(UUID id) { return STATES.getOrDefault(id, new State(0, 0)); }
    public static void remove(UUID id) { if (id != null) STATES.remove(id); }
    public static void clear() { STATES.clear(); }
}
