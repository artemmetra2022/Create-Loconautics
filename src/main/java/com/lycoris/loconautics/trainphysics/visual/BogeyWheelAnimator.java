package com.lycoris.loconautics.trainphysics.visual;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry;
import com.lycoris.loconautics.trainphysics.wheels.WheelSlip;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

@OnlyIn(Dist.CLIENT)
public final class BogeyWheelAnimator {

    private static final Map<AbstractBogeyBlockEntity, Double> DERAIL_VEL = new WeakHashMap<>();
    private static final int BOGEY_SCAN_INTERVAL_TICKS = 1;
    private record BogeyCache(long tick, List<AbstractBogeyBlockEntity> bogeys) {}
    private static final Map<java.util.UUID, BogeyCache> BOGEY_CACHE = new HashMap<>();
    private static final double AIRBORNE_DECAY = 0.97;
    private static final double BLOCKED_SLIP = 0.10;
    private static final double SLIP_CHECK_MIN_SPEED = 0.02;
    private static final class WheelScratch {
        final Vector3d center = new Vector3d();
        final Vector3d current = new Vector3d();
        final Vector3d previous = new Vector3d();
        final Vector3d delta = new Vector3d();
        final Vector3d axis = new Vector3d();
        final BlockPos.MutableBlockPos localPosition = new BlockPos.MutableBlockPos();
        final BlockPos.MutableBlockPos foot = new BlockPos.MutableBlockPos();
    }
    private static final ThreadLocal<WheelScratch> WHEEL_SCRATCH =
            ThreadLocal.withInitial(WheelScratch::new);
    private static final Map<ResourceKey<Level>, java.util.Set<java.util.UUID>> STAFF_LOCKS =
            new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<AbstractBogeyBlockEntity, java.util.UUID> RENDERED =
            java.util.Collections.synchronizedMap(new WeakHashMap<>());

    private BogeyWheelAnimator() {
    }

    public static Quaternionf railWorldRotation(ClientSubLevel sub, AbstractBogeyBlockEntity be, Quaternionf dest) {
        BogeyRailPoints.Chord chord = BogeyRailPoints.chordAt(be, sub);
        if (chord != null) {
            return BogeyRailPoints.worldFrame(chord, dest).normalize();
        }
        var q = sub.renderPose().orientation();
        return dest.set((float) q.x(), (float) q.y(), (float) q.z(), (float) q.w()).normalize();
    }

    private static double wheelSign(AbstractBogeyBlockEntity be) {
        return -1.0;
    }

    public static List<AbstractBogeyBlockEntity> bogeysOf(ClientSubLevel sub) {
        if (sub == null || sub.isRemoved()) {
            return List.of();
        }
        long now = sub.getLevel().getGameTime();
        java.util.UUID id = sub.getUniqueId();
        BogeyCache cached = BOGEY_CACHE.get(id);
        if (cached != null && now >= cached.tick() && now - cached.tick() < BOGEY_SCAN_INTERVAL_TICKS) {
            boolean stale = false;
            for (AbstractBogeyBlockEntity bogey : cached.bogeys()) {
                if (bogey.isRemoved()) {
                    stale = true;
                    break;
                }
            }
            if (!stale) {
                return cached.bogeys();
            }
        }

        List<AbstractBogeyBlockEntity> out = new java.util.ArrayList<>(2);
        for (net.minecraft.world.level.block.entity.BlockEntity be
                : com.lycoris.loconautics.common.sable.SubLevelBlocks.blockEntities(sub)) {
            if (be instanceof AbstractBogeyBlockEntity bogey && !bogey.isRemoved()
                    && sub.getLevel().getBlockState(bogey.getBlockPos()).getBlock()
                    instanceof AbstractBogeyBlock<?>) {
                out.add(bogey);
            }
        }
        List<AbstractBogeyBlockEntity> result = List.copyOf(out);
        BOGEY_CACHE.put(id, new BogeyCache(now, result));
        return result;
    }

