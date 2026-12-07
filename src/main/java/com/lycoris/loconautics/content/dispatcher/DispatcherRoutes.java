package com.lycoris.loconautics.content.dispatcher;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.signal.SignalBoundary;
import com.simibubi.create.content.trains.station.GlobalStation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.*;

/** Mediates all route previews and commits on the server thread. */
public final class DispatcherRoutes {
    public static final int MAX_OPTIONS = 256;
    public static final int MAX_NOTES = 12;
    public static final int TTL = 200;
    public enum Action { LIST, PREVIEW, SET, RELEASE }
    public record Choice(UUID id, boolean side, BlockPos pos, String name) {}
    public record Note(String type, BlockPos pos, String detail) {}
    public record Reply(String status, UUID token, double distance, int sections, int switches,
                        List<Choice> signals, List<Choice> stations, List<Choice> active,
                        List<Note> notes, boolean catalogLimited) {}
    private record Query(UUID signal, boolean side, UUID station) {}
    private record Selected(DispatcherRoutePlanner.Source source, GlobalStation station, boolean sameGraph) {}
    private record Pending(UUID session, UUID token, BlockPos terminal, ServerLevel level, Query query,
                           DispatcherRoutePlanner.Plan plan, long expires) {}
    private record Catalog(List<Choice> signals, List<Choice> stations, List<Choice> active, boolean limited) {}
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Long> RATE = new HashMap<>();
    private static long readyAt, budgetTick = Long.MIN_VALUE;
    private static int usedThisTick;

    private DispatcherRoutes() {}
    public static void restore(ServerStartedEvent event) {
        RouteInterlockingStore.restore(event);
        readyAt = event.getServer().overworld().getGameTime() + 40;
    }
    public static void clear() {
        PENDING.clear(); RATE.clear(); readyAt = 0; budgetTick = Long.MIN_VALUE; usedThisTick = 0;
    }

    public static Reply execute(ServerPlayer player, BlockPos terminal, UUID session, Action action,
                                UUID signal, boolean side, UUID station, UUID proof) {
        ServerLevel level = player.serverLevel();
        long now = player.getServer().overworld().getGameTime();
        UUID who = player.getUUID();
        Long last = RATE.get(who);
        if (last != null && now - last < 4) return plain("slow_down");
        if (budgetTick != now) { budgetTick = now; usedThisTick = 0; }
        if (usedThisTick >= 3) return plain("slow_down");
        usedThisTick++;
        if (RATE.size() > 128) RATE.values().removeIf(t -> now - t > TTL);
        PENDING.values().removeIf(p -> p.expires() < now);
        RATE.put(who, now);
        RouteInterlockingStore store = RouteInterlockingStore.get(player.getServer());
        if (action == Action.LIST) {
            PENDING.remove(who);
            return withCatalog("list", catalog(level, terminal, store));
        }
        Pending pending = PENDING.remove(who);
        if (now < readyAt || Create.RAILWAYS == null) return plain("not_ready");
        if (action == Action.RELEASE) {
            var active = store.get(proof);
            if (active == null || !active.dimension().equals(DispatcherRoutePlanner.dimension(level))) return plain("changed");
            for (var section : active.sections().entrySet()) {
                var blocked = DispatcherRoutePlanner.sectionBlocker(section.getKey(), section.getValue(), Set.of());
                if (blocked != null) return blocked(blocked);
            }
            // No switch or signal can change until the checks have all passed. The prior switch
            // modes become effective again, without changing their saved physical settings.
            store.remove(proof);
            journal(player, "− " + active.label());
            return withCatalog("released", catalog(level, terminal, store));
        }
        Query query = new Query(signal, side, station);
        if (action == Action.SET && (pending == null || !pending.session().equals(session) || !pending.token().equals(proof)
                || pending.level() != level || !pending.terminal().equals(terminal) || !pending.query().equals(query)))
            return plain("expired");
        if (store.all().size() >= RouteInterlockingStore.LIMIT) return plain("active_limit");
        if (signal == null || station == null) return plain("selection");
        Selected selected = select(level, query);
        if (selected == null) return plain("endpoints");
        if (!selected.sameGraph()) return blocked(new DispatcherRoutePlanner.Blocker("no_path", selected.source().pos(), ""));
        var found = DispatcherRoutePlanner.find(level, selected.source(), selected.station(), store.all());
        if (found.blocker() != null) return blocked(found.blocker());
        var plan = found.plan();
        if (action == Action.PREVIEW) {
            UUID token = UUID.randomUUID();
            PENDING.put(who, new Pending(session, token, terminal, level, query, plan, now + TTL));
            List<Note> notes = new ArrayList<>();
            plan.points().stream().limit(5).forEach(p -> notes.add(new Note("point", p.at(), shortTarget(p.target()))));
            plan.sections().entrySet().stream().limit(MAX_NOTES - notes.size()).forEach(s ->
                    notes.add(new Note("section", s.getValue(), s.getKey().toString().substring(0, 8))));
            return new Reply("preview", token, plan.distance(), plan.sections().size(), plan.points().size(),
                    List.of(), List.of(), List.of(), List.copyOf(notes), false);
        }
        if (!samePlan(pending.plan(), plan)) return plain("changed");
        Map<String, String> points = new LinkedHashMap<>();
        for (var point : plan.points()) points.put(point.junction(), point.target());
        String label = clip(selected.station().name, 72);
        store.add(new RouteInterlockingStore.Active(UUID.randomUUID(), DispatcherRoutePlanner.dimension(level),
                label, selected.source().pos(), points, plan.sections(), plan.edgeKeys()));
        journal(player, "+ " + label);
        return withCatalog("set", catalog(level, terminal, store));
    }

