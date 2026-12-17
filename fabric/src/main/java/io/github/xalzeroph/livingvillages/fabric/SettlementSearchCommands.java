package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SettlementSearchCommands {
    private SettlementSearchCommands() {}

    public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("search")
                .then(Commands.argument("query", StringArgumentType.greedyString())
                        .executes(context -> {
                            var source = context.getSource();
                            String query = StringArgumentType.getString(context, "query")
                                    .toLowerCase(Locale.ROOT);
                            var matches = SettlementRegistry.get(source.getServer()).settlements().stream()
                                    .filter(settlement -> settlement.name().toLowerCase(Locale.ROOT).contains(query))
                                    .map(SettlementRegistry.Settlement::describe)
                                    .collect(Collectors.joining(", "));
                            String message = matches.isEmpty()
                                    ? "No settlements match: " + query + "."
                                    : "Matching settlements: " + matches;
                            source.sendSuccess(() -> Component.literal(message), false);
                            return matches.isEmpty() ? 0 : 1;
                        })));
    }
}
