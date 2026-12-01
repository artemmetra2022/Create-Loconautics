package com.lycoris.loconautics.content.schedule.map.client;

import com.lycoris.loconautics.content.dispatcher.DispatcherRouteEntry;
import com.lycoris.loconautics.content.dispatcher.DispatcherSectionEntry;
import com.lycoris.loconautics.content.dispatcher.DispatcherTrainEntry;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherRequestPacket;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherSnapshotPacket;
import com.lycoris.loconautics.network.packets.schedule.MapColorRequestPacket;
import com.lycoris.loconautics.network.packets.schedule.MapColorResponsePacket;
import com.lycoris.loconautics.foundation.debug.DebugRenderTypes;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import com.simibubi.create.compat.trainmap.TrainMapManager;
import com.simibubi.create.compat.trainmap.TrainMapRenderer;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

public class FullscreenMapScreen extends Screen {

    private static final int GRID_CHUNKS = 96;
    private static final int REQUEST_CAP = 400;
    private static final int POLL_INTERVAL = 20;
    private static final int EDGE_INTERVAL = 100;
    private static final int REQUEST_RETRY_TICKS = 1200;
    private static final double EDGE_PICK_PX = 6.0;

    private static FullscreenMapScreen active;

    private final Screen parent;
    private final BiConsumer<MapTrackOverlay.Edge, Double> onPick;
    private final MapCamera camera;
    private final MapRasterTexture raster;
    private final int viewOriginX, viewOriginZ;
    /** Non-null when this map is opened from a dispatcher console. */
    private final BlockPos dispatcherTerminalPos;
    private List<DispatcherTrainEntry> dispatcherTrains = List.of();
    private List<DispatcherSectionEntry> dispatcherSections = List.of();
    private List<DispatcherRouteEntry> dispatcherRoutes = List.of();
    private int dispatcherPollTimer;

    /** Terrain cache belongs to this screen/dimension and is released when the map closes. */
    private final Map<Long, byte[]> colors = new HashMap<>();
    /** Last request tick for each missing chunk, preventing repeated in-flight requests. */
    private final Map<Long, Integer> requestedAt = new HashMap<>();
    private volatile boolean colorsDirty;
    private int pollTimer;
    private int clientTicks;

    private List<MapTrackOverlay.Edge> edges = new ArrayList<>();
    private final Set<Long> selected = new HashSet<>();
    private final java.util.Map<Long, Double> pickPositions = new java.util.HashMap<>();
    private int edgeTimer;

    private int mapX, mapY, mapWidth, mapHeight;


    // Dispatcher-map overlays can be toggled independently for readability.
    private boolean showDispatcherTrains = true;
    private boolean showDispatcherSections = true;
    private boolean showDispatcherRoutes = true;
    private UUID followedTrain;
    /** Train selected for the details panel; selection is independent from camera-follow. */
    private UUID selectedTrain;

    private boolean panning, panMoved;
    private int panButton = -1;
    private double panStartMx, panStartMy, panCamX, panCamZ;
    private boolean boxing;
    private double boxStartMx, boxStartMy, boxCurMx, boxCurMy;

    public FullscreenMapScreen(Screen parent, BiConsumer<MapTrackOverlay.Edge, Double> onPick) {
        this(parent, onPick, null, List.of(), List.of(), List.of());
    }

    public FullscreenMapScreen(Screen parent, BiConsumer<MapTrackOverlay.Edge, Double> onPick,
                               BlockPos dispatcherTerminalPos, List<DispatcherTrainEntry> trains,
                               List<DispatcherSectionEntry> sections, List<DispatcherRouteEntry> routes) {
        super(Component.translatable("loconautics.schedule.map_title"));
        this.parent = parent;
        this.onPick = onPick;
        this.dispatcherTerminalPos = dispatcherTerminalPos == null ? null : dispatcherTerminalPos.immutable();
        this.dispatcherTrains = List.copyOf(trains);
        this.dispatcherSections = List.copyOf(sections);
        this.dispatcherRoutes = List.copyOf(routes);
        Player p = Minecraft.getInstance().player;
        int cx = dispatcherTerminalPos != null ? dispatcherTerminalPos.getX() >> 4
                : p != null ? p.chunkPosition().x : 0;
        int cz = dispatcherTerminalPos != null ? dispatcherTerminalPos.getZ() >> 4
                : p != null ? p.chunkPosition().z : 0;
        this.viewOriginX = cx - GRID_CHUNKS / 2;
        this.viewOriginZ = cz - GRID_CHUNKS / 2;
        this.camera = new MapCamera(viewOriginX, viewOriginZ, GRID_CHUNKS, cx, cz);
        this.raster = new MapRasterTexture(GRID_CHUNKS, viewOriginX, viewOriginZ);
    }

