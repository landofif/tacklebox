package dev.landofif.tacklebox.hud;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.ui.Foe;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.List;

/**
 * A hud of text rows: a title in the accent (when the hud's heading is on), then label and value rows
 * with a shadow and no box. The slots left hud draws through this.
 */
public final class TextHud {
    /** A row; a colour of 0 is the default (dim label, white value). */
    public record Row(String label, String value, int labelColor, int valueColor) {
        public Row(String label, String value) {
            this(label, value, 0, 0);
        }
    }

    private TextHud() {}

    /** Draws the rows at the hud's saved spot and returns {x, y, w, h}, or null when there are none. */
    public static int[] draw(DrawContext ctx, HudSpot spot, String title, List<Row> rows) {
        if (rows.isEmpty()) {
            return null;
        }
        return spot.pos.draw(ctx, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(),
                (x, y) -> Foe.scaled(ctx, x, y, spot.scale, c -> drawAt100(c, x, y, spot.align, spot.heading ? title : null, rows)));
    }

    /** {@code title} is null while the hud's heading is off: the rows move up. */
    private static int[] drawAt100(DrawContext ctx, int x, int y, TackleboxSettings.HudAlign align, String title, List<Row> rows) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int w = title == null ? 0 : tr.getWidth(Foe.text(title));
        for (Row r : rows) {
            w = Math.max(w, width(tr, r));
        }
        w += 16;
        int top = title == null ? 4 : 20;
        if (title != null) {
            Foe.title(ctx, x, y, w, align, Foe.text(title));
        }
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int ry = y + top + i * 11;
            Text l = Foe.text(r.label()), v = Foe.text(r.value());
            int lx = x + 8, vx = x + w - 8 - tr.getWidth(v); // left keeps the values in a column on the right
            if (align != TackleboxSettings.HudAlign.LEFT) {
                lx = align.x(x + 8, w - 16, width(tr, r));
                vx = lx + tr.getWidth(l) + 12;
            }
            ctx.drawTextWithShadow(tr, l, lx, ry, r.labelColor() != 0 ? r.labelColor() : Foe.DIM);
            ctx.drawTextWithShadow(tr, v, vx, ry, r.valueColor() != 0 ? r.valueColor() : Foe.TEXT);
        }
        return new int[]{x, y, w, top + 5 + rows.size() * 11};
    }

    private static int width(TextRenderer tr, Row r) {
        return tr.getWidth(Foe.text(r.label())) + (r.value().isEmpty() ? 0 : 12 + tr.getWidth(Foe.text(r.value())));
    }
}
