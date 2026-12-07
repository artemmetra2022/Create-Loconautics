package com.lycoris.loconautics.content.camera;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.mixin.client.camera.MinecraftRenderTargetAccessor;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Local, demand-driven camera feeds. No video packets or chunk tickets. */
public final class CameraFeedManager {
    private static final int WIDTH = 192;
    private static final int HEIGHT = 108;
    private static final int RANGE = 48;
    private static final long RETRY_MS = 5000;
    private static final Map<GlobalPos, Feed> FEEDS = new LinkedHashMap<>();
    private static final CameraFeedBudget BUDGET = new CameraFeedBudget();
    private static long frame;
    private static boolean capturing;
    private static boolean reportedFailure;
    private static ClientLevel world;
    private static Marker viewpoint;
    private static ShaderInstance shader;
    private static MultiBufferSource.BufferSource screenBuffer;

    private static final RenderType CAMERA_SCREEN = RenderType.create(
            "loconautics_camera_screen", DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS, 256, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(() -> shader))
                    .createCompositeState(false));

    private CameraFeedManager() {}

    private static final class Feed {
        RenderTarget target;
        CameraBlockEntity source;
        long requestedFrame;
        long lastRequest;
        long lastAttempt = Long.MIN_VALUE;
        long lastImage;
        long retryAfter = Long.MIN_VALUE;
        boolean valid;

        void bindSource(CameraBlockEntity source) {
            if (this.source == source) return;
            this.source = source;
            valid = false;
            lastAttempt = Long.MIN_VALUE;
            retryAfter = Long.MIN_VALUE;
        }

        RenderTarget takeBuffer() {
            RenderTarget oldTarget = target;
            target = null;
            valid = false;
            return oldTarget;
        }

        void close() {
            if (target != null) target.destroyBuffers();
            target = null;
            valid = false;
        }
    }

    private static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    public static void registerShaders(RegisterShadersEvent event) {
        shader = null;
        try {
            ShaderInstance instance = new ShaderInstance(event.getResourceProvider(),
                    LoconauticsConstants.id("camera_feed"), DefaultVertexFormat.POSITION_TEX);
            event.registerShader(instance, loaded -> shader = loaded);
        } catch (IOException exception) {
            LoconauticsConstants.LOGGER.warn("Camera feeds unavailable: could not load shader", exception);
        }
    }

    @Nullable
    private static CameraBlockEntity available(Minecraft mc, GlobalPos key) {
        if (mc.level == null || mc.player == null || !key.dimension().equals(mc.level.dimension())
                || mc.player.distanceToSqr(Vec3.atCenterOf(key.pos())) > RANGE * RANGE
                || !mc.level.isLoaded(key.pos())) return null;
        return mc.level.getBlockEntity(key.pos()) instanceof CameraBlockEntity camera ? camera : null;
    }

    /** Runs before the main world draw, which reestablishes the normal projection and render state. */
    public static void captureRequested(boolean renderBlockOutline) {
        Minecraft mc = Minecraft.getInstance();
        if (capturing) return;
        if (world != mc.level) {
            clear();
            world = mc.level;
        }
        long requested = frame++;
        if (FEEDS.isEmpty()) return;
        long now = now();
        FEEDS.entrySet().removeIf(entry -> {
            Feed feed = entry.getValue();
            if (now - feed.lastRequest <= CameraFeedBudget.IDLE_MS) return false;
            feed.close();
            return true;
        });
        if (mc.isPaused() || Minecraft.useShaderTransparency() || shader == null || !BUDGET.ready(now)) return;

        GlobalPos selected = null;
        Feed oldest = null;
        CameraBlockEntity camera = null;
        for (var entry : FEEDS.entrySet()) {
            Feed feed = entry.getValue();
            if (feed.requestedFrame != requested) continue;
            CameraBlockEntity candidate = available(mc, entry.getKey());
            feed.bindSource(candidate);
            if (candidate == null || now < feed.retryAfter
                    || (oldest != null && feed.lastAttempt >= oldest.lastAttempt)) continue;
            selected = entry.getKey();
            oldest = feed;
            camera = candidate;
        }
        if (oldest == null) return;
        oldest.lastAttempt = now;
        boolean success = captureOne(mc, selected, camera, oldest, renderBlockOutline);
        long finished = now();
        oldest.valid = success;
        if (success) oldest.lastImage = finished;
        else {
            oldest.retryAfter = finished + RETRY_MS;
            oldest.close();
        }
        BUDGET.finish(finished, finished - now, success);
    }

    private static boolean captureOne(Minecraft mc, GlobalPos key, CameraBlockEntity camera,
                                      Feed feed, boolean renderBlockOutline) {
        Entity previousCamera = mc.cameraEntity;
        RenderTarget previousTarget = mc.getMainRenderTarget();
        capturing = true;
        try {
            if (feed.target == null) feed.target = new TextureTarget(WIDTH, HEIGHT, true, Minecraft.ON_OSX);
            if (viewpoint == null) viewpoint = new Marker(EntityType.MARKER, mc.level);
            var facing = camera.facing();
            viewpoint.setPos(Vec3.atCenterOf(key.pos()).add(facing.getStepX() * .42,
                    .0625, facing.getStepZ() * .42));
            viewpoint.setYRot(camera.yaw());
            viewpoint.setXRot(camera.pitch());
            mc.cameraEntity = viewpoint;
            ((MinecraftRenderTargetAccessor) (Object) mc).loconautics$setMainRenderTarget(feed.target);
            feed.target.clear(Minecraft.ON_OSX);
            feed.target.bindWrite(true);
            mc.gameRenderer.setRenderBlockOutline(false);
            mc.gameRenderer.renderLevel(DeltaTracker.ONE);
            return true;
        } catch (RuntimeException exception) {
            if (!reportedFailure) {
                reportedFailure = true;
                LoconauticsConstants.LOGGER.warn("Failed to render camera feed at {}", key, exception);
            }
            return false;
        } finally {
            mc.cameraEntity = previousCamera;
            ((MinecraftRenderTargetAccessor) (Object) mc).loconautics$setMainRenderTarget(previousTarget);
            previousTarget.bindWrite(true);
            mc.gameRenderer.setRenderBlockOutline(renderBlockOutline);
            capturing = false;
        }
    }

    @Nullable
    private static Feed admitFeed(long now) {
        Feed next = new Feed();
        if (FEEDS.size() < CameraFeedBudget.MAX_FEEDS) return next;

        // Reclaim only a feed that was not requested for several frames AND enough real time.
        // This keeps the order of monitor draws within one frame from affecting existing feeds.
        var iterator = FEEDS.entrySet().iterator();
        while (iterator.hasNext()) {
            Feed previous = iterator.next().getValue();
            if (!CameraFeedBudget.canReclaim(frame - previous.requestedFrame, now - previous.lastRequest)) continue;
            next.target = previous.takeBuffer();
            iterator.remove();
            return next;
        }
        return null;
    }

    public static void renderMonitor(GlobalPos key, PoseStack pose) {
        if (capturing || shader == null || Minecraft.useShaderTransparency()) return;
        Minecraft mc = Minecraft.getInstance();
        if (world != mc.level) return;
        CameraBlockEntity source = available(mc, key);
        if (source == null) return;

        long now = now();
        Feed feed = FEEDS.get(key);
        if (feed == null) {
            feed = admitFeed(now);
            if (feed == null) return;
            FEEDS.put(key, feed);
        }
        feed.bindSource(source);
        feed.requestedFrame = frame;
        feed.lastRequest = now;
        if (!feed.valid || now - feed.lastImage > CameraFeedBudget.STALE_MS) return;

        // Flush each quad with its own texture. Delayed batching can show the wrong camera.
        if (screenBuffer == null) screenBuffer = MultiBufferSource.immediate(new ByteBufferBuilder(256));
        shader.setSampler("DiffuseSampler", feed.target.getColorTextureId());
        var vertices = screenBuffer.getBuffer(CAMERA_SCREEN);
        var matrix = pose.last().pose();
        float left = 2.60f / 16, right = 5.40f / 16;
        float front = 1.45f / 16, back = 6.55f / 16, y = 2.14f / 16;
        vertices.addVertex(matrix, left, y, front).setUv(0, 0);
        vertices.addVertex(matrix, left, y, back).setUv(1, 0);
        vertices.addVertex(matrix, right, y, back).setUv(1, 1);
        vertices.addVertex(matrix, right, y, front).setUv(0, 1);
        screenBuffer.endBatch(CAMERA_SCREEN);
    }

    public static boolean isCapturing() {
        return capturing;
    }

    public static void clear() {
        FEEDS.values().forEach(Feed::close);
        FEEDS.clear();
        BUDGET.reset();
        frame = 0;
        world = null;
        viewpoint = null;
        reportedFailure = false;
    }
}
