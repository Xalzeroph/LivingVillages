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

public final class SettlementDashboardCommands {
    private SettlementDashboardCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("dashboard")
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .executes(context -> {
                            var source = context.getSource();
                            int radius = IntegerArgumentType.getInteger(context, "radius");
                            var rows = new ArrayList<String>();
                            for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                                ResourceKey<Level> key = ResourceKey.create(
                                        Registries.DIMENSION, Identifier.parse(settlement.dimension()));
                                ServerLevel level = source.getServer().getLevel(key);
                                var stock = SettlementStockCommands.stock(source.getServer(), settlement.name());
                                long units = stock.values().stream().mapToLong(Long::longValue).sum();
                                if (level == null) {
                                    rows.add(settlement.name() + " [" + settlement.dimension()
                                            + " @ " + settlement.x() + ", " + settlement.y() + ", "
                                            + settlement.z() + "]: dimension unavailable; stock "
                                            + stock.size() + " types/" + units + " units");
                                    continue;
                                }
                                AABB bounds = new AABB(settlement.x(), settlement.y(), settlement.z(),
                                        settlement.x() + 1, settlement.y() + 1, settlement.z() + 1)
                                        .inflate(radius);
                                var census = PopulationCensus.scan(level, bounds);
                                rows.add(settlement.name() + " [" + settlement.dimension()
                                        + " @ " + settlement.x() + ", " + settlement.y() + ", " + settlement.z()
                                        + "]: " + census.total() + " villagers; stock "
                                        + stock.size() + " types/" + units + " units");
                            }
                            rows.sort(String.CASE_INSENSITIVE_ORDER);
                            String report = rows.isEmpty() ? "no settlements are registered"
                                    : String.join("; ", rows);
                            String message = "Settlement dashboard within " + radius + " blocks: " + report;
                            source.sendSuccess(() -> Component.literal(message), false);
                            return rows.size();
                        })));
    }
}
