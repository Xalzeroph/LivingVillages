package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class SettlementNearestCommands {
    private SettlementNearestCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("nearest")
                .executes(context -> {
                    var source = context.getSource();
                    ServerPlayer player = source.getPlayerOrException();
                    String dimension = player.level().dimension().identifier().toString();
                    var position = player.position();
                    SettlementRegistry.Settlement nearest = null;
                    double distanceSquared = Double.POSITIVE_INFINITY;
                    for (var settlement : SettlementRegistry.get(source.getServer()).settlements()) {
                        if (!settlement.dimension().equals(dimension)) continue;
                        double dx = settlement.x() + 0.5 - position.x;
                        double dz = settlement.z() + 0.5 - position.z;
                        double candidate = dx * dx + dz * dz;
                        if (candidate < distanceSquared) {
                            nearest = settlement;
                            distanceSquared = candidate;
                        }
                    }
                    if (nearest == null) {
                        source.sendSuccess(() -> Component.literal("No settlements are registered in this dimension."), false);
                        return 0;
                    }
                    String name = nearest.name();
                    long distance = Math.round(Math.sqrt(distanceSquared));
                    source.sendSuccess(() -> Component.literal(
                            "Nearest settlement: " + name + " (" + distance + " blocks away)."), false);
                    return 1;
                }));
    }
}
