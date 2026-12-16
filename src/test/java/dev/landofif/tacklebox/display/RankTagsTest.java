package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rank tags in the shapes the server and FOE+ send them; the admiral line is from luna's chat log of 2026-12-16. */
class RankTagsTest {
    record Glyph(int cp, int rgb, StyleSpriteSource font) {}

    static final StyleSpriteSource FOE_PLUS = new StyleSpriteSource.Font(Identifier.of("fishonmcextras", "tags"));

    static MutableText glyph(int cp, int rgb) {
        return Text.literal(Character.toString(cp)).setStyle(Style.EMPTY.withColor(rgb));
    }

    /** The new admiral tag: 45 columns from one colour to another, the step back, the word. */
    static MutableText admiral(int from, int to, int word) {
        MutableText t = Text.empty();
        for (int i = 0; i < 45; i++) {
            t.append(glyph(0xF210, mix(from, to, i / 44f))).append(glyph(0xEEE1, 0xFFFFFF));
        }
        return t.append(Text.literal("")).append(glyph(0xF209, word));
    }

    static int mix(int a, int b, float f) {
        int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * f);
        int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * f);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * f);
        return r << 16 | g << 8 | bl;
    }

    static List<Glyph> glyphs(OrderedText text) {
        List<Glyph> out = new ArrayList<>();
        text.accept((i, style, cp) -> {
            out.add(new Glyph(cp, style.getColor() == null ? -1 : style.getColor().getRgb(), style.getFont()));
            return true;
        });
        return out;
    }

    static String plain(List<Glyph> glyphs) {
        StringBuilder b = new StringBuilder();
        glyphs.stream().filter(g -> !RankTags.TAGS.equals(g.font)).forEach(g -> b.appendCodePoint(g.cp));
        return b.toString();
    }

    static List<Glyph> tagGlyphs(List<Glyph> glyphs) {
        return glyphs.stream().filter(g -> RankTags.TAGS.equals(g.font)).toList();
    }

    @AfterEach
    void reset() {
        TackleboxSettings.get().shortRankTags = true;
    }

    @Test
    void captainBecomesAnOrangeBoxWithC() {
        OrderedText in = Text.literal("[113] ").append(glyph(0xF029, 0xFFFFFF)).append(" Jukoneko » hi").asOrderedText();
        List<Glyph> out = glyphs(RankTags.shorten(in));
        assertEquals("[113]  Jukoneko » hi", plain(out));
        List<Glyph> tag = tagGlyphs(out);
        assertEquals(List.of(RankTags.BODY, RankTags.BACK_BOX, RankTags.TOP, RankTags.BACK_BOX, RankTags.LETTER_A + 2, RankTags.GAP),
                tag.stream().map(Glyph::cp).toList());
        assertEquals(0xF98918, tag.get(0).rgb);
        assertEquals(0xF99A3B, tag.get(2).rgb);
        assertEquals(0xFFFFFF, tag.get(4).rgb);
    }

    @Test
    void everyRankHasALetterAndBothColours() {
        assertEquals(16, RankTags.RANKS.size());
        RankTags.RANKS.forEach((cp, r) -> {
            assertTrue(r.letter() >= 'A' && r.letter() <= 'Z', Integer.toHexString(cp));
            assertTrue(r.top() > 0 && r.body() > 0, Integer.toHexString(cp));
        });
        assertEquals('A', RankTags.RANKS.get(0xF028).letter());
        assertEquals('S', RankTags.RANKS.get(0xF024).letter());
    }

    @Test
    void theNewAdmiralKeepsNineColoursOfItsGradientAndTheWordColour() {
        OrderedText in = Text.literal("[294] ").append(admiral(0xFF0000, 0x0000FF, 0x55FFFF)).append(" meowfih » gulp").asOrderedText();
        List<Glyph> out = glyphs(RankTags.shorten(in));
        assertEquals("[294]  meowfih » gulp", plain(out));
        List<Glyph> tag = tagGlyphs(out);
        List<Glyph> columns = tag.stream().filter(g -> g.cp == RankTags.COLUMN).toList();
        assertEquals(9, columns.size());
        assertEquals(0xFF0000, columns.get(0).rgb);
        assertEquals(0x0000FF, columns.get(8).rgb);
        assertEquals(mix(0xFF0000, 0x0000FF, 22 / 44f), columns.get(4).rgb);
        Glyph letter = tag.stream().filter(g -> g.cp == RankTags.LETTER_A).findFirst().orElseThrow();
        assertEquals(0x55FFFF, letter.rgb);
        assertEquals(RankTags.GAP, tag.get(tag.size() - 1).cp);
    }

    @Test
    void aBadgeBeforeTheAdmiralStays() {
        OrderedText in = Text.literal("[254]  ").append(admiral(0x111111, 0x222222, 0xFFFFFF)).append(" Lumivix7 » w").asOrderedText();
        assertEquals("[254]   Lumivix7 » w", plain(glyphs(RankTags.shorten(in))));
    }

    @Test
    void columnsWithoutTheWordAreLeftAlone() {
        MutableText strip = Text.empty();
        for (int i = 0; i < 5; i++) {
            strip.append(glyph(0xF210, 0x123456)).append(glyph(0xEEE1, 0xFFFFFF));
        }
        OrderedText in = strip.append(" bar").asOrderedText();
        List<Glyph> out = glyphs(RankTags.shorten(in));
        assertTrue(tagGlyphs(out).isEmpty());
        assertEquals(glyphs(in), out);
    }

    @Test
    void foePlusTagsAreShortenedToo() {
        Style foe = Style.EMPTY.withFont(FOE_PLUS);
        OrderedText in = Text.literal("").setStyle(foe).append(Text.literal(" sailorname")).asOrderedText();
        List<Glyph> tag = tagGlyphs(glyphs(RankTags.shorten(in)));
        assertEquals(RankTags.LETTER_A + ('S' - 'A'), tag.get(4).cp);
    }

    @Test
    void foePlusAdmiralBecomesOneColourAdmiral() {
        Style foe = Style.EMPTY.withFont(FOE_PLUS);
        OrderedText in = Text.empty()
                .append(Text.literal("").setStyle(foe.withColor(0xAA00AA)))
                .append(Text.literal("").setStyle(foe))
                .append(Text.literal("").setStyle(foe.withColor(0xFFFF55)))
                .append(" name").asOrderedText();
        List<Glyph> out = glyphs(RankTags.shorten(in));
        assertEquals(" name", plain(out));
        List<Glyph> columns = tagGlyphs(out).stream().filter(g -> g.cp == RankTags.COLUMN).toList();
        assertEquals(9, columns.size());
        assertTrue(columns.stream().allMatch(g -> g.rgb == 0xAA00AA));
        assertTrue(tagGlyphs(out).stream().anyMatch(g -> g.cp == RankTags.LETTER_A && g.rgb == 0xFFFF55));
    }

    @Test
    void fishTagsAndOtherFontsStay() {
        OrderedText in = Text.empty()
                .append(Text.literal(" "))
                .append(Text.literal("").setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("minecraft", "fishing_1")))))
                .asOrderedText();
        assertSame(in, RankTags.shorten(in));
    }

    @Test
    void textWithoutTagsIsTheSameObjectAndShortTextIsNotShortenedTwice() {
        OrderedText plain = Text.literal("hello").asOrderedText();
        assertSame(plain, RankTags.shorten(plain));
        OrderedText once = RankTags.shorten(glyph(0xF028, 0xFFFFFF).asOrderedText());
        assertSame(once, RankTags.shorten(once));
    }

    @Test
    void theSettingTurnsItOff() {
        OrderedText in = glyph(0xF032, 0xFFFFFF).asOrderedText();
        assertTrue(RankTags.shortens(glyph(0xF032, 0xFFFFFF)));
        TackleboxSettings.get().shortRankTags = false;
        assertSame(in, RankTags.apply(in));
        assertFalse(RankTags.shortens(glyph(0xF032, 0xFFFFFF)));
    }
}
