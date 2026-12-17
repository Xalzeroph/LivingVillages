package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Locale;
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

public final class SettlementProfessionCommands {
    private SettlementProfessionCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("census-profession")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .then(Commands.argument("profession", StringArgumentType.word())
                                .then(Commands.argument("minimum", IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                            var source = context.getSource();
                                            int radius = IntegerArgumentType.getInteger(context, "radius");
                                            String profession = StringArgumentType.getString(context, "profession")
                                                    .toLowerCase(Locale.ROOT);
                                            int minimum = IntegerArgumentType.getInteger(context, "minimum");
                                            var rows = new ArrayList<ProfessionRow>();
                                            for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                                                ResourceKey<Level> key = ResourceKey.create(
                                                        Registries.DIMENSION, Identifier.parse(settlement.dimension()));
                                                ServerLevel level = source.getServer().getLevel(key);
                                                if (level == null) continue;
                                                AABB bounds = new AABB(settlement.x(), settlement.y(), settlement.z(),
                                                        settlement.x() + 1, settlement.y() + 1, settlement.z() + 1)
                                                        .inflate(radius);
                                                int count = 0;
                                                for (Villager villager : level.getEntitiesOfClass(Villager.class, bounds)) {
                                                    String id = villager.getVillagerData().profession().unwrapKey()
                                                            .map(value -> value.identifier().toString())
                                                            .orElse("unregistered");
                                                    if (id.equalsIgnoreCase(profession)) count++;
                                                }
                                                if (count >= minimum) rows.add(new ProfessionRow(settlement.name(), count));
                                            }
                                            rows.sort(java.util.Comparator.comparingInt(ProfessionRow::count).reversed()
                                                    .thenComparing(ProfessionRow::name, String.CASE_INSENSITIVE_ORDER));
                                            String report = rows.isEmpty() ? "none"
                                                    : rows.stream().map(row -> row.name() + "=" + row.count())
                                                            .collect(java.util.stream.Collectors.joining(", "));
                                            source.sendSuccess(() -> Component.literal("Settlements with at least "
                                                    + minimum + " " + profession + " villagers within " + radius
                                                    + " blocks: " + report + "."), false);
                                            return rows.size();
                                        })))));
    }

    private record ProfessionRow(String name, int count) {}
}
