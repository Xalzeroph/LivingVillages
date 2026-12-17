package io.github.xalzeroph.livingvillages.trade;

import io.github.xalzeroph.livingvillages.economy.Inventory;
import io.github.xalzeroph.livingvillages.economy.Recipe;

import java.util.Map;

/** A reusable reciprocal exchange of material bundles between two locations. */
public final class TradeOffer {
    private final Recipe outgoing;
    private final Recipe incoming;

    public TradeOffer(Map<String, Long> offered, Map<String, Long> requested) {
        outgoing = new Recipe(offered, requested);
        incoming = new Recipe(outgoing.outputs(), outgoing.inputs());
    }

    public Map<String, Long> offered() {
        return outgoing.inputs();
    }

    public Map<String, Long> requested() {
        return outgoing.outputs();
    }

    public long maxExecutableBatches(Inventory seller, Inventory buyer) {
        return Inventory.maxJointBatches(seller, outgoing, buyer, incoming);
    }

    /** Both sides settle together on the simulation thread, or neither changes. */
    public boolean execute(Inventory seller, Inventory buyer, long batches) {
        return Inventory.produceTogether(seller, outgoing, buyer, incoming, batches);
    }
}
