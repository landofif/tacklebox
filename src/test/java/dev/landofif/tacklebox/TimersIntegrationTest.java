package dev.landofif.tacklebox;

import dev.landofif.tacklebox.hud.Timers;
import dev.landofif.tacklebox.trigger.Matcher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Real chat lines from luna's logs through the normalizer: only the shop's own restock line gives the title. */
class TimersIntegrationTest {
    @Test
    void restockLineOfTheLogIsARestock() {
        assertTrue(Timers.restockLine(Matcher.normalize("TACKLE SHOP » » Tackle items restocked! Check the Fish Pro Shop to see your selection.")));
    }

    @Test
    void otherLinesOfTheLogAreNot() {
        // the server puts a pack glyph between "a" and the package's name
        assertFalse(Timers.restockLine(Matcher.normalize("VOTE » You received a \uF123 Standard Bait Package")));
        assertFalse(Timers.restockLine(Matcher.normalize("[93]  Wungle44 » TACKLE SHOP » » Tackle items restocked!")));
    }
}
