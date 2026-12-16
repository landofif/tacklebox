package dev.landofif.tacklebox;

import com.google.gson.Gson;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.landofif.tacklebox.menu.ItemSearch;
import dev.landofif.tacklebox.screen.FoePlusButtons;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.StringNbtReader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The item search over a vault page: switched off and on through a save, then a word, a tooltip line and a
 * filter each mark the right items. With it, FOE+'s buttons are told apart from tacklebox's own.
 */
class ItemSearchIntegrationTest {
    record Item(String id, String name, List<String> lore, NbtCompound data) {
        String haystack() {
            StringBuilder values = new StringBuilder();
            ItemSearch.values(data, values);
            return ItemSearch.haystack(id, name, lore, values.toString());
        }
    }

    static NbtCompound snbt(String s) {
        try {
            return StringNbtReader.readCompound(s);
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    static final List<Item> PAGE = List.of(
            new Item("leather_chestplate", "Reef Chestplate", List.of("ᴇᴘɪᴄ ᴀʀᴍᴏʀ", "Quality: 91%"),
                    snbt("{type:\"armor\",rarity:\"epic\",quality:91,base:[{cur:150},{cur:30}]}")),
            new Item("leather_boots", "Reef Boots", List.of("ʀᴀʀᴇ ᴀʀᴍᴏʀ", "Quality: 40%"),
                    snbt("{type:\"armor\",rarity:\"rare\",quality:40,base:[{cur:60},{cur:12}]}")),
            new Item("player_head", "Duck Pet", List.of("ꜱᴜʙᴛʀᴏᴘɪᴄᴀʟ ᴘᴇᴛ", "Equipped Item: Wade's Amulet"),
                    snbt("{type:\"pet\",pet:\"duck\",rarity:\"common\",level:4,"
                            + "cbase:[{cur_max:8,percent_max:0.9f},{cur_max:6,percent_max:0.9f}],"
                            + "lbase:[{cur_max:10,percent_max:0.9f},{cur_max:4,percent_max:0.9f}]}")),
            new Item("cod", "Atlantic Cod", List.of("Weight: 4.2kg"), snbt("{fish:\"cod\",rarity:\"common\"}")));

    static List<String> marked(String typed) {
        ItemSearch.Query q = ItemSearch.parse(typed);
        return PAGE.stream().filter(i -> ItemSearch.matches(q, i.haystack(), i.data())).map(Item::name).toList();
    }

    @Test
    void theSwitchesSurviveASave() {
        TackleboxSettings s = new TackleboxSettings();
        s.sanitize();
        s.itemSearch = false;
        s.hideFoePlusButtons = false;
        TackleboxSettings back = new Gson().fromJson(new Gson().toJson(s), TackleboxSettings.class);
        back.sanitize();
        assertFalse(back.itemSearch);
        assertFalse(back.hideFoePlusButtons);
    }

    @Test
    void wordsTooltipsAndFiltersMarkTheRightItems() {
        assertEquals(List.of("Reef Chestplate", "Reef Boots"), marked("reef"));
        assertEquals(List.of("Duck Pet"), marked("amulet"), "a tooltip line");
        assertEquals(List.of("Reef Chestplate"), marked("epic"), "small caps lore");
        assertEquals(List.of("Reef Chestplate"), marked("quality>=80"));
        assertEquals(List.of("Reef Chestplate", "Reef Boots"), marked("luck>50"));
        assertEquals(List.of("Duck Pet"), marked("rating>=90"));
        assertEquals(List.of(), marked(""));
        assertEquals(List.of("Atlantic Cod"), marked("weight 4.2"));
    }

    @Test
    void foePlusButtonsGoOthersStay() {
        // a 480 by 270 screen: FOE+'s F button goes, a vanilla button in the same corner stays
        assertTrue(FoePlusButtons.isFoePlus(306, 112, 14, 14, 480, 270));
        assertFalse(FoePlusButtons.isFoePlus(306, 112, 20, 20, 480, 270));
    }
}
