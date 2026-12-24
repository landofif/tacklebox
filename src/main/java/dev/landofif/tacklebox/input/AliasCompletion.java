package dev.landofif.tacklebox.input;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.CommandNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Puts the command aliases in the command tree that chat completes from. Only suggestions, sending is CommandAliases. */
public final class AliasCompletion {
    private AliasCompletion() {}

    /** A copy of {@code commands} with the aliases in it, or {@code commands} itself when there are none. */
    public static <S> CommandDispatcher<S> with(CommandDispatcher<S> commands, List<CommandAliases.Entry> aliases) {
        if (commands == null || aliases == null) {
            return commands;
        }
        Set<String> names = new HashSet<>();
        for (CommandAliases.Entry e : aliases) {
            String name = CommandAliases.clean(e.name);
            if (CommandAliases.works(e) && name.chars().noneMatch(Character::isWhitespace)) {
                names.add(name);
            }
        }
        if (names.isEmpty()) {
            return commands;
        }
        CommandDispatcher<S> out = new CommandDispatcher<>();
        for (CommandNode<S> child : commands.getRoot().getChildren()) {
            if (!names.contains(child.getName())) { // an alias wins over a command of the same name
                out.getRoot().addChild(child);
            }
        }
        for (String name : names) {
            out.register(LiteralArgumentBuilder.<S>literal(name).executes(ctx -> 0)
                    .then(RequiredArgumentBuilder.<S, String>argument("arguments", StringArgumentType.greedyString())
                            .suggests((ctx, builder) -> arguments(commands, aliases, ctx, builder.getStart()))
                            .executes(ctx -> 0)));
        }
        return out;
    }

    /** What the real command suggests here, moved back to where it belongs behind the alias. */
    private static <S> CompletableFuture<Suggestions> arguments(CommandDispatcher<S> commands,
            List<CommandAliases.Entry> aliases, CommandContext<S> ctx, int start) {
        String typed = ctx.getInput();
        int slash = typed.startsWith("/") ? 1 : 0;
        String full = typed.substring(0, slash) + CommandAliases.expand(typed.substring(slash), aliases);
        int moved = full.length() - typed.length();
        StringReader reader = new StringReader(full);
        reader.setCursor(slash);
        return commands.getCompletionSuggestions(commands.parse(reader, ctx.getSource())).thenApply(found -> {
            List<Suggestion> out = new ArrayList<>();
            for (Suggestion s : found.getList()) {
                int from = s.getRange().getStart() - moved;
                int to = s.getRange().getEnd() - moved;
                if (from >= start && to <= typed.length()) {
                    out.add(new Suggestion(StringRange.between(from, to), s.getText(), s.getTooltip()));
                }
            }
            return Suggestions.create(typed, out);
        });
    }
}