    /** Drops cached block-entity references when their train leaves the client registry. */
    public static void retainBogeyCache(Set<java.util.UUID> liveSubLevels) {
        BOGEY_CACHE.keySet().removeIf(id -> !liveSubLevels.contains(id));
    }

    public static void clearBogeyCache() {
        BOGEY_CACHE.clear();
    }

    public static void frame(AbstractBogeyBlockEntity be) {
        java.util.UUID cachedSubLevel = RENDERED.get(be);
        if (cachedSubLevel != null && SableTrainClientRegistry.get(cachedSubLevel) != null) {
            return;
        }
        ClientSubLevel sub = Sable.HELPER.getContainingClient(be);
        if (sub == null) {
            return;
        }
        if (SableTrainClientRegistry.get(sub.getUniqueId()) != null) {
            RENDERED.put(be, sub.getUniqueId());
        }
    }

    // once per client tick, never per frame animate advances a lerpedfloat and a frame is not a tick.
    public static void tickAll() {
        // RENDERED is a synchronized weak map. Process it under its monitor instead of allocating
        // a full entry snapshot every client tick; frame() only updates this map on the client thread.
        synchronized (RENDERED) {
            RENDERED.forEach(BogeyWheelAnimator::tickBogey);
        }
    }

    private static void tickBogey(AbstractBogeyBlockEntity be, java.util.UUID trainId) {
        SableTrainClientRegistry.TrainMarker marker = SableTrainClientRegistry.get(trainId);
        if (marker == null) {
            return;
        }
        ClientSubLevel sub = Sable.HELPER.getContainingClient(be);
        if (sub == null) {
            return;
        }
        BogeyRailPoints.tick(be);
        if (marker.brakeHard()) {
            DERAIL_VEL.remove(be);
            be.animate(0.0f);
            return;
        }
        BlockPos blockPos = be.getBlockPos();
        BlockPos plotCenter = sub.getPlot().getCenterBlock();
        BlockPos.MutableBlockPos local = WHEEL_SCRATCH.get().localPosition.set(
                blockPos.getX() - plotCenter.getX(),
                blockPos.getY() - plotCenter.getY(),
                blockPos.getZ() - plotCenter.getZ());
        if (!marker.workingBogeys().isEmpty() && !marker.workingBogeys().contains(local)) {
            be.animate(0.0f);
            return;
        }
        Float driven = marker.drivenBogeys().get(local);
        if (marker.derailed()) {
            BlockState state = be.getBlockState();
            Direction.Axis axis = state.hasProperty(AbstractBogeyBlock.AXIS)
                    ? state.getValue(AbstractBogeyBlock.AXIS) : Direction.Axis.X;
            animateDerailed(be, sub, axis, driven != null ? marker.wheelDrive() : 0.0);
            return;
        }
        if (staffLocked(sub)) {
            be.animate(0.0f);
            return;
        }
        double rolled = marker.speed();
        double fraction = movedFraction(sub, be, rolled);
        double raw = rolled;
        rolled *= fraction;
        double turn = driven != null ? driven : rolled;
        if (driven != null && marker.slippingBogeys().contains(local)) {
            turn *= WheelSlip.bite(sub.getLevel().getGameTime(), local);
        }
        if (Math.abs(raw) < 0.05 && sub.getLevel().getGameTime() % 10 == 0) {
            LoconauticsConstants.LOGGER.debug("[wheelslow] bogey={} speed={} fraction={} rolled={} driven={} turn={}",
                    local.immutable(), raw, fraction, rolled, driven, turn);
        }
        if (driven == null && !marker.slippingBogeys().isEmpty()) {
            be.animate(0.0f);
            return;
        }
        be.animate((float) (turn * wheelSign(be)));
    }

    public static void setStaffLocks(ResourceKey<Level> dimension, java.util.List<java.util.UUID> locks) {
        STAFF_LOCKS.put(dimension, java.util.Set.copyOf(locks));
    }

    private static boolean staffLocked(ClientSubLevel sub) {
        java.util.Set<java.util.UUID> locks = STAFF_LOCKS.get(sub.getLevel().dimension());
        return locks != null && locks.contains(sub.getUniqueId());
    }

