package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class LivingVillagesMod implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("livingvillages")
                        .then(populationCommand())
                        .then(settlementCommand())));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> populationCommand() {
        return Commands.literal("population")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .executes(context -> {
                            var source = context.getSource();
                            var player = source.getPlayerOrException();
                            int radius = IntegerArgumentType.getInteger(context, "radius");
                            var result = PopulationCensus.scan(
                                    source.getLevel(),
                                    player.getBoundingBox().inflate(radius));
                            String report = "Loaded villagers within " + radius
                                    + " blocks: " + result.describe();
                            source.sendSuccess(() -> Component.literal(report), false);
                            return result.total();
                        }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> settlementCommand() {
        var command = Commands.literal("settlement")
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(context -> {
                                    var source = context.getSource();
                                    var player = source.getPlayerOrException();
                                    String name = StringArgumentType.getString(context, "name");
                                    SettlementRegistry settlements = SettlementRegistry.get(source.getServer());
                                    boolean created = settlements.register(
                                            name,
                                            player.level().dimension().identifier().toString(),
                                            player.blockPosition());
                                    String message = created
                                            ? "Registered settlement " + name + " at your position."
                                            : "A settlement with that name already exists.";
                                    source.sendSuccess(() -> Component.literal(message), false);
                                    return created ? 1 : 0;
                                })))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(context -> {
                                    var source = context.getSource();
                                    String name = StringArgumentType.getString(context, "name");
                                    boolean removed = SettlementRegistry.get(source.getServer())
                                            .unregister(name);
                            if (removed) SettlementHomeCommands.removeSettlement(source.getServer(), name);
                                    String message = removed
                                            ? "Removed settlement " + name + "."
                                            : "No settlement with that name exists.";
                                    source.sendSuccess(() -> Component.literal(message), false);
                                    return removed ? 1 : 0;
                                })))
                .then(settlementRenameCommand())
                .then(settlementMoveCommand())
                .then(settlementShowCommand())
                .then(settlementCensusCommand())
                .then(settlementNearbyCommand())
                .then(settlementVisitCommand())
                .then(Commands.literal("list")
                        .executes(context -> {
                            var source = context.getSource();
                            String settlements = SettlementRegistry.get(source.getServer())
                                    .settlements()
                                    .stream()
                                    .map(SettlementRegistry.Settlement::describe)
                                    .collect(Collectors.joining(", "));
                            String message = settlements.isEmpty()
                                    ? "No settlements have been registered."
                                    : "Registered settlements: " + settlements;
                            source.sendSuccess(() -> Component.literal(message), false);
                            return 1;
                        }));
        SettlementStockCommands.register(command);
        SettlementStockCountCommands.register(command);
        SettlementChestDepositCommands.register(command);
        SettlementChestWithdrawalCommands.register(command);
        SettlementBulkWithdrawalCommands.register(command);
        SettlementBulkDepositCommands.register(command);
        SettlementStockTransferCommands.register(command);
        SettlementStockBulkTransferCommands.register(command);
        SettlementHomeCommands.register(command);
        SettlementNearestCommands.register(command);
        SettlementDistanceCommands.register(command);
        SettlementDimensionCommands.register(command);
        SettlementSearchCommands.register(command);
        SettlementCensusAllCommands.register(command);
        SettlementCensusComparisonCommands.register(command);
        SettlementSurveyCommands.register(command);
        SettlementInsightsCommands.register(command);
        SettlementStockOverviewCommands.register(command);
        SettlementStockRankingCommands.register(command);
        SettlementStockThresholdCommands.register(command);
        SettlementPopulationThresholdCommands.register(command);
        SettlementProfessionCommands.register(command);
        SettlementProfessionTotalsCommands.register(command);
        SettlementStockKindsCommands.register(command);
        SettlementDashboardCommands.register(command);
        return command;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> settlementCensusCommand() {
        return Commands.literal("census")
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                                .executes(context -> {
                                    var source = context.getSource();
                                    String name = StringArgumentType.getString(context, "name");
                                    int radius = IntegerArgumentType.getInteger(context, "radius");
                                    var settlement = SettlementRegistry.get(source.getServer()).find(name);
                                    if (settlement.isEmpty()) {
                                        source.sendSuccess(
                                                () -> Component.literal("No settlement with that name exists."),
                                                false);
                                        return 0;
                                    }
                                    var anchor = settlement.get();
                                    ResourceKey<Level> dimension = ResourceKey.create(
                                            Registries.DIMENSION,
                                            Identifier.parse(anchor.dimension()));
                                    ServerLevel level = source.getServer().getLevel(dimension);
                                    if (level == null) {
                                        source.sendSuccess(
                                                () -> Component.literal("The settlement dimension is unavailable."),
                                                false);
                                        return 0;
                                    }
                                    AABB bounds = new AABB(
                                            anchor.x(), anchor.y(), anchor.z(),
                                            anchor.x() + 1, anchor.y() + 1, anchor.z() + 1)
                                            .inflate(radius);
                                    var result = PopulationCensus.scan(level, bounds);
                                    String report = "Census for " + anchor.name() + " within "
                                            + radius + " blocks: " + result.describe();
                                    source.sendSuccess(() -> Component.literal(report), false);
                                    return result.total();
                                })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> settlementNearbyCommand() {
        return Commands.literal("nearby")
                .then(Commands.argument("radius", IntegerArgumentType.integer(0))
                        .executes(context -> {
                            var source = context.getSource();
                            var player = source.getPlayerOrException();
                            int radius = IntegerArgumentType.getInteger(context, "radius");
                            long radiusSquared = (long) radius * radius;
                            String dimension = player.level().dimension().identifier().toString();
                            var origin = player.blockPosition();
                            var matches = new java.util.ArrayList<java.util.Map.Entry<SettlementRegistry.Settlement, Double>>();
                            for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                                if (!settlement.dimension().equals(dimension)) continue;
                                double dx = (double) settlement.x() - origin.getX();
                                double dy = (double) settlement.y() - origin.getY();
                                double dz = (double) settlement.z() - origin.getZ();
                                double distanceSquared = dx * dx + dy * dy + dz * dz;
                                if (distanceSquared <= radiusSquared) {
                                    matches.add(java.util.Map.entry(settlement, distanceSquared));
                                }
                            }
                            matches.sort(java.util.Map.Entry.comparingByValue());
                            String nearby = matches.stream()
                                    .map(entry -> entry.getKey().name() + " ("
                                            + Math.round(Math.sqrt(entry.getValue())) + " blocks)")
                                    .collect(Collectors.joining(", "));
                            String message = matches.isEmpty()
                                    ? "No settlements within " + radius + " blocks."
                                    : "Nearby settlements: " + nearby;
                            int count = matches.size();
                            source.sendSuccess(() -> Component.literal(message), false);
                            return count;
                        }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> settlementVisitCommand() {
        return Commands.literal("visit")
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(context -> {
                            var source = context.getSource();
                            var player = source.getPlayerOrException();
                            String name = StringArgumentType.getString(context, "name");
                            var settlement = SettlementRegistry.get(source.getServer()).find(name);
                            if (settlement.isEmpty()) {
                                source.sendSuccess(
                                        () -> Component.literal("No settlement with that name exists."),
                                        false);
                                return 0;
                            }
                            var anchor = settlement.get();
                            ResourceKey<Level> dimension = ResourceKey.create(
                                    Registries.DIMENSION,
                                    Identifier.parse(anchor.dimension()));
                            ServerLevel level = source.getServer().getLevel(dimension);
                            if (level == null) {
                                source.sendSuccess(
                                        () -> Component.literal("The settlement dimension is unavailable."),
                                        false);
                                return 0;
                            }
                            boolean moved = player.teleportTo(
                                    level,
                                    anchor.x() + 0.5,
                                    anchor.y(),
                                    anchor.z() + 0.5,
                                    Set.of(),
                                    player.getYRot(),
                                    player.getXRot(),
                                    false);
                            String message = moved
                                    ? "Travelled to settlement " + anchor.name() + "."
                                    : "Could not travel to settlement " + anchor.name() + ".";
                            source.sendSuccess(() -> Component.literal(message), false);
                            return moved ? 1 : 0;
                        }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> settlementMoveCommand() {
        return Commands.literal("move")
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(context -> {
                            var source = context.getSource();
                            var player = source.getPlayerOrException();
                            String name = StringArgumentType.getString(context, "name");
                            boolean moved = SettlementRegistry.get(source.getServer())
                                    .move(
                                            name,
                                            player.level().dimension().identifier().toString(),
                                            player.blockPosition());
                            String message = moved
                                    ? "Moved settlement " + name + " to your position."
                                    : "No settlement with that name exists.";
                            source.sendSuccess(() -> Component.literal(message), false);
                            return moved ? 1 : 0;
                        }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> settlementRenameCommand() {
        return Commands.literal("rename")
                .then(Commands.argument("currentName", StringArgumentType.word())
                        .then(Commands.argument("newName", StringArgumentType.word())
                                .executes(context -> {
                                    var source = context.getSource();
                                    String currentName = StringArgumentType.getString(context, "currentName");
                                    String newName = StringArgumentType.getString(context, "newName");
                                    boolean renamed = SettlementRegistry.get(source.getServer())
                                            .rename(currentName, newName);
                                    if (renamed) SettlementHomeCommands.renameSettlement(source.getServer(), currentName, newName);
                                    String message = renamed
                                            ? "Renamed settlement " + currentName + " to " + newName + "."
                                            : "Settlement could not be renamed; check both names.";
                                    source.sendSuccess(() -> Component.literal(message), false);
                                    return renamed ? 1 : 0;
                                })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> settlementShowCommand() {
        return Commands.literal("show")
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(context -> {
                            var source = context.getSource();
                            String name = StringArgumentType.getString(context, "name");
                            var settlement = SettlementRegistry.get(source.getServer()).find(name);
                            String message = settlement
                                    .map(SettlementRegistry.Settlement::describe)
                                    .orElse("No settlement with that name exists.");
                            source.sendSuccess(() -> Component.literal(message), false);
                            return settlement.isPresent() ? 1 : 0;
                        }));
    }
}
