package io.github.xalzeroph.livingvillages.accounting;

import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/** Sliding demand history on a monotonic, nonnegative simulation clock. */
public final class DemandWindow {
    public record Sample(long tick, Map<String, Long> amounts) {
        public Sample { amounts = Map.copyOf(amounts); }
    }
    public record State(long windowTicks, long currentTick, List<Sample> samples) {
        public State { samples = List.copyOf(samples); }
    }
    private final long windowTicks;
    private final ArrayDeque<Sample> history = new ArrayDeque<>();
    private final Map<String, BigInteger> totals = new HashMap<>();
    private long currentTick;

    public DemandWindow(long windowTicks) {
        if (windowTicks <= 0) throw new IllegalArgumentException("Nonpositive window");
        this.windowTicks = windowTicks;
    }

    /** Retain events in (tick - windowTicks, tick], touching each expired event once. */
    public void advance(long tick) {
        if (tick < currentTick) throw new IllegalArgumentException("Clock moved backwards");
        currentTick = tick;
        long cutoff = tick - windowTicks;
        while (!history.isEmpty() && history.getFirst().tick() <= cutoff) {
            var event = history.removeFirst();
            event.amounts().forEach((resource, amount) -> {
                var remaining = totals.get(resource).subtract(BigInteger.valueOf(amount));
                if (remaining.signum() == 0) totals.remove(resource);
                else totals.put(resource, remaining);
            });
        }
    }

    public void record(long tick, Map<String, Long> amounts) {
        var event = Map.copyOf(amounts);
        event.values().forEach(amount -> {
            if (amount <= 0) throw new IllegalArgumentException("Demand must be positive");
        });
        advance(tick);
        if (event.isEmpty()) return;
        history.addLast(new Sample(tick, event));
        event.forEach((resource, amount) ->
                totals.merge(resource, BigInteger.valueOf(amount), BigInteger::add));
    }

    /** Preserve active samples and the clock so expiry remains exact after restore. */
    public State snapshot() {
        return new State(windowTicks, currentTick, List.copyOf(history));
    }

    public static DemandWindow restore(State state) {
        var window = new DemandWindow(state.windowTicks());
        for (var sample : state.samples()) window.record(sample.tick(), sample.amounts());
        window.advance(state.currentTick());
        return window;
    }

    public Map<String, BigInteger> totals() {
        return Map.copyOf(totals);
    }

    public long windowTicks() {
        return windowTicks;
    }
}
