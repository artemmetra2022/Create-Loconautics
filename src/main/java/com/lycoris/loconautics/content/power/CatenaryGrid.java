package com.lycoris.loconautics.content.power;

import com.lycoris.loconautics.content.overhead.ElectricTractionMotorBlockEntity;
import com.lycoris.loconautics.content.overhead.OverheadBlocks;
import com.lycoris.loconautics.common.advancement.TrainAdvancements;
import de.mrjulsen.wires.graph.WireGraph;
import de.mrjulsen.wires.graph.WireGraphManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Per-level catenary power grid.
 *
 * <p>The grid is a set of sections. A section is a connected run of contact wire
 * fed by one or more substations. Every section has a current capacity, a current
 * demand and a per-unit voltage. Demand above capacity sags the voltage first and
 * trips the section breaker after a short overload, exactly like a real feeder.</p>
 *
 * <p>Sections are rebuilt from geometry every {@link #RECOMPUTE_TICKS} ticks rather
 * than stored in the world, so placing or breaking a wire needs no bookkeeping.
 * Both wire systems are understood: the simplified {@code overhead_contact_wire}
 * block and the Pantographs &amp; Wires graph.</p>
 *
 * <p>Compatibility rule: a level with no substation keeps the old behaviour, where
 * every wire is live. As soon as one substation exists, only fed sections are live.</p>
 */
public final class CatenaryGrid {

    public static final int RECOMPUTE_TICKS = 10;
    private static final int MAX_WIRES_PER_SECTION = 4096;
    private static final int MAX_SECTION_RADIUS = 512;
    private static final float OVERLOAD_MARGIN = 1.15f;
    private static final int TRIPS_AFTER_RECOMPUTES = 6;
    private static final int RECLOSE_TICKS = 120;
    private static final int MAX_RECLOSE_ATTEMPTS = 3;
    private static final float LIVE_THRESHOLD = 0.05f;

    /** One electrical section: a connected wire run and the substations feeding it. */
    private static final class Section {
        final Set<Long> wires = new HashSet<>();
        final Set<CatenarySubstationBlockEntity> sources = new HashSet<>();
        float capacityA;
        float demandA;
        float voltageRatio = 1f;
        boolean tripped;
        boolean lockedOut;
        boolean trippedAnnounced;
        long recloseAt;
        int overloadStreak;
        int recloseAttempts;
    }

    private static final class LevelState {
        long lastCompute = Long.MIN_VALUE;
        final Map<Long, Section> sectionByWire = new HashMap<>();
        final List<Section> sections = new ArrayList<>();
        final Set<CatenarySubstationBlockEntity> substations = new HashSet<>();
        final Set<ElectricTractionMotorBlockEntity> consumers = new HashSet<>();
    }

    private static final Map<ServerLevel, LevelState> STATES = new WeakHashMap<>();

    private CatenaryGrid() {
    }

    private static LevelState state(ServerLevel level) {
        return STATES.computeIfAbsent(level, ignored -> new LevelState());
    }

    public static void registerSource(ServerLevel level, CatenarySubstationBlockEntity substation) {
        state(level).substations.add(substation);
    }

    public static void unregisterSource(ServerLevel level, CatenarySubstationBlockEntity substation) {
        LevelState state = STATES.get(level);
        if (state != null) {
            state.substations.remove(substation);
        }
    }

    public static void registerConsumer(ServerLevel level, ElectricTractionMotorBlockEntity motor) {
        state(level).consumers.add(motor);
    }

    public static void unregisterConsumer(ServerLevel level, ElectricTractionMotorBlockEntity motor) {
        LevelState state = STATES.get(level);
        if (state != null) {
            state.consumers.remove(motor);
        }
    }

    /** Throttled recompute. Cheap to call from every substation tick. */
    public static void tick(ServerLevel level) {
        LevelState state = state(level);
        long now = level.getGameTime();
        if (state.lastCompute != Long.MIN_VALUE && now >= state.lastCompute
                && now - state.lastCompute < RECOMPUTE_TICKS) {
            return;
        }
        state.lastCompute = now;
        recompute(level, state);
    }

    /**
     * Per-unit voltage at a wire position. Returns 1 when the level has no
     * substation at all, which keeps pre-grid worlds working.
     */
    public static float voltageAt(ServerLevel level, BlockPos wire) {
        LevelState state = STATES.get(level);
        if (state == null || state.substations.isEmpty()) {
            return 1f;
        }
        Section section = state.sectionByWire.get(wire.asLong());
        if (section != null) {
            return section.voltageRatio;
        }
        // Not part of any fed section. Only treat it as dead when a substation is
        // close enough that this wire is clearly meant to belong to its network;
        // a substation on the other side of the world must not kill a remote line.
        return nearbySource(state, wire) ? 0f : 1f;
    }

    /** True when touching this wire position should hurt. */
    public static boolean isEnergized(ServerLevel level, BlockPos wire) {
        LevelState state = STATES.get(level);
        if (state == null || state.substations.isEmpty()) {
            return true;
        }
        Section section = state.sectionByWire.get(wire.asLong());
        if (section != null) {
            return !section.tripped && section.voltageRatio > LIVE_THRESHOLD;
        }
        return !nearbySource(state, wire);
    }

    private static boolean nearbySource(LevelState state, BlockPos wire) {
        double radiusSq = 64.0 * 64.0;
        for (CatenarySubstationBlockEntity substation : state.substations) {
            if (substation.getBlockPos().distSqr(wire) <= radiusSq) {
                return true;
            }
        }
        return false;
    }

    public static float nominalVoltageKv() {
        return com.lycoris.loconautics.config.LoconauticsConfig.POWER_NOMINAL_VOLTAGE_KV.get().floatValue();
    }

    private static void recompute(ServerLevel level, LevelState state) {
        List<Section> sections = new ArrayList<>();

        for (CatenarySubstationBlockEntity substation : new ArrayList<>(state.substations)) {
            if (substation.isRemoved() || substation.getLevel() != level) {
                state.substations.remove(substation);
                continue;
            }
            Set<Long> wires = flood(level, substation.getBlockPos());
            if (wires.isEmpty()) {
                substation.acceptGrid(0f, 0f, 1f, false, false);
                continue;
            }
            Section section = new Section();
            section.wires.addAll(wires);
            section.sources.add(substation);
            mergeInto(sections, section);
        }

        state.sectionByWire.clear();
        for (Section section : sections) {
            for (long wire : section.wires) {
                state.sectionByWire.put(wire, section);
            }
            section.capacityA = 0f;
            for (CatenarySubstationBlockEntity source : section.sources) {
                section.capacityA += source.getCapacityA();
            }
        }

        for (Section section : sections) {
            section.demandA = 0f;
            for (ElectricTractionMotorBlockEntity motor : new ArrayList<>(state.consumers)) {
                if (motor.isRemoved() || motor.getLevel() != level) {
                    state.consumers.remove(motor);
                    continue;
                }
                BlockPos wire = motor.catenaryWirePos();
                if (wire == null) {
                    continue;
                }
                if (state.sectionByWire.get(wire.asLong()) == section) {
                    section.demandA += motor.demandedAmps();
                }
            }
        }

        long now = level.getGameTime();
        for (Section section : sections) {
            updateBreaker(level, section, now);
            for (CatenarySubstationBlockEntity source : section.sources) {
                source.acceptGrid(section.capacityA, section.demandA,
                        section.voltageRatio, section.tripped, section.lockedOut);
            }
        }

        state.sections.clear();
        state.sections.addAll(sections);
    }

    private static void updateBreaker(ServerLevel level, Section section, long now) {
        // A manual reset always wins: the player has looked at the fault and wants
        // another attempt. It clears the lockout but does not clear the overload.
        for (CatenarySubstationBlockEntity source : section.sources) {
            if (source.consumeResetRequest()) {
                section.tripped = false;
                section.lockedOut = false;
                section.recloseAttempts = 0;
                section.overloadStreak = 0;
            }
        }

        if (section.tripped && !section.lockedOut && now >= section.recloseAt) {
            section.recloseAttempts++;
            if (section.recloseAttempts > MAX_RECLOSE_ATTEMPTS) {
                // Three failed recloses in a row: stop hammering the section and
                // require a human. This is what a real lockout relay does.
                section.lockedOut = true;
            } else {
                section.tripped = false;
                section.overloadStreak = 0;
            }
        }

        boolean overloaded = section.capacityA > 0f
                && section.demandA > section.capacityA * OVERLOAD_MARGIN;
        if (!section.tripped && overloaded) {
            section.overloadStreak++;
            if (section.overloadStreak >= TRIPS_AFTER_RECOMPUTES) {
                section.tripped = true;
                section.recloseAt = now + RECLOSE_TICKS;
            }
        } else if (!overloaded) {
            section.overloadStreak = 0;
        }

        if (section.tripped || section.capacityA <= 0f) {
            section.voltageRatio = 0f;
        } else if (section.demandA <= 0.01f) {
            section.voltageRatio = 1f;
        } else {
            section.voltageRatio = Math.min(1f, section.capacityA / section.demandA);
        }

        if (section.tripped && !section.trippedAnnounced) {
            announceBreaker(level, section, true);
        } else if (!section.tripped && section.trippedAnnounced) {
            announceBreaker(level, section, false);
        }
        section.trippedAnnounced = section.tripped;
    }

    private static void announceBreaker(ServerLevel level, Section section, boolean tripped) {
        for (CatenarySubstationBlockEntity source : section.sources) {
            BlockPos pos = source.getBlockPos();
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS,
                    tripped ? 0.9f : 0.6f, tripped ? 0.6f : 1.2f);
            if (tripped) {
                level.sendParticles(ParticleTypes.CRIT,
                        pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                        12, 0.3, 0.25, 0.3, 0.4);
                TrainAdvancements.breakerTripped(level, pos);
            }
        }
    }

    /** Merge a freshly flooded section with any section it physically overlaps. */
    private static void mergeInto(List<Section> sections, Section fresh) {
        Section target = null;
        for (Section existing : sections) {
            if (intersects(existing.wires, fresh.wires)) {
                target = existing;
                break;
            }
        }
        if (target == null) {
            sections.add(fresh);
            return;
        }
        target.wires.addAll(fresh.wires);
        target.sources.addAll(fresh.sources);
        // The merged set may now touch another section too; fold those in as well.
        for (int i = sections.size() - 1; i >= 0; i--) {
            Section other = sections.get(i);
            if (other != target && intersects(target.wires, other.wires)) {
                target.wires.addAll(other.wires);
                target.sources.addAll(other.sources);
                sections.remove(i);
            }
        }
    }

    private static boolean intersects(Set<Long> a, Set<Long> b) {
        Set<Long> small = a.size() <= b.size() ? a : b;
        Set<Long> large = small == a ? b : a;
        for (long value : small) {
            if (large.contains(value)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Flood fill over wire geometry starting one block away from the substation.
     * The walk is limited in both wire count and radius so a malformed graph can
     * never stall the server tick.
     */
    private static Set<Long> flood(ServerLevel level, BlockPos source) {
        Set<Long> wires = new HashSet<>();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();

        // A substation is a trackside cabinet, not a wire. Accept any wire cell in a
        // small box around it so placement does not have to be pixel perfect.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos seed = source.offset(dx, dy, dz);
                    if (isWire(level, seed) && seen.add(seed.asLong())) {
                        queue.add(seed.immutable());
                    }
                }
            }
        }

        while (!queue.isEmpty() && wires.size() < MAX_WIRES_PER_SECTION) {
            BlockPos current = queue.poll();
            if (!wires.add(current.asLong())) {
                continue;
            }
            if (current.distManhattan(source) > MAX_SECTION_RADIUS) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                BlockPos neighbour = current.relative(direction);
                long key = neighbour.asLong();
                if (seen.contains(key) || !isWire(level, neighbour)) {
                    continue;
                }
                seen.add(key);
                queue.add(neighbour.immutable());
            }
        }
        return wires;
    }

    /** A block belongs to the grid when it is a simplified wire or a PAW wire passes through it. */
    private static boolean isWire(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(OverheadBlocks.WIRE.get())) {
            return true;
        }
        for (WireGraph graph : WireGraphManager.getAll(level)) {
            if (!graph.getCollisionsInBlock(pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
