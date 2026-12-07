package com.lycoris.loconautics.content.airbrake;

import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Shared brake pipe pressure bus per sub-level (car) and stationary world region.
 * Connects across coupled cars through BrakeHoseConnectorBlockEntity via 1D pressure diffusion.
 */
public final class AirPipeBus {

    private static final float PIPE_DIFFUSION_RATE = 0.35f;
    private static final float VENT_EXHAUST_PER_TICK = 0.45f;
    private static final double WORLD_CLUSTER_RADIUS_SQ = 16.0 * 16.0;

    private static final class PipeNode {
        float pressureBar;
        long lastVentTick = Long.MIN_VALUE;
        long lastTick = Long.MIN_VALUE;
    }

    private static final Map<ServerSubLevel, PipeNode> SUB_LEVEL_NODES = new WeakHashMap<>();
    /** One representative position per connected world cluster. */
    private static final Map<ServerLevel, Map<BlockPos, PipeNode>> WORLD_NODES = new WeakHashMap<>();
    /** Every world pipe position must resolve to the same node as its cluster. */
    private static final Map<ServerLevel, Map<BlockPos, PipeNode>> WORLD_NODE_LOOKUPS = new WeakHashMap<>();

    private AirPipeBus() {
    }

    @Nullable
    private static PipeNode getOrCreateNode(BlockEntity be) {
        Level level = be.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        SubLevel sub = Sable.HELPER.getContaining(be);
        if (sub instanceof ServerSubLevel serverSub) {
            return SUB_LEVEL_NODES.computeIfAbsent(serverSub, key -> restoreCarPipe(key, be));
        }
        return worldNode(serverLevel, be.getBlockPos());
    }

    // Restore both endpoints before equalize (or an exhaust) can touch either node.
    // A newly allocated node at 0 bar is not a pressure sample from a loaded car.
    private static PipeNode restoreCarPipe(ServerSubLevel sub, BlockEntity origin) {
        float[] saved = {Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY};
        collectSavedPressure(origin, saved);
        for (BlockEntity be : SubLevelBlocks.blockEntities(sub)) {
            if (be != origin && !be.isRemoved()) {
                collectSavedPressure(be, saved);
            }
        }
        PipeNode node = new PipeNode();
        for (float pressure : saved) {
            if (Float.isFinite(pressure)) {
                node.pressureBar = pressure;
                break;
            }
        }
        return node;
    }

    private static void collectSavedPressure(BlockEntity be, float[] saved) {
        // Legacy saves may have slightly different samples. Prefer the cab valve,
        // then the distributor, then the hose (which also covers pipe-only cars).
        // Within one tier, prefer the lower sample so loading cannot add air.
        int priority;
        float pressure;
        if (be instanceof DriverBrakeValveBlockEntity valve) {
            priority = 0;
            pressure = valve.savedPipePressure();
        } else if (be instanceof TripleValveBlockEntity valve) {
            priority = 1;
            pressure = valve.savedPipePressure();
        } else if (be instanceof BrakeHoseConnectorBlockEntity hose) {
            priority = 2;
            pressure = hose.savedPipePressure();
        } else {
            return;
        }
        if (Float.isFinite(pressure)) {
            saved[priority] = Math.min(saved[priority],
                    Mth.clamp(pressure, 0f, AirBrakeTuning.WORKING_PIPE_BAR));
        }
    }

    static boolean isCarPipe(BlockEntity be) {
        return be.getLevel() instanceof ServerLevel && Sable.HELPER.getContaining(be) instanceof ServerSubLevel;
    }

    static float pressureForSave(BlockEntity be, float fallback) {
        // Never allocate or restore a node from inside a block entity's NBT writer.
        if (be.getLevel() instanceof ServerLevel && Sable.HELPER.getContaining(be) instanceof ServerSubLevel sub) {
            PipeNode node = SUB_LEVEL_NODES.get(sub);
            if (node != null) {
                return node.pressureBar;
            }
        }
        return fallback;
    }

