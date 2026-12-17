package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class SettlementInsightsCommands {
    private SettlementInsightsCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("status")
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                                .executes(context -> {
                                    var source = context.getSource();
                                    var settlement = SettlementRegistry.get(source.getServer())
                                            .find(StringArgumentType.getString(context, "name"));
                                    if (settlement.isEmpty()) {
                                        source.sendSuccess(() -> Component.literal("No settlement with that name exists."), false);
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
                                    int radius = IntegerArgumentType.getInteger(context, "radius");
                                    var census = PopulationCensus.scan(level, new AABB(
                                            anchor.x(), anchor.y(), anchor.z(),
                                            anchor.x() + 1, anchor.y() + 1, anchor.z() + 1).inflate(radius));
                                    int stockKinds = SettlementStockCommands.stock(source.getServer(), anchor.name()).size();
                                    String message = anchor.describe() + "; within " + radius + " blocks: "
                                            + census.describe() + "; stored item types: " + stockKinds;
                                    source.sendSuccess(() -> Component.literal(message), false);
                                    return census.total();
                                }))));
    }
}
