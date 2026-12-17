package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class SettlementBulkWithdrawalCommands {
    private SettlementBulkWithdrawalCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("withdraw-all")
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(context -> {
                            var source = context.getSource();
                            ServerPlayer player = source.getPlayerOrException();
                            String name = StringArgumentType.getString(context, "name");
                            var settlement = SettlementRegistry.get(source.getServer()).find(name);
                            if (settlement.isEmpty()) {
                                source.sendSuccess(() -> Component.literal("No settlement with that name exists."), false);
                                return 0;
                            }
                            Map<String, Long> stock = SettlementStockCommands.stock(
                                    source.getServer(), settlement.get().name());
                            long deliveredTotal = 0;
                            int materials = 0;
                            for (var entry : stock.entrySet()) {
                                Item item = BuiltInRegistries.ITEM.get(Identifier.parse(entry.getKey()))
                                        .orElseThrow().value();
                                long remaining = entry.getValue();
                                while (remaining > 0) {
                                    int batch = (int) Math.min(remaining, Integer.MAX_VALUE);
                                    ItemStack stack = new ItemStack(item, batch);
                                    player.getInventory().add(stack);
                                    int delivered = batch - stack.getCount();
                                    if (delivered == 0) break;
                                    SettlementStockCommands.withdraw(
                                            source.getServer(), settlement.get().name(), entry.getKey(), delivered);
                                    remaining -= delivered;
                                    deliveredTotal += delivered;
                                    materials++;
                                }
                            }
                            long total = deliveredTotal;
                            int materialCount = materials;
                            source.sendSuccess(() -> Component.literal(
                                    total == 0 ? "Your inventory has no room for settlement stock."
                                            : "Withdrew " + total + " items across " + materialCount
                                                    + " materials from " + settlement.get().name() + "."), false);
                            return materialCount;
                        })));
    }
}
