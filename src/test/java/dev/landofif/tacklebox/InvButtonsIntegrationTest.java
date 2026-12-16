package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.input.InvButtons;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Command buttons through a save: added in the editor, dragged in the inventory, read back after a restart. */
class InvButtonsIntegrationTest {
    @Test
    void oldSettingsGetThemOffAndEmpty() {
        TackleboxSettings old = new Gson().fromJson("{\"invButtonList\":null}", TackleboxSettings.class);
        old.sanitize();
        assertFalse(old.invButtons);
        assertTrue(old.invButtonList.isEmpty());
    }

    @Test
    void buttonsAndTheirPlacesSurviveASave() {
        TackleboxSettings s = new TackleboxSettings();
        s.sanitize();
        s.invButtons = true;
        for (int i = 0; i < 3; i++) {
            InvButtons.Entry e = new InvButtons.Entry();
            e.label = "p" + (i + 1);
            e.command = "/pv " + (i + 1);
            s.invButtonList.add(e);
        }
        // what a drag in the inventory does: lay them out, drop the third on the top edge
        var spots = InvButtons.spots(152, 52, 176, 166, 480, 270, true);
        var placed = InvButtons.place(s.invButtonList, spots);
        var top = spots.stream().filter(sp -> sp.id() == 102).findFirst().orElseThrow();
        InvButtons.drop(s.invButtonList.get(2), top, placed);

        TackleboxSettings back = new Gson().fromJson(new Gson().toJson(s), TackleboxSettings.class);
        back.sanitize();
        assertTrue(back.invButtons);
        assertEquals(3, back.invButtonList.size());
        assertEquals("pv 3", InvButtons.command(back.invButtonList.get(2)));
        var again = InvButtons.place(back.invButtonList, spots);
        assertEquals(0, again.get(back.invButtonList.get(0)).id());
        assertEquals(1, again.get(back.invButtonList.get(1)).id());
        assertEquals(102, again.get(back.invButtonList.get(2)).id());
    }

    @Test
    void sanitizeCutsLongLabelsAndExtraButtons() {
        TackleboxSettings s = new Gson().fromJson("{\"invButtonList\":[null,{\"label\":\"abcd\",\"command\":null,\"spot\":-7}]}", TackleboxSettings.class);
        for (int i = 0; i < 12; i++) {
            s.invButtonList.add(new InvButtons.Entry());
        }
        s.sanitize();
        assertEquals(InvButtons.MAX, s.invButtonList.size());
        InvButtons.Entry first = s.invButtonList.get(0);
        assertEquals("ab", first.label);
        assertEquals("", first.command);
        assertEquals(-1, first.spot);
    }
}
