package com.lycoris.loconautics.content.dispatcher;

import com.lycoris.loconautics.common.railway.PointOverrides;
import com.lycoris.loconautics.common.railway.SignalOverrides;
import com.lycoris.loconautics.content.trackswitch.TrackSwitchBlockEntity;
import com.lycoris.loconautics.trainphysics.signal.TrainSignals;
import com.simibubi.create.Create;
import com.simibubi.create.content.trains.graph.*;
import com.simibubi.create.content.trains.signal.*;
import com.simibubi.create.content.trains.station.GlobalStation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.*;

/** Search a directed static Create graph, without loading chunks or changing the world. */
final class DispatcherRoutePlanner {
    static final int MAX_STATES = 4096;
    private static final int MAX_HOPS = 192;
    private static final double EPS = 1e-5;

    record Source(TrackGraph graph, SignalBoundary signal, boolean side, BlockPos pos) {}
    record Blocker(String reason, BlockPos at, String detail) {}
    record Point(String junction, String target, TrackSwitchBlockEntity stand, BlockPos at) {}
    record Plan(List<String> path, List<Point> points, Map<UUID, BlockPos> sections, double distance) {
        Set<String> edgeKeys() { return new HashSet<>(path); }
    }
    record Result(Plan plan, Blocker blocker) {}
    private record Span(Map<UUID, BlockPos> sections, Blocker blocker) {}
    private record Step(TrackEdge edge, Step previous, Point point, Span span,
                        Blocker blocker, int hops, double cost, long order) {}
    private record State(TrackEdge edge, boolean blocked) {}
    private record Crossing(UUID id, BlockPos at) {}

    private final ServerLevel level;
    private final TrackGraph graph;
    private final GlobalStation station;
    private final Set<String> lockedEdges = new HashSet<>();
    private final Set<UUID> lockedSections = new HashSet<>();
    private final Map<String, TrackSwitchBlockEntity> stands = new HashMap<>();
    private final Map<UUID, Optional<Blocker>> sectionCache = new HashMap<>();

    private DispatcherRoutePlanner(ServerLevel level, TrackGraph graph, GlobalStation station,
                                   Collection<RouteInterlockingStore.Active> active) {
        this.level = level;
        this.graph = graph;
        this.station = station;
        for (var route : active) {
            lockedEdges.addAll(route.edges());
            lockedSections.addAll(route.sections().keySet());
        }
        for (var stand : TrackSwitchBlockEntity.loadedStands()) {
            if (stand.getLevel() == level && !stand.isRemoved() && stand.isBound()) stands.put(stand.junctionId(), stand);
        }
    }

    static String dimension(ServerLevel level) { return level.dimension().location().toString(); }

    static Result find(ServerLevel level, Source source, GlobalStation station,
                       Collection<RouteInterlockingStore.Active> active) {
        var search = new DispatcherRoutePlanner(level, source.graph(), station, active);
        return search.run(source);
    }

    private Result run(Source source) {
        var location = source.signal().edgeLocation;
        TrackNode a = graph.locateNode(location.getFirst()), b = graph.locateNode(location.getSecond());
        if (a == null || b == null) return failure("changed", source.pos());
        TrackNode to = source.signal().isPrimary(b) == source.side() ? b : a;
        TrackEdge first = graph.getConnection(net.createmod.catnip.data.Couple.create(to == b ? a : b, to));
        if (first == null || !staticEdge(first)) return failure("unsupported", source.pos());
        double start = source.signal().getLocationOn(first);
        if (!Double.isFinite(start) || start < -EPS || start > first.getLength() + EPS)
            return failure("changed", source.pos());
        start = Math.max(0, Math.min(start, first.getLength()));
        double stop = stopOn(first, start);
        Span initial = inspect(first, start, stop, source.signal(), source.side(), source.pos());
        PriorityQueue<Step> queue = new PriorityQueue<>(Comparator.comparing((Step s) -> s.blocker() != null)
                .thenComparingDouble(Step::cost).thenComparingLong(Step::order));
        Map<State, Double> best = new HashMap<>();
        Step beginning = new Step(first, null, null, initial, initial.blocker(), 1, stop - start, 0);
        queue.add(beginning);
        best.put(new State(first, initial.blocker() != null), beginning.cost());
        long order = 0;
        boolean bounded = false;
        int visited = 0;
        int examined = 0;
        while (!queue.isEmpty()) {
            if (++visited > MAX_STATES || best.size() > MAX_STATES * 2) return failure("limit", source.pos());
            Step step = queue.remove();
            TrackEdge edge = step.edge();
            if (step.cost() > best.getOrDefault(new State(edge, step.blocker() != null), Double.MAX_VALUE)) continue;
            if (lands(edge, step.previous() == null ? start : 0)) {
                if (step.blocker() != null) return new Result(null, step.blocker());
                return assemble(step);
            }
            if (step.hops() >= MAX_HOPS) { bounded = true; continue; }
            var connections = graph.getConnectionsFrom(edge.node2);
            if (connections == null || connections.isEmpty()) continue;
            if (connections.size() > 64) { bounded = true; continue; }
            List<TrackEdge> nextEdges = new ArrayList<>(connections.values());
            nextEdges.sort(Comparator.comparing(e -> node(e.node2)));
            for (TrackEdge next : nextEdges) {
                if (++examined > MAX_STATES * 4) return failure("limit", source.pos());
                if (next.node2 == edge.node1 || !staticEdge(next) || !edge.canTravelTo(next)) continue;
                var point = connections.size() < 3 ? null : point(edge.node2, next.node2);
                Blocker blocker = step.blocker();
                if (blocker == null && point != null) blocker = pointBlocker(point);
                double end = stopOn(next, 0);
                double cost = step.cost() + end;
                if (cost > 16384) { bounded = true; continue; }
                Span span = blocker == null ? inspect(next, 0, end, null, false, null) : new Span(Map.of(), null);
                if (blocker == null) blocker = span.blocker();
                State state = new State(next, blocker != null);
                if (cost >= best.getOrDefault(state, Double.MAX_VALUE)) continue;
                best.put(state, cost);
                queue.add(new Step(next, step, point, span, blocker, step.hops() + 1, cost, ++order));
            }
        }
        return failure(bounded ? "limit" : "no_path", source.pos());
    }

