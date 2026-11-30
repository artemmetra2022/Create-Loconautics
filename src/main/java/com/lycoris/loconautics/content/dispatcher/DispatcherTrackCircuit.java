package com.lycoris.loconautics.content.dispatcher;

import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.state.CreateTrainShadow;
import com.lycoris.loconautics.trainphysics.state.SableTrainRegistry;
import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Train;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Shared, short-lived spatial train index used by every dispatcher track-circuit detector. */
public final class DispatcherTrackCircuit {
    private static final long REFRESH_TICKS = 10L;
    private static final double HORIZONTAL_RANGE_SQUARED = 2.25 * 2.25;
    private static final double VERTICAL_RANGE = 3.5;
    private static final Map<MinecraftServer, Cache> CACHES = new WeakHashMap<>();

    private static final class Cache {
        long sampledAt = Long.MIN_VALUE;
        Map<ResourceKey<Level>, Map<Long, List<Vec3>>> positions = Map.of();
    }

    private DispatcherTrackCircuit() { }

    public static boolean occupied(ServerLevel level, BlockPos detectorPos) {
        if (level == null || detectorPos == null) return false;
        MinecraftServer server = level.getServer();
        long now = server.overworld() == null ? level.getGameTime() : server.overworld().getGameTime();
        Cache cache;
        synchronized (CACHES) {
            cache = CACHES.computeIfAbsent(server, ignored -> new Cache());
            if (cache.sampledAt == Long.MIN_VALUE || now - cache.sampledAt >= REFRESH_TICKS || now < cache.sampledAt) {
                cache.positions = sample(server);
                cache.sampledAt = now;
            }
        }

        Map<Long, List<Vec3>> chunks = cache.positions.get(level.dimension());
        if (chunks == null || chunks.isEmpty()) return false;
        Vec3 center = Vec3.atCenterOf(detectorPos);
        int chunkX = detectorPos.getX() >> 4;
        int chunkZ = detectorPos.getZ() >> 4;
        for (int x = chunkX - 1; x <= chunkX + 1; x++) {
            for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
                List<Vec3> markers = chunks.get(chunkKey(x, z));
                if (markers == null) continue;
                for (Vec3 position : markers) {
                    if (Math.abs(position.y - center.y) > VERTICAL_RANGE) continue;
                    double dx = position.x - center.x;
                    double dz = position.z - center.z;
                    if (dx * dx + dz * dz <= HORIZONTAL_RANGE_SQUARED) return true;
                }
            }
        }
        return false;
    }

    private static Map<ResourceKey<Level>, Map<Long, List<Vec3>>> sample(MinecraftServer server) {
        Map<ResourceKey<Level>, Map<Long, List<Vec3>>> byDimension = new HashMap<>();
        if (Create.RAILWAYS != null) {
            for (Train train : new ArrayList<>(Create.RAILWAYS.trains.values())) {
                if (train == null || train.invalid || CreateTrainShadow.isShadow(train)) continue;
                for (ResourceKey<Level> dimension : train.getPresentDimensions()) {
                    BlockPos position = train.getPositionInDimension(dimension).orElse(null);
                    if (position != null) add(byDimension, dimension, Vec3.atCenterOf(position));
                }
            }
        }
        for (SableTrain train : SableTrainRegistry.all()) {
            if (train == null || train.level() == null) continue;
            Train shadow = CreateTrainShadow.of(train.id());
            if (shadow != null && CreateTrainShadow.isShadow(shadow)) continue;
            Vec3 position = DispatcherService.positionOf(train);
            if (position != null && Double.isFinite(position.x) && Double.isFinite(position.y)
                    && Double.isFinite(position.z)) {
                add(byDimension, train.level().dimension(), position);
            }
        }

        Map<ResourceKey<Level>, Map<Long, List<Vec3>>> immutable = new HashMap<>();
        byDimension.forEach((dimension, chunks) -> {
            Map<Long, List<Vec3>> frozenChunks = new HashMap<>();
            chunks.forEach((key, positions) -> frozenChunks.put(key, List.copyOf(positions)));
            immutable.put(dimension, Map.copyOf(frozenChunks));
        });
        return Map.copyOf(immutable);
    }

    private static void add(Map<ResourceKey<Level>, Map<Long, List<Vec3>>> map,
                            ResourceKey<Level> dimension, Vec3 position) {
        int chunkX = BlockPos.containing(position).getX() >> 4;
        int chunkZ = BlockPos.containing(position).getZ() >> 4;
        map.computeIfAbsent(dimension, ignored -> new HashMap<>())
                .computeIfAbsent(chunkKey(chunkX, chunkZ), ignored -> new ArrayList<>())
                .add(position);
    }

    private static long chunkKey(int x, int z) {
        return ((long) x & 0xffffffffL) | (((long) z & 0xffffffffL) << 32);
    }

    public static void clearAll() {
        synchronized (CACHES) {
            CACHES.clear();
        }
    }
}