    // measured in the rails own frame, because the servers speed is already relative to the rail a train riding
    private static double movedFraction(ClientSubLevel sub, AbstractBogeyBlockEntity be, double commanded) {
        if (Math.abs(commanded) < SLIP_CHECK_MIN_SPEED) {
            return 1.0;
        }
        WheelScratch scratch = WHEEL_SCRATCH.get();
        BlockPos bp = be.getBlockPos();
        scratch.center.set(bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5);
        sub.logicalPose().transformPosition(scratch.center, scratch.current);
        sub.lastPose().transformPosition(scratch.center, scratch.previous);
        ClientSubLevel host = BogeyRailPoints.railHost(be);
        if (host != null) {
            host.logicalPose().transformPositionInverse(scratch.current, scratch.current);
            host.lastPose().transformPositionInverse(scratch.previous, scratch.previous);
        }
        double moved = scratch.current.distance(scratch.previous);
        return Math.min(1.0, Math.max(BLOCKED_SLIP, moved / Math.abs(commanded)));
    }

    private static void animateDerailed(AbstractBogeyBlockEntity be, ClientSubLevel sub, Direction.Axis axis,
                                        double wheelDrive) {
        WheelScratch scratch = WHEEL_SCRATCH.get();
        BlockPos bp = be.getBlockPos();
        scratch.center.set(bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5);
        sub.logicalPose().transformPosition(scratch.center, scratch.current);

        if (Math.abs(wheelDrive) > 1.0e-6) {
            DERAIL_VEL.put(be, wheelDrive);
            be.animate((float) (wheelDrive * wheelSign(be)));
            return;
        }

        sub.lastPose().transformPosition(scratch.center, scratch.previous);
        scratch.current.sub(scratch.previous, scratch.delta);

        scratch.axis.set(axis == Direction.Axis.X ? 1.0 : 0.0, 0.0,
                axis == Direction.Axis.Z ? 1.0 : 0.0);
        sub.logicalPose().transformNormal(scratch.axis, scratch.axis);
        // the model faces the chord forward, which is minus the axis when the bogey was last railed backwards
        double along = scratch.delta.dot(scratch.axis) * (BogeyRenderFrame.facesBackwards(be) ? -1.0 : 1.0);

        double velPerTick;
        if (isGroundedAt(sub.getLevel(), scratch.current.x, scratch.current.y, scratch.current.z, railSide(be))) {
            velPerTick = along;
            DERAIL_VEL.put(be, along);
        } else {
            Double v = DERAIL_VEL.get(be);
            velPerTick = (v == null ? 0.0 : v) * AIRBORNE_DECAY;
            DERAIL_VEL.put(be, velPerTick);
        }

        be.animate((float) (velPerTick * wheelSign(be)));
    }

    private static boolean isGrounded(ClientLevel level, Vector3d worldPos, double side) {
        return isGroundedAt(level, worldPos.x, worldPos.y, worldPos.z, side);
    }

    public static double railSide(AbstractBogeyBlockEntity be) {
        BlockState state = be.getBlockState();
        return state.getBlock() instanceof AbstractBogeyBlock<?> bogey && bogey.isUpsideDown(state) ? -1.0 : 1.0;
    }

    public static boolean isGroundedAt(ClientLevel level, double x, double y, double z) {
        return isGroundedAt(level, x, y, z, 1.0);
    }

    public static boolean isGroundedAt(ClientLevel level, double x, double y, double z, double side) {
        if (level == null) {
            return false;
        }
        WheelScratch scratch = WHEEL_SCRATCH.get();
        BlockPos.MutableBlockPos foot = scratch.foot.set(
                net.minecraft.util.Mth.floor(x),
                net.minecraft.util.Mth.floor(y - 0.9 * side),
                net.minecraft.util.Mth.floor(z));
        if (hasCollision(level, foot)) {
            return true;
        }
        foot.move(0, side < 0.0 ? 1 : -1, 0);
        return hasCollision(level, foot);
    }

    private static boolean hasCollision(ClientLevel level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
