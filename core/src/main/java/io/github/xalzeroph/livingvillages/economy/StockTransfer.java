package io.github.xalzeroph.livingvillages.economy;

import java.util.Map;

/** Immediate transfer between co-located inventories on the simulation thread. */
public final class StockTransfer {
    private StockTransfer() {}

    public static boolean execute(Inventory origin, Inventory destination, Map<String, Long> cargo) {
        if (origin == destination) return false;
        var manifest = Map.copyOf(cargo);
        if (manifest.isEmpty()) return false;
        for (var entry : manifest.entrySet()) {
            long amount = entry.getValue();
            if (amount <= 0) throw new IllegalArgumentException("Cargo must be positive");
            if (origin.quantity(entry.getKey()) < amount
                    || Long.MAX_VALUE - destination.quantity(entry.getKey()) < amount) return false;
        }
        origin.withdrawAll(manifest);
        destination.receiveAll(manifest);
        return true;
    }
}
