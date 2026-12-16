package dev.landofif.tacklebox.menu;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.StringNbtReader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Words in names and tooltips, and the number filters on armor and pets. */
class ItemSearchTest {
    static NbtCompound snbt(String s) {
        try {
            return StringNbtReader.readCompound(s);
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    static final NbtCompound ARMOR = snbt("{type:\"armor\",piece:\"leather chestplate\",rarity:\"epic\",quality:87,tier:3,"
            + "base:[{cur:120,max:150.0f},{cur:40,max:60.0f},{cur:5,max:10.0f}]}");
    static final NbtCompound PET = snbt("{type:\"pet\",pet:\"duck\",rarity:\"common\",level:12,"
            + "cbase:[{cur:3,cur_max:8,percent_max:0.32f},{cur:2,cur_max:6,percent_max:0.5f}],"
            + "lbase:[{cur:1,cur_max:10,percent_max:0.6f},{cur:1,cur_max:4,percent_max:0.7f}]}");

    @Test
    void wordsAreLookedForAnywhereInAnyCase() {
        String hay = ItemSearch.haystack("leather_chestplate", "Coral Chestplate", List.of("ʟᴇɢᴇɴᴅᴀʀʏ ᴀʀᴍᴏʀ", "Luck +120"), "");
        assertTrue(ItemSearch.matches(ItemSearch.parse("coral"), hay, ARMOR));
        assertTrue(ItemSearch.matches(ItemSearch.parse("LEGENDARY"), hay, ARMOR), "small caps in the tooltip read as letters");
        assertTrue(ItemSearch.matches(ItemSearch.parse("luck coral"), hay, ARMOR), "every word, any order");
        assertFalse(ItemSearch.matches(ItemSearch.parse("coral boots"), hay, ARMOR));
        assertTrue(ItemSearch.matches(ItemSearch.parse("leather chestplate"), hay, ARMOR), "the item id counts");
    }

    @Test
    void aBlankSearchMatchesNothing() {
        assertTrue(ItemSearch.parse("   ").blank());
        assertFalse(ItemSearch.matches(ItemSearch.parse(""), "anything", ARMOR));
    }

    @Test
    void filtersAreReadWithTheirOperator() {
        var q = ItemSearch.parse(" Rating >= 80% ");
        assertTrue(q.filter());
        assertEquals("rating", q.field());
        assertEquals(">=", q.op());
        assertEquals(80, q.value());
        assertEquals("==", ItemSearch.parse("level=12").op());
        assertEquals(">", ItemSearch.parse("luck>1,000").op());
        assertEquals(1000, ItemSearch.parse("luck>1,000").value());
        // half typed: still words, so the bar does not blank everything while you type
        assertFalse(ItemSearch.parse("level>").filter());
        assertFalse(ItemSearch.parse("quality").filter());
    }

    @Test
    void armorQualityLuckAndScale() {
        assertTrue(ItemSearch.matches(ItemSearch.parse("quality>=87"), "", ARMOR));
        assertFalse(ItemSearch.matches(ItemSearch.parse("quality>87"), "", ARMOR));
        assertTrue(ItemSearch.matches(ItemSearch.parse("luck==120"), "", ARMOR));
        assertTrue(ItemSearch.matches(ItemSearch.parse("scale<41"), "", ARMOR));
        assertFalse(ItemSearch.matches(ItemSearch.parse("level>0"), "", ARMOR), "armor has no level");
    }

    @Test
    void petLevelRatingAndMaxStats() {
        assertTrue(ItemSearch.matches(ItemSearch.parse("level>10"), "", PET));
        // rating: (0.32 + 0.5 + 0.6 + 0.7) / 4 = 53%
        assertEquals(53.0, ItemSearch.value("rating", PET).getAsDouble(), 0.01);
        assertTrue(ItemSearch.matches(ItemSearch.parse("rating>=53"), "", PET));
        assertFalse(ItemSearch.matches(ItemSearch.parse("rating>53"), "", PET));
        assertEquals(18, ItemSearch.value("luck", PET).getAsDouble()); // 8 + 10
        assertEquals(10, ItemSearch.value("scale", PET).getAsDouble()); // 6 + 4
        assertFalse(ItemSearch.matches(ItemSearch.parse("quality>0"), "", PET), "pets have no quality");
    }

    @Test
    void anItemWithNoDataNeverPassesAFilter() {
        assertFalse(ItemSearch.matches(ItemSearch.parse("level>0"), "", null));
        assertFalse(ItemSearch.matches(ItemSearch.parse("luck>0"), "", new NbtCompound()));
    }

    @Test
    void onlyTheDataValuesAreSearchedNotItsKeys() {
        StringBuilder sb = new StringBuilder();
        ItemSearch.values(snbt("{rarity:\"common\",pet:\"sea_turtle\",cbase:[{cur:1}]}"), sb);
        String hay = ItemSearch.haystack("leather_boots", "Turtle", List.of(), sb.toString());
        assertTrue(ItemSearch.matches(ItemSearch.parse("sea turtle"), hay, null));
        assertTrue(ItemSearch.matches(ItemSearch.parse("common"), hay, null));
        assertFalse(ItemSearch.matches(ItemSearch.parse("rare"), hay, null), "the rarity key is not text of the item");
    }
}
