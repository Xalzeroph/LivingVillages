package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

public final class SettlementStockTransferCommands {
    private SettlementStockTransferCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("transfer")
                .then(Commands.argument("from", StringArgumentType.word())
                        .then(Commands.argument("to", StringArgumentType.word())
                                .then(Commands.argument("item", ItemArgument.item())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                .executes(context -> {
                                                    var source = context.getSource();
                                                    String fromName = StringArgumentType.getString(context, "from");
                                                    String toName = StringArgumentType.getString(context, "to");
                                                    var settlements = SettlementRegistry.get(source.getServer());
                                                    var from = settlements.find(fromName);
                                                    var to = settlements.find(toName);
                                                    if (from.isEmpty() || to.isEmpty()) {
                                                        source.sendSuccess(() -> Component.literal("Both settlements must exist."), false);
                                                        return 0;
                                                    }
                                                    if (from.get().name().equalsIgnoreCase(to.get().name())) {
                                                        source.sendSuccess(() -> Component.literal("Choose two different settlements."), false);
                                                        return 0;
                                                    }
                                                    String itemId = BuiltInRegistries.ITEM
                                                            .getKey(ItemArgument.getItem(context, "item").item().value())
                                                            .toString();
                                                    int amount = IntegerArgumentType.getInteger(context, "amount");
                                                    var sourceStock = SettlementStockCommands.stock(source.getServer(), from.get().name());
                                                    var targetStock = SettlementStockCommands.stock(source.getServer(), to.get().name());
                                                    long available = sourceStock.getOrDefault(itemId, 0L);
                                                    long destination = targetStock.getOrDefault(itemId, 0L);
                                                    if (available < amount || amount > Long.MAX_VALUE - destination) {
                                                        source.sendSuccess(() -> Component.literal(
                                                                available < amount ? "The source settlement lacks that stock."
                                                                        : "The destination stock is full."), false);
                                                        return 0;
                                                    }
                                                    boolean received = SettlementStockCommands.deposit(
                                                            source.getServer(), to.get().name(), itemId, amount);
                                                    int withdrawn = received ? SettlementStockCommands.withdraw(
                                                            source.getServer(), from.get().name(), itemId, amount) : 0;
                                                    if (withdrawn != amount) {
                                                        if (received) SettlementStockCommands.withdraw(
                                                                source.getServer(), to.get().name(), itemId, amount);
                                                        source.sendSuccess(() -> Component.literal("Stock transfer could not be completed."), false);
                                                        return 0;
                                                    }
                                                    source.sendSuccess(() -> Component.literal(
                                                            "Transferred " + amount + " " + itemId + " from "
                                                                    + from.get().name() + " to " + to.get().name() + "."), false);
                                                    return amount;
                                                }))))));
    }
}
