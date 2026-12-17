package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.HashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class SettlementBulkDepositCommands {
    private SettlementBulkDepositCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("deposit-all")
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
                            var inventory = player.getInventory().getNonEquipmentItems();
                            var cargo = new HashMap<String, Long>();
                            for (ItemStack stack : inventory) {
                                if (!stack.isEmpty()) {
                                    String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                                    cargo.merge(itemId, (long) stack.getCount(), Math::addExact);
                                }
                            }
                            if (cargo.isEmpty()) {
                                source.sendSuccess(() -> Component.literal("Your inventory has no items to deposit."), false);
                                return 0;
                            }
                            var current = SettlementStockCommands.stock(source.getServer(), settlement.get().name());
                            boolean fits = cargo.entrySet().stream().allMatch(entry ->
                                    entry.getValue() <= Long.MAX_VALUE - current.getOrDefault(entry.getKey(), 0L));
                            if (!fits) {
                                source.sendSuccess(() -> Component.literal("The settlement stock quantity is full."), false);
                                return 0;
                            }
                            cargo.forEach((item, amount) ->
                                    SettlementStockCommands.deposit(source.getServer(), settlement.get().name(), item, amount));
                            for (ItemStack stack : inventory) stack.shrink(stack.getCount());
                            long total = cargo.values().stream().mapToLong(Long::longValue).sum();
                            source.sendSuccess(() -> Component.literal(
                                    "Deposited " + total + " items across " + cargo.size() + " materials into "
                                            + settlement.get().name() + "."), false);
                            return cargo.size();
                        })));
    }
}
