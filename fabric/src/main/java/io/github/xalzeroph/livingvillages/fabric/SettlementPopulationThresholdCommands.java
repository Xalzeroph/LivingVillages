package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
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

public final class SettlementPopulationThresholdCommands {
    private SettlementPopulationThresholdCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("census-below")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .then(Commands.argument("maximum", IntegerArgumentType.integer(0))
                                .executes(context -> {
                                    var source = context.getSource();
                                    int radius = IntegerArgumentType.getInteger(context, "radius");
                                    int maximum = IntegerArgumentType.getInteger(context, "maximum");
                                    var rows = new ArrayList<PopulationRow>();
                                    for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                                        ResourceKey<Level> key = ResourceKey.create(
                                                Registries.DIMENSION, Identifier.parse(settlement.dimension()));
                                        ServerLevel level = source.getServer().getLevel(key);
                                        if (level == null) continue;
                                        AABB bounds = new AABB(settlement.x(), settlement.y(), settlement.z(),
                                                settlement.x() + 1, settlement.y() + 1, settlement.z() + 1)
                                                .inflate(radius);
                                        int population = PopulationCensus.scan(level, bounds).total();
                                        if (population <= maximum) rows.add(new PopulationRow(settlement.name(), population));
                                    }
                                    rows.sort(java.util.Comparator.comparingInt(PopulationRow::population)
                                            .thenComparing(PopulationRow::name, String.CASE_INSENSITIVE_ORDER));
                                    String report = rows.isEmpty() ? "none"
                                            : rows.stream().map(row -> row.name() + "=" + row.population())
                                                    .collect(java.util.stream.Collectors.joining(", "));
                                    source.sendSuccess(() -> Component.literal("Settlements with at most " + maximum
                                            + " loaded villagers within " + radius + " blocks: " + report + "."), false);
                                    return rows.size();
                                }))));
    }

    private record PopulationRow(String name, int population) {}
}
