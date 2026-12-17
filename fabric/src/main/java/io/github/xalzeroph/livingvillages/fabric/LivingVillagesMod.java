package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.villager.Villager;

public final class LivingVillagesMod implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("livingvillages")
                        .then(Commands.literal("population")
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                            var source = context.getSource();
                                            var player = source.getPlayerOrException();
                                            int radius = IntegerArgumentType.getInteger(context, "radius");
                                            int population = source.getLevel()
                                                    .getEntitiesOfClass(
                                                            Villager.class,
                                                            player.getBoundingBox().inflate(radius))
                                                    .size();
                                            source.sendSuccess(
                                                    () -> Component.literal(
                                                            "Loaded villagers within " + radius + " blocks: "
                                                                    + population),
                                                    false);
                                            return population;
                                        })))));
    }
}
