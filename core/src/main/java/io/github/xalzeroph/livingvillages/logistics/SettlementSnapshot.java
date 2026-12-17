package io.github.xalzeroph.livingvillages.logistics;

import io.github.xalzeroph.livingvillages.economy.Inventory;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Detached economy state. The host owns persistence and shipment routes. */
public record SettlementSnapshot(Map<String, Map<String, Long>> stocks,
                                 List<Transit> shipments) {
    public record Transit(String origin, String destination, Map<String, Long> cargo) {
        public Transit {
            Objects.requireNonNull(origin);
            Objects.requireNonNull(destination);
            cargo = Map.copyOf(cargo);
        }
    }

    public record Restored(Map<String, Inventory> inventories, List<Shipment> shipments) {}

    public SettlementSnapshot {
        var detached = new HashMap<String, Map<String, Long>>();
        stocks.forEach((id, stock) -> detached.put(id, Map.copyOf(stock)));
        stocks = Map.copyOf(detached);
        shipments = List.copyOf(shipments);
    }

    public static SettlementSnapshot capture(Map<String, Inventory> inventories,
                                             Iterable<Shipment> shipments) {
        var ids = new IdentityHashMap<Inventory, String>();
        var stocks = new HashMap<String, Map<String, Long>>();
        inventories.forEach((id, inventory) -> {
            Objects.requireNonNull(id);
            if (ids.put(inventory, id) != null) {
                throw new IllegalArgumentException("Inventory has multiple identities");
            }
            stocks.put(id, inventory.snapshot());
        });
        var transit = new ArrayList<Transit>();
        var seen = new IdentityHashMap<Shipment, Boolean>();
        for (var shipment : shipments) {
            if (shipment.state() == Shipment.State.IN_TRANSIT && seen.put(shipment, true) == null) {
                transit.add(new Transit(Objects.requireNonNull(ids.get(shipment.origin())),
                        Objects.requireNonNull(ids.get(shipment.destination())), shipment.cargo()));
            }
        }
        return new SettlementSnapshot(stocks, transit);
    }

    /** Rebuild already-debited stock without dispatching the cargo a second time. */
    public Restored restore() {
        var inventories = new HashMap<String, Inventory>();
        stocks.forEach((id, stock) -> {
            var inventory = new Inventory();
            inventory.receiveAll(stock);
            inventories.put(id, inventory);
        });
        var transit = new ArrayList<Shipment>(shipments.size());
        for (var saved : shipments) {
            transit.add(Shipment.restoreInTransit(
                    Objects.requireNonNull(inventories.get(saved.origin())),
                    Objects.requireNonNull(inventories.get(saved.destination())),
                    saved.cargo()));
        }
        return new Restored(Map.copyOf(inventories), List.copyOf(transit));
    }
}
