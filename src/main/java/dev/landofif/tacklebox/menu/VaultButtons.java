package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.mixin.HandledScreenAccessor;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.ui.Hypr;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;

import java.util.function.Consumer;

/**
 * A row of buttons 1 to 7 under your inventory and under an open personal vault: clicking one types /pv n. Only
 * the player's own click sends anything. The vault that is open is shown picked and does nothing.
 */
public final class VaultButtons {
    public static final int SIZE = 16;
    static final int GAP = 2;
    /** Space between the panel's bottom edge and the row. */
    static final int MARGIN = 4;

    static Consumer<String> sender = command -> {
        var player = MinecraftClient.getInstance().player;
        if (player != null) {
            player.networkHandler.sendChatCommand(command);
        }
    };

    private VaultButtons() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof HandledScreen<?>)) {
                return;
            }
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render(s, ctx, mx, my));
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                Row row = row(s);
                return row == null || !click(row, click.x(), click.y(), click.button());
            });
        });
    }

    /** Where the row goes for a panel at (x, y, w, h) on a screen of height screenH, and which vault is open (0 for none). */
    public record Row(int left, int top, int open) {
        public static int width() {
            return Vaults.COUNT * SIZE + (Vaults.COUNT - 1) * GAP;
        }

        /** Left edge of button n (1-7). */
        public int x(int n) {
            return left + (n - 1) * (SIZE + GAP);
        }

        /** The button under the mouse, 1-7, or 0. */
        int at(double mx, double my) {
            if (my < top || my >= top + SIZE || mx < left) {
                return 0;
            }
            int i = (int) ((mx - left) / (SIZE + GAP));
            return i < Vaults.COUNT && mx < x(i + 1) + SIZE ? i + 1 : 0;
        }
    }

    /** Centred under the panel; above it when there is no room below. */
    public static Row layout(int x, int y, int w, int h, int screenH, int open) {
        int left = x + (w - Row.width()) / 2;
        int top = y + h + MARGIN;
        if (top + SIZE > screenH) {
            top = Math.max(0, y - MARGIN - SIZE);
        }
        return new Row(left, top, open);
    }

    /** True when the click hit a button (the screen doesn't get it then); sends /pv n for a vault that isn't open. */
    static boolean click(Row row, double mx, double my, int button) {
        int n = row.at(mx, my);
        if (n == 0 || button != 0) {
            return false;
        }
        if (n != row.open()) {
            sender.accept("pv " + n);
        }
        return true;
    }

    /** The row for this screen, or null when it has none: the setting is off, or it is not your inventory or a vault. */
    private static Row row(Screen screen) {
        if (!TackleboxSettings.get().vaultButtons) {
            return null;
        }
        int open = Vaults.number(screen);
        if (open == 0 && !(screen instanceof InventoryScreen) || !(screen instanceof HandledScreenAccessor a)) {
            return null;
        }
        return layout(a.tacklebox$x(), a.tacklebox$y(), a.tacklebox$width(), a.tacklebox$height(), screen.height, open);
    }

    private static void render(Screen screen, DrawContext ctx, int mx, int my) {
        Row row = row(screen);
        if (row == null) {
            return;
        }
        var font = MinecraftClient.getInstance().textRenderer;
        int hot = row.at(mx, my);
        for (int n = 1; n <= Vaults.COUNT; n++) {
            int bx = row.x(n);
            boolean open = n == row.open();
            if (open) {
                Foe.buttonOff(ctx, bx, row.top(), SIZE, SIZE);
            } else {
                Foe.button(ctx, bx, row.top(), SIZE, SIZE, n == hot);
            }
            ctx.drawCenteredTextWithShadow(font, String.valueOf(n), bx + SIZE / 2 + 1, row.top() + 4, open ? Hypr.acc() : 0xFFFFFFFF);
        }
        if (hot != 0) {
            ctx.drawTooltip(font, Foe.text(hot == row.open() ? "vault " + hot + " is open" : "open vault " + hot), mx, my);
        }
    }
}
