package io.github.xalzeroph.livingvillages.logistics;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.OptionalLong;
import java.util.TreeMap;

/** Simulation-thread queue of arrival events, ordered by host-provided ticks. */
public final class ArrivalQueue {
    public enum Outcome { DELIVERED, BLOCKED, ALREADY_SETTLED }
    public record Result(Shipment shipment, long dueTick, Outcome outcome) {}
    public record Scheduled(Shipment shipment, long dueTick) {}

    private final TreeMap<Long, LinkedHashSet<Shipment>> pending = new TreeMap<>();
    private final IdentityHashMap<Shipment, Long> scheduled = new IdentityHashMap<>();

    public boolean schedule(Shipment shipment, long dueTick) {
        if (shipment.state() != Shipment.State.IN_TRANSIT || scheduled.containsKey(shipment)) {
            return false;
        }
        pending.computeIfAbsent(dueTick, ignored -> new LinkedHashSet<>()).add(shipment);
        scheduled.put(shipment, dueTick);
        return true;
    }

    /** Remove a pending arrival without settling its cargo. */
    public boolean cancel(Shipment shipment) {
        var tick = scheduled.remove(shipment);
        if (tick == null) {
            return false;
        }
        var group = pending.get(tick);
        group.remove(shipment);
        if (group.isEmpty()) {
            pending.remove(tick);
        }
        return true;
    }

    /** Change a pending arrival time while preserving order within each tick. */
    public boolean reschedule(Shipment shipment, long dueTick) {
        var old = scheduled.get(shipment);
        if (old == null || shipment.state() != Shipment.State.IN_TRANSIT) {
            return false;
        }
        if (old == dueTick) {
            return true;
        }
        cancel(shipment);
        return schedule(shipment, dueTick);
    }

    public OptionalLong nextDueTick() {
        return pending.isEmpty() ? OptionalLong.empty() : OptionalLong.of(pending.firstKey());
    }

    /** Ordered pending arrivals, suitable for host checkpoint capture. */
    public List<Scheduled> snapshot() {
        var result = new ArrayList<Scheduled>(scheduled.size());
        pending.forEach((tick, group) -> group.forEach(shipment ->
                result.add(new Scheduled(shipment, tick))));
        return List.copyOf(result);
    }

    /** Blocked arrivals are returned to the host for explicit rescheduling. */
    public List<Result> deliverDue(long tick) {
        var results = new ArrayList<Result>();
        while (!pending.isEmpty() && pending.firstKey() <= tick) {
            var group = pending.pollFirstEntry();
            for (var shipment : group.getValue()) {
                scheduled.remove(shipment);
                Outcome outcome = shipment.state() != Shipment.State.IN_TRANSIT
                        ? Outcome.ALREADY_SETTLED
                        : shipment.deliver() ? Outcome.DELIVERED : Outcome.BLOCKED;
                results.add(new Result(shipment, group.getKey(), outcome));
            }
        }
        return List.copyOf(results);
    }
}
