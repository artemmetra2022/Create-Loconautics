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

/** Client-only dynamic lights. Sources are reused; no block updates or per-frame allocations. */
public final class TrainLightingClientRenderer {
    private record Bounds(long scannedAt, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                          BlockPos headlightPos, boolean headlightManualLit) {}
    private static final class Sources {
        final PointLightData head = create(0xFFF2D6, 18.0f);
        final PointLightData front = create(0xFFFFFF, 4.0f);
        final PointLightData rear = create(0xFF2020, 4.0f);
    }

    private static final Map<UUID, Sources> SOURCES = new HashMap<>();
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
            Sources sources = SOURCES.computeIfAbsent(id, ignored -> new Sources());
            Bounds bounds = boundsFor(id, sub);
            if (bounds == null) {
                setBrightness(sources, 0, 0, 0);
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
            Vector3d rearPos = pose.transformPosition(new Vector3d(
                    alongX ? (reverse ? positiveEnd : negativeEnd) : middleX,
                    bounds.minY() + 0.85,
                    alongX ? middleZ : (reverse ? positiveEnd : negativeEnd)));

            TrainLightingClientState.State state = TrainLightingClientState.get(id);
            float headBrightness = state.headlightMode() == 1 ? 0.45f : state.headlightMode() == 2 ? 1.0f : 0.0f;
            float headRadius = state.headlightMode() == 1 ? 9.0f : 18.0f;
            sources.head.setRadius(headRadius);
            Vector3d headlightPos = bounds.headlightPos() == null ? frontPos
                    : pose.transformPosition(new Vector3d(bounds.headlightPos().getX() + 0.5,
                    bounds.headlightPos().getY() + 0.5, bounds.headlightPos().getZ() + 0.5));
            if (bounds.headlightManualLit()) headBrightness = 1.0f;
            move(sources.head, headlightPos);
            move(sources.front, frontPos);
            move(sources.rear, rearPos);

            float frontMarker = 0.0f;
            float rearMarker = 0.0f;
            switch (state.bufferMode()) {
                case 0 -> { frontMarker = 0.75f; rearMarker = 0.75f; }
                case 1 -> { }
                case 2 -> {
                    sources.front.setColor(0xFFFFFF);
                    sources.rear.setColor(0xFFFFFF);
                    frontMarker = rearMarker = 0.75f;
                }
                case 3 -> {
                    sources.front.setColor(0xFF2020);
                    sources.rear.setColor(0xFF2020);
                    frontMarker = rearMarker = 0.75f;
                }
            }
            if (state.bufferMode() == 0) {
                sources.front.setColor(0xFFFFFF);
                sources.rear.setColor(0xFF2020);
            }
            setBrightness(sources, headBrightness, frontMarker, rearMarker);
        }

        // Disable sources for sub-levels that were unloaded or disassembled.
        SOURCES.forEach((id, sources) -> {
            if (!live.contains(id)) setBrightness(sources, 0, 0, 0);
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
            if (be instanceof TrainLightBlockEntity
                    && be.getBlockState().is(TrainLightingBlocks.HEADLIGHT.get())) {
                headlightPos = pos.immutable();
                headlightManualLit = be.getBlockState().getValue(TrainLightBlock.LIT);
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

    private static void move(PointLightData light, Vector3d position) {
        light.getPositionMutable().set(position);
    }

    private static void setBrightness(Sources sources, float head, float front, float rear) {
        sources.head.setBrightness(head);
        sources.front.setBrightness(front);
        sources.rear.setBrightness(rear);
    }

    public static void remove(UUID id) {
        BOUNDS.remove(id);
        Sources sources = SOURCES.get(id);
        if (sources != null) setBrightness(sources, 0, 0, 0);
    }

    public static void clear() {
        // Veil owns the registered light handles. Keep our source objects and reuse them
        // after reconnecting instead of leaking a new set of lights on every world load.
        disableAll();
        BOUNDS.clear();
    }

    private static void disableAll() {
        SOURCES.values().forEach(sources -> setBrightness(sources, 0, 0, 0));
    }
}
