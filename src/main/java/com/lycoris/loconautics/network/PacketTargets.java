package com.lycoris.loconautics.network;

import com.simibubi.create.foundation.utility.AdventureUtil;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class PacketTargets {

    private static final double STATION_REACH = 20.0;

    private PacketTargets() {
    }

    // a controller mounted on a train lives in a sable sub level, so the real world lookup misses it
    @Nullable
    public static <T extends BlockEntity> T blockEntity(Level level, BlockPos pos, Class<T> type) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!type.isInstance(be)) {
            SubLevel subLevel = Sable.HELPER.getContaining(level, pos);
            be = subLevel == null ? null : subLevel.getLevel().getBlockEntity(pos);
        }
        return type.isInstance(be) ? type.cast(be) : null;
    }

    public static boolean finite(float v) {
        return Float.isFinite(v);
    }

    /** Returns a normalized client direction, or null for malformed/non-unit input. */
    @Nullable
    public static Vec3 normalizedDirection(@Nullable Vec3 direction) {
        if (direction == null || !Double.isFinite(direction.x) || !Double.isFinite(direction.y)
                || !Double.isFinite(direction.z)) {
            return null;
        }
        double lengthSquared = direction.lengthSqr();
        // Player look vectors are unit length. A little tolerance covers floating-point transport noise.
        if (!Double.isFinite(lengthSquared) || lengthSquared < 0.81 || lengthSquared > 1.21) {
            return null;
        }
        return direction.scale(1.0 / Math.sqrt(lengthSquared));
    }

    /** Validates and normalizes a client-supplied rotation before it reaches a physics constraint. */
    @Nullable
    public static Quaterniond normalizedQuaternion(@Nullable Quaterniondc orientation) {
        if (orientation == null || !Double.isFinite(orientation.x()) || !Double.isFinite(orientation.y())
                || !Double.isFinite(orientation.z()) || !Double.isFinite(orientation.w())) {
            return null;
        }
        double lengthSquared = orientation.lengthSquared();
        if (!Double.isFinite(lengthSquared) || lengthSquared < 0.81 || lengthSquared > 1.21) {
            return null;
        }
        return new Quaterniond(orientation).normalize();
    }

    public static boolean validGrabRange(float range) {
        return Float.isFinite(range) && range >= com.lycoris.loconautics.common.grab.GrabTarget.MIN_GRAB_DISTANCE
                && range <= com.lycoris.loconautics.common.grab.GrabTarget.MAX_GRAB_DISTANCE;
    }

    /** Mirrors GrabConstraint's server-side reach test before creating/refreshing a grab request. */
    public static boolean withinGrabReach(ServerPlayer player, Vector3dc grabCenter, float range) {
        if (player == null || grabCenter == null || !validGrabRange(range)) {
            return false;
        }
        Vec3 goal = player.getEyePosition().add(player.getLookAngle().scale(Math.max(2.0, range)));
        double reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE).getValue() + 2.0;
        return Sable.HELPER.distanceSquaredWithSubLevels(player.serverLevel(),
                new Vector3d(goal.x, goal.y, goal.z), grabCenter) <= reach * reach;
    }

    // a panel riding a train sits in a sub level, so its own position has to be lifted into world space first
    public static boolean withinReach(ServerPlayer player, BlockEntity be) {
        return withinReach(player, be, 12.0);
    }

    /**
     * Checks reach to a block entity in world space, including block entities mounted on a Sable sub-level.
     * The caller supplies the range so packet validation can preserve each interaction's existing limit.
     */
    public static boolean withinReach(ServerPlayer player, BlockEntity be, double maxDistance) {
        if (player == null || be == null || !Double.isFinite(maxDistance) || maxDistance < 0.0) {
            return false;
        }
        Vec3 world = Vec3.atCenterOf(be.getBlockPos());
        SubLevel sub = Sable.HELPER.getContaining(be);
        if (sub != null) {
            Vector3d lifted = sub.logicalPose().transformPosition(
                    new Vector3d(world.x, world.y, world.z), new Vector3d());
            world = new Vec3(lifted.x, lifted.y, lifted.z);
        }
        return player.position().distanceToSqr(world) <= maxDistance * maxDistance;
    }

    // same gate as creates station packets, plus the sub level lift for a station riding a host
    public static boolean canEditStation(ServerPlayer player, BlockPos pos) {
        if (player.isSpectator() || AdventureUtil.isAdventure(player)) return false;
        Level level = player.level();
        if (!level.isLoaded(pos)) return false;
        Vec3 world = Vec3.atCenterOf(pos);
        SubLevel sub = Sable.HELPER.getContaining(level, pos);
        if (sub != null) {
            Vector3d lifted = sub.logicalPose().transformPosition(
                    new Vector3d(world.x, world.y, world.z), new Vector3d());
            world = new Vec3(lifted.x, lifted.y, lifted.z);
        }
        return player.position().closerThan(world, STATION_REACH);
    }
}
