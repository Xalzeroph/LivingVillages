package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SettlementStockRankingCommands {
    private SettlementStockRankingCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("stock-rank-total")
                .executes(context -> {
                    var server = context.getSource().getServer();
                    var rows = new ArrayList<StockRow>();
                    for (var settlement : SettlementRegistry.get(server).settlements()) {
                        long units = SettlementStockCommands.stock(server, settlement.name())
                                .values().stream().mapToLong(Long::longValue).sum();
                        rows.add(new StockRow(settlement.name(), units));
                    }
                    rows.sort(java.util.Comparator.comparingLong(StockRow::units).reversed()
                            .thenComparing(StockRow::name, String.CASE_INSENSITIVE_ORDER));
                    String report = rows.isEmpty() ? "no settlements are registered"
                            : rows.stream().map(row -> row.name() + "=" + row.units())
                                    .collect(java.util.stream.Collectors.joining(", "));
                    context.getSource().sendSuccess(
                            () -> Component.literal("Settlement stock volume ranking: " + report + "."), false);
                    return rows.size();
                }));
    }

    private record StockRow(String name, long units) {}
}
