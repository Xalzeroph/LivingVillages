package io.github.xalzeroph.livingvillages.logistics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Fill a transport's integral capacity in the caller's resource priority order. */
public final class CargoCapacity {
    public record Result(Map<String, Long> cargo, long remainingCapacity) {
        public Result { cargo = Map.copyOf(cargo); }
    }
    private CargoCapacity() {}

    public static Result pack(Map<String, Long> requested, Map<String, Long> unitCosts,
                              List<String> priority, long capacity) {
        if (capacity < 0) throw new IllegalArgumentException("Negative capacity");
        var cargo = new HashMap<String, Long>();
        long remaining = capacity;
        for (var resource : priority) {
            if (remaining == 0) break;
            if (cargo.containsKey(resource)) continue;
            long amount = requested.getOrDefault(resource, 0L);
            if (amount <= 0) continue;
            Long cost = unitCosts.get(resource);
            if (cost == null || cost <= 0) throw new IllegalArgumentException("Missing positive unit cost");
            long loaded = Math.min(amount, remaining / cost);
            if (loaded > 0) {
                cargo.put(resource, loaded);
                remaining -= loaded * cost;
            }
        }
        return new Result(cargo, remaining);
    }
}
