package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SettlementStockBulkTransferCommands {
    private SettlementStockBulkTransferCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("transfer-all")
                .then(Commands.argument("from", StringArgumentType.word())
                        .then(Commands.argument("to", StringArgumentType.word())
                                .executes(context -> {
                                    var source = context.getSource();
                                    var settlements = SettlementRegistry.get(source.getServer());
                                    var from = settlements.find(StringArgumentType.getString(context, "from"));
                                    var to = settlements.find(StringArgumentType.getString(context, "to"));
                                    if (from.isEmpty() || to.isEmpty()) {
                                        source.sendSuccess(() -> Component.literal("Both settlements must exist."), false);
                                        return 0;
                                    }
                                    var cargo = SettlementStockCommands.stock(source.getServer(), from.get().name());
                                    if (cargo.isEmpty()) {
                                        source.sendSuccess(() -> Component.literal("The source settlement stock is empty."), false);
                                        return 0;
                                    }
                                    boolean transferred = SettlementStockTransactions.transfer(
                                            source.getServer(), from.get().name(), to.get().name(), cargo);
                                    source.sendSuccess(() -> Component.literal(transferred
                                            ? "Transferred " + cargo.size() + " materials from "
                                                    + from.get().name() + " to " + to.get().name() + "."
                                            : "Stock transfer could not be completed."), false);
                                    return transferred ? cargo.size() : 0;
                                }))));
    }
}
