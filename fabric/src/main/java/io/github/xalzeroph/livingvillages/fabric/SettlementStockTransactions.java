package io.github.xalzeroph.livingvillages.fabric;

import java.util.Map;
import net.minecraft.server.MinecraftServer;

public final class SettlementStockTransactions {
    private SettlementStockTransactions() {}

    public static boolean transfer(
            MinecraftServer server, String from, String to, Map<String, Long> cargo) {
        if (from.equalsIgnoreCase(to) || cargo.isEmpty()) return false;
        Map<String, Long> source = SettlementStockCommands.stock(server, from);
        Map<String, Long> destination = SettlementStockCommands.stock(server, to);
        for (var entry : cargo.entrySet()) {
            long amount = entry.getValue();
            if (amount <= 0
                    || source.getOrDefault(entry.getKey(), 0L) < amount
                    || amount > Long.MAX_VALUE - destination.getOrDefault(entry.getKey(), 0L)) {
                return false;
            }
        }
        for (var entry : cargo.entrySet()) {
            if (!SettlementStockCommands.deposit(server, to, entry.getKey(), entry.getValue())) {
                throw new IllegalStateException("Preflighted destination stock changed during transfer");
            }
        }
        for (var entry : cargo.entrySet()) {
            long remaining = entry.getValue();
            while (remaining > 0) {
                int batch = (int) Math.min(remaining, Integer.MAX_VALUE);
                if (SettlementStockCommands.withdraw(server, from, entry.getKey(), batch) != batch) {
                    throw new IllegalStateException("Preflighted source stock changed during transfer");
                }
                remaining -= batch;
            }
        }
        return true;
    }
}
