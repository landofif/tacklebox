package dev.landofif.tacklebox.screen;

import com.google.gson.Gson;
import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.screen.SettingsPages.Page;
import dev.landofif.tacklebox.screen.SettingsPages.Row;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The accent is one flat colour: one row in the settings, and an old settings file with a second colour still loads. */
class AccentIntegrationTest {
    private static List<String> rowNames() {
        List<String> names = new ArrayList<>();
        for (Page p : SettingsPages.build()) {
            for (var t : p.tiles()) {
                for (Row r : t.rows()) {
                    names.add(r.name);
                }
            }
        }
        return names;
    }

    @Test
    void theSettingsHaveOneAccentColour() {
        List<String> names = rowNames();
        assertTrue(names.contains("accent colour"));
        assertFalse(names.contains("accent colour 2"));
    }

    @Test
    void anOldFileWithTwoAccentColoursKeepsTheFirst() {
        TackleboxSettings s = new Gson().fromJson("{\"accent1\": 1193046, \"accent2\": 65433}", TackleboxSettings.class);
        s.sanitize();
        assertEquals(0x123456, s.accent1);
    }

    @Test
    void aNewInstallStartsCyan() {
        assertEquals(0x33CCFF, new TackleboxSettings().accent1);
    }
}
