package io.github.xalzeroph.livingvillages.population;

import io.github.xalzeroph.livingvillages.economy.Inventory;
import io.github.xalzeroph.livingvillages.economy.StockAllocation;

import java.util.HashMap;
import java.util.Map;

/** Allocate each available material fairly and debit the shared stock once. */
public final class PopulationRationing {
    private PopulationRationing() {}

    public static Map<String, Map<String, Long>> distribute(
            Inventory inventory, Map<String, Map<String, Long>> demands) {
        var byResource = new HashMap<String, Map<String, Long>>();
        demands.forEach((resident, requested) -> requested.forEach((resource, amount) -> {
            if (amount < 0) throw new IllegalArgumentException("Negative demand");
            if (amount > 0) byResource.computeIfAbsent(resource, ignored -> new HashMap<>())
                    .put(resident, amount);
        }));
        var allocated = new HashMap<String, Map<String, Long>>();
        var consumed = new HashMap<String, Long>();
        byResource.forEach((resource, requested) -> {
            var distribution = StockAllocation.fair(inventory.quantity(resource), requested);
            long total = 0;
            for (var entry : distribution.entrySet()) {
                allocated.computeIfAbsent(entry.getKey(), ignored -> new HashMap<>())
                        .put(resource, entry.getValue());
                total += entry.getValue();
            }
            if (total > 0) consumed.put(resource, total);
        });
        if (!inventory.withdrawAll(consumed)) throw new IllegalStateException("Stock changed during allocation");
        allocated.replaceAll((resident, amounts) -> Map.copyOf(amounts));
        return Map.copyOf(allocated);
    }
}
