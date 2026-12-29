package dev.landofif.tacklebox.ui;

import dev.landofif.tacklebox.menu.Locations;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FoeTextTest {
    @Test
    void labelsAreNormalLettersWithACapitalPerPart() {
        assertEquals("Scroll hotbar with wheel", Foe.label("scroll hotbar with wheel"));
        assertEquals("Swing style: On", Foe.label("swing style: on"));
        assertEquals("Tacklebox · Chat boxes", Foe.label("tacklebox · chat boxes"));
        assertEquals("Huds › Server hud", Foe.label("huds › server hud"));
        assertEquals("No words yet. Click + Word to add one.", Foe.label("no words yet. click + word to add one."));
    }

    @Test
    void digitsSymbolsAndCapitalsStay() {
        for (String s : new String[]{"", "✕", "46:59", "4.3K", "/pv 1", "+100 Bite Speed", "$1.25M"}) {
            assertEquals(s, Foe.label(s));
        }
    }

    @Test
    void sentencesOnlyStartWithACapital() {
        assertEquals("Hides lines: the welcome. Off keeps them.", Foe.sentence("hides lines: the welcome. off keeps them.").getString());
        assertEquals("Like rating>=80", Foe.sentence("like rating>=80").getString());
    }

    @Test
    void namesKeepTheirCapitals() {
        assertEquals("XP left", Foe.label("xp left"));
        assertEquals("Hide FOE+ buttons", Foe.label("hide foe+ buttons"));
        assertEquals("The lines FishOnMC prints.", Foe.sentence("the lines fishonmc prints.").getString());
        assertEquals("Joins play.fishonmc.net for +66xp", Foe.sentence("joins play.fishonmc.net for +66xp").getString());
    }

    @Test
    void placesGetTheirCapitals() {
        assertEquals("Bessie · Great Lakes", Foe.label(Locations.titled("bessie · great lakes")));
        assertEquals("To Biwa level 5", Foe.label(Locations.titled("to biwa level 5")));
        assertEquals("anywhere", Locations.titled("anywhere"));
    }
}
