package io.github.xalzeroph.livingvillages.logistics;

import io.github.xalzeroph.livingvillages.economy.Inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Dispatch to one recipient in increasing host-computed route cost. */
public final class MultiSourceSupply {
    public record Supplier(String id, Inventory stock, Map<String, Long> reserves,
                           TransportNetwork.Route route, long capacity) {
        public Supplier {
            Objects.requireNonNull(id);
            Objects.requireNonNull(stock);
            Objects.requireNonNull(route);
            reserves = Map.copyOf(reserves);
            if (capacity < 0) throw new IllegalArgumentException("Negative transport capacity");
        }
    }
    public record Dispatch(String supplierId, Shipment shipment, TransportNetwork.Route route) {}
    public record Result(List<Dispatch> dispatches, Map<String, Long> uncovered) {
        public Result {
            dispatches = List.copyOf(dispatches);
            uncovered = Map.copyOf(uncovered);
        }
    }
    private MultiSourceSupply() {}

    public static Result dispatch(Inventory recipient, Map<String, Long> targets,
            Iterable<Shipment> outstanding, List<Supplier> suppliers,
            Map<String, Long> unitCosts, List<String> resourcePriority) {
        var deficits = Replenishment.uncovered(recipient, targets, outstanding);
        var ordered = new ArrayList<>(suppliers);
        ordered.sort(Comparator.comparingLong((Supplier supplier) -> supplier.route().cost())
                .thenComparing(Supplier::id));
        var dispatches = new ArrayList<Dispatch>();
        for (var supplier : ordered) {
            if (deficits.isEmpty()) break;
            if (supplier.stock() == recipient || supplier.capacity() == 0) continue;
            var available = Replenishment.availableCargo(supplier.stock(), deficits, supplier.reserves());
            var cargo = CargoCapacity.pack(available, unitCosts, resourcePriority, supplier.capacity()).cargo();
            if (cargo.isEmpty()) continue;
            var shipment = Shipment.dispatch(supplier.stock(), recipient, cargo).orElseThrow();
            Replenishment.subtract(deficits, cargo);
            dispatches.add(new Dispatch(supplier.id(), shipment, supplier.route()));
        }
        return new Result(dispatches, deficits);
    }
}