    private static boolean samePlan(DispatcherRoutePlanner.Plan a, DispatcherRoutePlanner.Plan b) {
        return a.path().equals(b.path()) && a.points().equals(b.points()) && a.sections().equals(b.sections())
                && Math.abs(a.distance() - b.distance()) < 1e-5;
    }

    private static Selected select(ServerLevel level, Query query) {
        DispatcherRoutePlanner.Source from = null;
        GlobalStation to = null;
        TrackGraph toGraph = null;
        for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values()) {
            if (from == null) {
                SignalBoundary signal = graph.getPoint(EdgePointType.SIGNAL, query.signal());
                if (signal != null && local(level, signal)) {
                    BlockPos pos = signalPos(level, signal, query.side());
                    if (pos != null) from = new DispatcherRoutePlanner.Source(graph, signal, query.side(), pos);
                }
            }
            if (to == null) {
                GlobalStation station = graph.getPoint(EdgePointType.STATION, query.station());
                if (station != null && local(level, station)) { to = station; toGraph = graph; }
            }
            if (from != null && to != null) return new Selected(from, to, from.graph() == toGraph);
        }
        return null;
    }

    private static Catalog catalog(ServerLevel level, BlockPos terminal, RouteInterlockingStore store) {
        Comparator<Choice> nearest = Comparator.comparingDouble((Choice c) -> c.pos().distSqr(terminal))
                .thenComparing(Choice::id).thenComparing(Choice::side);
        PriorityQueue<Choice> signals = new PriorityQueue<>(nearest.reversed());
        PriorityQueue<Choice> stations = new PriorityQueue<>(nearest.reversed());
        int signalCount = 0, stationCount = 0;
        if (Create.RAILWAYS != null) for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values()) {
            for (SignalBoundary signal : graph.getPoints(EdgePointType.SIGNAL)) if (local(level, signal)) {
                for (boolean side : new boolean[] {true, false}) {
                    BlockPos pos = signalPos(level, signal, side);
                    if (pos == null) continue;
                    keep(signals, new Choice(signal.getId(), side, pos, ""));
                    signalCount++;
                }
            }
            for (GlobalStation station : graph.getPoints(EdgePointType.STATION)) if (local(level, station)) {
                keep(stations, new Choice(station.getId(), false, station.getBlockEntityPos(), clip(station.name, 72)));
                stationCount++;
            }
        }
        List<Choice> active = new ArrayList<>();
        for (var route : store.all()) if (route.dimension().equals(DispatcherRoutePlanner.dimension(level))) {
            active.add(new Choice(route.id(), false, route.start(), route.label()));
        }
        return new Catalog(signals.stream().sorted(nearest).toList(), stations.stream().sorted(nearest).toList(),
                List.copyOf(active), signalCount > MAX_OPTIONS || stationCount > MAX_OPTIONS);
    }

    private static void keep(PriorityQueue<Choice> list, Choice choice) {
        list.add(choice);
        if (list.size() > MAX_OPTIONS) list.remove();
    }
    private static boolean local(ServerLevel level, SignalBoundary signal) {
        return signal.edgeLocation.getFirst().getDimension().equals(level.dimension())
                && signal.edgeLocation.getSecond().getDimension().equals(level.dimension());
    }
    private static boolean local(ServerLevel level, GlobalStation station) {
        return level.dimension().equals(station.getBlockEntityDimension()) && level.hasChunkAt(station.getBlockEntityPos());
    }
    private static BlockPos signalPos(ServerLevel level, SignalBoundary signal, boolean side) {
        return signal.blockEntities.get(side).keySet().stream().filter(level::hasChunkAt)
                .min(Comparator.comparingLong(BlockPos::asLong)).orElse(null);
    }
    private static Reply withCatalog(String status, Catalog c) {
        return new Reply(status, null, 0, 0, 0, c.signals(), c.stations(), c.active(), List.of(), c.limited());
    }
    private static Reply blocked(DispatcherRoutePlanner.Blocker blocker) {
        return new Reply(blocker.reason(), null, 0, 0, 0, List.of(), List.of(), List.of(),
                List.of(new Note("blocker", blocker.at(), blocker.detail())), false);
    }
    private static Reply plain(String status) {
        return new Reply(status, null, 0, 0, 0, List.of(), List.of(), List.of(), List.of(), false);
    }
    private static String shortTarget(String target) {
        int at = target.indexOf('@');
        return clip(at < 0 ? target : target.substring(at + 1), 72);
    }
    private static String clip(String name, int max) {
        if (name == null) return "";
        if (name.length() <= max) return name;
        int cut = max - 1;
        if (Character.isHighSurrogate(name.charAt(cut - 1))) cut--;
        return name.substring(0, cut) + "…";
    }
    private static void journal(ServerPlayer player, String subject) {
        DispatcherJournal.record(DispatcherJournal.ROUTE_CHANGED, subject,
                player.getServer().overworld().getGameTime());
    }
}