    /** Receives live dispatcher snapshots while the map is open. */
    public static void acceptDispatcherSnapshot(DispatcherSnapshotPacket packet) {
        if (active == null || active.dispatcherTerminalPos == null
                || !active.dispatcherTerminalPos.equals(packet.pos())) return;
        active.dispatcherTrains = List.copyOf(packet.trains());
        active.dispatcherSections = List.copyOf(packet.sections());
        active.dispatcherRoutes = List.copyOf(packet.routes());
    }

    @Override
    protected void init() {
        active = this;
        // Use the available screen as a wide dispatching board rather than a square map.
        // Leave a compact header and footer for the title and map controls.
        mapX = 20;
        mapY = 34;
        mapWidth = Math.max(1, width - 40);
        mapHeight = Math.max(1, height - 76);
        camera.setViewportAspect(mapWidth / (double) mapHeight);
        colorsDirty = true;
        rebuildEdges();
    }

    private void rebuildEdges() {
        Player p = Minecraft.getInstance().player;
        if (p == null) return;

        // The map displays a fixed 96x96 chunk window. Do not retain distant
        // railway edges that can never be seen on this screen.
        int minBlockX = viewOriginX * 16;
        int minBlockZ = viewOriginZ * 16;
        int maxBlockX = (viewOriginX + GRID_CHUNKS) * 16;
        int maxBlockZ = (viewOriginZ + GRID_CHUNKS) * 16;
        edges = MapTrackOverlay.collect(p.level().dimension(),
                minBlockX, minBlockZ, maxBlockX, maxBlockZ);
    }

    @Override
    public void tick() {
        clientTicks++;

        // Create's train-map cache is tick-driven. Updating it from render() ran
        // once per frame (often 60+ times per second) instead of once per game tick.
        if (Minecraft.getInstance().level != null) {
            TrainMapManager.tick(Minecraft.getInstance().level.dimension());
        }

        if (followedTrain != null) {
            DispatcherTrainEntry followed = findFollowedTrain();
            if (followed == null) followedTrain = null;
            else camera.setTargetCenter(followed.x() / 16.0, followed.z() / 16.0);
        }
        if (dispatcherTerminalPos != null && dispatcherPollTimer++ >= 20) {
            dispatcherPollTimer = 0;
            PacketDistributor.sendToServer(new DispatcherRequestPacket(dispatcherTerminalPos));
        }
        if (pollTimer-- <= 0) {
            pollTimer = POLL_INTERVAL;
            requestVisibleChunks();
        }
        if (edgeTimer-- <= 0) {
            edgeTimer = EDGE_INTERVAL;
            rebuildEdges();
        }
        raster.tick();
        // Keep the dirty flag until a rebuild actually starts. Responses can
        // arrive while the previous raster job is still running.
        if (colorsDirty && raster.rebuildAsync(colors)) {
            colorsDirty = false;
        }
    }

    private void forVisibleChunks(java.util.function.LongConsumer action) {
        double vZ = GRID_CHUNKS / camera.getZoom();
        double vX = vZ * mapWidth / (double) mapHeight;
        int minX = Math.max(viewOriginX, (int) Math.floor(camera.getCamX() - vX / 2));
        int maxX = Math.min(viewOriginX + GRID_CHUNKS - 1, (int) Math.ceil(camera.getCamX() + vX / 2));
        int minZ = Math.max(viewOriginZ, (int) Math.floor(camera.getCamZ() - vZ / 2));
        int maxZ = Math.min(viewOriginZ + GRID_CHUNKS - 1, (int) Math.ceil(camera.getCamZ() + vZ / 2));
        for (int cz = minZ; cz <= maxZ; cz++)
            for (int cx = minX; cx <= maxX; cx++)
                action.accept(key(cx, cz));
    }

    private void requestVisibleChunks() {
        List<long[]> req = new ArrayList<>(REQUEST_CAP);
        forVisibleChunks(k -> {
            if (req.size() >= REQUEST_CAP || colors.containsKey(k)) return;

            Integer lastRequested = requestedAt.get(k);
            if (lastRequested != null && clientTicks - lastRequested < REQUEST_RETRY_TICKS) return;

            req.add(new long[]{ (int) (k >> 32), (int) k });
            requestedAt.put(k, clientTicks);
        });
        if (!req.isEmpty()) CatnipServices.NETWORK.sendToServer(new MapColorRequestPacket(req));
    }