    private static PipeNode worldNode(ServerLevel level, BlockPos pos) {
        Map<BlockPos, PipeNode> lookups = WORLD_NODE_LOOKUPS.computeIfAbsent(level, k -> new HashMap<>());
        PipeNode cached = lookups.get(pos);
        if (cached != null) {
            return cached;
        }

        Map<BlockPos, PipeNode> nodes = WORLD_NODES.computeIfAbsent(level, k -> new HashMap<>());
        List<BlockPos> nearby = new ArrayList<>();
        for (BlockPos representative : nodes.keySet()) {
            if (representative.distSqr(pos) <= WORLD_CLUSTER_RADIUS_SQ) {
                nearby.add(representative);
            }
        }

        PipeNode target;
        if (nearby.isEmpty()) {
            target = new PipeNode();
            BlockPos key = pos.immutable();
            nodes.put(key, target);
            lookups.put(key, target);
            return target;
        }

        target = nodes.get(nearby.get(0));
        for (int i = 1; i < nearby.size(); i++) {
            BlockPos key = nearby.get(i);
            PipeNode other = nodes.remove(key);
            if (other == null || other == target) {
                continue;
            }
            // Merge the two clusters instead of leaving a second node with a stale
            // pressure that no newly placed pipe can ever reach.
            target.pressureBar = (target.pressureBar + other.pressureBar) * 0.5f;
            target.lastVentTick = Math.max(target.lastVentTick, other.lastVentTick);
            target.lastTick = Math.max(target.lastTick, other.lastTick);
            for (Map.Entry<BlockPos, PipeNode> entry : lookups.entrySet()) {
                if (entry.getValue() == other) {
                    entry.setValue(target);
                }
            }
        }
        lookups.put(pos.immutable(), target);
        return target;
    }

    public static float readPipePressure(BlockEntity reader) {
        PipeNode node = getOrCreateNode(reader);
        return node == null ? 0.0f : node.pressureBar;
    }

    public static void writePipePressure(BlockEntity source, float pressureBar) {
        PipeNode node = getOrCreateNode(source);
        if (node == null) {
            return;
        }
        long now = source.getLevel().getGameTime();
        // markVented() has already consumed this tick's vent flow. Do not drain it twice.
        node.pressureBar = Mth.clamp(pressureBar, 0f, AirBrakeTuning.WORKING_PIPE_BAR);
        node.lastTick = now;
    }

    /** Opens the emergency exhaust on the shared train pipe. Every distributor on
     * this car/consist sees the pressure collapse and applies its own cylinder. */
    public static void emergencyVent(BlockEntity trigger) {
        PipeNode node = getOrCreateNode(trigger);
        if (node == null || !(trigger.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        node.pressureBar = 0.0f;
        node.lastVentTick = now;
        node.lastTick = now;
    }

    public static void markVented(BlockEntity connector) {
        PipeNode node = getOrCreateNode(connector);
        if (node == null || !(connector.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        if (node.lastVentTick != now) {
            node.lastVentTick = now;
            node.pressureBar = Math.max(0f, node.pressureBar - VENT_EXHAUST_PER_TICK);
            node.lastTick = now;
        }
    }

    public static void equalize(BlockEntity a, BlockEntity b) {
        PipeNode nodeA = getOrCreateNode(a);
        PipeNode nodeB = getOrCreateNode(b);
        if (nodeA == null || nodeB == null || nodeA == nodeB) {
            return;
        }
        float diff = nodeA.pressureBar - nodeB.pressureBar;
        if (Math.abs(diff) <= 0.001f) {
            return;
        }
        float transfer = diff * PIPE_DIFFUSION_RATE * 0.5f;
        nodeA.pressureBar = Mth.clamp(nodeA.pressureBar - transfer, 0f, AirBrakeTuning.WORKING_PIPE_BAR);
        nodeB.pressureBar = Mth.clamp(nodeB.pressureBar + transfer, 0f, AirBrakeTuning.WORKING_PIPE_BAR);
    }

    /** Drops a broken pipe from the world cache. Without this the stale node keeps
     * its pressure and a replacement block placed on the same spot inherits it. */
    public static void remove(BlockEntity source) {
        if (!(source.getLevel() instanceof ServerLevel level)) {
            return;
        }
        SubLevel sub = Sable.HELPER.getContaining(source);
        if (sub instanceof ServerSubLevel) {
            return; // the node lives as long as the car, and dies with it
        }
        Map<BlockPos, PipeNode> lookups = WORLD_NODE_LOOKUPS.get(level);
        Map<BlockPos, PipeNode> nodes = WORLD_NODES.get(level);
        if (lookups == null || nodes == null) {
            return;
        }
        lookups.remove(source.getBlockPos());
        Iterator<Map.Entry<BlockPos, PipeNode>> it = nodes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, PipeNode> entry = it.next();
            if (!lookups.containsValue(entry.getValue())) {
                it.remove();
            }
        }
    }
}
