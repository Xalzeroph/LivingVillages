package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class SettlementHomeCommands extends SavedData {
    private static final Codec<SettlementHomeCommands> CODEC = Codec.unboundedMap(Codec.STRING, Codec.STRING)
            .xmap(SettlementHomeCommands::new, data -> data.homes);
    private static final SavedDataType<SettlementHomeCommands> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("livingvillages", "player_settlement_homes"),
            SettlementHomeCommands::new,
            CODEC,
            null);

    private final Map<String, String> homes = new HashMap<>();

    private SettlementHomeCommands() {}

    private SettlementHomeCommands(Map<String, String> saved) {
        homes.putAll(saved);
    }

    private static SettlementHomeCommands get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static void renameSettlement(MinecraftServer server, String currentName, String newName) {
        SettlementHomeCommands data = get(server);
        boolean changed = false;
        for (var entry : data.homes.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(currentName)) {
                entry.setValue(newName);
                changed = true;
            }
        }
        if (changed) data.setDirty();
    }

    public static void removeSettlement(MinecraftServer server, String name) {
        SettlementHomeCommands data = get(server);
        if (data.homes.values().removeIf(home -> home.equalsIgnoreCase(name))) data.setDirty();
    }

    public static void register(com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("home")
                .executes(context -> {
                    var source = context.getSource();
                    ServerPlayer player = source.getPlayerOrException();
                    String name = get(source.getServer()).homes.get(player.getUUID().toString());
                    if (name == null) {
                        source.sendSuccess(() -> Component.literal("You have not selected a settlement home."), false);
                        return 0;
                    }
                    return travel(source, player, name);
                })
                .then(Commands.literal("set")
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
                                    SettlementHomeCommands data = get(source.getServer());
                                    data.homes.put(player.getUUID().toString(), settlement.get().name());
                                    data.setDirty();
                                    source.sendSuccess(() -> Component.literal(
                                            settlement.get().name() + " is now your settlement home."), false);
                                    return 1;
                                })))
                .then(Commands.literal("clear")
                        .executes(context -> {
                            var source = context.getSource();
                            ServerPlayer player = source.getPlayerOrException();
                            SettlementHomeCommands data = get(source.getServer());
                            boolean removed = data.homes.remove(player.getUUID().toString()) != null;
                            if (removed) data.setDirty();
                            source.sendSuccess(() -> Component.literal(
                                    removed ? "Settlement home cleared." : "You have no settlement home."), false);
                            return removed ? 1 : 0;
                        })));
    }

    private static int travel(CommandSourceStack source, ServerPlayer player, String name) {
        var settlement = SettlementRegistry.get(source.getServer()).find(name);
        if (settlement.isEmpty()) {
            source.sendSuccess(() -> Component.literal("Your saved settlement home no longer exists."), false);
            return 0;
        }
        var anchor = settlement.get();
        ResourceKey<Level> dimension = ResourceKey.create(
                Registries.DIMENSION, Identifier.parse(anchor.dimension()));
        ServerLevel level = source.getServer().getLevel(dimension);
        if (level == null) {
            source.sendSuccess(() -> Component.literal("The settlement dimension is unavailable."), false);
            return 0;
        }
        boolean moved = player.teleportTo(
                level, anchor.x() + 0.5, anchor.y(), anchor.z() + 0.5,
                java.util.Set.of(), player.getYRot(), player.getXRot(), false);
        source.sendSuccess(() -> Component.literal(
                moved ? "Returned to settlement home " + anchor.name() + "."
                        : "Could not travel to settlement home " + anchor.name() + "."), false);
        return moved ? 1 : 0;
    }
}
