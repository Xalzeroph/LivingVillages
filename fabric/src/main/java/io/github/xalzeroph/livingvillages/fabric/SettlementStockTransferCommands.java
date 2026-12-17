package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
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
                                                    String itemId = BuiltInRegistries.ITEM
                                                            .getKey(ItemArgument.getItem(context, "item").item().value())
                                                            .toString();
                                                    int amount = IntegerArgumentType.getInteger(context, "amount");
                                                    boolean transferred = SettlementStockTransactions.transfer(
                                                            source.getServer(), from.get().name(), to.get().name(),
                                                            Map.of(itemId, (long) amount));
                                                    source.sendSuccess(() -> Component.literal(transferred
                                                            ? "Transferred " + amount + " " + itemId + " from "
                                                                    + from.get().name() + " to " + to.get().name() + "."
                                                            : "Stock transfer could not be completed."), false);
                                                    return transferred ? amount : 0;
                                                }))))));
    }
}
