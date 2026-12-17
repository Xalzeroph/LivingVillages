package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class SettlementStockCommands extends SavedData {
    private static final Codec<SettlementStockCommands> CODEC = Codec.unboundedMap(
            Codec.STRING, Codec.unboundedMap(Codec.STRING, Codec.LONG))
            .xmap(SettlementStockCommands::new, data -> data.stock);
    private static final SavedDataType<SettlementStockCommands> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("livingvillages", "settlement_stock"),
            SettlementStockCommands::new,
            CODEC,
            null);

    private final Map<String, Map<String, Long>> stock = new HashMap<>();

    private SettlementStockCommands() {}

    private SettlementStockCommands(Map<String, Map<String, Long>> saved) {
        saved.forEach((settlement, items) -> stock.put(settlement, new HashMap<>(items)));
    }

    private static SettlementStockCommands get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static String key(String name) {
        return name.toLowerCase(java.util.Locale.ROOT);
    }

    public static boolean deposit(MinecraftServer server, String settlement, String item, long amount) {
        SettlementStockCommands data = get(server);
        String settlementKey = key(settlement);
        Map<String, Long> items = data.stock.computeIfAbsent(settlementKey, ignored -> new HashMap<>());
        long current = items.getOrDefault(item, 0L);
        if (amount > Long.MAX_VALUE - current) return false;
        items.put(item, current + amount);
        data.setDirty();
        return true;
    }

    public static int withdraw(MinecraftServer server, String settlement, String item, int requested) {
        SettlementStockCommands data = get(server);
        Map<String, Long> items = data.stock.get(key(settlement));
        long available = items == null ? 0 : items.getOrDefault(item, 0L);
        if (available < requested) return 0;
        long remaining = available - requested;
        if (remaining == 0) items.remove(item); else items.put(item, remaining);
        if (items.isEmpty()) data.stock.remove(key(settlement));
        data.setDirty();
        return requested;
    }

    public static Map<String, Long> stock(MinecraftServer server, String settlement) {
        return Map.copyOf(get(server).stock.getOrDefault(key(settlement), Map.of()));
    }

    public static void register(com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("stock")
                .then(Commands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .executes(context -> {
                            var source = context.getSource();
                            String name = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "name");
                            var settlement = SettlementRegistry.get(source.getServer()).find(name);
                            if (settlement.isEmpty()) {
                                source.sendSuccess(() -> Component.literal("No settlement with that name exists."), false);
                                return 0;
                            }
                            var items = stock(source.getServer(), settlement.get().name());
                            String report = items.isEmpty() ? "Settlement stock is empty."
                                    : items.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(entry -> entry.getKey() + " × " + entry.getValue())
                                            .collect(java.util.stream.Collectors.joining(", "));
                            source.sendSuccess(() -> Component.literal(settlement.get().name() + " stock: " + report), false);
                            return items.size();
                        })));
        root.then(Commands.literal("deposit")
                .then(Commands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .then(Commands.argument("item", ItemArgument.item())
                                .then(Commands.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                            var source = context.getSource();
                                            ServerPlayer player = source.getPlayerOrException();
                                            String name = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "name");
                                            var settlement = SettlementRegistry.get(source.getServer()).find(name);
                                            if (settlement.isEmpty()) {
                                                source.sendSuccess(() -> Component.literal("No settlement with that name exists."), false);
                                                return 0;
                                            }
                                            Item item = ItemArgument.getItem(context, "item").item().value();
                                            int amount = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "amount");
                                            var inventory = player.getInventory().getNonEquipmentItems();
                                            int available = inventory.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
                                            if (available < amount) {
                                                source.sendSuccess(() -> Component.literal("You do not have enough of that item."), false);
                                                return 0;
                                            }
                                            String itemId = BuiltInRegistries.ITEM.getKey(item).toString();
                                            if (!deposit(source.getServer(), settlement.get().name(), itemId, amount)) {
                                                source.sendSuccess(() -> Component.literal("Settlement stock quantity is full."), false);
                                                return 0;
                                            }
                                            int remaining = amount;
                                            for (ItemStack stack : inventory) {
                                                if (remaining == 0) break;
                                                if (stack.is(item)) {
                                                    int removed = Math.min(remaining, stack.getCount());
                                                    stack.shrink(removed);
                                                    remaining -= removed;
                                                }
                                            }
                                            source.sendSuccess(() -> Component.literal("Deposited " + amount + " " + itemId + " into " + settlement.get().name() + "."), false);
                                            return amount;
                                        })))));
        root.then(Commands.literal("withdraw")
                .then(Commands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .then(Commands.argument("item", ItemArgument.item())
                                .then(Commands.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                            var source = context.getSource();
                                            ServerPlayer player = source.getPlayerOrException();
                                            String name = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "name");
                                            var settlement = SettlementRegistry.get(source.getServer()).find(name);
                                            if (settlement.isEmpty()) {
                                                source.sendSuccess(() -> Component.literal("No settlement with that name exists."), false);
                                                return 0;
                                            }
                                            Item item = ItemArgument.getItem(context, "item").item().value();
                                            String itemId = BuiltInRegistries.ITEM.getKey(item).toString();
                                            int requested = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "amount");
                                            long available = stock(source.getServer(), settlement.get().name()).getOrDefault(itemId, 0L);
                                            if (available == 0) {
                                                source.sendSuccess(() -> Component.literal("The settlement has none of that item."), false);
                                                return 0;
                                            }
                                            int offered = (int) Math.min(requested, available);
                                            ItemStack stack = new ItemStack(item, offered);
                                            player.getInventory().add(stack);
                                            int delivered = offered - stack.getCount();
                                            if (delivered == 0) {
                                                source.sendSuccess(() -> Component.literal("Your inventory has no room for that item."), false);
                                                return 0;
                                            }
                                            int withdrawn = withdraw(source.getServer(), settlement.get().name(), itemId, delivered);
                                            source.sendSuccess(() -> Component.literal("Withdrew " + withdrawn + " " + itemId + " from " + settlement.get().name() + "."), false);
                                            return withdrawn;
                                        })))));
    }
}
