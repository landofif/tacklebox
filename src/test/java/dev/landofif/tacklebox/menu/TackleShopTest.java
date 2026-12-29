package dev.landofif.tacklebox.menu;

import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lore lines from luna's dump of the shop, 2026-12-29. */
class TackleShopTest {
    private static final String PREFIX = "\uEEE4\uEEE1 \uD003 \uEEE8\uEEE7\uEEE5\uEEE2   ";
    private static final String BOUGHT = "\u026A\u1D1B\u1D07\u1D0D \u1D18\u1D1C\u0280\u1D04\u029C\u1D00s\u1D07\u1D05!";

    private static List<Text> lore(String... lines) {
        return Stream.of(lines).map(l -> (Text) Text.literal(PREFIX + l)).toList();
    }

    @Test
    void anItemWithAPriceIsMarkedUntilItIsBought() {
        assertTrue(TackleShop.unbought(lore("Grass Shrimp", "Stock: 62x", "Price: $7.2K ($116.13 per)", "Time: 3h 11m 24s", "")));
        assertFalse(TackleShop.unbought(lore("Grass Shrimp", "Stock: 62x", "Price: $7.2K ($116.13 per)", "Time: 3h 11m 24s", "", BOUGHT, "")));
        assertTrue(TackleShop.unbought(lore("Chummer\u2122", "Price: $10K")));
        assertFalse(TackleShop.unbought(lore("Chummer\u2122", "Price: $10K", BOUGHT)));
    }

    @Test
    void theCloseButtonIsNotMarked() {
        assertFalse(TackleShop.unbought(List.of()));
        assertFalse(TackleShop.unbought(lore("Close")));
    }

    @Test
    void onlyTheTackleShopCounts() {
        assertTrue(TackleShop.isShop(Text.literal("Tackle Shop\uEEE7\uEEE3\uD569")));
        assertFalse(TackleShop.isShop(Text.literal("Personal Vault 1")));
        assertFalse(TackleShop.isShop(Text.literal("\uEEE4\uD569")));
    }
}
