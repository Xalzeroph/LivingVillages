package io.github.xalzeroph.livingvillages.accounting;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Integral stock targets from host-measured consumption over a time window. */
public final class StockCoverage {
    private StockCoverage() {}

    public static Map<String, Long> targets(Map<String, Long> consumed,
            long observationTicks, long coverageTicks, Map<String, Long> safetyStock) {
        return targets(consumed, observationTicks, coverageTicks, safetyStock, BigInteger::valueOf);
    }

    /** Forecast directly from exact demand totals without narrowing accumulated demand. */
    public static Map<String, Long> targetsExact(Map<String, BigInteger> consumed,
            long observationTicks, long coverageTicks, Map<String, Long> safetyStock) {
        return targets(consumed, observationTicks, coverageTicks, safetyStock, Function.identity());
    }

    private static <N> Map<String, Long> targets(Map<String, N> consumed,
            long observationTicks, long coverageTicks, Map<String, Long> safetyStock,
            Function<N, BigInteger> exact) {
        if (observationTicks <= 0 || coverageTicks < 0) {
            throw new IllegalArgumentException("Invalid time window");
        }
        var result = new HashMap<String, Long>();
        safetyStock.forEach((resource, amount) -> {
            if (amount < 0) throw new IllegalArgumentException("Negative safety stock");
            if (amount > 0) result.put(resource, amount);
        });
        var denominator = BigInteger.valueOf(observationTicks);
        var horizon = BigInteger.valueOf(coverageTicks);
        consumed.forEach((resource, amount) -> {
            var consumption = exact.apply(amount);
            if (consumption.signum() < 0) throw new IllegalArgumentException("Negative consumption");
            var qr = consumption.multiply(horizon).divideAndRemainder(denominator);
            var expected = qr[1].signum() == 0 ? qr[0] : qr[0].add(BigInteger.ONE);
            long target = expected.add(BigInteger.valueOf(result.getOrDefault(resource, 0L))).longValueExact();
            if (target > 0) result.put(resource, target);
        });
        return Map.copyOf(result);
    }
}
