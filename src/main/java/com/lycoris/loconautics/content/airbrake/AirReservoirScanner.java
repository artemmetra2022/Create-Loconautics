package com.lycoris.loconautics.content.airbrake;

import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Finds AirReservoirBlockEntity and AirCompressorBlockEntity on the same carriage (ServerSubLevel)
 * so engine-room reservoirs feed cab brake valves without requiring direct adjacency.
 * Falls back to the 26-neighbourhood when placed in the world outside a sub-level.
 */
public final class AirReservoirScanner {

    private static final int SCAN_INTERVAL_TICKS = 10;

    /**
     * Blocks in the ordinary world are not part of a sub-level scan. A six-neighbour
     * lookup alone made a perfectly good reservoir invisible when it stood one block
     * diagonally from the compressor or the valve, so use the whole 26-neighbourhood.
     */
    private static void forEachNearby(BlockEntity origin, java.util.function.Consumer<BlockPos> visitor) {
        BlockPos p = origin.getBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    visitor.accept(p.offset(dx, dy, dz));
                }
            }
        }
    }

    private record Scan(long tick, List<BlockPos> reservoirs, List<BlockPos> compressors,
                        List<BlockPos> distributors, List<BlockPos> driverValves) {
    }

    private static final Map<ServerSubLevel, Scan> SCANS = new WeakHashMap<>();

    private AirReservoirScanner() {
    }


    public static boolean hasReservoir(BlockEntity origin) {
        if (!(origin.getLevel() instanceof ServerLevel level)) return false;
        SubLevel sub = Sable.HELPER.getContaining(origin);
        if (sub instanceof ServerSubLevel serverSub && !serverSub.isRemoved()) {
            return !scan(serverSub).reservoirs().isEmpty();
        }
        final boolean[] found = {false};
        forEachNearby(origin, pos -> {
            if (!found[0] && level.getBlockEntity(pos) instanceof AirReservoirBlockEntity) found[0] = true;
        });
        return found[0];
    }

    public static boolean hasDistributor(BlockEntity origin) {
        if (!(origin.getLevel() instanceof ServerLevel level)) return false;
        SubLevel sub = Sable.HELPER.getContaining(origin);
        if (sub instanceof ServerSubLevel serverSub && !serverSub.isRemoved()) {
            return !scan(serverSub).distributors().isEmpty();
        }
        final boolean[] found = {false};
        forEachNearby(origin, pos -> {
            if (!found[0] && level.getBlockEntity(pos) instanceof TripleValveBlockEntity) found[0] = true;
        });
        return found[0];
    }

    /** True when a driver's brake valve can feed this car's brake pipe. */
    public static boolean hasDriverValve(BlockEntity origin) {
        if (!(origin.getLevel() instanceof ServerLevel level)) return false;
        SubLevel sub = Sable.HELPER.getContaining(origin);
        if (sub instanceof ServerSubLevel serverSub && !serverSub.isRemoved()) {
            return !scan(serverSub).driverValves().isEmpty();
        }
        final boolean[] found = {false};
        forEachNearby(origin, pos -> {
            if (!found[0] && level.getBlockEntity(pos) instanceof DriverBrakeValveBlockEntity) found[0] = true;
        });
        return found[0];
    }

    public static boolean hasRequiredCompressorTargets(BlockEntity origin) {
        return hasReservoir(origin) && hasDistributor(origin);
    }

    /**
     * Shared air supply draw. The pipe pressure is the lower bound: a reservoir at
     * or below the current pipe pressure cannot push air into it.
     */
    public static float drawAir(BlockEntity origin, float requestedBar, float pipePressure) {
        if (requestedBar <= 0f || pipePressure >= AirBrakeTuning.WORKING_PIPE_BAR) {
            return 0f;
        }
        float remaining = requestedBar;
        for (AirReservoirBlockEntity reservoir : findReservoirs(origin)) {
            if (remaining <= 0.0001f) break;
            if (reservoir.getPressureBar() > pipePressure) {
                remaining -= reservoir.drawAir(Math.min(remaining, reservoir.getPressureBar() - pipePressure));
            }
        }
        for (AirCompressorBlockEntity compressor : findCompressors(origin)) {
            if (remaining <= 0.0001f) break;
            if (compressor.getPressureBar() > pipePressure) {
                remaining -= compressor.drawAir(Math.min(remaining, compressor.getPressureBar() - pipePressure));
            }
        }
        return requestedBar - remaining;
    }

    public static List<AirReservoirBlockEntity> findReservoirs(BlockEntity origin) {
        List<AirReservoirBlockEntity> out = new ArrayList<>();
        if (!(origin.getLevel() instanceof ServerLevel level)) {
            return out;
        }
        SubLevel sub = Sable.HELPER.getContaining(origin);
        if (sub instanceof ServerSubLevel serverSub && !serverSub.isRemoved()) {
            Scan scan = scan(serverSub);
            ServerLevel subLevel = serverSub.getLevel();
            for (BlockPos pos : scan.reservoirs()) {
                if (!pos.equals(origin.getBlockPos())
                        && subLevel.getBlockEntity(pos) instanceof AirReservoirBlockEntity reservoir) {
                    out.add(reservoir);
                }
            }
            return out;
        }
        forEachNearby(origin, pos -> {
            if (level.getBlockEntity(pos) instanceof AirReservoirBlockEntity reservoir && !out.contains(reservoir)) {
                out.add(reservoir);
            }
        });
        return out;
    }

    public static List<AirCompressorBlockEntity> findCompressors(BlockEntity origin) {
        List<AirCompressorBlockEntity> out = new ArrayList<>();
        if (!(origin.getLevel() instanceof ServerLevel level)) {
            return out;
        }
        SubLevel sub = Sable.HELPER.getContaining(origin);
        if (sub instanceof ServerSubLevel serverSub && !serverSub.isRemoved()) {
            Scan scan = scan(serverSub);
            ServerLevel subLevel = serverSub.getLevel();
            for (BlockPos pos : scan.compressors()) {
                if (!pos.equals(origin.getBlockPos())
                        && subLevel.getBlockEntity(pos) instanceof AirCompressorBlockEntity compressor) {
                    out.add(compressor);
                }
            }
            return out;
        }
        forEachNearby(origin, pos -> {
            if (level.getBlockEntity(pos) instanceof AirCompressorBlockEntity compressor && !out.contains(compressor)) {
                out.add(compressor);
            }
        });
        return out;
    }

    private static Scan scan(ServerSubLevel sub) {
        ServerLevel subLevel = sub.getLevel();
        long now = subLevel.getGameTime();
        Scan cached = SCANS.get(sub);
        if (cached != null && now - cached.tick() < SCAN_INTERVAL_TICKS && now >= cached.tick()) {
            return cached;
        }
        List<BlockPos> reservoirs = new ArrayList<>();
        List<BlockPos> compressors = new ArrayList<>();
        List<BlockPos> distributors = new ArrayList<>();
        List<BlockPos> driverValves = new ArrayList<>();
        SubLevelBlocks.forEachBlock(sub, (pos, state) -> {
            if (state.getBlock() instanceof AirReservoirBlock) {
                reservoirs.add(pos.immutable());
            } else if (state.getBlock() instanceof AirCompressorBlock) {
                compressors.add(pos.immutable());
            } else if (state.getBlock() instanceof TripleValveBlock) {
                distributors.add(pos.immutable());
            } else if (state.getBlock() instanceof DriverBrakeValveBlock) {
                driverValves.add(pos.immutable());
            }
            return true;
        });
        Scan fresh = new Scan(now, reservoirs, compressors, distributors, driverValves);
        SCANS.put(sub, fresh);
        return fresh;
    }
}
