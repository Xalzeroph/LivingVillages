package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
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
                                                    + ", children: " + children + "; professions: "
                                                    + detail + ")";
                                            source.sendSuccess(() -> Component.literal(report), false);
                                            return villagers.size();
                                        })))));
    }
}
