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

public final class SettlementCensusComparisonCommands {
    private SettlementCensusComparisonCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("census-compare")
                .then(Commands.argument("first", StringArgumentType.word())
                        .then(Commands.argument("second", StringArgumentType.word())
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                            var source = context.getSource();
                                            var registry = SettlementRegistry.get(source.getServer());
                                            var first = registry.find(StringArgumentType.getString(context, "first"));
                                            var second = registry.find(StringArgumentType.getString(context, "second"));
                                            if (first.isEmpty() || second.isEmpty()) {
                                                source.sendSuccess(() -> Component.literal("Both settlements must exist."), false);
                                                return 0;
                                            }
                                            int radius = IntegerArgumentType.getInteger(context, "radius");
                                            var a = first.get();
                                            var b = second.get();
                                            ResourceKey<Level> firstDimension = ResourceKey.create(
                                                    Registries.DIMENSION, Identifier.parse(a.dimension()));
                                            ResourceKey<Level> secondDimension = ResourceKey.create(
                                                    Registries.DIMENSION, Identifier.parse(b.dimension()));
                                            ServerLevel firstLevel = source.getServer().getLevel(firstDimension);
                                            ServerLevel secondLevel = source.getServer().getLevel(secondDimension);
                                            if (firstLevel == null || secondLevel == null) {
                                                source.sendSuccess(() -> Component.literal("A settlement dimension is unavailable."), false);
                                                return 0;
                                            }
                                            var firstCensus = PopulationCensus.scan(firstLevel, bounds(a.x(), a.y(), a.z(), radius));
                                            var secondCensus = PopulationCensus.scan(secondLevel, bounds(b.x(), b.y(), b.z(), radius));
                                            long difference = firstCensus.total() - secondCensus.total();
                                            String comparison = difference == 0 ? "equal counts"
                                                    : Math.abs(difference) + " more at "
                                                            + (difference > 0 ? a.name() : b.name());
                                            source.sendSuccess(() -> Component.literal(
                                                    a.name() + ": " + firstCensus.describe() + "; "
                                                            + b.name() + ": " + secondCensus.describe()
                                                            + "; difference: " + comparison + "."), false);
                                            return 1;
                                        })))));
    }

    private static AABB bounds(int x, int y, int z, int radius) {
        return new AABB(x, y, z, x + 1, y + 1, z + 1).inflate(radius);
    }
}
