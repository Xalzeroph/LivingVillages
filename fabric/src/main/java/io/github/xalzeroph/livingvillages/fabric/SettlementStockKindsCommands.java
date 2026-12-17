package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SettlementStockKindsCommands {
    private SettlementStockKindsCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("stock-diversity")
                .executes(context -> {
                    var server = context.getSource().getServer();
                    var rows = new ArrayList<StockKinds>();
                    for (var settlement : SettlementRegistry.get(server).settlements()) {
                        int kinds = SettlementStockCommands.stock(server, settlement.name()).size();
                        rows.add(new StockKinds(settlement.name(), kinds));
                    }
                    rows.sort(java.util.Comparator.comparingInt(StockKinds::kinds).reversed()
                            .thenComparing(StockKinds::name, String.CASE_INSENSITIVE_ORDER));
                    String report = rows.isEmpty() ? "no settlements are registered"
                            : rows.stream().map(row -> row.name() + "=" + row.kinds())
                                    .collect(java.util.stream.Collectors.joining(", "));
                    context.getSource().sendSuccess(
                            () -> Component.literal("Settlement stock diversity ranking: " + report + "."), false);
                    return rows.size();
                }));
    }

    private record StockKinds(String name, int kinds) {}
}
