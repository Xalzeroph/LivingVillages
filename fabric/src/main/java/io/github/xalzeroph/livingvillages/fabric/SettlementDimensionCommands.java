package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SettlementDimensionCommands {
    private SettlementDimensionCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("in-dimension")
                .then(Commands.argument("dimension", StringArgumentType.word())
                        .executes(context -> {
                            var source = context.getSource();
                            String dimension = StringArgumentType.getString(context, "dimension");
                            var matches = SettlementRegistry.get(source.getServer()).settlements().stream()
                                    .filter(settlement -> settlement.dimension().equalsIgnoreCase(dimension))
                                    .map(SettlementRegistry.Settlement::describe)
                                    .collect(Collectors.joining(", "));
                            String message = matches.isEmpty()
                                    ? "No settlements are registered in " + dimension + "."
                                    : "Settlements in " + dimension + ": " + matches;
                            source.sendSuccess(() -> Component.literal(message), false);
                            return matches.isEmpty() ? 0 : 1;
                        })));
        root.then(Commands.literal("dimensions")
                .executes(context -> {
                    Map<String, Long> counts = new TreeMap<>();
                    SettlementRegistry.get(context.getSource().getServer()).settlements()
                            .forEach(settlement -> counts.merge(settlement.dimension(), 1L, Long::sum));
                    String report = counts.isEmpty() ? "no settlements are registered"
                            : counts.entrySet().stream()
                                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                                    .collect(Collectors.joining(", "));
                    context.getSource().sendSuccess(
                            () -> Component.literal("Settlement counts by dimension: " + report + "."), false);
                    return counts.size();
                }));
    }
}
