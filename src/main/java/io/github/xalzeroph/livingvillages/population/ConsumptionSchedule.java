package io.github.xalzeroph.livingvillages.population;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

/** Exact fractional demand accumulation for host-defined consumption rates. */
public final class ConsumptionSchedule {
    private final BigInteger period;
    private final Map<String, BigInteger> rates;
    private final Map<String, BigInteger> remainders = new HashMap<>();

    public ConsumptionSchedule(Map<String, Long> unitsPerPeriod, long periodTicks) {
        if (periodTicks <= 0) throw new IllegalArgumentException("Nonpositive period");
        period = BigInteger.valueOf(periodTicks);
        var compiled = new HashMap<String, BigInteger>();
        unitsPerPeriod.forEach((resource, amount) -> {
            if (amount < 0) throw new IllegalArgumentException("Negative consumption rate");
            if (amount > 0) compiled.put(resource, BigInteger.valueOf(amount));
        });
        rates = Map.copyOf(compiled);
    }

    /** Detached exact state, including demand fractions not yet emitted. */
    public record State(long periodTicks, Map<String, Long> unitsPerPeriod,
                        Map<String, BigInteger> remainders) {
        public State {
            unitsPerPeriod = Map.copyOf(unitsPerPeriod);
            remainders = Map.copyOf(remainders);
        }
    }

    public State snapshot() {
        var units = new HashMap<String, Long>();
        rates.forEach((resource, rate) -> units.put(resource, rate.longValueExact()));
        return new State(period.longValueExact(), units, remainders);
    }

    public static ConsumptionSchedule restore(State state) {
        var schedule = new ConsumptionSchedule(state.unitsPerPeriod(), state.periodTicks());
        state.remainders().forEach((resource, remainder) -> {
            if (!schedule.rates.containsKey(resource) || remainder.signum() <= 0
                    || remainder.compareTo(schedule.period) >= 0) {
                throw new IllegalArgumentException("Invalid consumption remainder");
            }
            schedule.remainders.put(resource, remainder);
        });
        return schedule;
    }

    /** Demand accrued during the elapsed interval, carrying fractional units forward. */
    public Map<String, BigInteger> advance(long elapsedTicks) {
        if (elapsedTicks < 0) throw new IllegalArgumentException("Negative elapsed time");
        if (elapsedTicks == 0) return Map.of();
        var elapsed = BigInteger.valueOf(elapsedTicks);
        var demand = new HashMap<String, BigInteger>();
        rates.forEach((resource, rate) -> {
            var total = rate.multiply(elapsed).add(remainders.getOrDefault(resource, BigInteger.ZERO));
            var result = total.divideAndRemainder(period);
            if (result[0].signum() > 0) demand.put(resource, result[0]);
            if (result[1].signum() == 0) remainders.remove(resource);
            else remainders.put(resource, result[1]);
        });
        return Map.copyOf(demand);
    }
}
