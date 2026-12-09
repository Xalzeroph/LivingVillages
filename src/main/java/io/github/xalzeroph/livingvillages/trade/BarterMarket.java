package io.github.xalzeroph.livingvillages.trade;

import io.github.xalzeroph.livingvillages.economy.Inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedList;
import java.util.Map;

/** Exact-term barter matching with deterministic host-provided order priorities. */
public final class BarterMarket {
    public record Order(String id, Inventory inventory, TradeOffer terms,
                        long batches, long priority) {
        public Order {
            if (batches < 0) throw new IllegalArgumentException("Negative order size");
        }
    }
    public record Fill(String sellId, String buyId, long batches) {}
    private record Terms(Map<String, Long> offered, Map<String, Long> requested) {
        static Terms of(TradeOffer offer) {
            return new Terms(offer.offered(), offer.requested());
        }
    }
    private static final class Remaining {
        final Order order;
        long batches;
        Remaining(Order order) { this.order = order; batches = order.batches(); }
    }
    private BarterMarket() {}

    public static List<Fill> clear(List<Order> sells, List<Order> buys) {
        var priority = Comparator.comparingLong(Order::priority).reversed().thenComparing(Order::id);
        var sortedSells = new ArrayList<>(sells);
        sortedSells.sort(priority);
        var groups = new HashMap<Terms, LinkedList<Remaining>>();
        for (var sell : sortedSells) {
            if (sell.batches() > 0) groups.computeIfAbsent(Terms.of(sell.terms()), key -> new LinkedList<>())
                    .add(new Remaining(sell));
        }
        var sortedBuys = new ArrayList<>(buys);
        sortedBuys.sort(priority);
        var fills = new ArrayList<Fill>();
        for (var buy : sortedBuys) {
            long wanted = buy.batches();
            var candidates = groups.get(Terms.of(buy.terms()));
            if (candidates == null) continue;
            var iterator = candidates.iterator();
            while (wanted > 0 && iterator.hasNext()) {
                var sell = iterator.next();
                var offer = sell.order.terms();
                long amount = Math.min(Math.min(wanted, sell.batches),
                        offer.maxExecutableBatches(sell.order.inventory(), buy.inventory()));
                if (amount > 0 && offer.execute(sell.order.inventory(), buy.inventory(), amount)) {
                    sell.batches -= amount;
                    wanted -= amount;
                    fills.add(new Fill(sell.order.id(), buy.id(), amount));
                    if (sell.batches == 0) iterator.remove();
                }
            }
        }
        return List.copyOf(fills);
    }
}
