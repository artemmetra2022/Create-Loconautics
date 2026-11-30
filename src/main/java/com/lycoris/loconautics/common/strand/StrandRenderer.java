package com.lycoris.loconautics.common.strand;

import com.lycoris.loconautics.client.HoseDraw;
import com.lycoris.loconautics.content.hose.link.HoseConnectorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllBlocks;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import com.lycoris.loconautics.trainphysics.portal.PortalCutsClient;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

public final class StrandRenderer {

    private static final Vector3d UP = new Vector3d(0.0, 1.0, 0.0);
    private static final Vector3d DOWN = new Vector3d(0.0, -1.0, 0.0);

    public static final float OUTLINE_RADIUS = 0.1875f;

    @FunctionalInterface
    public interface SegmentSwell {
        float at(UUID strandId, double cumDist, double total, float partialTick);
    }

    private static final class RenderPoint {
        private final Quaternionf orientation = new Quaternionf();
        private final Vector3d position = new Vector3d();

        private RenderPoint set(Quaternionf orientation, double x, double y, double z) {
            this.orientation.set(orientation);
            this.position.set(x, y, z);
            return this;
        }

        private Quaternionf orientation() {
            return orientation;
        }

        private Vector3d position() {
            return position;
        }
    }

    /** Mutable scratch state is confined to the render thread and reused between strands/frames. */
    private static final class RenderScratch {
        private final List<RenderPoint> points = new ArrayList<>();
        private final List<RenderPoint> pointPool = new ArrayList<>();
        private final Vector3d first = new Vector3d();
        private final Vector3d second = new Vector3d();
        private final Vector3d normal = new Vector3d();
        private final Vector3d a = new Vector3d();
        private final Vector3d b = new Vector3d();
        private final Vector3d step = new Vector3d();
        private final Vector3d last = new Vector3d();
        private final Vector3d anchor = new Vector3d();
        private final Vector3d midpoint = new Vector3d();
        private final Vector3d cross = new Vector3d();
        private final BlockPos.MutableBlockPos lightPos = new BlockPos.MutableBlockPos();
        private boolean liveStart;
        private boolean liveEnd;
        private final Quaternionf running = new Quaternionf();
    }

    private static final ThreadLocal<RenderScratch> SCRATCH = ThreadLocal.withInitial(RenderScratch::new);

    private StrandRenderer() {
    }

    public static void renderAll(PoseStack ps, MultiBufferSource buffer, Vec3 camera, float partialTick,
                                 ClientStrands strands, PartialModel middleModel, PartialModel knotModel,
                                 double groundOffset, @Nullable UUID outlined) {
        renderAll(ps, buffer, camera, partialTick, strands, middleModel, knotModel, groundOffset, outlined, null,
                null, null);
    }

