package dev.landofif.tacklebox.input;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class AliasCompletionTest {
    private final CommandDispatcher<Object> server = new CommandDispatcher<>();
    /** The inputs the server was asked to complete. */
    private final List<String> asked = new ArrayList<>();

    @BeforeEach
    void commands() {
        server.register(LiteralArgumentBuilder.literal("sellall")
                .then(LiteralArgumentBuilder.literal("bait").then(LiteralArgumentBuilder.literal("confirm")))
                .then(LiteralArgumentBuilder.literal("fish")));
        server.register(LiteralArgumentBuilder.literal("spawn"));
        // like a plugin command: one free argument, completed by the server from the whole line
        server.register(LiteralArgumentBuilder.literal("msg")
                .then(RequiredArgumentBuilder.argument("args", StringArgumentType.greedyString()).suggests((ctx, b) -> {
                    asked.add(ctx.getInput());
                    var last = b.createOffset(ctx.getInput().lastIndexOf(' ') + 1);
                    return last.suggest("luna").suggest("lofi").buildFuture();
                })));
    }

    private static CommandAliases.Entry alias(String name, String command, boolean enabled) {
        CommandAliases.Entry e = new CommandAliases.Entry();
        e.name = name;
        e.command = command;
        e.enabled = enabled;
        return e;
    }

    /** The whole lines tab would put in the chat field. */
    private List<String> complete(String typed, CommandAliases.Entry... aliases) {
        CommandDispatcher<Object> all = AliasCompletion.with(server, List.of(aliases));
        StringReader reader = new StringReader(typed);
        reader.skip();
        return all.getCompletionSuggestions(all.parse(reader, new Object())).join().getList().stream()
                .map(s -> s.apply(typed)).toList();
    }

    @Test
    void namesCompleteNextToTheRealCommands() {
        assertEquals(List.of("/sb", "/sellall", "/spawn"), complete("/s", alias("/sb", "/sellall bait", true)));
    }

    @Test
    void argumentsCompleteLikeTheRealCommand() {
        assertEquals(List.of("/sb confirm"), complete("/sb ", alias("sb", "sellall bait", true)));
        assertEquals(List.of("/sb confirm"), complete("/sb co", alias("sb", "sellall bait", true)));
        assertEquals(List.of("/sell fish"), complete("/sell f", alias("sell", "sellall", true)));
        assertEquals(List.of(), complete("/sb x", alias("sb", "sellall bait", true)));
    }

    @Test
    void theServerIsAskedAboutTheRealCommand() {
        assertEquals(List.of("/m hi lofi", "/m hi luna"), complete("/m hi l", alias("m", "msg", true)));
        assertEquals(List.of("/msg hi l"), asked);
    }

    @Test
    void anAliasHidesACommandOfTheSameName() {
        assertEquals(List.of("/spawn confirm"), complete("/spawn ", alias("spawn", "sellall bait", true)));
    }

    @Test
    void disabledAndUnusableAliasesAreNotOffered() {
        CommandAliases.Entry[] none = {alias("sb", "sellall bait", false), alias("sc", " ", true), alias("s d", "spawn", true)};
        assertEquals(List.of("/sellall", "/spawn"), complete("/s", none));
        assertSame(server, AliasCompletion.with(server, List.of(none)));
    }

    @Test
    void theRealCommandTreeIsLeftAlone() {
        AliasCompletion.with(server, List.of(alias("sb", "sellall", true), alias("spawn", "sellall", true)));
        assertEquals(3, server.getRoot().getChildren().size());
        assertEquals(0, server.getRoot().getChild("spawn").getChildren().size());
    }
}
