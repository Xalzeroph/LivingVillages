package io.github.xalzeroph.livingvillages.persistence;

import io.github.xalzeroph.livingvillages.economy.Inventory;
import io.github.xalzeroph.livingvillages.logistics.ArrivalQueue;
import io.github.xalzeroph.livingvillages.logistics.SettlementSnapshot;
import io.github.xalzeroph.livingvillages.logistics.Shipment;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Detached simulation checkpoint preserving in-transit identity and pending arrivals. */
public record ScheduledCheckpoint(long tick, SettlementSnapshot economy, List<Pending> arrivals) {
    public record Pending(int shipmentIndex, long dueTick) {}
    public record Restored(long tick, Map<String, Inventory> inventories,
                           List<Shipment> shipments, ArrivalQueue queue) {}

    public ScheduledCheckpoint {
        arrivals = List.copyOf(arrivals);
    }

    public static ScheduledCheckpoint capture(long tick, Map<String, Inventory> inventories,
            Iterable<Shipment> shipments, ArrivalQueue queue) {
        var active = new ArrayList<Shipment>();
        var indices = new IdentityHashMap<Shipment, Integer>();
        for (var shipment : shipments) {
            if (shipment.state() == Shipment.State.IN_TRANSIT && !indices.containsKey(shipment)) {
                indices.put(shipment, active.size());
                active.add(shipment);
            }
        }
        var pending = new ArrayList<Pending>();
        for (var event : queue.snapshot()) {
            if (event.shipment().state() != Shipment.State.IN_TRANSIT) continue;
            var index = indices.get(event.shipment());
            if (index == null) throw new IllegalArgumentException("Pending shipment omitted from checkpoint");
            pending.add(new Pending(index, event.dueTick()));
        }
        return new ScheduledCheckpoint(tick, SettlementSnapshot.capture(inventories, active), pending);
    }

    public Restored restore() {
        var restored = economy.restore();
        var queue = new ArrivalQueue();
        for (var pending : arrivals) {
            if (!queue.schedule(restored.shipments().get(pending.shipmentIndex()), pending.dueTick())) {
                throw new IllegalArgumentException("Duplicate scheduled shipment");
            }
        }
        return new Restored(tick, restored.inventories(), restored.shipments(), queue);
    }
}
