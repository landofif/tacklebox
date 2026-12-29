package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.menu.CompendiumLevels;
import dev.landofif.tacklebox.menu.Locations;
import dev.landofif.tacklebox.screen.SettingsPages;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The compendium's Key West item ends with its total xp in the tooltip, and the menu panel's settings are gone without breaking old files. */
class CompendiumLevelsIntegrationTest {
    private static final String PREFIX = " 퀃    ";

    private static TackleboxSettings load(String json) {
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        return s;
    }

    private static Text line(String text) {
        return Text.literal(PREFIX).setStyle(Style.EMPTY.withColor(Formatting.WHITE)).append(Text.literal(text));
    }

    @Test
    void keyWestTooltipGetsTheTotalUnderItsLevel() {
        assertNotNull(Locations.byName("Key West"));

        List<Text> lines = new ArrayList<>(List.of(Text.literal("Key West"), line("Level: [11] (929.25/432K)"), line("Catches: 7,955"),
                line("Runes Discovered: (15/15)")));
        CompendiumLevels.addLine(lines, new CompendiumLevels.Level(11, 929.25));
        assertEquals(5, lines.size());
        assertEquals("total xp: 1.09m/11.03m (9%)", Glyphs.plain(lines.get(2)));
        assertTrue(lines.get(2).getString().startsWith(PREFIX), "the window art goes on around the new line");
        assertEquals("catches: 7,955", Glyphs.plain(lines.get(3)));
    }

    /** luna, 2026-12-29: the tooltip line showed but no number did. It was drawn at the end of drawSlot, behind a check of the menu's title. */
    @Test
    void levelsAreDrawnAfterAllSlotsWithoutATitleCheck() throws IOException {
        String src = Files.readString(FoePlusCompatIntegrationTest.MIXIN.resolve("HandledScreenMixin.java"));
        int at = src.indexOf("private void tacklebox$compendiumLevels(");
        assertTrue(at > 0);
        assertTrue(src.substring(0, at).stripTrailing().endsWith("@Inject(method = \"drawSlots\", at = @At(\"TAIL\"))"));
        assertFalse(src.substring(at, src.indexOf("\n    }\n", at)).contains("itle"));
    }

    @Test
    void theSwitchIsOnAndSurvivesASave() {
        assertTrue(load("{}").compendiumLevels);
        assertFalse(load(new Gson().toJson(load("{\"compendiumLevels\": false}"))).compendiumLevels);
    }

    @Test
    void theMenuPanelIsGoneAndOldSettingsStillLoad() {
        TackleboxSettings s = load("{\"fishMenu\": true, \"menuSize\": 80, \"locationLevels\": {\"biwa\": \"20|1.0\"},"
                + " \"eventState\": {\"title\": \"halloween 2026\"}, \"presetsMenu\": true}");
        assertTrue(s.presetsMenu);
        assertFalse(new Gson().toJson(s).contains("fishMenu"));
        Set<String> rows = SettingsPages.build().stream().flatMap(p -> p.tiles().stream()).flatMap(t -> t.rows().stream()).map(r -> r.name).collect(Collectors.toSet());
        assertFalse(rows.contains("fishonmc menu"));
        assertFalse(rows.contains("menu size"));
        assertTrue(rows.contains("compendium levels"));
        assertTrue(rows.contains("presets screen"));
    }
}
