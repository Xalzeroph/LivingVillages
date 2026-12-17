package io.github.xalzeroph.livingvillages.logistics;

import io.github.xalzeroph.livingvillages.economy.Inventory;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * An indivisible cargo travelling between two inventories. The simulation
 * owns the shipment's identity and route.
 */
public final class Shipment {
    private final Inventory origin;
    private final Inventory destination;
    private final Map<String, Long> cargo;
    private State state = State.IN_TRANSIT;

    public enum State {
        IN_TRANSIT, DELIVERED, RETURNED
    }

    private Shipment(Inventory origin, Inventory destination, Map<String, Long> cargo) {
        this.origin = origin;
        this.destination = destination;
        this.cargo = cargo;
    }

    public static Optional<Shipment> dispatch(
            Inventory origin, Inventory destination, Map<String, Long> cargo) {
        Objects.requireNonNull(origin);
        Objects.requireNonNull(destination);
        var manifest = Map.copyOf(cargo);
        if (manifest.isEmpty()) {
            throw new IllegalArgumentException("Shipment cargo cannot be empty");
        }
        return origin.withdrawAll(manifest)
                ? Optional.of(new Shipment(origin, destination, manifest))
                : Optional.empty();
    }

    static Shipment restoreInTransit(
            Inventory origin, Inventory destination, Map<String, Long> cargo) {
        var manifest = Map.copyOf(cargo);
        if (manifest.isEmpty() || manifest.values().stream().anyMatch(amount -> amount <= 0)) {
            throw new IllegalArgumentException("Invalid in-transit cargo");
        }
        return new Shipment(origin, destination, manifest);
    }

    public Inventory origin() {
        return origin;
    }

    public Inventory destination() {
        return destination;
    }

    public Map<String, Long> cargo() {
        return cargo;
    }

    public State state() {
        return state;
    }

    public Map<String, Long> cargoInTransit() {
        return state == State.IN_TRANSIT ? cargo : Map.of();
    }

    public boolean deliver() {
        return finish(destination, State.DELIVERED);
    }

    public boolean returnToOrigin() {
        return finish(origin, State.RETURNED);
    }

    private boolean finish(Inventory target, State terminal) {
        if (state != State.IN_TRANSIT || !target.receiveAll(cargo)) {
            return false;
        }
        state = terminal;
        return true;
    }
}
