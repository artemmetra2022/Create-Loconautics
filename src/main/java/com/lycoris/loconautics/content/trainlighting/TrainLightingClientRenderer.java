package com.lycoris.loconautics.content.trainlighting;

import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.light.data.PointLightData;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.HashSet;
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
 * The source is reused per train; no block updates and no per-frame allocations.
 */
public final class TrainLightingClientRenderer {
    private static final int HEADLIGHT_COLOR = 0xFFF2D6;
    private static final float HEADLIGHT_DIM_RADIUS = 9.0f;
    private static final float HEADLIGHT_FULL_RADIUS = 18.0f;

    private record Bounds(long scannedAt, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                          BlockPos headlightPos, boolean headlightManualLit) {}

    private static final Map<UUID, PointLightData> SOURCES = new HashMap<>();
    private static final Map<UUID, Bounds> BOUNDS = new HashMap<>();

    private TrainLightingClientRenderer() {}

    private static PointLightData create(int color, float radius) {
        PointLightData data = new PointLightData();
        data.setColor(color);
        data.setRadius(radius);
        data.setBrightness(0.0f);
        data.setOcclusionEnabled(true);
        VeilRenderSystem.renderer().getLightRenderer().addLight(data);
        return data;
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
            PointLightData head = SOURCES.computeIfAbsent(id,
                    ignored -> create(HEADLIGHT_COLOR, HEADLIGHT_FULL_RADIUS));
            Bounds bounds = boundsFor(id, sub);
            if (bounds == null) {
                head.setBrightness(0.0f);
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
            head.setRadius(state.headlightMode() == 1 ? HEADLIGHT_DIM_RADIUS : HEADLIGHT_FULL_RADIUS);
            Vector3d headlightPos = bounds.headlightPos() == null ? frontPos
                    : pose.transformPosition(new Vector3d(bounds.headlightPos().getX() + 0.5,
                    bounds.headlightPos().getY() + 0.5, bounds.headlightPos().getZ() + 0.5));
            if (bounds.headlightManualLit()) headBrightness = 1.0f;
            head.getPositionMutable().set(headlightPos);
            head.setBrightness(headBrightness);
        }

        // Disable sources for sub-levels that were unloaded or disassembled.
        SOURCES.forEach((id, light) -> {
            if (!live.contains(id)) light.setBrightness(0.0f);
        });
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
        PointLightData light = SOURCES.get(id);
        if (light != null) light.setBrightness(0.0f);
    }

    public static void clear() {
        // Veil owns the registered light handles. Keep our source objects and reuse them
        // after reconnecting instead of leaking a new set of lights on every world load.
        disableAll();
        BOUNDS.clear();
    }

    private static void disableAll() {
        SOURCES.values().forEach(light -> light.setBrightness(0.0f));
    }
}
