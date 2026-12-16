package dev.landofif.tacklebox;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.landofif.tacklebox.display.RankTags;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The short tags against tacklebox's own font: every glyph they use exists, and laid out the way the game lays out
 * bitmap glyphs (advance = last drawn column + 1) every short tag is 10 pixels wide, a 9 pixel box and a gap,
 * where the server's tags are 46.
 */
class RankTagsIntegrationTest {
    static final Path ASSETS = Path.of("src/main/resources/assets/tacklebox");

    /** Advance of each glyph in tacklebox:tags, read from the font file and its pictures. */
    static Map<Integer, Integer> advances() throws IOException {
        JsonObject font = JsonParser.parseString(Files.readString(ASSETS.resolve("font/tags.json"))).getAsJsonObject();
        Map<Integer, Integer> out = new HashMap<>();
        for (JsonElement e : font.getAsJsonArray("providers")) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("type").getAsString().equals("space")) {
                p.getAsJsonObject("advances").entrySet().forEach(a -> out.put(a.getKey().codePointAt(0), a.getValue().getAsInt()));
                continue;
            }
            String file = p.get("file").getAsString();
            assertTrue(file.startsWith("tacklebox:font/tags/") && file.equals(file.toLowerCase()), file);
            BufferedImage img = ImageIO.read(ASSETS.resolve("textures/" + file.substring("tacklebox:".length())).toFile());
            assertEquals(7, p.get("height").getAsInt());
            String row = p.getAsJsonArray("chars").get(0).getAsString();
            int cells = row.codePointCount(0, row.length());
            int w = img.getWidth() / cells;
            assertEquals(img.getWidth(), w * cells, file);
            for (int c = 0; c < cells; c++) {
                int last = -1;
                for (int x = 0; x < w; x++) {
                    for (int y = 0; y < img.getHeight(); y++) {
                        if ((img.getRGB(c * w + x, y) >>> 24) != 0) {
                            last = x;
                        }
                    }
                }
                out.put(row.codePointAt(row.offsetByCodePoints(0, c)), last + 2);
            }
        }
        return out;
    }

    static int tagWidth(OrderedText text, Map<Integer, Integer> adv) {
        int[] w = {0};
        text.accept((i, style, cp) -> {
            if (RankTags.TAGS.equals(style.getFont())) {
                assertTrue(adv.containsKey(cp), "no glyph " + Integer.toHexString(cp));
                w[0] += adv.get(cp);
            }
            return true;
        });
        return w[0];
    }

    static MutableText glyph(int cp, int rgb) {
        return Text.literal(Character.toString(cp)).setStyle(Style.EMPTY.withColor(rgb));
    }

    @Test
    void everyRankIsTenPixelsWide() throws IOException {
        Map<Integer, Integer> adv = advances();
        assertEquals(26, java.util.stream.IntStream.range(0xE100, 0xE11A).filter(adv::containsKey).count());
        for (int cp : new int[]{0xF021, 0xF022, 0xF023, 0xF024, 0xF025, 0xF026, 0xF027, 0xF028, 0xF029, 0xF030, 0xF031, 0xF032, 0xF066, 0xF075, 0xF088, 0xF218}) {
            assertEquals(10, tagWidth(RankTags.shorten(glyph(cp, 0xFFFFFF).asOrderedText()), adv), Integer.toHexString(cp));
        }
    }

    @Test
    void aChatLineWithTheNewAdmiralTag() throws IOException {
        MutableText line = Text.literal("[294] ");
        for (int i = 0; i < 45; i++) {
            line.append(glyph(0xF210, 0x400000 + i * 5)).append(glyph(0xEEE1, 0xFFFFFF));
        }
        line.append(Text.literal("")).append(glyph(0xF209, 0xFFAA00)).append(" meowfih » gulp");
        OrderedText out = RankTags.shorten(line.asOrderedText());
        assertEquals(10, tagWidth(out, advances()));
        StringBuilder rest = new StringBuilder();
        out.accept((i, style, cp) -> {
            if (!RankTags.TAGS.equals(style.getFont())) {
                rest.appendCodePoint(cp);
            }
            return true;
        });
        assertEquals("[294]  meowfih » gulp", rest.toString());
    }

    @Test
    void onByDefaultAndInTheSettings() throws IOException {
        assertTrue(new com.google.gson.Gson().fromJson("{}", TackleboxSettings.class).shortRankTags);
        assertTrue(Files.readString(Path.of("src/main/java/dev/landofif/tacklebox/screen/SettingsPages.java")).contains("s.shortRankTags"));
    }
}
