package dev.landofif.tacklebox.menu;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class VaultButtonsTest {
    private static final Consumer<String> SENDER = VaultButtons.sender;
    private final List<String> sent = new ArrayList<>();

    @AfterEach
    void restore() {
        VaultButtons.sender = SENDER;
    }

    /** The inventory panel: 176 wide, 166 tall, centred on a 480x270 screen. */
    private static VaultButtons.Row inventory(int open) {
        return VaultButtons.layout(152, 52, 176, 166, 270, open);
    }

    @Test
    void rowIsCentredUnderThePanel() {
        VaultButtons.Row row = inventory(0);
        int width = 7 * 16 + 6 * 2;
        assertEquals(124, width);
        assertEquals(152 + (176 - width) / 2, row.left());
        assertEquals(52 + 166 + VaultButtons.MARGIN, row.top());
        assertEquals(row.left() + 6 * 18, row.x(7));
    }

    @Test
    void rowGoesAboveWhenThereIsNoRoomBelow() {
        VaultButtons.Row row = VaultButtons.layout(152, 20, 176, 240, 270, 2);
        assertEquals(20 - VaultButtons.MARGIN - 16, row.top());
        assertEquals(0, VaultButtons.layout(152, 2, 176, 266, 270, 2).top(), "never off the top of the screen");
    }

    @Test
    void hitTestFindsEachButtonAndSkipsTheGaps() {
        VaultButtons.Row row = inventory(0);
        for (int n = 1; n <= 7; n++) {
            assertEquals(n, row.at(row.x(n), row.top()));
            assertEquals(n, row.at(row.x(n) + 15.9, row.top() + 15.9));
        }
        assertEquals(0, row.at(row.x(1) + 16.5, row.top() + 4), "the gap between 1 and 2");
        assertEquals(0, row.at(row.x(7) + 17, row.top() + 4), "right of 7");
        assertEquals(0, row.at(row.left() - 1, row.top() + 4));
        assertEquals(0, row.at(row.x(3), row.top() - 1));
        assertEquals(0, row.at(row.x(3), row.top() + 16));
    }

    @Test
    void leftClickOnAButtonTypesPv() {
        VaultButtons.sender = sent::add;
        VaultButtons.Row row = inventory(0);
        assertTrue(VaultButtons.click(row, row.x(5) + 3, row.top() + 3, 0));
        assertEquals(List.of("pv 5"), sent);
    }

    @Test
    void otherClicksAreLeftToTheScreen() {
        VaultButtons.sender = sent::add;
        VaultButtons.Row row = inventory(0);
        assertFalse(VaultButtons.click(row, row.x(5) + 3, row.top() + 3, 1), "right click");
        assertFalse(VaultButtons.click(row, row.x(1) - 1, row.top() + 3, 0), "beside the row");
        assertTrue(sent.isEmpty());
    }

    @Test
    void theOpenVaultTakesTheClickButSendsNothing() {
        VaultButtons.sender = sent::add;
        VaultButtons.Row row = inventory(3);
        assertTrue(VaultButtons.click(row, row.x(3) + 3, row.top() + 3, 0));
        assertTrue(sent.isEmpty());
    }

    @Test
    void vaultTitles() {
        assertEquals(4, Vaults.number("personal vault #4"));
        assertEquals(7, Vaults.number("personal vault 7"));
        assertEquals(0, Vaults.number("personal vault #8"));
        assertEquals(0, Vaults.number("personal vault #0"));
        assertEquals(0, Vaults.number("fish merchant"));
    }
}