    public static void acceptColors(List<MapColorResponsePacket.Entry> entries) {
        FullscreenMapScreen screen = active;
        if (screen == null) return;

        for (MapColorResponsePacket.Entry e : entries) {
            long chunkKey = key(e.chunkX(), e.chunkZ());
            screen.colors.put(chunkKey, e.colors());
            screen.requestedAt.remove(chunkKey);
        }
        if (!entries.isEmpty()) screen.colorsDirty = true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        camera.tick();

        graphics.fill(0, 0, width, height, 0xC0101216);

        graphics.fill(mapX, mapY, mapX + mapWidth, mapY + mapHeight, 0xFF15171C);

        double zoom = camera.getZoom();
        double vZ = GRID_CHUNKS / zoom;
        double vX = vZ * mapWidth / (double) mapHeight;
        double sx = camera.getCamX() - vX / 2;
        double sz = camera.getCamZ() - vZ / 2;

        if (raster.isTextureValid()) {
            int ppc = raster.pxPerChunk();
            float u0 = (float) ((sx - viewOriginX) * ppc);
            float v0 = (float) ((sz - viewOriginZ) * ppc);
            int srcW = Math.max(1, (int) Math.round(vX * ppc));
            int srcH = Math.max(1, (int) Math.round(vZ * ppc));
            graphics.enableScissor(mapX, mapY, mapX + mapWidth, mapY + mapHeight);
            graphics.blit(MapRasterTexture.TEXTURE_LOC, mapX, mapY, mapWidth, mapHeight,
                    u0, v0, srcW, srcH, GRID_CHUNKS * ppc, GRID_CHUNKS * ppc);
            graphics.disableScissor();
        }

        renderTracks(graphics, sx, sz, vX, vZ);
        renderNetworkEdges(graphics, sx, sz, vX, vZ);
        renderDispatcherMarkers(graphics, sx, sz, vX, vZ);
        renderMapControls(graphics);
        renderSelectedTrainPanel(graphics);
        renderPlayerMarker(graphics, sx, sz, vX, vZ);

        if (boxing) {
            int x0 = (int) Math.min(boxStartMx, boxCurMx), x1 = (int) Math.max(boxStartMx, boxCurMx);
            int y0 = (int) Math.min(boxStartMy, boxCurMy), y1 = (int) Math.max(boxStartMy, boxCurMy);
            graphics.fill(x0, y0, x1, y1, 0x3355AAFF);
            graphics.renderOutline(x0, y0, x1 - x0, y1 - y0, 0xFF55AAFF);
        }

        graphics.renderOutline(mapX, mapY, mapWidth, mapHeight, 0xFF3A3F4A);
        graphics.drawCenteredString(font, title, width / 2, mapY - 12, 0xFFFFFFFF);
        if (dispatcherTerminalPos != null) {
            graphics.drawCenteredString(font,
                    Component.translatable("gui.loconautics.dispatcher.map_controls"),
                    width / 2, mapY + mapHeight + 7, 0xFFD0D7DE);
        }

        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    @Override
    protected void renderBlurredBackground(float partialTick) {}

    private void renderTracks(GuiGraphics graphics, double sx, double sz, double vX, double vZ) {
        if (Minecraft.getInstance().level == null) return;

        double scaleX = mapWidth / (16.0 * vX);
        double scaleY = mapHeight / (16.0 * vZ);
        double offX = mapX - sx / vX * mapWidth;
        double offY = mapY - sz / vZ * mapHeight;
        Rect2i bounds = new Rect2i((int) Math.floor(sx * 16), (int) Math.floor(sz * 16),
                (int) Math.ceil(vX * 16), (int) Math.ceil(vZ * 16));

        graphics.enableScissor(mapX, mapY, mapX + mapWidth, mapY + mapHeight);
        RenderSystem.enableBlend();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate((float) offX, (float) offY, 0f);
        pose.scale((float) scaleX, (float) scaleY, 1f);
        TrainMapRenderer.INSTANCE.render(graphics, false, bounds);
        graphics.bufferSource().endBatch();
        pose.popPose();
        graphics.disableScissor();
    }

    private void renderDispatcherMarkers(GuiGraphics graphics, double sx, double sz, double vX, double vZ) {
        if (dispatcherTerminalPos == null || Minecraft.getInstance().level == null) return;
        String dimension = Minecraft.getInstance().level.dimension().location().toString();
        graphics.enableScissor(mapX, mapY, mapX + mapWidth, mapY + mapHeight);

        if (showDispatcherSections) for (DispatcherSectionEntry section : dispatcherSections) {
            if (!dimension.equals(section.dimension())) continue;
            int color = switch (section.state()) {
                case DispatcherSectionEntry.CONFLICT -> 0xFFFF5656;
                case DispatcherSectionEntry.OCCUPIED -> 0xFFFFC15E;
                case DispatcherSectionEntry.RESERVED -> 0xFF69C7E4;
                default -> 0xFF69D49A;
            };
            drawDispatcherMarker(graphics, section.x(), section.z(), sx, sz, vX, vZ, color, 3);
        }

        if (showDispatcherRoutes) for (DispatcherRouteEntry route : dispatcherRoutes) {
            if (!dimension.equals(route.dimension())) continue;
            int color = switch (route.state()) {
                case DispatcherRouteEntry.FORCED -> 0xFFFFB84D;
                case DispatcherRouteEntry.TRAIN_RESERVED -> 0xFF69C7E4;
                case DispatcherRouteEntry.AUTOMATIC -> 0xFF73D89C;
                default -> 0xFF9CAAB2;
            };
            drawDispatcherMarker(graphics, route.pos().getX(), route.pos().getZ(), sx, sz, vX, vZ, color, 4);
        }

        if (showDispatcherTrains) for (DispatcherTrainEntry train : dispatcherTrains) {
            if (!dimension.equals(train.dimension())) continue;
            // Train markers use a distinctive blue-violet diamond with a bright
            // border, avoiding confusion with the green signal/route indicators.
            int color = switch (train.state()) {
                case DispatcherTrainEntry.DERAILED -> 0xFFFF4545;
                case DispatcherTrainEntry.WAITING -> 0xFFFFC15E;
                case DispatcherTrainEntry.DISPATCH_HELD -> 0xFF4DC7FF;
                case DispatcherTrainEntry.MOVING -> 0xFF8C72FF;
                default -> 0xFFEAF2F6;
            };
            drawTrainMarker(graphics, train, sx, sz, vX, vZ, color,
                    train.id().equals(selectedTrain));
        }

        graphics.disableScissor();
        graphics.fill(mapX + 8, mapY + 8, mapX + 236, mapY + 25, 0xC9000000);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.map_legend"),
                mapX + 14, mapY + 13, 0xFFEAF2F6, false);
    }

