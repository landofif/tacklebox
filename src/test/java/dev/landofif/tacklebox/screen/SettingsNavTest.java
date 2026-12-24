package dev.landofif.tacklebox.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SettingsNavTest {
    @Test
    void aNewPageShowsItsFirstGroup() {
        SettingsNav nav = new SettingsNav(8);
        assertEquals(0, nav.group());
        assertTrue(nav.page(3));
        assertEquals(3, nav.page);
        assertEquals(0, nav.group());
    }

    @Test
    void everyPageRemembersItsGroup() {
        SettingsNav nav = new SettingsNav(8);
        nav.group(4);
        nav.page(2);
        nav.group(1);
        nav.page(0);
        assertEquals(4, nav.group());
        nav.page(2);
        assertEquals(1, nav.group());
    }

    @Test
    void pagesOutsideTheListAreRefused() {
        SettingsNav nav = new SettingsNav(8);
        assertFalse(nav.page(-1));
        assertFalse(nav.page(8));
        assertFalse(nav.page(0), "the page already shown");
        assertEquals(0, nav.page);
    }

    @Test
    void columnsAtGuiScaleTwo() {
        int[] c = SettingsNav.columns(960, 6);
        assertArrayEquals(new int[]{6, 120, 200, 616}, c);
    }

    @Test
    void columnsFillTheScreenAndStayOnIt() {
        for (int width : new int[]{320, 480, 519, 520, 640, 960, 1920}) {
            int[] c = SettingsNav.columns(width, 6);
            assertEquals(6, c[0], "left edge at " + width);
            assertEquals(width - 6, c[0] + c[1] + c[2] + c[3] + 12, "right edge at " + width);
            assertTrue(c[3] >= 120, "room for a setting at " + width + ": " + c[3]);
        }
    }

    @Test
    void narrowScreensShowPagesAsIcons() {
        assertEquals(28, SettingsNav.columns(480, 6)[1]);
        assertEquals(120, SettingsNav.columns(640, 6)[1]);
    }
    @Test
    void tabWalksSearchPagesGroupsSettingsAndWraps() {
        assertEquals(SettingsNav.PAGES, SettingsNav.nextArea(SettingsNav.SEARCH, false));
        assertEquals(SettingsNav.SEARCH, SettingsNav.nextArea(SettingsNav.SETTINGS, false));
        assertEquals(SettingsNav.SETTINGS, SettingsNav.nextArea(SettingsNav.SEARCH, true), "shift+tab");
    }

    @Test
    void arrowsStopAtTheEndsOfAList() {
        assertEquals(1, SettingsNav.step(0, 1, 5));
        assertEquals(4, SettingsNav.step(4, 1, 5));
        assertEquals(0, SettingsNav.step(0, -1, 5));
        assertEquals(0, SettingsNav.step(3, 1, 0), "an empty list");
    }

    @Test
    void revealScrollsOnlyAsFarAsNeeded() {
        assertEquals(40, SettingsNav.reveal(40, 60, 20, 100), "already in view");
        assertEquals(20, SettingsNav.reveal(40, 20, 20, 100), "above: its top at the top");
        assertEquals(80, SettingsNav.reveal(40, 160, 20, 100), "below: its bottom at the bottom");
    }

    @Test
    void headingsPushTheEntriesUnderThemDown() {
        int[] tops = SettingsNav.tops(new boolean[]{true, false, true}, 24);
        assertArrayEquals(new int[]{18, 42, 84, 108}, tops);
        assertEquals(-1, SettingsNav.at(tops, 24, 5), "on a heading");
        assertEquals(0, SettingsNav.at(tops, 24, 18));
        assertEquals(1, SettingsNav.at(tops, 24, 65));
        assertEquals(-1, SettingsNav.at(tops, 24, 70), "on the second heading");
        assertEquals(2, SettingsNav.at(tops, 24, 107));
        assertEquals(-1, SettingsNav.at(tops, 24, 108), "past the end");
        assertEquals(-1, SettingsNav.at(tops, 24, -3));
    }
}
