package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class SettlementChestWithdrawalCommands {
    private SettlementChestWithdrawalCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("withdraw-chest")
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("item", ItemArgument.item())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                            var source = context.getSource();
                                            ServerPlayer player = source.getPlayerOrException();
                                            String name = StringArgumentType.getString(context, "name");
                                            var settlement = SettlementRegistry.get(source.getServer()).find(name);
                                            if (settlement.isEmpty()) {
                                                source.sendSuccess(() -> Component.literal("No settlement with that name exists."), false);
                                                return 0;
                                            }
                                            BlockPos position = player.blockPosition().below();
                                            if (!(source.getLevel().getBlockEntity(position) instanceof Container container)) {
                                                source.sendSuccess(() -> Component.literal(
                                                        "Stand on a container to withdraw settlement stock."), false);
                                                return 0;
                                            }
                                            Item item = ItemArgument.getItem(context, "item").item().value();
                                            String itemId = BuiltInRegistries.ITEM.getKey(item).toString();
                                            int requested = IntegerArgumentType.getInteger(context, "amount");
                                            long available = SettlementStockCommands.stock(
                                                    source.getServer(), settlement.get().name())
                                                    .getOrDefault(itemId, 0L);
                                            int offered = (int) Math.min(available, requested);
                                            if (offered == 0) {
                                                source.sendSuccess(() -> Component.literal(
                                                        "The settlement has none of that item."), false);
                                                return 0;
                                            }
                                            int remaining = offered;
                                            for (int slot = 0; slot < container.getContainerSize() && remaining > 0; slot++) {
                                                ItemStack stack = container.getItem(slot);
                                                int room;
                                                if (stack.isEmpty()) {
                                                    room = new ItemStack(item).getMaxStackSize();
                                                    int moved = Math.min(room, remaining);
                                                    container.setItem(slot, new ItemStack(item, moved));
                                                    remaining -= moved;
                                                } else if (stack.is(item)) {
                                                    room = stack.getMaxStackSize() - stack.getCount();
                                                    int moved = Math.min(room, remaining);
                                                    if (moved > 0) {
                                                        stack.grow(moved);
                                                        remaining -= moved;
                                                    }
                                                }
                                            }
                                            int delivered = offered - remaining;
                                            if (delivered == 0) {
                                                source.sendSuccess(() -> Component.literal(
                                                        "The container has no room for that item."), false);
                                                return 0;
                                            }
                                            container.setChanged();
                                            SettlementStockCommands.withdraw(
                                                    source.getServer(), settlement.get().name(), itemId, delivered);
                                            source.sendSuccess(() -> Component.literal(
                                                    "Moved " + delivered + " " + itemId + " from "
                                                            + settlement.get().name() + " into the container."), false);
                                            return delivered;
                                        })))));
    }
}
