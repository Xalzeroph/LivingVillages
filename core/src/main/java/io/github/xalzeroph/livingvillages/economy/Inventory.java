package io.github.xalzeroph.livingvillages.economy;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Material quantities at one location in a settlement.
 *
 * <p>Owned by the simulation thread. Resource identifiers come from the host
 * registry; the ledger does not prescribe a list of resources.
 */
public final class Inventory {
    private final Map<String, Long> quantities = new HashMap<>();

    public long quantity(String resource) {
        return quantities.getOrDefault(Objects.requireNonNull(resource), 0L);
    }

    public Map<String, Long> snapshot() {
        return Map.copyOf(quantities);
    }

    /**
     * Replace the observed stock from the host while preserving this inventory's
     * identity and existing shipment endpoints. Zero amounts are omitted.
     */
    public void reconcile(Map<String, Long> observed) {
        var replacement = new HashMap<String, Long>();
        observed.forEach((resource, amount) -> {
            Objects.requireNonNull(resource);
            if (amount < 0) throw new IllegalArgumentException("Negative observed stock");
            if (amount > 0) replacement.put(resource, amount);
        });
        quantities.clear();
        quantities.putAll(replacement);
    }

    /** Read-only traversal on the simulation thread; the consumer must not mutate this inventory. */
    public void forEachMaterial(BiConsumer<String, Long> consumer) {
        quantities.forEach(consumer);
    }

    public void receive(String resource, long amount) {
        requirePositive(amount);
        quantities.put(resource, Math.addExact(quantity(resource), amount));
    }

    /**
     * Withdraw the requested quantity if it is available. A failed withdrawal
     * leaves the inventory unchanged.
     */
    public boolean withdraw(String resource, long amount) {
        requirePositive(amount);
        long available = quantity(resource);
        if (available < amount) {
            return false;
        }
        store(resource, available - amount);
        return true;
    }

    /** Withdraw an entire cargo, or leave all resource quantities unchanged. */
    public boolean withdrawAll(Map<String, Long> cargo) {
        return changeCargo(cargo, false);
    }

    /** Receive an entire cargo if every resulting quantity is representable. */
    public boolean receiveAll(Map<String, Long> cargo) {
        return changeCargo(cargo, true);
    }

    private boolean changeCargo(Map<String, Long> cargo, boolean incoming) {
        for (var entry : cargo.entrySet()) {
            long amount = entry.getValue();
            requirePositive(amount);
            long stock = quantity(entry.getKey());
            if (incoming ? amount > Long.MAX_VALUE - stock : amount > stock) {
                return false;
            }
        }
        for (var entry : cargo.entrySet()) {
            String resource = entry.getKey();
            long amount = entry.getValue();
            store(resource, quantity(resource) + (incoming ? amount : -amount));
        }
        return true;
    }

    /** Maximum feasible simultaneous batch count at current stock. */
    public long maxProducibleBatches(Recipe recipe) {
        return maxProducibleBatches(recipe, Map.of());
    }

    /** Limit net consumption to stock above the host's protected reserves. */
    public long maxProducibleBatches(Recipe recipe, Map<String, Long> reserves) {
        Objects.requireNonNull(recipe);
        long limit = Long.MAX_VALUE;
        for (var material : recipe.materials()) {
            long stock = quantity(material.resource());
            if (material.required() > 0) {
                limit = Math.min(limit, stock / material.required());
            }
            if (material.net() > 0) {
                limit = Math.min(limit, (Long.MAX_VALUE - stock) / material.net());
            } else if (material.net() < 0) {
                long reserve = reserves.getOrDefault(material.resource(), 0L);
                if (reserve < 0) throw new IllegalArgumentException("Negative reserve");
                limit = Math.min(limit, Math.max(0, stock - reserve) / -material.net());
            }
            if (limit == 0) {
                return 0;
            }
        }
        return limit;
    }

    /** Execute exactly the requested batches, or leave stock unchanged. */
    public boolean produce(Recipe recipe, long batches) {
        requirePositive(batches);
        if (maxProducibleBatches(recipe) < batches) {
            return false;
        }
        applyProduction(recipe, batches);
        return true;
    }

    /** Execute the largest feasible batch count up to the requested limit. */
    public long produceUpTo(Recipe recipe, long requested) {
        return produceUpTo(recipe, requested, Map.of());
    }

    public long produceUpTo(Recipe recipe, long requested, Map<String, Long> reserves) {
        requirePositive(requested);
        long batches = Math.min(requested, maxProducibleBatches(recipe, reserves));
        if (batches > 0) {
            applyProduction(recipe, batches);
        }
        return batches;
    }

    /** Maximum simultaneous batches across two distinct inventories. */
    public static long maxJointBatches(Inventory first, Recipe firstRecipe,
            Inventory second, Recipe secondRecipe) {
        if (first == second) return 0;
        return Math.min(first.maxProducibleBatches(firstRecipe),
                second.maxProducibleBatches(secondRecipe));
    }

    /** Apply both transformations after a shared preflight on the simulation thread. */
    public static boolean produceTogether(Inventory first, Recipe firstRecipe,
            Inventory second, Recipe secondRecipe, long batches) {
        requirePositive(batches);
        if (maxJointBatches(first, firstRecipe, second, secondRecipe) < batches) {
            return false;
        }
        first.applyProduction(firstRecipe, batches);
        second.applyProduction(secondRecipe, batches);
        return true;
    }

    // Call only after checking feasibility on the owning simulation thread.
    // Net changes avoid intermediate overflow when a recipe returns inputs.
    private void applyProduction(Recipe recipe, long batches) {
        for (var material : recipe.materials()) {
            if (material.net() != 0) {
                String resource = material.resource();
                store(resource, quantity(resource) + material.net() * batches);
            }
        }
    }

    private void store(String resource, long amount) {
        if (amount == 0) {
            quantities.remove(resource);
        } else {
            quantities.put(resource, amount);
        }
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
    }
}
