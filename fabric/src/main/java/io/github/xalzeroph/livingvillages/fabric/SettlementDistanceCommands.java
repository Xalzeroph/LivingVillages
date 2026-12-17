package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SettlementDistanceCommands {
    private SettlementDistanceCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("distance")
                .then(Commands.argument("first", StringArgumentType.word())
                        .then(Commands.argument("second", StringArgumentType.word())
                                .executes(context -> {
                                    var source = context.getSource();
                                    var settlements = SettlementRegistry.get(source.getServer());
                                    String firstName = StringArgumentType.getString(context, "first");
                                    String secondName = StringArgumentType.getString(context, "second");
                                    var first = settlements.find(firstName);
                                    var second = settlements.find(secondName);
                                    if (first.isEmpty() || second.isEmpty()) {
                                        source.sendSuccess(() -> Component.literal("Both settlements must exist."), false);
                                        return 0;
                                    }
                                    var a = first.get();
                                    var b = second.get();
                                    if (!a.dimension().equals(b.dimension())) {
                                        source.sendSuccess(() -> Component.literal(
                                                "Distance is unavailable because the settlements are in different dimensions."), false);
                                        return 0;
                                    }
                                    double dx = (double) a.x() - b.x();
                                    double dy = (double) a.y() - b.y();
                                    double dz = (double) a.z() - b.z();
                                    long distance = Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
                                    source.sendSuccess(() -> Component.literal(
                                            "Distance between " + a.name() + " and " + b.name() + ": "
                                                    + distance + " blocks."), false);
                                    return 1;
                                }))));
    }
}
