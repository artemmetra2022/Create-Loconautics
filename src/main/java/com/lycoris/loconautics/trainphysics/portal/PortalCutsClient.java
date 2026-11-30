package com.lycoris.loconautics.trainphysics.portal;

import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PortalCutsClient {

    private static final class Entry {
        private PortalCut cut;
        private BoundingBox3ic bounds;
        // every dimension lays its plot grid out at the same coordinates, so a cut left behind by the dimension the
        private final ClientLevel level;
        private ClientSubLevel subLevel;
        private final Set<BlockPos> hidden = new HashSet<>();

        private Entry(PortalCut cut, BoundingBox3ic bounds, ClientLevel level, ClientSubLevel subLevel) {
            this.cut = cut;
            this.bounds = bounds;
            this.level = level;
            this.subLevel = subLevel;
        }
    }

    private static final List<Entry> ACTIVE = new CopyOnWriteArrayList<>();
    // Rendering asks about the same body many times per frame; avoid a linear list search per query.
    private static final Map<UUID, Entry> BY_BODY = new HashMap<>();
    private static final ThreadLocal<Vector3d> POSITION_SCRATCH = ThreadLocal.withInitial(Vector3d::new);
    private static final ThreadLocal<BlockPos.MutableBlockPos> BLOCK_POS_SCRATCH =
            ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

    private static final AtomicInteger AIR = new AtomicInteger();
    private static final AtomicInteger GLASS = new AtomicInteger();
    private static final AtomicInteger UNTOUCHED = new AtomicInteger();
    private static long clientTicks;

    public static void tickReport() {
        clientTicks++;
        if (!PortalTrace.on() || clientTicks % 20 != 0) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        PortalTrace.log("client cuts={} replacedAir={} replacedGlass={} untouched={} level={}", ACTIVE.size(),
                AIR.getAndSet(0), GLASS.getAndSet(0), UNTOUCHED.getAndSet(0),
                level == null ? "none" : level.dimension().location());
        for (Entry entry : ACTIVE) {
            ClientSubLevel sub = resolve(level, entry.cut.subLevelId());
            PortalTrace.log("client cut body={} sameLevel={} resolves={} axis={} cutoff={} positive={} "
                            + "hiddenBlockEntities={} bounds={}", PortalTrace.id(entry.cut.subLevelId()),
                    entry.level == level, sub != null, entry.cut.axis(), entry.cut.cutoff(), entry.cut.positive(),
                    entry.hidden.size(), entry.bounds);
        }
    }

    private PortalCutsClient() {
    }

    public static boolean isEmpty() {
        return ACTIVE.isEmpty();
    }

    public static void clear() {
        for (Entry entry : new ArrayList<>(ACTIVE)) {
            restoreVisuals(entry);
        }
        ACTIVE.clear();
        BY_BODY.clear();
    }

    // a different body in a different dimension and leave the real ones visuals removed for the rest of the session
    public static void onLevelUnload(ClientLevel level) {
        for (Entry entry : new ArrayList<>(ACTIVE)) {
            if (entry.level == level) {
                restoreVisuals(entry);
                ACTIVE.remove(entry);
                BY_BODY.remove(entry.cut.subLevelId(), entry);
            }
        }
    }

    public static void put(PortalCut cut) {
        ClientSubLevel sub = resolve(Minecraft.getInstance().level, cut.subLevelId());
        BoundingBox3ic bounds = sub == null ? null : sub.getPlot().getBoundingBox();
        if (bounds == null) {
            if (PortalTrace.due("clientput" + cut.subLevelId(), clientTicks, 20)) {
                PortalTrace.log("client cut dropped body={} resolves={} bounds={}", PortalTrace.id(cut.subLevelId()),
                        sub != null, bounds);
            }
            return;
        }
        for (Entry stale : new ArrayList<>(ACTIVE)) {
            if (stale.level != Minecraft.getInstance().level) {
                restoreVisuals(stale);
                ACTIVE.remove(stale);
                BY_BODY.remove(stale.cut.subLevelId(), stale);
            }
        }
        Entry existing = find(cut.subLevelId());
        if (existing != null && existing.cut.equals(cut) && bounds.equals(existing.bounds)) {
            return;
        }
        if (existing == null) {
            existing = new Entry(cut, bounds, Minecraft.getInstance().level, sub);
            ACTIVE.add(existing);
            BY_BODY.put(cut.subLevelId(), existing);
        } else {
            existing.cut = cut;
            existing.bounds = bounds;
            existing.subLevel = sub;
            BY_BODY.put(cut.subLevelId(), existing);
        }
        PortalTrace.log("client cut applied body={} axis={} cutoff={} positive={}", PortalTrace.id(cut.subLevelId()),
                cut.axis(), cut.cutoff(), cut.positive());
        syncVisuals(sub, existing);
        remesh(sub);
    }

    public static void remove(UUID subLevelId) {
        Entry existing = find(subLevelId);
        if (existing == null) {
            return;
        }
        PortalTrace.log("client cut removed body={}", PortalTrace.id(subLevelId));
        restoreVisuals(existing);
        ACTIVE.remove(existing);
        BY_BODY.remove(subLevelId, existing);
        remesh(resolve(existing.level, subLevelId));
    }

    // null means the block is untouched, anything else replaces it for meshing only
    public static BlockState replacement(BlockPos pos, BlockState original) {
        for (Entry entry : ACTIVE) {
            if (entry.level != Minecraft.getInstance().level || !contains(entry.bounds, pos)) {
                continue;
            }
            if (entry.cut.hidden(pos.getX(), pos.getY(), pos.getZ())) {
                if (PortalTrace.on()) AIR.incrementAndGet();
                return Blocks.AIR.defaultBlockState();
            }
            if (!original.isAir() && entry.cut.seam(pos.getX(), pos.getY(), pos.getZ())) {
                if (PortalTrace.on()) GLASS.incrementAndGet();
                return Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
            }
            if (PortalTrace.on()) UNTOUCHED.incrementAndGet();
            return null;
        }
        return null;
    }

    public static boolean hiddenAtPlot(double x, double y, double z) {
        if (ACTIVE.isEmpty()) {
            return false;
        }
        BlockPos pos = BLOCK_POS_SCRATCH.get().set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        for (Entry entry : ACTIVE) {
            if (entry.level == Minecraft.getInstance().level && contains(entry.bounds, pos)) {
                return entry.cut.hidden(pos.getX(), pos.getY(), pos.getZ());
            }
        }
        return false;
    }

    public static boolean cutAtPlot(double x, double y, double z) {
        if (ACTIVE.isEmpty()) {
            return false;
        }
        BlockPos pos = BLOCK_POS_SCRATCH.get().set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        for (Entry entry : ACTIVE) {
            if (entry.level == Minecraft.getInstance().level && contains(entry.bounds, pos)) {
                return entry.cut.noCollider(pos.getX(), pos.getY(), pos.getZ());
            }
        }
        return false;
    }

    public static boolean hiddenAtWorld(ClientSubLevel sub, double x, double y, double z) {
        if (ACTIVE.isEmpty()) {
            return false;
        }
        Entry entry = BY_BODY.get(sub.getUniqueId());
        if (entry == null || entry.level != Minecraft.getInstance().level) {
            return false;
        }
        Vector3d local = POSITION_SCRATCH.get().set(x, y, z);
        sub.renderPose().transformPositionInverse(local, local);
        return entry.cut.hidden(Mth.floor(local.x), Mth.floor(local.y), Mth.floor(local.z));
    }

    public static boolean hiddenForBody(UUID subLevelId, double x, double y, double z) {
        if (ACTIVE.isEmpty() || subLevelId == null) {
            return false;
        }
        Entry entry = BY_BODY.get(subLevelId);
        if (entry == null || entry.level != Minecraft.getInstance().level) {
            return false;
        }
        ClientSubLevel sub = entry.subLevel;
        if (sub == null || sub.isRemoved()) {
            sub = resolve(entry.level, subLevelId);
            if (sub == null) {
                return false;
            }
            entry.subLevel = sub;
        }
        Vector3d local = POSITION_SCRATCH.get().set(x, y, z);
        sub.renderPose().transformPositionInverse(local, local);
        return entry.cut.hidden(Mth.floor(local.x), Mth.floor(local.y), Mth.floor(local.z));
    }

    private static void syncVisuals(ClientSubLevel sub, Entry entry) {
        VisualizationManager manager = VisualizationManager.get(Minecraft.getInstance().level);
        if (manager == null) {
            return;
        }
        for (BlockEntity be : SubLevelBlocks.blockEntities(sub)) {
            BlockPos pos = be.getBlockPos();
            boolean gone = entry.cut.hidden(pos.getX(), pos.getY(), pos.getZ())
                    || entry.cut.seam(pos.getX(), pos.getY(), pos.getZ());
            if (gone && entry.hidden.add(pos.immutable())) {
                manager.blockEntities().queueRemove(be);
            } else if (!gone && entry.hidden.remove(pos)) {
                manager.blockEntities().queueAdd(be);
            }
        }
    }

    private static void restoreVisuals(Entry entry) {
        ClientSubLevel sub = resolve(entry.level, entry.cut.subLevelId());
        VisualizationManager manager = VisualizationManager.get(entry.level);
        if (sub == null || manager == null) {
            entry.hidden.clear();
            return;
        }
        for (BlockEntity be : SubLevelBlocks.blockEntities(sub)) {
            if (entry.hidden.contains(be.getBlockPos())) {
                manager.blockEntities().queueAdd(be);
            }
        }
        entry.hidden.clear();
    }

    private static boolean contains(BoundingBox3ic bounds, BlockPos pos) {
        return pos.getX() >= bounds.minX() && pos.getX() <= bounds.maxX()
                && pos.getY() >= bounds.minY() && pos.getY() <= bounds.maxY()
                && pos.getZ() >= bounds.minZ() && pos.getZ() <= bounds.maxZ();
    }

    private static Entry find(UUID subLevelId) {
        return BY_BODY.get(subLevelId);
    }

    private static ClientSubLevel resolve(ClientLevel level, UUID subLevelId) {
        if (level == null) {
            return null;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        return container != null && container.getSubLevel(subLevelId) instanceof ClientSubLevel sub ? sub : null;
    }

    private static void remesh(ClientSubLevel sub) {
        if (sub != null && sub.getRenderData() != null) {
            sub.getRenderData().rebuild();
        }
    }
}
