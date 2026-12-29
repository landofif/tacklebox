package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.screen.SettingsPages;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tackle shop marks from the setting to the screen hook. */
class TackleShopIntegrationTest {
    private static TackleboxSettings load(String json) {
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        return s;
    }

    @Test
    void theSwitchIsOnSavedAndInTheSettingsScreen() {
        assertTrue(load("{}").tackleShopMarks);
        assertFalse(load(new Gson().toJson(load("{\"tackleShopMarks\": false}"))).tackleShopMarks);
        assertTrue(SettingsPages.build().stream().flatMap(p -> p.tiles().stream()).flatMap(t -> t.rows().stream())
                .anyMatch(r -> r.name.equals("tackle shop marks")));
    }

    @Test
    void theSquareIsDrawnBeforeTheItemsAndOnlyWhenSwitchedOn() throws IOException {
        String src = Files.readString(FoePlusCompatIntegrationTest.MIXIN.resolve("HandledScreenMixin.java"));
        int at = src.indexOf("private void tacklebox$tackleShopMarks(");
        assertTrue(at > 0);
        assertTrue(src.substring(0, at).stripTrailing().endsWith("@Inject(method = \"drawSlots\", at = @At(\"HEAD\"))"));
        String body = src.substring(at, src.indexOf("\n    }\n", at));
        assertTrue(body.contains("!TackleboxSettings.get().tackleShopMarks"));
        assertTrue(body.contains("ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, TackleShop.MARK)"));
    }
}
