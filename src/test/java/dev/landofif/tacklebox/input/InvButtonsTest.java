package dev.landofif.tacklebox.input;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Labels, commands, the snap spots around the inventory, and dragging one button onto another. */
class InvButtonsTest {
    // the inventory panel: 176 by 166, centred on a 480 by 270 screen
    private static final int PX = 152, PY = 52, PW = 176, PH = 166, SW = 480, SH = 270;

    static InvButtons.Entry entry(String label, String command) {
        InvButtons.Entry e = new InvButtons.Entry();
        e.label = label;
        e.command = command;
        return e;
    }

    @Test
    void labelsKeepTwoCharactersAndEmojiCountAsOne() {
        assertEquals("ab", InvButtons.cleanLabel(" abc "));
        assertEquals("🐟A", InvButtons.cleanLabel("🐟AB")); // fish emoji + A
        assertEquals("", InvButtons.cleanLabel(null));
        assertEquals("", InvButtons.cleanLabel("   "));
    }

    @Test
    void commandsLoseTheirSlash() {
        assertEquals("pv 1", InvButtons.command(entry("p", " //pv 1 ")));
        assertEquals("", InvButtons.command(entry("p", " / ")));
    }

    @Test
    void aButtonNeedsALabelAndACommand() {
        assertTrue(InvButtons.shown(entry("p", "/pv")));
        assertFalse(InvButtons.shown(entry("", "/pv")));
        assertFalse(InvButtons.shown(entry("p", "/")));
        assertFalse(InvButtons.shown(null));
    }

    @Test
    void spotsSitOutsideEveryEdgeAndNeverOnThePanel() {
        List<InvButtons.Spot> spots = InvButtons.spots(PX, PY, PW, PH, SW, SH, true);
        assertEquals(9 * 4, spots.size());
        for (InvButtons.Spot s : spots) {
            boolean outside = s.x() + InvButtons.SIZE <= PX || s.x() >= PX + PW || s.y() + InvButtons.SIZE <= PY || s.y() >= PY + PH;
            assertTrue(outside, "spot " + s + " overlaps the panel");
        }
        assertEquals(new InvButtons.Spot(0, PX + PW + 2, PY + 2), spots.get(0)); // first: top of the right edge
        assertTrue(spots.stream().anyMatch(s -> s.id() / 100 == InvButtons.BOTTOM && s.y() == PY + PH + 2));
    }

    @Test
    void withTheVaultRowBelowButtonsGoBesideItAndUnderItNeverOnIt() {
        int[] row = {PX + 26, PY + PH + 4, 124, 16}; // the vault 1 to 7 row, centred under the panel
        List<InvButtons.Spot> spots = InvButtons.spots(PX, PY, PW, PH, SW, SH, true, row);
        for (InvButtons.Spot s : spots) {
            boolean clear = s.x() + InvButtons.SIZE <= row[0] || s.x() >= row[0] + row[2] || s.y() + InvButtons.SIZE <= row[1] || s.y() >= row[1] + row[3];
            assertTrue(clear, "spot " + s + " is on the vault row");
        }
        var beside = spots.stream().filter(s -> s.id() / 100 == InvButtons.BOTTOM).toList();
        assertEquals(2, beside.size()); // one each side of the row
        assertTrue(beside.stream().allMatch(s -> s.y() == row[1]));
        var under = spots.stream().filter(s -> s.id() / 100 == InvButtons.UNDER).toList();
        assertEquals(9, under.size());
        assertTrue(under.stream().allMatch(s -> s.y() == row[1] + InvButtons.PITCH));
        // no vault row: no second row under it
        assertTrue(InvButtons.spots(PX, PY, PW, PH, SW, SH, true).stream().noneMatch(s -> s.id() / 100 == InvButtons.UNDER));
    }

    @Test
    void theRecipeBookTakesTheLeftSideAndTheScreenEdgeCutsSpots() {
        assertTrue(InvButtons.spots(PX, PY, PW, PH, SW, SH, false).stream().noneMatch(s -> s.id() / 100 == InvButtons.LEFT));
        // a window just wide enough for the panel: no room on the sides
        List<InvButtons.Spot> tight = InvButtons.spots(0, 20, PW, PH, PW, PH + 20, true);
        assertTrue(tight.stream().allMatch(s -> s.id() / 100 == InvButtons.TOP));
    }

    @Test
    void newButtonsGoDownTheRightEdgeAndSkipHiddenOnes() {
        var a = entry("a", "a");
        var hidden = entry("", "x");
        var b = entry("b", "b");
        var spots = InvButtons.spots(PX, PY, PW, PH, SW, SH, true);
        Map<InvButtons.Entry, InvButtons.Spot> placed = InvButtons.place(List.of(a, hidden, b), spots);
        assertEquals(0, placed.get(a).id());
        assertEquals(1, placed.get(b).id());
        assertFalse(placed.containsKey(hidden));
    }

