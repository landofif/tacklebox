package dev.landofif.tacklebox.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.regex.Pattern;

/** The mod's boxes, buttons and text: plain rounded boxes, the normal game font in normal letters. */
public final class Foe {
    public static final int TEXT = 0xFFFFFFFF;
    public static final int DIM = 0xFFAAAAAA;
    /** Lines, bars and outlines only: too faint for text (3.7:1 on black). */
    public static final int FAINT = 0xFF666666;
    /** Done and complete: full bars, maxed levels, finished quests; and headings inside the screens with their own palette. */
    public static final int TITLE = 0xFF55FF55;

    private static final int BUTTON_OFF = 0x33000000;

    private Foe() {}

    /** Names that keep their own capitals. Not inside a word, a path or an address ("play.fishonmc.net", "66xp"). */
    private static final Pattern NAMES = Pattern.compile("(?<![\\w./])(?:(?:xp|fishonmc)(?!\\w|\\.\\w)|foe\\+)");

    /** A capital at the start and after a space that follows one of the {@code ends}. Every other letter stays as written. */
    private static String capitals(String s, String ends) {
        StringBuilder out = new StringBuilder(NAMES.matcher(s).replaceAll(m -> switch (m.group()) {
            case "xp" -> "XP";
            case "fishonmc" -> "FishOnMC";
            default -> "FOE+";
        }));
        for (int i = 0; i < out.length(); i++) {
            boolean after = i > 1 && out.charAt(i - 1) == ' ' && ends.indexOf(out.charAt(i - 2)) >= 0
                    && (out.charAt(i - 2) != '+' || i == 2 || out.charAt(i - 3) == ' '); // "+ word", not "FOE+ buttons"
            if (i == 0 || after) {
                out.setCharAt(i, Character.toUpperCase(out.charAt(i)));
            }
        }
        return out.toString();
    }

    /** "swing style: on" as "Swing style: On": a capital for each part of a label, also after the plus of "+ word". */
    public static String label(String s) {
        return capitals(s, ".!?:·›+");
    }

    /** Labels, titles, headings and buttons. Names a player typed go in a plain {@link Text#literal} instead. */
    public static MutableText text(String s) {
        return Text.literal(label(s));
    }

    /** Descriptions and tooltips: only sentences start with a capital. */
    public static MutableText sentence(String s) {
        return Text.literal(capitals(s, ".!?"));
    }

    public static MutableText bold(String s) {
        return text(s).formatted(Formatting.BOLD);
    }

    /** A see-through rounded box, {@code opacity} percent of its usual fill. */
    public static void box(DrawContext ctx, int x, int y, int w, int h, int opacity) {
        Hypr.rrect(ctx, x, y, w, h, Math.min(4, Math.min(w, h) / 2), plainBox(opacity));
    }

    /** The colour of the plain box: the dark of the buttons, {@code opacity} percent of its usual see-through. */
    static int plainBox(int opacity) {
        return (0xAA * Math.max(0, Math.min(100, opacity)) / 100) << 24 | 0x111113;
    }

    /** A button: a rounded see-through fill that turns lighter grey while hovered. */
    public static void button(DrawContext ctx, int x, int y, int w, int h, boolean hot) {
        Hypr.rrect(ctx, x, y, w, h, Math.min(4, h / 2), hot ? 0xCC3E3E45 : 0x88111113);
    }

    /** A button that cannot be clicked, or the picked one: barely there. */
    public static void buttonOff(DrawContext ctx, int x, int y, int w, int h) {
        Hypr.rrect(ctx, x, y, w, h, Math.min(4, h / 2), BUTTON_OFF);
    }

    /** Draws a hud scaled by {@code percent} around its top left corner (x, y) and returns its rect as it ends up on the screen. */
    public static int[] scaled(DrawContext ctx, int x, int y, int percent, java.util.function.Function<DrawContext, int[]> draw) {
        float k = percent / 100f;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(k, k);
        m.translate(-x, -y);
        int[] r = draw.apply(ctx);
        m.popMatrix();
        return r == null ? null : new int[]{r[0], r[1], Math.round(r[2] * k), Math.round(r[3] * k)};
    }

    /** A title where a panel puts it, inside the top left edge. Alone it is the title of something with no box. */
    public static void title(DrawContext ctx, int x, int y, Text title) {
        if (title != null && !title.getString().isEmpty()) {
            ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, title, x + 8, y + 7, Hypr.acc());
        }
    }

    /** The same title lined up inside a box {@code boxW} wide, with the same 8 pixel edge. */
    public static void title(DrawContext ctx, int x, int y, int boxW, dev.landofif.tacklebox.TackleboxSettings.HudAlign align, Text title) {
        if (title != null && !title.getString().isEmpty()) {
            var tr = MinecraftClient.getInstance().textRenderer;
            ctx.drawTextWithShadow(tr, title, align.x(x + 8, boxW - 16, tr.getWidth(title)), y + 7, Hypr.acc());
        }
    }

    /** A box with its title inside the top edge. */
    public static void panel(DrawContext ctx, int x, int y, int w, int h, Text title, int opacity) {
        box(ctx, x, y, w, h, opacity);
        title(ctx, x, y, title);
    }
}
