package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SettlementStockOverviewCommands {
    private SettlementStockOverviewCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("stock-total")
                .executes(context -> {
                    var server = context.getSource().getServer();
                    var totals = new TreeMap<String, Long>();
                    int settlements = 0;
                    for (var settlement : SettlementRegistry.get(server).settlements()) {
                        Map<String, Long> stock = SettlementStockCommands.stock(server, settlement.name());
                        if (!stock.isEmpty()) settlements++;
                        stock.forEach((item, amount) -> totals.merge(item, amount, Long::sum));
                    }
                    long units = totals.values().stream().mapToLong(Long::longValue).sum();
                    String inventory = totals.isEmpty() ? "empty"
                            : totals.entrySet().stream()
                                    .map(entry -> entry.getKey() + " × " + entry.getValue())
                                    .collect(Collectors.joining(", "));
                    String message = "Stored across " + settlements + " stocked settlements: "
                            + units + " item units (" + inventory + ").";
                    context.getSource().sendSuccess(() -> Component.literal(message), false);
                    return totals.size();
                }));
    }
}
