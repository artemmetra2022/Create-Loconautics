package com.lycoris.loconautics.content.dispatcher;

import com.lycoris.loconautics.common.railway.PointOverrides;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.*;

/** Route locks are saved separately from the physical switch settings. Server thread only. */
final class RouteInterlockingStore extends SavedData {
    static final int LIMIT = 32;
    record Active(UUID id, String dimension, String label, BlockPos start,
                  Map<String, String> points, Map<UUID, BlockPos> sections, Set<String> edges) {
        Active {
            points = Map.copyOf(points);
            sections = Map.copyOf(sections);
            edges = Set.copyOf(edges);
        }
    }

    private final Map<UUID, Active> routes = new LinkedHashMap<>();

    static RouteInterlockingStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(RouteInterlockingStore::new, RouteInterlockingStore::load, null),
                "loconautics_dispatcher_routes");
    }

    static void restore(ServerStartedEvent event) { get(event.getServer()).syncLocks(); }

    Collection<Active> all() { return Collections.unmodifiableCollection(routes.values()); }
    Active get(UUID id) { return routes.get(id); }
    void add(Active active) { routes.put(active.id(), active); syncLocks(); setDirty(); }
    void remove(UUID id) { routes.remove(id); syncLocks(); setDirty(); }

    private void syncLocks() {
        Map<String, String> locks = new HashMap<>();
        for (Active active : routes.values()) locks.putAll(active.points());
        PointOverrides.setDispatcherLocks(locks);
    }

    private static RouteInterlockingStore load(CompoundTag root, HolderLookup.Provider registries) {
        RouteInterlockingStore store = new RouteInterlockingStore();
        for (Tag element : root.getList("Routes", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) element;
            if (!tag.hasUUID("Id") || store.routes.size() >= LIMIT) continue;
            Map<String, String> points = new LinkedHashMap<>();
            Map<UUID, BlockPos> sections = new LinkedHashMap<>();
            Set<String> edges = new HashSet<>();
            for (Tag p : tag.getList("Points", Tag.TAG_COMPOUND)) {
                CompoundTag point = (CompoundTag) p;
                points.put(point.getString("From"), point.getString("To"));
            }
            for (Tag s : tag.getList("Sections", Tag.TAG_COMPOUND)) {
                CompoundTag section = (CompoundTag) s;
                if (section.hasUUID("Id")) sections.put(section.getUUID("Id"), BlockPos.of(section.getLong("At")));
            }
            for (Tag e : tag.getList("Edges", Tag.TAG_COMPOUND)) edges.add(((CompoundTag) e).getString("Key"));
            UUID id = tag.getUUID("Id");
            store.routes.put(id, new Active(id, tag.getString("Dimension"), tag.getString("Label"),
                    BlockPos.of(tag.getLong("Start")), points, sections, edges));
        }
        return store;
    }

    @Override public CompoundTag save(CompoundTag root, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        for (Active active : routes.values()) {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", active.id());
            tag.putString("Dimension", active.dimension());
            tag.putString("Label", active.label());
            tag.putLong("Start", active.start().asLong());
            ListTag points = new ListTag();
            active.points().forEach((from, to) -> {
                CompoundTag p = new CompoundTag(); p.putString("From", from); p.putString("To", to); points.add(p);
            });
            ListTag sections = new ListTag();
            active.sections().forEach((id, at) -> {
                CompoundTag s = new CompoundTag(); s.putUUID("Id", id); s.putLong("At", at.asLong()); sections.add(s);
            });
            ListTag edges = new ListTag();
            active.edges().stream().sorted().forEach(key -> {
                CompoundTag e = new CompoundTag(); e.putString("Key", key); edges.add(e);
            });
            tag.put("Points", points); tag.put("Sections", sections); tag.put("Edges", edges);
            entries.add(tag);
        }
        root.put("Routes", entries);
        return root;
    }
}