    private void renderMapControls(GuiGraphics graphics) {
        if (dispatcherTerminalPos == null) return;
        int y = mapY + 32;
        drawToggle(graphics, mapX + 8, y, 76, "Trains", showDispatcherTrains);
        drawToggle(graphics, mapX + 88, y, 76, "Blocks", showDispatcherSections);
        drawToggle(graphics, mapX + 168, y, 86, "Switches", showDispatcherRoutes);
        if (followedTrain != null) {
            graphics.fill(mapX + mapWidth - 122, y - 2, mapX + mapWidth - 8, y + 17, 0xC0336B55);
            graphics.drawString(font, "FOLLOWING", mapX + mapWidth - 114, y + 4, 0xFFFFFFFF, false);
        }
    }


    private void drawToggle(GuiGraphics graphics, int x, int y, int w, String label, boolean enabled) {
        int bg = enabled ? 0xC02B6A50 : 0xC0333942;
        int border = enabled ? 0xFF63C79A : 0xFF64717C;
        graphics.fill(x, y - 2, x + w, y + 17, bg);
        graphics.renderOutline(x, y - 2, w, 19, border);
        graphics.drawString(font, (enabled ? "ON " : "OFF ") + label, x + 5, y + 4, enabled ? 0xFFBFFFE0 : 0xFFD0D7DE, false);
    }


    private DispatcherTrainEntry findFollowedTrain() {
        if (followedTrain == null) return null;
        for (DispatcherTrainEntry train : dispatcherTrains) if (followedTrain.equals(train.id())) return train;
        return null;
    }


    private boolean trySelectTrainAt(double mouseX, double mouseY) {
        if (dispatcherTerminalPos == null || !showDispatcherTrains || Minecraft.getInstance().level == null) return false;
        String dimension = Minecraft.getInstance().level.dimension().location().toString();
        double vZ = GRID_CHUNKS / camera.getZoom();
        double vX = vZ * mapWidth / (double) mapHeight;
        double sx = camera.getCamX() - vX / 2.0, sz = camera.getCamZ() - vZ / 2.0;
        DispatcherTrainEntry closest = null;
        double closestSq = 11.0 * 11.0;
        for (DispatcherTrainEntry train : dispatcherTrains) {
            if (!dimension.equals(train.dimension())) continue;
            double px = mapX + (train.x() / 16.0 - sx) / vX * mapWidth;
            double py = mapY + (train.z() / 16.0 - sz) / vZ * mapHeight;
            double dx = mouseX - px, dy = mouseY - py, distSq = dx * dx + dy * dy;
            if (distSq < closestSq) { closestSq = distSq; closest = train; }
        }
        if (closest == null) return false;
        selectedTrain = closest.id();
        if (closest.id().equals(followedTrain)) followedTrain = null;
        else followedTrain = closest.id();
        if (followedTrain != null) camera.setTargetCenter(closest.x() / 16.0, closest.z() / 16.0);
        return true;
    }

