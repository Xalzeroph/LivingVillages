package io.github.xalzeroph.livingvillages.production;

import io.github.xalzeroph.livingvillages.economy.Inventory;
import io.github.xalzeroph.livingvillages.economy.Recipe;

import java.util.Map;

/** Demand-driven production of a recipe's net outputs toward local stock targets. */
public final class ProductionDemand {
    private ProductionDemand() {}

    /**
     * Compute the simultaneous batches needed to satisfy every requested net
     * output target, before accounting for material availability or labor limits.
     */
    public static long requestedBatches(Inventory inventory, Recipe recipe,
                                        Map<String, Long> targets) {
        long batches = 0;
        for (var material : recipe.materials()) {
            if (material.net() <= 0) {
                continue;
            }
            long target = targets.getOrDefault(material.resource(), 0L);
            long deficit = target - inventory.quantity(material.resource());
            if (target < 0) {
                throw new IllegalArgumentException("Stock targets must be nonnegative");
            }
            if (deficit > 0) {
                long net = material.net();
                long needed = 1 + (deficit - 1) / net;
                batches = Math.max(batches, needed);
            }
        }
        return batches;
    }

    /**
     * Produce only against unmet demand, respecting host-provided work capacity
     * and inventory feasibility. Return the number of batches executed.
     */
    public static long produce(Inventory inventory, Recipe recipe,
                               Map<String, Long> targets, long availableWork) {
        return produce(inventory, recipe, targets, availableWork, Map.of());
    }

    public static long produce(Inventory inventory, Recipe recipe,
                               Map<String, Long> targets, long availableWork,
                               Map<String, Long> reserves) {
        if (availableWork < 0) {
            throw new IllegalArgumentException("Available work must be nonnegative");
        }
        long requested = Math.min(availableWork, requestedBatches(inventory, recipe, targets));
        return requested == 0 ? 0 : inventory.produceUpTo(recipe, requested, reserves);
    }
}
