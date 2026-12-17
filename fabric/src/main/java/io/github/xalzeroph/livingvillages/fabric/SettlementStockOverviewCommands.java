package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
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
        root.then(Commands.literal("stock-compare")
                .then(Commands.argument("first", StringArgumentType.word())
                        .then(Commands.argument("second", StringArgumentType.word())
                                .executes(context -> {
                                    var source = context.getSource();
                                    var registry = SettlementRegistry.get(source.getServer());
                                    var first = registry.find(StringArgumentType.getString(context, "first"));
                                    var second = registry.find(StringArgumentType.getString(context, "second"));
                                    if (first.isEmpty() || second.isEmpty()) {
                                        source.sendSuccess(() -> Component.literal("Both settlements must exist."), false);
                                        return 0;
                                    }
                                    Map<String, Long> a = SettlementStockCommands.stock(
                                            source.getServer(), first.get().name());
                                    Map<String, Long> b = SettlementStockCommands.stock(
                                            source.getServer(), second.get().name());
                                    var items = new TreeSet<String>();
                                    items.addAll(a.keySet());
                                    items.addAll(b.keySet());
                                    String report = items.isEmpty() ? "both stockpiles are empty"
                                            : items.stream().map(item -> item + ": "
                                                    + a.getOrDefault(item, 0L) + " vs "
                                                    + b.getOrDefault(item, 0L))
                                                    .collect(Collectors.joining(", "));
                                    source.sendSuccess(() -> Component.literal(first.get().name() + " vs "
                                            + second.get().name() + " stock: " + report + "."), false);
                                    return items.size();
                                }))));
    }
}
