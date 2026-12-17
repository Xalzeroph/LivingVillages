package io.github.xalzeroph.livingvillages.economy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Integer max-min fair allocation of a finite quantity, with stable ID tie-breaking. */
public final class StockAllocation {
    private record Demand(String id, long amount) {}
    private StockAllocation() {}

    public static Map<String, Long> fair(long available, Map<String, Long> demands) {
        if (available < 0) throw new IllegalArgumentException("Negative supply");
        long unallocated = available;
        boolean sufficient = true;
        var ordered = new ArrayList<Demand>();
        for (var entry : demands.entrySet()) {
            long amount = entry.getValue();
            if (amount < 0) throw new IllegalArgumentException("Negative demand");
            if (amount == 0) continue;
            ordered.add(new Demand(entry.getKey(), amount));
            if (sufficient && amount <= unallocated) unallocated -= amount;
            else sufficient = false;
        }
        if (sufficient) {
            var complete = new HashMap<String, Long>();
            for (var demand : ordered) complete.put(demand.id(), demand.amount());
            return Map.copyOf(complete);
        }
        ordered.sort(Comparator.comparingLong(Demand::amount).thenComparing(Demand::id));
        var allocation = new HashMap<String, Long>();
        int i = 0;
        while (i < ordered.size() && available > 0) {
            var demand = ordered.get(i);
            int remaining = ordered.size() - i;
            long share = available / remaining;
            if (demand.amount() <= share) {
                allocation.put(demand.id(), demand.amount());
                available -= demand.amount();
                i++;
            } else {
                var tail = new ArrayList<>(ordered.subList(i, ordered.size()));
                tail.sort(Comparator.comparing(Demand::id));
                long extra = available % remaining;
                for (var item : tail) {
                    long value = share + (extra-- > 0 ? 1 : 0);
                    if (value > 0) allocation.put(item.id(), value);
                }
                break;
            }
        }
        return Map.copyOf(allocation);
    }
}
