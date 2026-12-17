package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

public final class SettlementStockCountCommands {
    private SettlementStockCountCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("stock-count")
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("item", ItemArgument.item())
                                .executes(context -> {
                                    var source = context.getSource();
                                    String name = StringArgumentType.getString(context, "name");
                                    var settlement = SettlementRegistry.get(source.getServer()).find(name);
                                    if (settlement.isEmpty()) {
                                        source.sendSuccess(() -> Component.literal("No settlement with that name exists."), false);
                                        return 0;
                                    }
                                    String itemId = BuiltInRegistries.ITEM
                                            .getKey(ItemArgument.getItem(context, "item").item().value())
                                            .toString();
                                    long amount = SettlementStockCommands.stock(
                                            source.getServer(), settlement.get().name()).getOrDefault(itemId, 0L);
                                    source.sendSuccess(() -> Component.literal(
                                            settlement.get().name() + " stock of " + itemId + ": " + amount + "."), false);
                                    return 1;
                                }))));
    }
}
