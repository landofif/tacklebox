package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.menu.Vaults;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The switch is off for old settings and survives a save, and a vault chest's title (small caps too) gives its number. */
class VaultButtonsIntegrationTest {
    private static TackleboxSettings load(String json) {
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        return s;
    }

    @Test
    void offForOldSettings() {
        assertFalse(load("{\"vaultMenu\": true}").vaultButtons);
    }

    @Test
    void onRoundTrips() {
        TackleboxSettings s = load("{\"vaultButtons\": true}");
        assertTrue(s.vaultButtons);
        assertTrue(load(new Gson().toJson(s)).vaultButtons);
    }

    /** "Personal Vault #4" as the bait dump of 2026-12-15 has it, and the same in small caps. */
    @Test
    void chestTitlesGiveTheOpenVault() {
        assertEquals(4, Vaults.number(Glyphs.plain(Text.literal("Personal Vault #4"))));
        assertEquals(2, Vaults.number(Glyphs.plain(Text.literal("ᴘᴇʀsᴏɴᴀʟ ᴠᴀᴜʟᴛ #2"))));
        assertEquals(0, Vaults.number(Glyphs.plain(Text.literal("Fish Merchant"))));
    }
}
