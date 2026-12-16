package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.TextColor;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Short rank tags: the server's wide rank glyphs (ADMIRAL, CAPTAIN, STAFF ...) are drawn as a 9 pixel box with one
 * letter, in tacklebox's own {@code tacklebox:tags} font, wherever the game draws text. Ranks keep the server's
 * colours. An admiral tag is 45 tinted columns and a tinted word; the short one keeps 9 of those column colours and
 * the word's colour, so every admiral colour choice shows. Tags FOE+ already moved into its own font are read the
 * same way. Layout and glyphs: docs/display/rank-tags.md.
 */
public final class RankTags {
    public static final StyleSpriteSource TAGS = new StyleSpriteSource.Font(Identifier.of("tacklebox", "tags"));
    private static final StyleSpriteSource FOE_PLUS = new StyleSpriteSource.Font(Identifier.of("fishonmcextras", "tags"));

    static final int BODY = 0xE000, TOP = 0xE001, COLUMN = 0xE002, LETTER_A = 0xE100;
    static final int BACK_BOX = 0xE010, BACK_ONE = 0xE011, BACK_COLUMNS = 0xE012, GAP = 0xE013;

    /** The server's admiral tag: 1 pixel columns, the negative spaces, the word. */
    static final int STRIP = 0xF210, STRIP_BACK = 0xEEE1, ADMIRAL_WORD = 0xF209;
    /** FOE+'s short admiral: a tinted box, a step back, a tinted letter. */
    static final int FOE_PLUS_BOX = 0xE930, FOE_PLUS_BACK = 0xE932, FOE_PLUS_LETTER = 0xE931;
    static final int COLUMNS = 9;

    /** One rank: its letter, the box's top row colour and its body colour (from the server pack's own tag art). */
    record Rank(char letter, int top, int body) {}

    static final Map<Integer, Rank> RANKS = Map.ofEntries(
            Map.entry(0xF021, new Rank('O', 0xCE424D, 0xCF0635)), // owner
            Map.entry(0xF022, new Rank('A', 0xD04D44, 0xBA2525)), // admin
            Map.entry(0xF023, new Rank('M', 0xE54B5D, 0xB73C4A)), // manager
            Map.entry(0xF024, new Rank('S', 0x3854B8, 0x0E2E9D)), // staff
            Map.entry(0xF025, new Rank('H', 0x55BEC1, 0x47A0A3)), // helper
            Map.entry(0xF026, new Rank('D', 0xFF5BE9, 0xCE4ABC)), // designer
            Map.entry(0xF027, new Rank('B', 0x6979D3, 0x5E6CBC)), // builder
            Map.entry(0xF028, new Rank('A', 0xAE5FD3, 0xAD3BE2)), // admiral, the old one colour tag
            Map.entry(0xF029, new Rank('C', 0xF99A3B, 0xF98918)), // captain
            Map.entry(0xF030, new Rank('M', 0x2BC688, 0x27B27A)), // mariner
            Map.entry(0xF031, new Rank('S', 0x65BC32, 0x529929)), // sailor
            Map.entry(0xF032, new Rank('A', 0x0094FF, 0x007ED8)), // angler
            Map.entry(0xF066, new Rank('M', 0xC85127, 0xBC4D2A)), // media
            Map.entry(0xF075, new Rank('D', 0xBBD872, 0xA3BC64)), // donor
            Map.entry(0xF088, new Rank('C', 0x308933, 0x29772C)), // community manager
            Map.entry(0xF218, new Rank('S', 0xEAA23C, 0xE2B522))); // social media

    record Ch(int cp, Style style) {}

    /** What {@link #shorten} returns. */
    record Shortened(List<Ch> chars) implements OrderedText {
        @Override
        public boolean accept(CharacterVisitor visitor) {
            int i = 0;
            for (Ch c : chars) {
                if (!visitor.accept(i++, c.style, c.cp)) {
                    return false;
                }
            }
            return true;
        }
    }

    private RankTags() {}

    private static boolean on() {
        TackleboxSettings s = TackleboxSettings.get();
        return s != null && s.shortRankTags;
    }

    /** The text as the setting wants it drawn. */
    public static OrderedText apply(OrderedText text) {
        return on() ? shorten(text) : text;
    }

    /** Whether a text has a tag {@link #shorten} would change, for the width of text that is not ordered yet. */
    public static boolean shortens(StringVisitable text) {
        if (!on() || text == null) {
            return false;
        }
        return text.visit((style, s) -> {
            if (tagFont(style)) {
                for (int i = 0; i < s.length(); ) {
                    int cp = s.codePointAt(i);
                    if (starts(cp)) {
                        return Optional.of(Boolean.TRUE);
                    }
                    i += Character.charCount(cp);
                }
            }
            return Optional.<Boolean>empty();
        }, Style.EMPTY).isPresent();
    }

