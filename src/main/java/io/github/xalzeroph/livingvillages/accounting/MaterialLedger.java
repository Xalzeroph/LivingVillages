package io.github.xalzeroph.livingvillages.accounting;

import io.github.xalzeroph.livingvillages.economy.Inventory;
import io.github.xalzeroph.livingvillages.logistics.SettlementSnapshot;
import io.github.xalzeroph.livingvillages.logistics.Shipment;

import java.math.BigInteger;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/** Exact material totals across locations and unsettled shipments. */
public final class MaterialLedger {
    private MaterialLedger() {}

    public static Map<String, BigInteger> totals(
            Iterable<Inventory> inventories, Iterable<Shipment> shipments) {
        var total = new HashMap<String, BigInteger>();
        var locations = Collections.newSetFromMap(new IdentityHashMap<Inventory, Boolean>());
        var cargo = Collections.newSetFromMap(new IdentityHashMap<Shipment, Boolean>());
        for (var inventory : inventories) {
            if (locations.add(inventory)) {
                inventory.forEachMaterial((resource, amount) -> accumulate(total, resource, amount));
            }
        }
        for (var shipment : shipments) {
            if (cargo.add(shipment)) {
                add(total, shipment.cargoInTransit());
            }
        }
        return Map.copyOf(total);
    }

    /** Exact totals directly from detached state, without reconstructing inventories. */
    public static Map<String, BigInteger> totals(SettlementSnapshot snapshot) {
        var total = new HashMap<String, BigInteger>();
        accumulateSnapshot(total, snapshot, 1);
        return Map.copyOf(total);
    }

    /** Material changes between two complete snapshots; zero changes are omitted. */
    public static Map<String, BigInteger> delta(SettlementSnapshot before, SettlementSnapshot after) {
        var result = new HashMap<String, BigInteger>();
        accumulateSnapshot(result, after, 1);
        accumulateSnapshot(result, before, -1);
        result.values().removeIf(amount -> amount.signum() == 0);
        return Map.copyOf(result);
    }

    private static void accumulateSnapshot(Map<String, BigInteger> total,
            SettlementSnapshot snapshot, long sign) {
        snapshot.stocks().values().forEach(amounts -> add(total, amounts, sign));
        snapshot.shipments().forEach(shipment -> add(total, shipment.cargo(), sign));
    }

    private static void add(Map<String, BigInteger> total, Map<String, Long> amounts) {
        add(total, amounts, 1);
    }

    private static void add(Map<String, BigInteger> total, Map<String, Long> amounts, long sign) {
        amounts.forEach((resource, amount) -> accumulate(total, resource, sign * amount));
    }

    private static void accumulate(Map<String, BigInteger> total, String resource, long amount) {
        total.merge(resource, BigInteger.valueOf(amount), BigInteger::add);
    }
}
