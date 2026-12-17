package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.villager.Villager;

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
                            var villagers = source.getLevel().getEntitiesOfClass(
                                    Villager.class,
                                    player.getBoundingBox().inflate(radius));
                            Map<String, Integer> professions = new TreeMap<>();
                            int adults = 0;
                            int children = 0;
                            for (Villager villager : villagers) {
                                if (villager.isBaby()) {
                                    children++;
                                } else {
                                    adults++;
                                }
                                String profession = villager.getVillagerData().profession()
                                        .unwrapKey()
                                        .map(key -> key.identifier().toString())
                                        .orElse("unregistered");
                                professions.merge(profession, 1, Integer::sum);
                            }
                            String breakdown = professions.entrySet().stream()
                                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                                    .collect(Collectors.joining(", "));
                            String detail = breakdown.isEmpty() ? "none" : breakdown;
                            String report = "Loaded villagers within " + radius + " blocks: "
                                    + villagers.size() + " (adults: " + adults
                                    + ", children: " + children + "; professions: " + detail + ")";
                            source.sendSuccess(() -> Component.literal(report), false);
                            return villagers.size();
                        }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> settlementCommand() {
        return Commands.literal("settlement")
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
                                    String message = removed
                                            ? "Removed settlement " + name + "."
                                            : "No settlement with that name exists.";
                                    source.sendSuccess(() -> Component.literal(message), false);
                                    return removed ? 1 : 0;
                                })))
                .then(settlementRenameCommand())
                .then(settlementMoveCommand())
                .then(settlementShowCommand())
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