    private static boolean tagFont(Style style) {
        StyleSpriteSource f = style.getFont();
        return StyleSpriteSource.DEFAULT.equals(f) || FOE_PLUS.equals(f);
    }

    private static boolean starts(int cp) {
        return RANKS.containsKey(cp) || cp == STRIP || cp == FOE_PLUS_BOX;
    }

    /** Every rank tag in the text replaced by its short tag; the text itself when there is none. */
    public static OrderedText shorten(OrderedText text) {
        if (text == null || text instanceof Shortened) {
            return text;
        }
        boolean[] any = {false};
        text.accept((i, style, cp) -> {
            if (starts(cp) && tagFont(style)) {
                any[0] = true;
                return false;
            }
            return true;
        });
        if (!any[0]) {
            return text;
        }
        List<Ch> in = new ArrayList<>();
        text.accept((i, style, cp) -> in.add(new Ch(cp, style)));
        List<Ch> out = new ArrayList<>(in.size());
        for (int i = 0; i < in.size(); ) {
            Ch c = in.get(i);
            int next = tagFont(c.style) ? tag(in, i, out) : -1;
            if (next < 0) {
                out.add(c);
                i++;
            } else {
                i = next;
            }
        }
        return new Shortened(out);
    }

    /** Writes the short tag that starts at i to out and returns the index after the tag, or -1 if no tag starts there. */
    private static int tag(List<Ch> in, int i, List<Ch> out) {
        Ch c = in.get(i);
        Rank rank = RANKS.get(c.cp);
        if (rank != null) {
            box(out, c.style, rank);
            return i + 1;
        }
        if (c.cp == STRIP) {
            List<Integer> colors = new ArrayList<>();
            int j = i;
            while (j < in.size() && in.get(j).cp == STRIP) {
                colors.add(rgb(in.get(j).style));
                j++;
                if (j < in.size() && in.get(j).cp == STRIP_BACK) {
                    j++;
                }
            }
            while (j < in.size() && in.get(j).cp >= 0xEEE0 && in.get(j).cp <= 0xEEEF) {
                j++;
            }
            if (j >= in.size() || in.get(j).cp != ADMIRAL_WORD) {
                return -1;
            }
            admiral(out, c.style, sample(colors), rgb(in.get(j).style));
            return j + 1;
        }
        if (c.cp == FOE_PLUS_BOX) {
            int j = i + 1;
            if (j < in.size() && in.get(j).cp == FOE_PLUS_BACK) {
                j++;
            }
            if (j >= in.size() || in.get(j).cp != FOE_PLUS_LETTER) {
                return -1;
            }
            int[] solid = new int[COLUMNS];
            java.util.Arrays.fill(solid, rgb(c.style));
            admiral(out, c.style, solid, rgb(in.get(j).style));
            return j + 1;
        }
        return -1;
    }

    /** {@link #COLUMNS} colours spread evenly over the strip, first and last included. */
    static int[] sample(List<Integer> colors) {
        int[] out = new int[COLUMNS];
        int n = colors.size();
        for (int k = 0; k < COLUMNS; k++) {
            out[k] = colors.get(Math.round(k * (n - 1) / (float) (COLUMNS - 1)));
        }
        return out;
    }

    private static int rgb(Style style) {
        TextColor color = style.getColor();
        return color == null ? 0xFFFFFF : color.getRgb();
    }

    private static void put(List<Ch> out, Style base, int cp, int rgb) {
        out.add(new Ch(cp, base.withFont(TAGS).withColor(rgb)));
    }

    private static void box(List<Ch> out, Style base, Rank rank) {
        put(out, base, BODY, rank.body);
        put(out, base, BACK_BOX, 0xFFFFFF);
        put(out, base, TOP, rank.top);
        put(out, base, BACK_BOX, 0xFFFFFF);
        put(out, base, LETTER_A + (rank.letter - 'A'), 0xFFFFFF);
        put(out, base, GAP, 0xFFFFFF);
    }

    private static void admiral(List<Ch> out, Style base, int[] columns, int word) {
        for (int rgb : columns) {
            put(out, base, COLUMN, rgb);
            put(out, base, BACK_ONE, 0xFFFFFF);
        }
        put(out, base, BACK_COLUMNS, 0xFFFFFF);
        put(out, base, LETTER_A, word);
        put(out, base, GAP, 0xFFFFFF);
    }
}