    private boolean staticEdge(TrackEdge edge) {
        return !edge.isInterDimensional() && edge.node1.getLocation().getDimension().equals(level.dimension())
                && edge.node2.getLocation().getDimension().equals(level.dimension())
                && !com.lycoris.loconautics.trainphysics.rail.RailSeams.inPlotGrid(edge.node1.getLocation())
                && !com.lycoris.loconautics.trainphysics.rail.RailSeams.inPlotGrid(edge.node2.getLocation())
                && Double.isFinite(edge.getLength()) && edge.getLength() > EPS;
    }

    private boolean lands(TrackEdge edge, double from) {
        if (!edge.getEdgeData().getPoints().contains(station) || !station.canApproachFrom(edge.node2)) return false;
        double at = station.getLocationOn(edge);
        return Double.isFinite(at) && at > from + EPS && at <= edge.getLength() + EPS;
    }

    private double stopOn(TrackEdge edge, double from) {
        return lands(edge, from) ? Math.min(edge.getLength(), station.getLocationOn(edge)) : edge.getLength();
    }

    private Point point(TrackNode junction, TrackNode target) {
        String id = node(junction);
        var stand = stands.get(id);
        var loc = junction.getLocation().getLocation();
        return new Point(id, node(target), stand, stand != null ? stand.getBlockPos() : BlockPos.containing(loc));
    }

    private Blocker pointBlocker(Point point) {
        if (PointOverrides.dispatcherLocked(point.junction())) return new Blocker("route_conflict", point.at(), "");
        if (point.stand() == null || !level.hasChunkAt(point.at())) return new Blocker("missing_switch", point.at(), "");
        if (point.stand().isHeldByTrain()) return new Blocker("train_switch", point.at(), "");
        String held = PointOverrides.manualLock(point.junction());
        if (held != null && !held.equals(point.target())) return new Blocker("manual_switch", point.at(), "");
        return null;
    }

    private Span inspect(TrackEdge edge, double from, double end,
                         SignalBoundary entry, boolean side, BlockPos entryPos) {
        Map<UUID, BlockPos> sections = new LinkedHashMap<>();
        if (lockedEdges.contains(edgeKey(edge))) return blocked(sections, "route_conflict", at(edge, from));
        if (entry != null) {
            if (entry.isForcedRed(side) || SignalOverrides.held(entry.getId(), side))
                return blocked(sections, "red", entryPos);
            UUID entering = entry.groups.get(side);
            if (entering == null || !Create.RAILWAYS.signalEdgeGroups.containsKey(entering))
                return blocked(sections, "no_section", entryPos);
            sections.put(entering, entryPos);
            var issue = sectionCache.computeIfAbsent(entering,
                    ignored -> Optional.ofNullable(sectionBlocker(entering, entryPos, lockedSections))).orElse(null);
            if (issue != null) return new Span(sections, issue);
        }
        List<SignalBoundary> signals = new ArrayList<>();
        for (TrackEdgePoint p : edge.getEdgeData().getPoints()) {
            if (p instanceof SignalBoundary signal && signal != entry) signals.add(signal);
        }
        if (signals.size() > 256) return blocked(sections, "limit", at(edge, from));
        signals.sort(Comparator.comparingDouble(s -> s.getLocationOn(edge)));
        double cursor = from;
        for (SignalBoundary signal : signals) {
            double split = signal.getLocationOn(edge);
            if (split < from - EPS || split > end + EPS) continue;
            if (split > cursor + EPS) {
                Blocker issue = interval(edge, cursor, split, sections);
                if (issue != null) return new Span(sections, issue);
            }
            boolean primary = signal.isPrimary(edge.node2);
            if (!signal.blockEntities.get(primary).isEmpty()
                    && (signal.isForcedRed(primary) || SignalOverrides.held(signal.getId(), primary)))
                return blocked(sections, "red", signal.blockEntities.get(primary).keySet().stream()
                        .min(Comparator.comparingLong(BlockPos::asLong)).orElse(at(edge, split)));
            cursor = Math.max(cursor, split);
        }
        if (end > cursor + EPS) {
            Blocker issue = interval(edge, cursor, end, sections);
            if (issue != null) return new Span(sections, issue);
        }
        return new Span(sections, null);
    }

