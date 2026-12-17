package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;

public final class SettlementSurveyCommands {
    private SettlementSurveyCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("survey")
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                                .executes(context -> {
                                    var source = context.getSource();
                                    ServerPlayer player = source.getPlayerOrException();
                                    String name = StringArgumentType.getString(context, "name");
                                    var registry = SettlementRegistry.get(source.getServer());
                                    if (registry.find(name).isPresent()) {
                                        source.sendSuccess(() -> Component.literal(
                                                "A settlement with that name already exists."), false);
                                        return 0;
                                    }
                                    Survey survey = measure(player, IntegerArgumentType.getInteger(context, "radius"));
                                    if (survey == null) {
                                        source.sendSuccess(() -> Component.literal("No loaded villagers were found in range."), false);
                                        return 0;
                                    }
                                    boolean created = registry.register(
                                            name,
                                            player.level().dimension().identifier().toString(),
                                            survey.center());
                                    source.sendSuccess(() -> Component.literal(created
                                            ? "Created settlement " + name + " around " + survey.villagers()
                                                    + " nearby villagers at " + describe(survey.center()) + "."
                                            : "A settlement with that name already exists."), false);
                                    return created ? survey.villagers() : 0;
                                }))));
        root.then(Commands.literal("resurvey")
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                                .executes(context -> {
                                    var source = context.getSource();
                                    ServerPlayer player = source.getPlayerOrException();
                                    String name = StringArgumentType.getString(context, "name");
                                    var registry = SettlementRegistry.get(source.getServer());
                                    var settlement = registry.find(name);
                                    if (settlement.isEmpty()) {
                                        source.sendSuccess(() -> Component.literal("No settlement with that name exists."), false);
                                        return 0;
                                    }
                                    Survey survey = measure(player, IntegerArgumentType.getInteger(context, "radius"));
                                    if (survey == null) {
                                        source.sendSuccess(() -> Component.literal("No loaded villagers were found in range."), false);
                                        return 0;
                                    }
                                    boolean moved = registry.move(
                                            settlement.get().name(),
                                            player.level().dimension().identifier().toString(),
                                            survey.center());
                                    source.sendSuccess(() -> Component.literal(moved
                                            ? "Moved " + settlement.get().name() + " to the center of "
                                                    + survey.villagers() + " nearby villagers at "
                                                    + describe(survey.center()) + "."
                                            : "The settlement anchor could not be moved."), false);
                                    return moved ? survey.villagers() : 0;
                                }))));
    }

    private static Survey measure(ServerPlayer player, int radius) {
        List<Villager> villagers = player.level().getEntitiesOfClass(
                Villager.class, player.getBoundingBox().inflate(radius));
        if (villagers.isEmpty()) return null;
        double x = 0;
        double y = 0;
        double z = 0;
        for (Villager villager : villagers) {
            x += villager.getX();
            y += villager.getY();
            z += villager.getZ();
        }
        double count = villagers.size();
        return new Survey(new BlockPos(
                (int) Math.floor(x / count),
                (int) Math.floor(y / count),
                (int) Math.floor(z / count)), villagers.size());
    }

    private static String describe(BlockPos position) {
        return position.getX() + ", " + position.getY() + ", " + position.getZ();
    }

    private record Survey(BlockPos center, int villagers) {}
}
