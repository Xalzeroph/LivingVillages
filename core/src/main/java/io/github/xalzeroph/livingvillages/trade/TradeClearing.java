package io.github.xalzeroph.livingvillages.trade;

import io.github.xalzeroph.livingvillages.economy.Inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Clear a bounded number of reciprocal trade batches in host priority order. */
public final class TradeClearing {
    public record Order(String id, TradeOffer offer, Inventory seller, Inventory buyer,
                        long requestedBatches, long priority) {
        public Order {
            Objects.requireNonNull(id);
            Objects.requireNonNull(offer);
            Objects.requireNonNull(seller);
            Objects.requireNonNull(buyer);
            if (requestedBatches < 0) throw new IllegalArgumentException("Negative order");
        }
    }
    public record Fill(String orderId, long batches) {}
    private TradeClearing() {}

    public static List<Fill> execute(List<Order> orders) {
        var sorted = new ArrayList<>(orders);
        sorted.sort(Comparator.comparingLong(Order::priority).reversed().thenComparing(Order::id));
        var fills = new ArrayList<Fill>();
        for (var order : sorted) {
            long batches = Math.min(order.requestedBatches(),
                    order.offer().maxExecutableBatches(order.seller(), order.buyer()));
            if (batches > 0 && order.offer().execute(order.seller(), order.buyer(), batches)) {
                fills.add(new Fill(order.id(), batches));
            }
        }
        return List.copyOf(fills);
    }
}
