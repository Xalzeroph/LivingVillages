package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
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
                                    int radius = IntegerArgumentType.getInteger(context, "radius");
                                    var registry = SettlementRegistry.get(source.getServer());
                                    if (registry.find(name).isPresent()) {
                                        source.sendSuccess(() -> Component.literal(
                                                "A settlement with that name already exists."), false);
                                        return 0;
                                    }
                                    var villagers = source.getLevel().getEntitiesOfClass(
                                            Villager.class, player.getBoundingBox().inflate(radius));
                                    if (villagers.isEmpty()) {
                                        source.sendSuccess(() -> Component.literal(
                                                "No loaded villagers were found within " + radius + " blocks."), false);
                                        return 0;
                                    }
                                    double x = 0;
                                    double y = 0;
                                    double z = 0;
                                    for (Villager villager : villagers) {
                                        x += villager.getX();
                                        y += villager.getY();
                                        z += villager.getZ();
                                    }
                                    double count = villagers.size();
                                    BlockPos center = new BlockPos(
                                            (int) Math.floor(x / count),
                                            (int) Math.floor(y / count),
                                            (int) Math.floor(z / count));
                                    boolean created = registry.register(
                                            name,
                                            player.level().dimension().identifier().toString(),
                                            center);
                                    source.sendSuccess(() -> Component.literal(created
                                            ? "Created settlement " + name + " around " + villagers.size()
                                                    + " nearby villagers at " + center.getX() + ", "
                                                    + center.getY() + ", " + center.getZ() + "."
                                            : "A settlement with that name already exists."), false);
                                    return created ? villagers.size() : 0;
                                }))));
    }
}
