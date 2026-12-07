package com.lycoris.loconautics.content.railsignal;

import com.lycoris.loconautics.common.railway.PointOverrides;
import com.lycoris.loconautics.trainphysics.rail.RailSeams;
import com.lycoris.loconautics.trainphysics.signal.TrainSignals;
import com.simibubi.create.Create;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.signal.SignalBlock.SignalType;
import com.simibubi.create.content.trains.signal.SignalBlockEntity.SignalState;
import com.simibubi.create.content.trains.signal.SignalBoundary;
import net.createmod.catnip.data.Couple;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Evaluates a cross signal against the selected path, not every exit of its signal block. */
final class SwitchSignalRoute {
    private static final double EPS = 1e-5;
    private static final int MAX_EDGES = 128;
    private static final int MAX_GROUPS = 256;

    private SwitchSignalRoute() {}

    /** Returns null to keep Create's behavior when there is no controlled facing junction. */
    @Nullable
    static SignalState evaluate(ServerLevel level, TrackGraph graph, SignalBoundary entry, boolean side) {
        if (Create.RAILWAYS == null || entry.types.get(side) != SignalType.CROSS_SIGNAL) return null;
        var location = entry.edgeLocation;
        if (location == null) return null;
        TrackNode a = graph.locateNode(location.getFirst()), b = graph.locateNode(location.getSecond());
        if (a == null || b == null) return null;
        TrackNode to = entry.isPrimary(b) == side ? b : a;
        TrackEdge edge = graph.getConnection(Couple.create(to == b ? a : b, to));
        if (edge == null) return null;
        var visited = new HashSet<TrackEdge>();
        var checked = new HashSet<Section>();
        var boundary = entry;
        boolean selected = false;
        boolean clear = !entry.isForcedRed(side) && sectionClear(entry.groups.get(side), entry, checked);
        double from = entry.getLocationOn(edge);
        double distance = 0;
        for (int i = 0; i < MAX_EDGES; i++) {
            double length = edge.getLength();
            if (!visited.add(edge) || !usable(level, edge) || !Double.isFinite(from)
                    || from < -EPS || from > length + EPS)
                return selected ? SignalState.RED : null;
            from = Math.clamp(from, 0, length);
            var signals = new ArrayList<SignalBoundary>();
            for (var point : edge.getEdgeData().getPoints()) {
                if (point instanceof SignalBoundary signal && signal != entry) signals.add(signal);
                if (signals.size() > MAX_GROUPS) return selected ? SignalState.RED : null;
            }
            TrackEdge segment = edge;
            signals.sort(Comparator.comparingDouble(signal -> signal.getLocationOn(segment)));
            for (SignalBoundary signal : signals) {
                double split = signal.getLocationOn(edge);
                if (!Double.isFinite(split)) return selected ? SignalState.RED : null;
                if (split < from - EPS || split > length + EPS) continue;
                split = Math.clamp(split, from, length);
                if (distance + split - from > SignalAspects.LOOKAHEAD) return selected ? SignalState.RED : null;
                if (clear && split > from + EPS)
                    clear = sectionClear(edge.getEdgeData().getGroupAtPosition(graph, (from + split) * .5), boundary, checked);
                distance += split - from;
                from = split;
                boolean facing = signal.isPrimary(edge.node2);
                if (!SignalAspects.hasHead(signal, facing)) continue;
                if (signal.types.get(facing) != SignalType.CROSS_SIGNAL && !selected) return null;
                clear = clear && !signal.isForcedRed(facing) && sectionClear(signal.groups.get(facing), signal, checked);
                if (signal.types.get(facing) != SignalType.CROSS_SIGNAL)
                    return clear ? SignalState.GREEN : SignalState.RED;
                boundary = signal;
                if (selected && !clear) return SignalState.RED;
            }
            distance += length - from;
            if (distance > SignalAspects.LOOKAHEAD) return selected ? SignalState.RED : null;
            if (clear && length > from + EPS)
                clear = sectionClear(edge.getEdgeData().getGroupAtPosition(graph, (from + length) * .5), boundary, checked);
            if (selected && !clear) return SignalState.RED;
            var connections = graph.getConnectionsFrom(edge.node2);
            if (connections == null || connections.size() > 64) return selected ? SignalState.RED : null;
            var options = new ArrayList<Map.Entry<TrackNode, TrackEdge>>();
            for (var option : connections.entrySet()) {
                if (option.getKey() != edge.node1 && edge.canTravelTo(option.getValue())) options.add(option);
            }
            if (options.isEmpty()) return selected ? SignalState.RED : null;
            if (options.size() > 1) {
                var locked = PointOverrides.locked(options);
                String junction = PointOverrides.nodeId(edge.node2.getLocation());
                boolean controlled = locked != null || PointOverrides.isAuto(junction)
                        || PointOverrides.manualLock(junction) != null || PointOverrides.isHeldByTrain(junction);
                if (!controlled) return selected ? SignalState.RED : null;
                if (locked == null || !clear) return SignalState.RED;
                selected = true;
                edge = locked.getValue();
            } else {
                edge = options.getFirst().getValue();
            }
            from = 0;
        }
        return selected ? SignalState.RED : null;
    }

    private static boolean usable(ServerLevel level, TrackEdge edge) {
        return !edge.isInterDimensional() && Double.isFinite(edge.getLength()) && edge.getLength() > EPS
                && edge.node1.getLocation().getDimension().equals(level.dimension())
                && edge.node2.getLocation().getDimension().equals(level.dimension())
                && !RailSeams.inPlotGrid(edge.node1.getLocation()) && !RailSeams.inPlotGrid(edge.node2.getLocation());
    }

    private record Section(UUID group, UUID boundary) {}

    private static boolean sectionClear(UUID groupId, SignalBoundary boundary, Set<Section> checked) {
        if (groupId == null) return false;
        var key = new Section(groupId, boundary.getId());
        if (checked.contains(key)) return true;
        var visited = new HashSet<UUID>();
        var pending = new ArrayDeque<UUID>();
        pending.add(groupId);
        while (!pending.isEmpty()) {
            UUID id = pending.removeFirst();
            if (!visited.add(id)) continue;
            if (visited.size() > MAX_GROUPS) return false;
            var group = Create.RAILWAYS.signalEdgeGroups.get(id);
            if (group == null || !group.trains.isEmpty() || group.reserved != null
                    || TrainSignals.occupied(id) || TrainSignals.reservedOtherThan(id, boundary.getId())) return false;
            if (group.intersecting.size() > MAX_GROUPS) return false;
            for (UUID other : group.intersecting.values()) {
                if (!visited.contains(other)) pending.add(other);
            }
        }
        checked.add(key);
        return true;
    }
}
