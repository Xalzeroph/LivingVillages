package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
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
                                    ServerLevel level = level(source, anchor.dimension());
                                    if (level == null) {
                                        source.sendSuccess(() -> Component.literal("The settlement dimension is unavailable."), false);
                                        return 0;
                                    }
                                    int radius = IntegerArgumentType.getInteger(context, "radius");
                                    var census = PopulationCensus.scan(level, bounds(anchor.x(), anchor.y(), anchor.z(), radius));
                                    int stockKinds = SettlementStockCommands.stock(source.getServer(), anchor.name()).size();
                                    source.sendSuccess(() -> Component.literal(anchor.describe() + "; within " + radius
                                            + " blocks: " + census.describe() + "; stored item types: " + stockKinds), false);
                                    return census.total();
                                }))));
        root.then(Commands.literal("census-rank")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .executes(context -> {
                            var source = context.getSource();
                            int radius = IntegerArgumentType.getInteger(context, "radius");
                            var rows = new ArrayList<CensusRow>();
                            for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                                ServerLevel level = level(source, settlement.dimension());
                                if (level == null) continue;
                                var census = PopulationCensus.scan(
                                        level, bounds(settlement.x(), settlement.y(), settlement.z(), radius));
                                rows.add(new CensusRow(settlement.name(), census.total()));
                            }
                            rows.sort(java.util.Comparator.comparingInt(CensusRow::population).reversed()
                                    .thenComparing(CensusRow::name, String.CASE_INSENSITIVE_ORDER));
                            String report = rows.isEmpty() ? "No settlements have an available dimension."
                                    : rows.stream().map(row -> row.name() + "=" + row.population())
                                            .collect(java.util.stream.Collectors.joining(", "));
                            source.sendSuccess(() -> Component.literal(
                                    "Settlement population ranking within " + radius + " blocks: " + report), false);
                            return rows.size();
                        })));
        root.then(Commands.literal("census-total")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .executes(context -> {
                            var source = context.getSource();
                            int radius = IntegerArgumentType.getInteger(context, "radius");
                            int settlements = 0;
                            int total = 0;
                            int adults = 0;
                            int children = 0;
                            for (var anchor : SettlementRegistry.get(source.getServer()).settlements()) {
                                ServerLevel level = level(source, anchor.dimension());
                                if (level == null) continue;
                                var census = PopulationCensus.scan(
                                        level, bounds(anchor.x(), anchor.y(), anchor.z(), radius));
                                settlements++;
                                total += census.total();
                                adults += census.adults();
                                children += census.children();
                            }
                            int finalSettlements = settlements;
                            int finalTotal = total;
                            int finalAdults = adults;
                            int finalChildren = children;
                            source.sendSuccess(() -> Component.literal("Across " + finalSettlements
                                    + " settlements within " + radius + " blocks: " + finalTotal
                                    + " villagers (adults: " + finalAdults + ", children: " + finalChildren + ")."), false);
                            return total;
                        })));
    }

    private static ServerLevel level(CommandSourceStack source, String dimension) {
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, Identifier.parse(dimension));
        return source.getServer().getLevel(key);
    }

    private static AABB bounds(int x, int y, int z, int radius) {
        return new AABB(x, y, z, x + 1, y + 1, z + 1).inflate(radius);
    }

    private record CensusRow(String name, int population) {}
}
