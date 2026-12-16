package dev.landofif.tacklebox.display;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.StringNbtReader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UsesCountTest {
    private static String of(String snbt) throws CommandSyntaxException {
        return UsesCount.of(StringNbtReader.readCompound(snbt));
    }

    @Test
    void smallCountsStayWhole() {
        assertEquals("0", UsesCount.shorten(0));
        assertEquals("30", UsesCount.shorten(30));
        assertEquals("999", UsesCount.shorten(999));
        assertEquals("0", UsesCount.shorten(-5));
    }

    @Test
    void thousandsRoundDown() {
        assertEquals("1k", UsesCount.shorten(1000));
        assertEquals("1.2k", UsesCount.shorten(1250));
        assertEquals("2.4k", UsesCount.shorten(2479));
        assertEquals("9.9k", UsesCount.shorten(9999));
        assertEquals("10k", UsesCount.shorten(10_000));
        assertEquals("16k", UsesCount.shorten(16_950));
        assertEquals("999k", UsesCount.shorten(999_999));
    }

    @Test
    void millions() {
        assertEquals("1m", UsesCount.shorten(1_000_000));
        assertEquals("1.2m", UsesCount.shorten(1_250_000));
        assertEquals("12m", UsesCount.shorten(12_500_000));
        assertEquals("2.1b", UsesCount.shorten(Integer.MAX_VALUE));
    }

    @Test
    void neverWiderThanFourCharacters() {
        for (int uses : new int[]{999, 9999, 99_999, 999_999, 9_999_999, Integer.MAX_VALUE}) {
            assertEquals(true, UsesCount.shorten(uses).length() <= 4, "uses " + uses);
        }
    }

    @Test
    void onePixelShorterThanAStackCount() {
        assertEquals(7f, UsesCount.SCALE * 8f, 1e-6f);
    }

    @Test
    void onlyLuresAndBait() throws CommandSyntaxException {
        assertEquals("685", of("{type:\"lure\",counter:685,totalUses:30}"));
        assertEquals("7.5k", of("{type:\"bait\",counter:7577}"));
        assertNull(of("{type:\"line\",counter:40}"));
        assertNull(of("{type:\"pet\"}"));
        assertNull(of("{counter:10}"));
    }

    @Test
    void lureWithoutCounterIsLeftAlone() throws CommandSyntaxException {
        assertNull(of("{type:\"lure\",totalUses:30}"));
    }
}