    public static void renderAll(PoseStack ps, MultiBufferSource buffer, Vec3 camera, float partialTick,
                                 ClientStrands strands, PartialModel middleModel, PartialModel knotModel,
                                 double groundOffset, @Nullable UUID outlined,
                                 @Nullable Predicate<BlockEntity> endKnotOn, @Nullable PartialModel endKnotModel,
                                 @Nullable SegmentSwell swell) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || middleModel.get() == null || knotModel.get() == null) {
            return;
        }
        SuperByteBuffer middle = CachedBuffers.partialFacing(
                middleModel, AllBlocks.ROPE.getDefaultState(), Direction.NORTH);
        SuperByteBuffer knot = CachedBuffers.partialFacing(
                knotModel, AllBlocks.ROPE.getDefaultState(), Direction.NORTH);
        SuperByteBuffer endKnot = endKnotModel == null || endKnotModel.get() == null ? knot
                : CachedBuffers.partialFacing(endKnotModel, AllBlocks.ROPE.getDefaultState(), Direction.NORTH);

        double renderDistance = mc.options.renderDistance().get() * 16.0 + 16.0;
        double renderDistanceSqr = renderDistance * renderDistance;
        RenderScratch scratch = SCRATCH.get();
        for (Map.Entry<UUID, ClientStrands.Strand> entry : strands.entries()) {
            ClientStrands.Strand strand = entry.getValue();
            if (outsideRenderRange(level, strand, camera, renderDistanceSqr, scratch)) {
                continue;
            }
            List<RenderPoint> render = buildRenderPoints(level, partialTick, strand, groundOffset, scratch);
            if (render.size() < 2) {
                continue;
            }
            VertexConsumer vb = buffer.getBuffer(RenderType.solid());
            BlockEntity startHolder = endKnotOn == null ? null : holderAt(level, strand.start());
            BlockEntity endHolder = endKnotOn == null ? null : holderAt(level, strand.end());
            boolean knotAtStart = endKnotOn != null && endKnotOn.test(startHolder);
            boolean knotAtEnd = endKnotOn != null && endKnotOn.test(endHolder);
            double total = 0.0;
            if (swell != null) {
                for (int i = 1; i < render.size(); i++) {
                    total += render.get(i).position().distance(render.get(i - 1).position());
                }
            }
            double cum = 0.0;
            for (int i = 1; i < render.size(); i++) {
                RenderPoint from = render.get(i - 1);
                double length = render.get(i).position().distance(from.position());
                float girth = swell == null ? 1.0f : swell.at(entry.getKey(), cum, total, partialTick);
                Vector3d to = render.get(i).position();
                Vector3d mid = scratch.midpoint.set((from.position().x + to.x) * 0.5,
                        (from.position().y + to.y) * 0.5, (from.position().z + to.z) * 0.5);
                if (!cutAt(entry.getValue(), mid)) {
                    boolean drawKnot = i > 1;
                    renderSegment(level, ps, vb, middle, knot, from, length, camera, drawKnot, girth, scratch);
                }
                cum += length;
            }
            RenderPoint first = render.get(0);
            RenderPoint last = render.get(render.size() - 1);
            if (endKnotOn == null) {
                if (!cutAt(entry.getValue(), first.position())) {
                    renderKnot(level, ps, vb, knot, first, camera, 1.0f, scratch);
                }
                if (!cutAt(entry.getValue(), last.position())) {
                    renderKnot(level, ps, vb, knot, last, camera, 1.0f, scratch);
                }
            } else {
                boolean startKnot = knotAtStart || startHolder instanceof HoseConnectorBlockEntity;
                boolean endKnotHere = knotAtEnd || endHolder instanceof HoseConnectorBlockEntity;
                if (startKnot && !cutAt(entry.getValue(), first.position())) {
                    Vector3d p = first.position();
                    HoseDraw.nozzleKnotAtStart(ps, vb, endKnot, first.orientation(), p.x - camera.x,
                            p.y - camera.y, p.z - camera.z, lightAt(level, p, scratch));
                }
                if (endKnotHere && !cutAt(entry.getValue(), last.position())) {
                    Vector3d p = last.position();
                    HoseDraw.nozzleKnotAtEnd(ps, vb, endKnot, last.orientation(), p.x - camera.x,
                            p.y - camera.y, p.z - camera.z, lightAt(level, p, scratch));
                }
            }
            if (entry.getKey().equals(outlined)) {
                renderOutline(ps, buffer, render, camera);
            }
        }
    }

    /**
     * Rope points are already sent in world space. If their conservative swept bounds are outside
     * the client's render distance, skip per-segment transforms, light lookups and buffer work.
     * Both previous and current positions are included so interpolation cannot pop at the boundary.
     */
    private static boolean outsideRenderRange(Level level, ClientStrands.Strand strand, Vec3 camera,
                                               double maxDistanceSqr, RenderScratch scratch) {
        List<ClientStrands.Point> points = strand.points();
        if (points.size() < 2) {
            return true;
        }
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (ClientStrands.Point point : points) {
            Vector3d current = point.position;
            Vector3d previous = point.previousPosition;
            minX = Math.min(minX, Math.min(current.x, previous.x));
            minY = Math.min(minY, Math.min(current.y, previous.y));
            minZ = Math.min(minZ, Math.min(current.z, previous.z));
            maxX = Math.max(maxX, Math.max(current.x, previous.x));
            maxY = Math.max(maxY, Math.max(current.y, previous.y));
            maxZ = Math.max(maxZ, Math.max(current.z, previous.z));
        }
        // A moving sublevel can move its live attachment farther than the last network snapshot.
        // Include both current anchors to keep this culling conservative during fast movement.
        StrandEnd start = strand.start();
        scratch.liveStart = start != null && start.subLevelId() != null;
        if (scratch.liveStart) {
            Vector3d liveStart = liveEnd(level, start, scratch.first, scratch.anchor);
            if (liveStart == null) return true;
            minX = Math.min(minX, liveStart.x);
            minY = Math.min(minY, liveStart.y);
            minZ = Math.min(minZ, liveStart.z);
            maxX = Math.max(maxX, liveStart.x);
            maxY = Math.max(maxY, liveStart.y);
            maxZ = Math.max(maxZ, liveStart.z);
        }
        StrandEnd end = strand.end();
        scratch.liveEnd = end != null && end.subLevelId() != null;
        if (scratch.liveEnd) {
            Vector3d liveEnd = liveEnd(level, end, scratch.last, scratch.anchor);
            if (liveEnd == null) return true;
            minX = Math.min(minX, liveEnd.x);
            minY = Math.min(minY, liveEnd.y);
            minZ = Math.min(minZ, liveEnd.z);
            maxX = Math.max(maxX, liveEnd.x);
            maxY = Math.max(maxY, liveEnd.y);
            maxZ = Math.max(maxZ, liveEnd.z);
        }
        // Include attachment-anchor offsets and the thickness of the rendered rope.
        double margin = 2.0;
        double dx = camera.x < minX - margin ? minX - margin - camera.x
                : camera.x > maxX + margin ? camera.x - maxX - margin : 0.0;
        double dy = camera.y < minY - margin ? minY - margin - camera.y
                : camera.y > maxY + margin ? camera.y - maxY - margin : 0.0;
        double dz = camera.z < minZ - margin ? minZ - margin - camera.z
                : camera.z > maxZ + margin ? camera.z - maxZ - margin : 0.0;
        return dx * dx + dy * dy + dz * dz > maxDistanceSqr;
    }

    @Nullable
    private static BlockEntity holderAt(Level level, @Nullable StrandEnd end) {
        if (end == null) {
            return null;
        }
        Level holderLevel = level;
        if (end.subLevelId() != null) {
            SubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null || !(container.getSubLevel(end.subLevelId()) instanceof ClientSubLevel sub)) {
                return null;
            }
            holderLevel = sub.getLevel();
        }
        return holderLevel.getBlockEntity(end.local());
    }

    private static boolean cutAt(ClientStrands.Strand strand, Vector3d p) {
        StrandEnd start = strand.start();
        StrandEnd end = strand.end();
        return start != null && PortalCutsClient.hiddenForBody(start.subLevelId(), p.x, p.y, p.z)
                || end != null && PortalCutsClient.hiddenForBody(end.subLevelId(), p.x, p.y, p.z);
    }

    private static void renderKnot(Level level, PoseStack ps, VertexConsumer vb, SuperByteBuffer knot,
                                   RenderPoint at, Vec3 camera, float scale, RenderScratch scratch) {
        Vector3d p = at.position();
        HoseDraw.knot(ps, vb, knot, at.orientation(), p.x - camera.x, p.y - camera.y, p.z - camera.z, scale,
                lightAt(level, p, scratch));
    }

    private static int lightAt(Level level, Vector3d p, RenderScratch scratch) {
        return LevelRenderer.getLightColor(level, scratch.lightPos.set(Mth.floor(p.x), Mth.floor(p.y), Mth.floor(p.z)));
    }

    private static void renderSegment(Level level, PoseStack ps, VertexConsumer vb, SuperByteBuffer middle,
                                      SuperByteBuffer knot, RenderPoint from, double length, Vec3 camera,
                                      boolean drawKnot, float girth, RenderScratch scratch) {
        if (length < 1.0e-6) {
            return;
        }
        Vector3d p = from.position();
        HoseDraw.segment(ps, vb, middle, drawKnot ? knot : null, from.orientation(), p.x - camera.x,
                p.y - camera.y, p.z - camera.z, length, girth, lightAt(level, p, scratch));
    }

    private static List<RenderPoint> buildRenderPoints(Level level, float partialTick, ClientStrands.Strand strand,
                                                       double groundOffset, RenderScratch scratch) {
        List<ClientStrands.Point> input = strand.points();
        List<RenderPoint> out = scratch.points;
        out.clear();
        if (input.size() < 2) {
            return out;
        }
        Vector3d first = scratch.liveStart ? scratch.first : input.get(0).renderPos(partialTick, scratch.first);
        Vector3d second = input.get(1).renderPos(partialTick, scratch.second);
        Vector3d normal = second.sub(first, scratch.normal);
        double firstLength = normal.length();
        if (firstLength < 1.0e-6) {
            return out;
        }
        normal.normalize();
        double trim = Math.min(startTrim(level, strand.start()), firstLength * 0.9);
        if (trim > 0.0) {
            first.fma(trim, normal);
        }
        orient(normal, scratch.running, scratch.cross);
        addRenderPoint(scratch, scratch.running, first.x, first.y - groundOffset, first.z);

        for (int i = 2; i < input.size(); i++) {
            input.get(i - 1).renderPos(partialTick, scratch.a);
            input.get(i).renderPos(partialTick, scratch.b);
            Vector3d step = scratch.b.sub(scratch.a, scratch.step);
            if (step.length() > 1.0e-6) {
                orient(step.normalize(), scratch.running, scratch.cross);
            }
            // Intermediate points intentionally keep their original height offset behavior.
            addRenderPoint(scratch, scratch.running, scratch.a.x, scratch.a.y, scratch.a.z);
        }
        Vector3d last = scratch.liveEnd ? scratch.last
                : input.get(input.size() - 1).renderPos(partialTick, scratch.last);
        addRenderPoint(scratch, scratch.running, last.x, last.y - groundOffset, last.z);
        return out;
    }

    private static void addRenderPoint(RenderScratch scratch, Quaternionf orientation,
                                       double x, double y, double z) {
        int index = scratch.points.size();
        if (index == scratch.pointPool.size()) {
            scratch.pointPool.add(new RenderPoint());
        }
        RenderPoint point = scratch.pointPool.get(index).set(orientation, x, y, z);
        scratch.points.add(point);
    }

    private static double startTrim(Level level, @Nullable StrandEnd end) {
        if (end == null) {
            return 0.0;
        }
        Level holderLevel = level;
        if (end.subLevelId() != null) {
            SubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null || !(container.getSubLevel(end.subLevelId()) instanceof ClientSubLevel sub)) {
                return 0.0;
            }
            holderLevel = sub.getLevel();
        }
        return holderLevel.getBlockEntity(end.local()) instanceof StrandHolder holder ? holder.strandStartTrim() : 0.0;
    }

    @Nullable
    private static Vector3d liveEnd(Level level, @Nullable StrandEnd end, Vector3d destination,
                                    Vector3d anchorScratch) {
        if (end == null || end.subLevelId() == null) {
            return null;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null || !(container.getSubLevel(end.subLevelId()) instanceof ClientSubLevel sub)) {
            return null;
        }
        if (sub.getLevel().getBlockEntity(end.local()) instanceof StrandHolder holder) {
            Vec3 anchor = holder.getAttachmentPoint();
            anchorScratch.set(anchor.x, anchor.y, anchor.z);
        } else {
            anchorScratch.set(end.local().getX() + 0.5, end.local().getY() + 0.5, end.local().getZ() + 0.5);
        }
        return sub.renderPose().transformPosition(anchorScratch, destination);
    }

    public static Quaternionf rotationTo(Vector3dc start, Vector3dc end) {
        Vector3d cross = new Vector3d();
        start.cross(end, cross);
        Quaternionf q = new Quaternionf((float) cross.x(), (float) cross.y(), (float) cross.z(),
                1.0f + (float) start.dot(end));
        return q.normalize();
    }

    private static Quaternionf orient(Vector3dc dir, Quaternionf destination, Vector3d cross) {
        Vector3dc start = dir.dot(UP) < -0.15 ? DOWN : UP;
        start.cross(dir, cross);
        destination.set((float) cross.x, (float) cross.y, (float) cross.z,
                1.0f + (float) start.dot(dir)).normalize();
        if (start == DOWN) {
            destination.rotateZ((float) Math.PI);
        }
        return destination;
    }

    private static void renderOutline(PoseStack ps, MultiBufferSource buffer, List<RenderPoint> render, Vec3 camera) {
        float rad = OUTLINE_RADIUS;
        Vector3d[] corners = {
                new Vector3d(-rad, 0.0, -rad), new Vector3d(-rad, 0.0, rad),
                new Vector3d(rad, 0.0, rad), new Vector3d(rad, 0.0, -rad)};
        VertexConsumer lines = buffer.getBuffer(RenderType.lines());
        Matrix4f pose = ps.last().pose();
        Vector3d previous = new Vector3d();
        Vector3d current = new Vector3d();
        Vector3d diff = new Vector3d();

        for (int i = 0; i < render.size() + 1; i++) {
            RenderPoint p0 = render.get(Math.max(0, i - 1));
            RenderPoint p1 = render.get(Math.min(render.size() - 1, i));
            boolean start = i == 0;
            boolean end = i == render.size();
            for (Vector3d corner : corners) {
                p0.orientation().transform(start ? corner.rotateY(Math.PI / 2.0, previous) : corner, previous)
                        .add(p0.position()).sub(camera.x, camera.y, camera.z);
                p1.orientation().transform(end ? corner.rotateY(Math.PI / 2.0, corner) : corner, current)
                        .add(p1.position()).sub(camera.x, camera.y, camera.z);
                current.sub(previous, diff).normalize();
                lines.addVertex(pose, (float) previous.x, (float) previous.y, (float) previous.z)
                        .setColor(0.0f, 0.0f, 0.0f, 0.4f)
                        .setNormal(ps.last(), (float) diff.x, (float) diff.y, (float) diff.z);
                lines.addVertex(pose, (float) current.x, (float) current.y, (float) current.z)
                        .setColor(0.0f, 0.0f, 0.0f, 0.4f)
                        .setNormal(ps.last(), (float) diff.x, (float) diff.y, (float) diff.z);
            }
        }
    }
}
