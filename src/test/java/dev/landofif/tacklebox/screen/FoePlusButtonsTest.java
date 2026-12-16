package dev.landofif.tacklebox.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** FOE+ 1.1.14's inventory buttons by place and size, on a 480 by 270 screen (middle 240, 135). */
class FoePlusButtonsTest {
    private static final int SW = 480, SH = 270, CX = 240, CY = 135;

    @Test
    void itsMenuHatAndRodButtonsAndSearchBar() {
        assertTrue(FoePlusButtons.isFoePlus(CX + 66, CY - 23, 14, 14, SW, SH), "F");
        assertTrue(FoePlusButtons.isFoePlus(CX - 88, CY - 74, 7, 13, SW, SH), "hat");
        assertTrue(FoePlusButtons.isFoePlus(CX - 88, CY + 61, 7, 13, SW, SH), "rod");
        assertTrue(FoePlusButtons.isFoePlus(CX - 80, CY - 105, 160, 18, SW, SH), "search bar");
    }

    @Test
    void itsButtonDrawerUnderTheInventory() {
        assertTrue(FoePlusButtons.isFoePlus(CX - 20, CY + 80, 40, 12, SW, SH), "drawer closed");
        assertTrue(FoePlusButtons.isFoePlus(CX - 20, CY + 83 + 41, 40, 12, SW, SH), "drawer open, two rows");
        assertTrue(FoePlusButtons.isFoePlus(CX - 34, CY + 124, 12, 12, SW, SH), "B editor");
        assertTrue(FoePlusButtons.isFoePlus(CX - 78, CY + 84, 18, 18, SW, SH), "a command button");
    }

    @Test
    void otherWidgetsStay() {
        assertFalse(FoePlusButtons.isFoePlus(CX - 88 + 104, CY - 22, 20, 18, SW, SH), "vanilla recipe book button");
        assertFalse(FoePlusButtons.isFoePlus(CX + 66, CY - 23, 14, 14, SW + 2, SH), "another screen size moves F");
        assertFalse(FoePlusButtons.isFoePlus(CX - 100, CY - 50, 10, 10, SW, SH), "its timers box + and ◐ stay");
        assertFalse(FoePlusButtons.isFoePlus(CX - 100, CY + 90, 150, 20, SW, SH), "wide things under the inventory");
        assertFalse(FoePlusButtons.isFoePlus(CX + 90, CY + 90, 16, 16, SW, SH), "squares beside the panel");
    }

    @Test
    void theSortPanelLeftOfAVault() {
        assertTrue(FoePlusButtons.isSortPanel(CX - 88 - 4 - 118, 118, SW), "its box");
        assertTrue(FoePlusButtons.isSortPanel(CX - 88 - 4 - 118 + 4, 54, SW), "a sort button");
        assertFalse(FoePlusButtons.isSortPanel(CX - 88, 176, SW), "the vault itself");
        assertFalse(FoePlusButtons.isSortPanel(CX + 92, 118, SW), "the right side");
    }
}