    private void renderSelectedTrainPanel(GuiGraphics graphics) {
        DispatcherTrainEntry train = findSelectedTrain();
        if (train == null || dispatcherTerminalPos == null) return;

        int panelWidth = Math.min(196, Math.max(150, mapWidth - 24));
        int x = mapX + mapWidth - panelWidth - 12;
        int y = mapY + 56;
        int panelHeight = 112;
        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xE5101822);
        graphics.renderOutline(x, y, panelWidth, panelHeight, 0xFF7568E8);
        graphics.fill(x + 1, y + 1, x + panelWidth - 1, y + 4, 0xFF8C72FF);

        String name = train.name() == null || train.name().isBlank() ? "Train" : train.name();
        String type = train.type() == null || train.type().isBlank() ? "Unknown type" : train.type();
        graphics.drawString(font, trimText(name, panelWidth - 14), x + 7, y + 9, 0xFFF4F6FF, false);
        graphics.drawString(font, trimText(type, panelWidth - 14), x + 7, y + 22, 0xFFB7C2D3, false);
        graphics.drawString(font, "State: " + trainStateName(train.state()), x + 7, y + 38, stateColor(train.state()), false);
        graphics.drawString(font, String.format(java.util.Locale.ROOT, "Speed: %.1f", train.speed()), x + 7, y + 51, 0xFFEAF2F6, false);
        graphics.drawString(font, "Sections: " + train.occupiedSections() + " occupied / " + train.reservedSections() + " reserved", x + 7, y + 64, 0xFFD0D7DE, false);
        graphics.drawString(font, "Pos: " + train.x() + ", " + train.y() + ", " + train.z(), x + 7, y + 77, 0xFFD0D7DE, false);
        graphics.drawString(font, followedTrain != null && followedTrain.equals(train.id()) ? "Camera: Following" : "Camera: Free", x + 7, y + 90, 0xFFB9A8FF, false);
    }


    private DispatcherTrainEntry findSelectedTrain() {
        if (selectedTrain == null) return null;
        for (DispatcherTrainEntry train : dispatcherTrains) if (selectedTrain.equals(train.id())) return train;
        selectedTrain = null;
        return null;
    }


    private static String trainStateName(int state) {
        return switch (state) {
            case DispatcherTrainEntry.MOVING -> "Moving";
            case DispatcherTrainEntry.WAITING -> "Waiting";
            case DispatcherTrainEntry.DERAILED -> "Derailed";
            case DispatcherTrainEntry.DISPATCH_HELD -> "Dispatch held";
            default -> "Stopped";
        };
    }


    private static int stateColor(int state) {
        return switch (state) {
            case DispatcherTrainEntry.DERAILED -> 0xFFFF6969;
            case DispatcherTrainEntry.WAITING -> 0xFFFFC15E;
            case DispatcherTrainEntry.DISPATCH_HELD -> 0xFF4DC7FF;
            case DispatcherTrainEntry.MOVING -> 0xFF8C72FF;
            default -> 0xFFEAF2F6;
        };
    }


    private String trimText(String value, int maxWidth) {
        if (font.width(value) <= maxWidth) return value;
        String ellipsis = "...";
        int end = value.length();
        while (end > 1 && font.width(value.substring(0, end) + ellipsis) > maxWidth) end--;
        return value.substring(0, end) + ellipsis;
    }


    private void drawTrainMarker(GuiGraphics graphics, DispatcherTrainEntry train,
                                double sx, double sz, double vX, double vZ, int color, boolean selected) {
        double px = mapX + (train.x() / 16.0 - sx) / vX * mapWidth;
        double py = mapY + (train.z() / 16.0 - sz) / vZ * mapHeight;
        if (px < mapX || px >= mapX + mapWidth || py < mapY || py >= mapY + mapHeight) return;
        int x = (int) Math.round(px), y = (int) Math.round(py);
        int radius = selected ? 7 : 5;
        // Black backing, diamond silhouette, and a contrasting center create a
        // marker shape that is visually distinct from square signal markers.
        graphics.fill(x - radius - 2, y - radius - 2, x + radius + 3, y + radius + 3, 0xFF10151B);
        for (int dy = -radius; dy <= radius; dy++) {
            int span = radius - Math.abs(dy);
            graphics.fill(x - span, y + dy, x + span + 1, y + dy + 1, color);
        }
        graphics.fill(x - 2, y - 2, x + 3, y + 3, selected ? 0xFFFFFFFF : 0xFF252A38);
        if (selected) graphics.renderOutline(x - radius - 2, y - radius - 2, radius * 2 + 5, radius * 2 + 5, 0xFFBDAEFF);
    }


    private boolean handleMapControlClick(double mouseX, double mouseY) {
        if (dispatcherTerminalPos == null) return false;
        int y = mapY + 32;
        if (mouseY < y - 2 || mouseY >= y + 17) return false;
        if (mouseX >= mapX + 8 && mouseX < mapX + 84) { showDispatcherTrains = !showDispatcherTrains; if (!showDispatcherTrains) { followedTrain = null; selectedTrain = null; } return true; }
        if (mouseX >= mapX + 88 && mouseX < mapX + 164) { showDispatcherSections = !showDispatcherSections; return true; }
        if (mouseX >= mapX + 168 && mouseX < mapX + 254) { showDispatcherRoutes = !showDispatcherRoutes; return true; }
        return false;
    }

    private void drawDispatcherMarker(GuiGraphics graphics, int blockX, int blockZ,
                                      double sx, double sz, double vX, double vZ, int color, int size) {
        double px = mapX + (blockX / 16.0 - sx) / vX * mapWidth;
        double py = mapY + (blockZ / 16.0 - sz) / vZ * mapHeight;
        if (px < mapX || px >= mapX + mapWidth || py < mapY || py >= mapY + mapHeight) return;
        int x = (int) Math.round(px), y = (int) Math.round(py);
        int half = size / 2;
        graphics.fill(x - half - 1, y - half - 1, x + half + 2, y + half + 2, 0xFF111820);
        graphics.fill(x - half, y - half, x + half + 1, y + half + 1, color);
    }

    /**
     * Draws the Create track graph in one buffered pass. The previous renderer
     * expanded every segment into one GuiGraphics.fill call per screen pixel,
     * which generated thousands of tiny draw operations on busy rail networks.
     */
    private void renderNetworkEdges(GuiGraphics graphics, double sx, double sz, double vX, double vZ) {
        if (edges.isEmpty()) return;

        PoseStack.Pose pose = graphics.pose().last();
        Matrix4f matrix = pose.pose();
        VertexConsumer buffer = graphics.bufferSource().getBuffer(DebugRenderTypes.XRAY_LINES);

        // Draw the base network first, then selected edges on top in the same batch.
        for (MapTrackOverlay.Edge edge : edges) {
            addPolyline(buffer, matrix, edge, sx, sz, vX, vZ, 0xFF9AA7B2);
        }
        if (!selected.isEmpty()) {
            for (MapTrackOverlay.Edge edge : edges) {
                if (selected.contains(edge.key())) {
                    addPolyline(buffer, matrix, edge, sx, sz, vX, vZ, 0xFFFFDD33);
                }
            }
        }
        graphics.bufferSource().endBatch(DebugRenderTypes.XRAY_LINES);
    }

    private void addPolyline(VertexConsumer buffer, Matrix4f matrix, MapTrackOverlay.Edge edge,
                             double sx, double sz, double vX, double vZ, int color) {
        double[] xs = edge.xs();
        double[] zs = edge.zs();
        if (xs.length < 2 || xs.length != zs.length) return;

        double previousX = mapX + (xs[0] / 16.0 - sx) / vX * mapWidth;
        double previousY = mapY + (zs[0] / 16.0 - sz) / vZ * mapHeight;
        for (int i = 1; i < xs.length; i++) {
            double x = mapX + (xs[i] / 16.0 - sx) / vX * mapWidth;
            double y = mapY + (zs[i] / 16.0 - sz) / vZ * mapHeight;
            addClippedLine(buffer, matrix, previousX, previousY, x, y, color);
            previousX = x;
            previousY = y;
        }
    }

    /** Clips a segment to the map viewport, then emits a thin quad into the shared buffer. */
    private void addClippedLine(VertexConsumer buffer, Matrix4f matrix,
                                double x0, double y0, double x1, double y1, int color) {
        final int left = 1, right = 2, top = 4, bottom = 8;
        int code0 = outCode(x0, y0, left, right, top, bottom);
        int code1 = outCode(x1, y1, left, right, top, bottom);

        while (true) {
            if ((code0 | code1) == 0) break;
            if ((code0 & code1) != 0) return;

            int codeOut = code0 != 0 ? code0 : code1;
            double x, y;
            if ((codeOut & top) != 0) {
                if (y1 == y0) return;
                x = x0 + (x1 - x0) * (mapY - y0) / (y1 - y0);
                y = mapY;
            } else if ((codeOut & bottom) != 0) {
                if (y1 == y0) return;
                x = x0 + (x1 - x0) * (mapY + mapHeight - y0) / (y1 - y0);
                y = mapY + mapHeight;
            } else if ((codeOut & right) != 0) {
                if (x1 == x0) return;
                y = y0 + (y1 - y0) * (mapX + mapWidth - x0) / (x1 - x0);
                x = mapX + mapWidth;
            } else {
                if (x1 == x0) return;
                y = y0 + (y1 - y0) * (mapX - x0) / (x1 - x0);
                x = mapX;
            }

            if (codeOut == code0) {
                x0 = x;
                y0 = y;
                code0 = outCode(x0, y0, left, right, top, bottom);
            } else {
                x1 = x;
                y1 = y;
                code1 = outCode(x1, y1, left, right, top, bottom);
            }
        }

        double dx = x1 - x0;
        double dy = y1 - y0;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.001) return;

        // A 1.3 px quad is predictable across GPUs, unlike GL line-width state.
        double ox = -dy / length * 0.65;
        double oy = dx / length * 0.65;
        float red = ((color >> 16) & 0xFF) / 255.0f;
        float green = ((color >> 8) & 0xFF) / 255.0f;
        float blue = (color & 0xFF) / 255.0f;
        float alpha = ((color >>> 24) & 0xFF) / 255.0f;

        buffer.addVertex(matrix, (float) (x0 + ox), (float) (y0 + oy), 0).setColor(red, green, blue, alpha);
        buffer.addVertex(matrix, (float) (x1 + ox), (float) (y1 + oy), 0).setColor(red, green, blue, alpha);
        buffer.addVertex(matrix, (float) (x1 - ox), (float) (y1 - oy), 0).setColor(red, green, blue, alpha);
        buffer.addVertex(matrix, (float) (x0 - ox), (float) (y0 - oy), 0).setColor(red, green, blue, alpha);
    }

    private int outCode(double x, double y, int left, int right, int top, int bottom) {
        int code = 0;
        if (x < mapX) code |= left;
        else if (x > mapX + mapWidth) code |= right;
        if (y < mapY) code |= top;
        else if (y > mapY + mapHeight) code |= bottom;
        return code;
    }

    private void renderPlayerMarker(GuiGraphics graphics, double sx, double sz, double vX, double vZ) {
        Player p = Minecraft.getInstance().player;
        if (p == null) return;
        double pcx = p.getX() / 16.0, pcz = p.getZ() / 16.0;
        int px = mapX + (int) ((pcx - sx) / vX * mapWidth);
        int py = mapY + (int) ((pcz - sz) / vZ * mapHeight);
        if (px < mapX || px >= mapX + mapWidth || py < mapY || py >= mapY + mapHeight) return;
        graphics.fill(px - 2, py - 2, px + 2, py + 2, 0xFFFFFFFF);
        graphics.fill(px - 1, py - 1, px + 1, py + 1, 0xFFE03030);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!inMap(mx, my)) return super.mouseClicked(mx, my, button);
        if (button == 0 && handleMapControlClick(mx, my)) return true;
        if (button == 0 && trySelectTrainAt(mx, my)) return true;

        // The dispatcher map is a navigation surface: both primary and secondary
        // drag gestures pan it. On the schedule map, right-drag remains box-select.
        if (button == 0 || button == 2 || (dispatcherTerminalPos != null && button == 1)) {
            beginPan(mx, my, button);
            return true;
        }
        if (button == 1 && dispatcherTerminalPos == null) {
            boxing = true;
            boxStartMx = boxCurMx = mx;
            boxStartMy = boxCurMy = my;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void beginPan(double mx, double my, int button) {
        panning = true;
        panMoved = false;
        panButton = button;
        panStartMx = mx;
        panStartMy = my;
        panCamX = camera.getCamX();
        panCamZ = camera.getCamZ();
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (panning && button == panButton) {
            if (Math.abs(mx - panStartMx) > 2 || Math.abs(my - panStartMy) > 2) panMoved = true;
            double visibleZ = GRID_CHUNKS / camera.getZoom();
            double visibleX = visibleZ * mapWidth / (double) mapHeight;
            camera.setImmediate(panCamX - (mx - panStartMx) / mapWidth * visibleX,
                    panCamZ - (my - panStartMy) / mapHeight * visibleZ);
            return true;
        }
        if (boxing && button == 1) {
            boxCurMx = mx;
            boxCurMy = my;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (panning && button == panButton) {
            panning = false;
            panButton = -1;
            if (!panMoved && button == 0) onEdgePick(mx, my);
            return true;
        }
        if (boxing && button == 1) {
            boxing = false;
            onBoxSelect(boxStartMx, boxStartMy, boxCurMx, boxCurMy);
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (inMap(mx, my)) camera.zoomAt(mx, my, sy, mapX, mapY, mapWidth, mapHeight);
        return true;
    }

    private void onEdgePick(double mx, double my) {
        if (dispatcherTerminalPos != null) return;
        double vZ = GRID_CHUNKS / camera.getZoom();
        double vX = vZ * mapWidth / (double) mapHeight;
        double sx = camera.getCamX() - vX / 2, sz = camera.getCamZ() - vZ / 2;

        Long best = null;
        double bestDist = EDGE_PICK_PX * EDGE_PICK_PX;
        double bestAlong = 0.0;
        for (MapTrackOverlay.Edge e : edges) {
            double[] xs = e.xs(), zs = e.zs();
            double px0 = 0, py0 = 0;
            double along = 0.0;
            for (int i = 0; i < xs.length; i++) {
                double px = mapX + (xs[i] / 16.0 - sx) / vX * mapWidth;
                double py = mapY + (zs[i] / 16.0 - sz) / vZ * mapHeight;
                if (i > 0) {
                    double d = distToSegSq(mx, my, px0, py0, px, py);
                    double segWorld = Math.hypot(xs[i] - xs[i - 1], zs[i] - zs[i - 1]);
                    if (d < bestDist) {
                        bestDist = d;
                        best = e.key();
                        bestAlong = along + segWorld * segT(mx, my, px0, py0, px, py);
                    }
                    along += segWorld;
                }
                px0 = px;
                py0 = py;
            }
        }
        if (best == null) return;
        selected.clear();
        selected.add(best);
        pickPositions.put(best, bestAlong);
        openCanvas();
    }

    private static double segT(double px, double py, double x0, double y0, double x1, double y1) {
        double dx = x1 - x0, dy = y1 - y0;
        double lenSq = dx * dx + dy * dy;
        if (lenSq < 1.0e-9) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, ((px - x0) * dx + (py - y0) * dy) / lenSq));
    }

    private void onBoxSelect(double x0, double y0, double x1, double y1) {
        if (dispatcherTerminalPos != null) return;
        double minX = Math.min(x0, x1), maxX = Math.max(x0, x1);
        double minY = Math.min(y0, y1), maxY = Math.max(y0, y1);
        double vZ = GRID_CHUNKS / camera.getZoom();
        double vX = vZ * mapWidth / (double) mapHeight;
        double sx = camera.getCamX() - vX / 2, sz = camera.getCamZ() - vZ / 2;

        selected.clear();
        pickPositions.clear();
        for (MapTrackOverlay.Edge e : edges) {
            double[] xs = e.xs(), zs = e.zs();
            for (int i = 0; i < xs.length; i++) {
                double px = mapX + (xs[i] / 16.0 - sx) / vX * mapWidth;
                double py = mapY + (zs[i] / 16.0 - sz) / vZ * mapHeight;
                if (px >= minX && px <= maxX && py >= minY && py <= maxY) {
                    selected.add(e.key());
                    break;
                }
            }
        }
        if (!selected.isEmpty()) openCanvas();
    }

    private void openCanvas() {
        for (MapTrackOverlay.Edge e : edges) {
            if (!selected.contains(e.key())) continue;
            onPick.accept(e, pickPositions.getOrDefault(e.key(), e.arcLength() / 2.0));
            minecraft.setScreen(parent);
            return;
        }
    }

    private static double distToSegSq(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 == 0 ? 0 : ((px - ax) * dx + (py - ay) * dy) / len2;
        t = Math.max(0, Math.min(1, t));
        double cx = ax + t * dx, cy = ay + t * dy;
        double ex = px - cx, ey = py - cy;
        return ex * ex + ey * ey;
    }

    private boolean inMap(double mx, double my) {
        return mx >= mapX && mx < mapX + mapWidth && my >= mapY && my < mapY + mapHeight;
    }

    private static long key(int cx, int cz) { return ((long) cx << 32) | (cz & 0xFFFFFFFFL); }

    @Override
    public void removed() {
        camera.saveState();
        raster.free();
        requestedAt.clear();
        colors.clear();
        if (active == this) active = null;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
