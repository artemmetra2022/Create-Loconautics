package com.lycoris.loconautics.content.trainlighting;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Client-only dynamic light for the locomotive headlight.
 *
 * The marker lights are deliberately not represented here. They are ordinary lit
 * blocks and already contribute their own block light; the extra point lights that
 * used to sit at the ends of the consist were positioned from the train bounds
 * rather than from the lamps themselves, so they floated in mid air and read as a
 * white blob in front of the train and a red one behind it.
 *
 * The actual light lives behind Veil, which is optional, so all of it sits behind
 * {@link HeadlightSink}. Nothing in this class names a Veil type, which keeps the
 * client loadable without Veil installed.
 */
public final class TrainLightingClientRenderer {
    private static final float HEADLIGHT_DIM_RADIUS = 9.0f;
    private static final float HEADLIGHT_FULL_RADIUS = 18.0f;

    private record Bounds(long scannedAt, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                          BlockPos headlightPos, boolean headlightManualLit) {}

    private static final HeadlightSink SINK = createSink();
    private static final Set<UUID> KNOWN = new HashSet<>();
    private static final Map<UUID, Bounds> BOUNDS = new HashMap<>();

    private TrainLightingClientRenderer() {}

    private static HeadlightSink createSink() {
        try {
            if (ModList.get().isLoaded("veil")) {
                return new VeilHeadlightSink();
            }
        } catch (Throwable failure) {
            // A Veil that is present but incompatible must not take the client down over a
            // decorative glow, so fall back to no dynamic light at all.
            LoconauticsConstants.LOGGER.warn(
                    "[trainlighting] Veil dynamic lights unavailable, headlight glow disabled", failure);
        }
        return HeadlightSink.NONE;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            disableAll();
            return;
        }
        var container = SubLevelContainer.getContainer(mc.level);
        if (container == null) {
            disableAll();
            return;
        }

        Set<UUID> live = new HashSet<>();
        for (UUID id : SableTrainClientRegistry.ids()) {
            if (!(container.getSubLevel(id) instanceof ClientSubLevel sub) || sub.isRemoved()) continue;
            live.add(id);
            Bounds bounds = boundsFor(id, sub);
            if (bounds == null) {
                SINK.disable(id);
                continue;
            }

            // Sable sub-level coordinates are local to the train. The current render pose lifts
            // both ends into world space, so lights follow curves, slopes and portal transitions.
            var pose = sub.renderPose(1.0f);
            boolean alongX = (bounds.maxX() - bounds.minX()) > (bounds.maxZ() - bounds.minZ());
            var marker = SableTrainClientRegistry.get(id);
            boolean reverse = marker != null && marker.speed() < -0.001;
            double middleX = (bounds.minX() + bounds.maxX() + 1.0) * 0.5;
            double middleZ = (bounds.minZ() + bounds.maxZ() + 1.0) * 0.5;
            double positiveEnd = alongX ? bounds.maxX() + 0.65 : bounds.maxZ() + 0.65;
            double negativeEnd = alongX ? bounds.minX() - 0.65 : bounds.minZ() - 0.65;
            Vector3d frontPos = pose.transformPosition(new Vector3d(
                    alongX ? (reverse ? negativeEnd : positiveEnd) : middleX,
                    bounds.minY() + 0.85,
                    alongX ? middleZ : (reverse ? negativeEnd : positiveEnd)));

            TrainLightingClientState.State state = TrainLightingClientState.get(id);
            float headBrightness = state.headlightMode() == 1 ? 0.45f : state.headlightMode() == 2 ? 1.0f : 0.0f;
            float headRadius = state.headlightMode() == 1 ? HEADLIGHT_DIM_RADIUS : HEADLIGHT_FULL_RADIUS;
            Vector3d headlightPos = bounds.headlightPos() == null ? frontPos
                    : pose.transformPosition(new Vector3d(bounds.headlightPos().getX() + 0.5,
                    bounds.headlightPos().getY() + 0.5, bounds.headlightPos().getZ() + 0.5));
            if (bounds.headlightManualLit()) headBrightness = 1.0f;
            KNOWN.add(id);
            SINK.update(id, headlightPos, headRadius, headBrightness);
        }

        // Disable sources for sub-levels that were unloaded or disassembled.
        for (Iterator<UUID> it = KNOWN.iterator(); it.hasNext(); ) {
            UUID id = it.next();
            if (!live.contains(id)) {
                SINK.disable(id);
                it.remove();
            }
        }
    }

    private static Bounds boundsFor(UUID id, ClientSubLevel sub) {
        long now = sub.getLevel().getGameTime();
        Bounds cached = BOUNDS.get(id);
        if (cached != null && now - cached.scannedAt() < 20) return cached;

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        BlockPos headlightPos = null;
        boolean headlightManualLit = false;
        for (BlockEntity be : SubLevelBlocks.blockEntities(sub)) {
            if (be == null || be.isRemoved()) continue;
            BlockPos pos = be.getBlockPos();
            minX = Math.min(minX, pos.getX()); maxX = Math.max(maxX, pos.getX());
            minY = Math.min(minY, pos.getY()); maxY = Math.max(maxY, pos.getY());
            minZ = Math.min(minZ, pos.getZ()); maxZ = Math.max(maxZ, pos.getZ());
            if (be instanceof TrainLightBlockEntity light) {
                for (int socket = 0; socket < TrainLightBlockEntity.SOCKETS; socket++) {
                    if (light.lamp(socket) != TrainLightBlockEntity.Lamp.HEADLIGHT) continue;
                    headlightPos = pos.immutable();
                    headlightManualLit = light.isLit(socket);
                    break;
                }
            }
        }
        if (minX == Integer.MAX_VALUE) {
            BOUNDS.remove(id);
            return null;
        }
        Bounds fresh = new Bounds(now, minX, minY, minZ, maxX, maxY, maxZ,
                headlightPos, headlightManualLit);
        BOUNDS.put(id, fresh);
        return fresh;
    }

    public static void remove(UUID id) {
        BOUNDS.remove(id);
        KNOWN.remove(id);
        SINK.disable(id);
    }

    public static void clear() {
        // Veil owns the registered light handles. Keep our source objects and reuse them
        // after reconnecting instead of leaking a new set of lights on every world load.
        disableAll();
        BOUNDS.clear();
    }

    private static void disableAll() {
        SINK.disableAll();
        KNOWN.clear();
    }
}
