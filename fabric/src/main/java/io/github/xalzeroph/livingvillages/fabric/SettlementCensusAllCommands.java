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

public final class SettlementCensusAllCommands {
    private SettlementCensusAllCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("census-all")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .executes(context -> {
                            var source = context.getSource();
                            int radius = IntegerArgumentType.getInteger(context, "radius");
                            var reports = new ArrayList<String>();
                            for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                                ResourceKey<Level> dimension = ResourceKey.create(
                                        Registries.DIMENSION, Identifier.parse(settlement.dimension()));
                                ServerLevel level = source.getServer().getLevel(dimension);
                                if (level == null) {
                                    reports.add(settlement.name() + ": dimension unavailable");
                                    continue;
                                }
                                AABB bounds = new AABB(
                                        settlement.x(), settlement.y(), settlement.z(),
                                        settlement.x() + 1, settlement.y() + 1, settlement.z() + 1)
                                        .inflate(radius);
                                var census = PopulationCensus.scan(level, bounds);
                                reports.add(settlement.name() + ": " + census.describe());
                            }
                            String message = reports.isEmpty()
                                    ? "No settlements have been registered."
                                    : "Census within " + radius + " blocks: "
                                            + String.join("; ", reports);
                            source.sendSuccess(() -> Component.literal(message), false);
                            return reports.size();
                        })));
    }
}
