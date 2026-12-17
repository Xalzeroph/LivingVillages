package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class SettlementProfessionTotalsCommands {
    private SettlementProfessionTotalsCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("profession-total")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .executes(context -> {
                            var source = context.getSource();
                            int radius = IntegerArgumentType.getInteger(context, "radius");
                            Map<String, Integer> totals = new TreeMap<>();
                            int scannedSettlements = 0;
                            for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                                ResourceKey<Level> key = ResourceKey.create(
                                        Registries.DIMENSION, Identifier.parse(settlement.dimension()));
                                ServerLevel level = source.getServer().getLevel(key);
                                if (level == null) continue;
                                scannedSettlements++;
                                AABB bounds = new AABB(settlement.x(), settlement.y(), settlement.z(),
                                        settlement.x() + 1, settlement.y() + 1, settlement.z() + 1)
                                        .inflate(radius);
                                for (Villager villager : level.getEntitiesOfClass(Villager.class, bounds)) {
                                    String profession = villager.getVillagerData().profession().unwrapKey()
                                            .map(value -> value.identifier().toString())
                                            .orElse("unregistered");
                                    totals.merge(profession, 1, Integer::sum);
                                }
                            }
                            String report = totals.isEmpty() ? "none"
                                    : totals.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue())
                                            .collect(java.util.stream.Collectors.joining(", "));
                            String message = "Villager professions across " + scannedSettlements
                                    + " settlement areas within " + radius + " blocks: " + report + ".";
                            source.sendSuccess(() -> Component.literal(message), false);
                            return totals.values().stream().mapToInt(Integer::intValue).sum();
                        })));
    }
}