    private Blocker interval(TrackEdge edge, double from, double end, Map<UUID, BlockPos> sections) {
        double mid = (from + end) * 0.5;
        BlockPos location = at(edge, mid);
        UUID id = edge.getEdgeData().getGroupAtPosition(graph, mid);
        if (id == null || !Create.RAILWAYS.signalEdgeGroups.containsKey(id)) return new Blocker("no_section", location, "");
        sections.putIfAbsent(id, location);
        return sectionCache.computeIfAbsent(id, ignored -> Optional.ofNullable(sectionBlocker(id, location, lockedSections)))
                .orElse(null);
    }

    static Blocker sectionBlocker(UUID id, BlockPos location, Set<UUID> locked) {
        Set<UUID> visited = new HashSet<>();
        ArrayDeque<Crossing> queue = new ArrayDeque<>();
        queue.add(new Crossing(id, location));
        while (!queue.isEmpty()) {
            Crossing crossing = queue.removeFirst();
            UUID candidate = crossing.id();
            if (!visited.add(candidate)) continue;
            if (visited.size() > 256 || queue.size() > 1024) return new Blocker("limit", location, "");
            var group = Create.RAILWAYS.signalEdgeGroups.get(candidate);
            String detail = candidate.toString().substring(0, 8);
            if (locked.contains(candidate)) return new Blocker("route_conflict", location, detail);
            if (TrainSignals.occupied(candidate) || (group != null && !group.trains.isEmpty()))
                return new Blocker(candidate.equals(id) ? "occupied" : "crossing", location, detail);
            if (TrainSignals.reserved(candidate) || (group != null && group.reserved != null))
                return new Blocker(candidate.equals(id) ? "reserved" : "crossing_reserved", location, detail);
            if (group != null) {
                if (group.intersecting.size() > 256) return new Blocker("limit", location, "");
                group.intersecting.values().stream().distinct().sorted().forEach(other -> queue.add(new Crossing(other, location)));
            }
        }
        return null;
    }

    private Result assemble(Step finish) {
        List<Step> ordered = new ArrayList<>();
        for (Step step = finish; step != null; step = step.previous()) ordered.add(step);
        Collections.reverse(ordered);
        List<String> path = new ArrayList<>();
        Map<String, Point> points = new LinkedHashMap<>();
        Map<UUID, BlockPos> sections = new LinkedHashMap<>();
        for (Step step : ordered) {
            path.add(edgeKey(step.edge()));
            step.span().sections().forEach(sections::putIfAbsent);
            if (step.point() != null) {
                Point old = points.putIfAbsent(step.point().junction(), step.point());
                if (old != null && !old.target().equals(step.point().target()))
                    return failure("loop", step.point().at());
            }
        }
        if (sections.isEmpty()) return failure("no_section", station.getBlockEntityPos());
        return new Result(new Plan(List.copyOf(path), List.copyOf(points.values()),
                Collections.unmodifiableMap(sections), finish.cost()), null);
    }

    private BlockPos at(TrackEdge edge, double distance) {
        return BlockPos.containing(edge.getPosition(graph, Math.max(0, Math.min(1, distance / edge.getLength()))));
    }
    private static String node(TrackNode node) { return PointOverrides.nodeId(node.getLocation()); }
    private static String edgeKey(TrackEdge edge) {
        String a = node(edge.node1), b = node(edge.node2);
        return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
    }
    private static Result failure(String reason, BlockPos pos) { return new Result(null, new Blocker(reason, pos, "")); }
    private static Span blocked(Map<UUID, BlockPos> sections, String reason, BlockPos pos) {
        return new Span(sections, new Blocker(reason, pos, ""));
    }
}
