package dev.landofif.tacklebox;

import com.google.gson.Gson;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.landofif.tacklebox.input.AliasCompletion;
import dev.landofif.tacklebox.input.CommandAliases;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Aliases saved in settings.json come back through load and sanitize and expand, even when the file is damaged. */
class CommandAliasIntegrationTest {
    @Test
    void savedAliasesSurviveALoadAndExpand() {
        String json = """
                {"aliases": [null, {"name": "sb", "command": "/sellall bait"}, {"name": null, "command": null}]}
                """;
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        assertEquals(2, s.aliases.size());
        assertEquals("sellall bait 5", CommandAliases.expand("sb 5", s.aliases));
        assertEquals("pv 1", CommandAliases.expand("pv 1", s.aliases));
    }

    @Test
    void savedAliasesCompleteAndAnEditCountsRightAway() {
        TackleboxSettings s = new Gson().fromJson("{\"aliases\": [{\"name\": \"/sb\", \"command\": \"/sellall bait\"}]}", TackleboxSettings.class);
        s.sanitize();
        CommandDispatcher<Object> server = new CommandDispatcher<>();
        server.register(LiteralArgumentBuilder.literal("sellall").then(LiteralArgumentBuilder.literal("bait")
                .then(LiteralArgumentBuilder.literal("confirm"))));
        assertEquals("/sb confirm", firstCompletion(AliasCompletion.with(server, s.aliases), "/sb c"));
        s.aliases.get(0).name = "bb";
        assertEquals("/bb", firstCompletion(AliasCompletion.with(server, s.aliases), "/b"));
    }

    private static String firstCompletion(CommandDispatcher<Object> commands, String typed) {
        StringReader reader = new StringReader(typed);
        reader.skip();
        return commands.getCompletionSuggestions(commands.parse(reader, new Object())).join().getList().get(0).apply(typed);
    }
}
