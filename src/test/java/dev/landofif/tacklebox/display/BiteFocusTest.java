package dev.landofif.tacklebox.display;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BiteFocusTest {
    @Test
    void firstBiteFocuses() {
        assertTrue(BiteFocus.due(5000, 0));
    }

    @Test
    void biteInsideCooldownIsSkipped() {
        assertFalse(BiteFocus.due(10_000 + 1999, 10_000));
    }

    @Test
    void biteAfterCooldownFocuses() {
        assertTrue(BiteFocus.due(10_000 + 2000, 10_000));
    }

    @Test
    void alreadyFocusedWindowIsLeftAlone() {
        assertFalse(BiteFocus.wanted(true, 5000, 0));
        assertTrue(BiteFocus.wanted(false, 5000, 0));
    }

    @Test
    void listsWindowsAndFocusesById() {
        assertEquals(List.of("umbriel", "windows", "--json"), BiteFocus.LIST);
        assertEquals(List.of("umbriel", "msg", "window-focus", "be95"), BiteFocus.focus("be95"));
    }

    private static final String WINDOWS = """
            [{"id":"aa11","pid":500,"app_id":"firefox","title":"Minecraft wiki - Firefox","focused":true},
             {"id":"be95","pid":67137,"app_id":"Minecraft* 1.21.11","title":"Minecraft* 1.21.11 - Multiplayer (Third-party Server)","xwayland":true}]
            """;

    @Test
    void picksTheGamesWindowByPidNotTitle() {
        assertEquals("be95", BiteFocus.windowId(WINDOWS, 67137));
        assertEquals("aa11", BiteFocus.windowId(WINDOWS, 500));
    }

    @Test
    void noWindowForThisPid() {
        assertNull(BiteFocus.windowId(WINDOWS, 1));
    }

    @Test
    void readsAListInsideAnObject() {
        assertEquals("be95", BiteFocus.windowId("{\"windows\":" + WINDOWS + "}", 67137));
    }

    @Test
    void brokenOutputGivesNoWindow() {
        assertNull(BiteFocus.windowId("", 67137));
        assertNull(BiteFocus.windowId("umbriel: not running", 67137));
        assertNull(BiteFocus.windowId("[{\"id\":\"x\",\"pid\":\"nope\"}]", 67137));
    }
}
