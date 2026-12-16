package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.display.PetHiding;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** From saved settings to whether a pet follower and a hologram stand are drawn. */
class HidePetsIntegrationTest {
    private static TackleboxSettings load(String json) {
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        return s;
    }

    private static boolean petHidden(TackleboxSettings s) {
        return PetHiding.hides(s.hidePets, true, true, true);
    }

    private static boolean hologramHidden(TackleboxSettings s) {
        return PetHiding.hides(s.hidePets, true, true, false);
    }

    @Test
    void oldSettingsShowPets() {
        TackleboxSettings s = load("{\"hideArmor\": true}");
        assertFalse(s.hidePets);
        assertFalse(petHidden(s));
    }

    @Test
    void savedChoiceRoundTripsAndKeepsHolograms() {
        TackleboxSettings s = load(new Gson().toJson(load("{\"hidePets\": true}")));
        assertTrue(s.hidePets);
        assertTrue(petHidden(s));
        assertFalse(hologramHidden(s));
    }
}