    @Test
    void twoButtonsOnOneSpotAreSplitAndAMissingSpotFallsBackNearby() {
        var a = entry("a", "a");
        var b = entry("b", "b");
        a.spot = 103;
        b.spot = 103;
        var spots = InvButtons.spots(PX, PY, PW, PH, SW, SH, true);
        var placed = InvButtons.place(List.of(a, b), spots);
        assertEquals(103, placed.get(a).id());
        assertEquals(InvButtons.TOP, placed.get(b).id() / 100);
        assertNotEquals(103, placed.get(b).id());

        a.spot = 205; // left side, then the recipe book opens
        var noLeft = InvButtons.spots(PX, PY, PW, PH, SW, SH, false);
        assertNotNull(InvButtons.place(List.of(a), noLeft).get(a));
    }

    @Test
    void droppingOnATakenSpotSwapsTheTwo() {
        var a = entry("a", "a");
        var b = entry("b", "b");
        var spots = InvButtons.spots(PX, PY, PW, PH, SW, SH, true);
        var placed = InvButtons.place(List.of(a, b), spots);
        InvButtons.drop(a, placed.get(b), placed);
        assertEquals(1, a.spot);
        assertEquals(0, b.spot);

        InvButtons.Spot top = spots.stream().filter(s -> s.id() == 104).findFirst().orElseThrow();
        placed = InvButtons.place(List.of(a, b), spots);
        InvButtons.drop(b, top, placed);
        assertEquals(104, b.spot);
        assertEquals(1, a.spot);
    }

    @Test
    void biggerButtonsStillMissThePanelAndEachOther() {
        for (int size : new int[]{InvButtons.MIN_SIZE, 20, InvButtons.MAX_SIZE}) {
            int[] row = {PX + 26, PY + PH + 4, 124, 16};
            List<InvButtons.Spot> spots = InvButtons.spots(PX, PY, PW, PH, SW, SH, true, row, size);
            for (InvButtons.Spot s : spots) {
                assertEquals(size, s.size());
                boolean outside = s.x() + size <= PX || s.x() >= PX + PW || s.y() + size <= PY || s.y() >= PY + PH;
                assertTrue(outside, size + ": spot " + s + " overlaps the panel");
                boolean clear = s.x() + size <= row[0] || s.x() >= row[0] + row[2] || s.y() + size <= row[1] || s.y() >= row[1] + row[3];
                assertTrue(clear, size + ": spot " + s + " is on the vault row");
                for (InvButtons.Spot o : spots) {
                    boolean apart = o == s || s.x() + size <= o.x() || o.x() + size <= s.x() || s.y() + size <= o.y() || o.y() + size <= s.y();
                    assertTrue(apart, size + ": " + s + " overlaps " + o);
                }
            }
        }
        int small = InvButtons.spots(PX, PY, PW, PH, SW, SH, true, null, 16).size();
        int big = InvButtons.spots(PX, PY, PW, PH, SW, SH, true, null, 24).size();
        assertTrue(big < small, "fewer fit along an edge as they grow");
    }

    @Test
    void scrollingResizesInStepsWithinBounds() {
        assertEquals(18, InvButtons.resize(16, 1));
        assertEquals(14, InvButtons.resize(16, -0.5));
        assertEquals(InvButtons.MAX_SIZE, InvButtons.resize(InvButtons.MAX_SIZE, 1));
        assertEquals(InvButtons.MIN_SIZE, InvButtons.resize(InvButtons.MIN_SIZE, -1));
        assertEquals(InvButtons.MIN_SIZE, InvButtons.clampSize(0));
        assertEquals(16, InvButtons.resize(16, 0));
    }

    @Test
    void aPressFindsTheButtonUnderIt() {
        var a = entry("a", "a");
        var spots = InvButtons.spots(PX, PY, PW, PH, SW, SH, true, null, 20);
        var placed = InvButtons.place(List.of(a), spots);
        InvButtons.Spot s = placed.get(a);
        assertSame(a, InvButtons.at(s.x() + 19, s.y() + 19, placed));
        assertNull(InvButtons.at(s.x() + 20, s.y(), placed));
    }

    @Test
    void theNearestSpotWinsAndSmallMovesAreClicks() {
        var spots = InvButtons.spots(PX, PY, PW, PH, SW, SH, true);
        assertEquals(0, InvButtons.nearest(PX + PW + 30, PY, spots).id());
        assertNull(InvButtons.nearest(0, 0, List.of()));
        assertFalse(InvButtons.dragging(10, 10, 12, 13));
        assertTrue(InvButtons.dragging(10, 10, 10, 14));
    }
}
