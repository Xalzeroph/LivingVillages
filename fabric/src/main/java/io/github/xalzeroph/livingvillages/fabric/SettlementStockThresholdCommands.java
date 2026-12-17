package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

public final class SettlementStockThresholdCommands {
    private SettlementStockThresholdCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("stock-shortage")
                .then(Commands.argument("item", ItemArgument.item())
                        .then(Commands.argument("minimum", LongArgumentType.longArg(1))
                                .executes(context -> {
                                    var source = context.getSource();
                                    String item = BuiltInRegistries.ITEM.getKey(
                                            ItemArgument.getItem(context, "item").item().value()).toString();
                                    long minimum = LongArgumentType.getLong(context, "minimum");
                                    var rows = new ArrayList<StockRow>();
                                    for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                                        long amount = SettlementStockCommands.stock(source.getServer(), settlement.name())
                                                .getOrDefault(item, 0L);
                                        if (amount < minimum) rows.add(new StockRow(settlement.name(), amount));
                                    }
                                    rows.sort(java.util.Comparator.comparingLong(StockRow::amount)
                                            .thenComparing(StockRow::name, String.CASE_INSENSITIVE_ORDER));
                                    String report = rows.isEmpty() ? "all settlements meet the requested stock level"
                                            : rows.stream().map(row -> row.name() + "=" + row.amount())
                                                    .collect(java.util.stream.Collectors.joining(", "));
                                    source.sendSuccess(() -> Component.literal("Settlements below " + minimum
                                            + " " + item + ": " + report + "."), false);
                                    return rows.size();
                                }))));
    }

    private record StockRow(String name, long amount) {}
}
