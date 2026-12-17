package io.github.xalzeroph.livingvillages.logistics;

import io.github.xalzeroph.livingvillages.economy.Inventory;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/** Match uncovered recipient deficits to stock available above supplier reserves. */
public final class Replenishment {
    private Replenishment() {}

    static Map<String, Long> uncovered(Inventory recipient, Map<String, Long> targets,
                                       Iterable<Shipment> outstanding) {
        var deficits = new HashMap<String, Long>();
        targets.forEach((resource, target) -> {
            if (target < 0) throw new IllegalArgumentException("Negative stock target");
            long deficit = target - recipient.quantity(resource);
            if (deficit > 0) deficits.put(resource, deficit);
        });
        var seen = Collections.newSetFromMap(new IdentityHashMap<Shipment, Boolean>());
        for (var shipment : outstanding) {
            if (deficits.isEmpty()) break;
            if (shipment.destination() == recipient
                    && shipment.state() == Shipment.State.IN_TRANSIT && seen.add(shipment)) {
                subtract(deficits, shipment.cargo());
            }
        }
        return deficits;
    }

    static void subtract(Map<String, Long> deficits, Map<String, Long> cargo) {
        cargo.forEach((resource, amount) -> deficits.computeIfPresent(resource,
                (key, deficit) -> amount >= deficit ? null : deficit - amount));
    }

    static Map<String, Long> availableCargo(Inventory supplier, Map<String, Long> deficits,
                                            Map<String, Long> reserves) {
        var cargo = new HashMap<String, Long>();
        deficits.forEach((resource, deficit) -> {
            long reserve = reserves.getOrDefault(resource, 0L);
            if (reserve < 0) throw new IllegalArgumentException("Negative reserve");
            long amount = Math.min(deficit, supplier.quantity(resource) - reserve);
            if (amount > 0) cargo.put(resource, amount);
        });
        return cargo;
    }

    public static Map<String, Long> plan(Inventory supplier, Inventory recipient,
            Map<String, Long> targets, Map<String, Long> reserves,
            Iterable<Shipment> outstanding) {
        if (supplier == recipient) return Map.of();
        return Map.copyOf(availableCargo(supplier, uncovered(recipient, targets, outstanding), reserves));
    }

    public static Optional<Shipment> dispatch(Inventory supplier, Inventory recipient,
            Map<String, Long> targets, Map<String, Long> reserves,
            Iterable<Shipment> outstanding) {
        var cargo = plan(supplier, recipient, targets, reserves, outstanding);
        return cargo.isEmpty() ? Optional.empty() : Shipment.dispatch(supplier, recipient, cargo);
    }
}
