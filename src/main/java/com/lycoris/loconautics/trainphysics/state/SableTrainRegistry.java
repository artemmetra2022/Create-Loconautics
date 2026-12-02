package com.lycoris.loconautics.trainphysics.state;

import com.lycoris.loconautics.trainphysics.SableTrain;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SableTrainRegistry {

    private static final Map<UUID, SableTrain> TRAINS = new ConcurrentHashMap<>();
    /** Reverse lookup: Sable sub-level UUID -> train UUID. */
    private static final Map<UUID, UUID> SUBLEVEL_TRAINS = new ConcurrentHashMap<>();
    /** Forward lookup used to remove an old reverse entry when a train changes its car. */
    private static final Map<UUID, UUID> TRAIN_SUBLEVELS = new ConcurrentHashMap<>();
    // Stable read snapshot: physics paths enumerate trains many times per tick. Rebuild only
    // when registry membership changes instead of allocating a new ArrayList on every read.
    private static volatile List<SableTrain> TRAIN_SNAPSHOT = List.of();

    private SableTrainRegistry() {
    }

    public static void register(SableTrain train) {
        TRAINS.put(train.id(), train);
        refresh(train);
        rebuildSnapshot();
    }

    /** Refreshes the secondary index after the registered train replaces its car/sub-level. */
    public static void refresh(SableTrain train) {
        if (train == null || TRAINS.get(train.id()) != train) {
            return;
        }
        UUID oldSubLevel = TRAIN_SUBLEVELS.get(train.id());
        SableTrain.Car car = train.car();
        UUID newSubLevel = car == null ? null : car.subLevelId();
        if (oldSubLevel != null && !oldSubLevel.equals(newSubLevel)) {
            com.lycoris.loconautics.content.trainlighting.TrainLightingServerState.remove(oldSubLevel);
        }
        unindex(train.id());
        if (car == null || car.subLevelId() == null) {
            return;
        }
        UUID subLevelId = car.subLevelId();
        TRAIN_SUBLEVELS.put(train.id(), subLevelId);
        // A sub-level should normally have one train. Keep the latest registered owner,
        // while unindex() restores another live owner if a transient overlap is removed.
        SUBLEVEL_TRAINS.put(subLevelId, train.id());
    }

    public static SableTrain get(UUID id) {
        return TRAINS.get(id);
    }

    public static SableTrain remove(UUID id) {
        SableTrain removed = TRAINS.remove(id);
        UUID oldSubLevel = TRAIN_SUBLEVELS.get(id);
        if (oldSubLevel != null) {
            com.lycoris.loconautics.content.trainlighting.TrainLightingServerState.remove(oldSubLevel);
        }
        unindex(id);
        if (removed != null) {
            rebuildSnapshot();
        }
        return removed;
    }

    public static void clear() {
        com.lycoris.loconautics.content.trainlighting.TrainLightingServerState.clear();
        TRAINS.clear();
        SUBLEVEL_TRAINS.clear();
        TRAIN_SUBLEVELS.clear();
        TRAIN_SNAPSHOT = List.of();
    }

    private static void rebuildSnapshot() {
        TRAIN_SNAPSHOT = List.copyOf(TRAINS.values());
    }

    public static boolean isEmpty() {
        return TRAINS.isEmpty();
    }

    public static List<SableTrain> all() {
        return TRAIN_SNAPSHOT;
    }

    public static SableTrain bySubLevel(UUID subLevelId) {
        if (subLevelId == null) {
            return null;
        }
        UUID trainId = SUBLEVEL_TRAINS.get(subLevelId);
        if (trainId == null) {
            return null;
        }
        SableTrain train = TRAINS.get(trainId);
        SableTrain.Car car = train == null ? null : train.car();
        if (car != null && subLevelId.equals(car.subLevelId())) {
            return train;
        }
        // Repair a stale entry defensively. This is a rare recovery path, not the normal lookup.
        unindex(trainId);
        for (SableTrain candidate : TRAINS.values()) {
            SableTrain.Car candidateCar = candidate.car();
            if (candidateCar != null && subLevelId.equals(candidateCar.subLevelId())) {
                refresh(candidate);
                return candidate;
            }
        }
        return null;
    }

    private static void unindex(UUID trainId) {
        UUID oldSubLevel = TRAIN_SUBLEVELS.remove(trainId);
        if (oldSubLevel == null || !SUBLEVEL_TRAINS.remove(oldSubLevel, trainId)) {
            return;
        }
        // Preserve the previous behavior when a transient merge/split overlap exists:
        // another train for the same sub-level can become the owner when this one leaves.
        for (Map.Entry<UUID, UUID> entry : TRAIN_SUBLEVELS.entrySet()) {
            if (oldSubLevel.equals(entry.getValue()) && TRAINS.containsKey(entry.getKey())) {
                SUBLEVEL_TRAINS.putIfAbsent(oldSubLevel, entry.getKey());
                break;
            }
        }
    }
}
