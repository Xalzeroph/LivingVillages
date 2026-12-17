package io.github.xalzeroph.livingvillages.production;

import io.github.xalzeroph.livingvillages.economy.Inventory;
import io.github.xalzeroph.livingvillages.economy.Recipe;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

/** Exact gross input deficits for a requested simultaneous production batch. */
public final class ProductionShortfall {
    private ProductionShortfall() {}

    public static Map<String, BigInteger> inputs(Inventory inventory, Recipe recipe, long batches) {
        if (batches < 0) throw new IllegalArgumentException("Negative batch count");
        var result = new HashMap<String, BigInteger>();
        var count = BigInteger.valueOf(batches);
        recipe.inputs().forEach((resource, amount) -> {
            var missing = BigInteger.valueOf(amount).multiply(count)
                    .subtract(BigInteger.valueOf(inventory.quantity(resource)));
            if (missing.signum() > 0) result.put(resource, missing);
        });
        return Map.copyOf(result);
    }
}
