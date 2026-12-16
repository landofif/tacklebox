package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ClickableWidget;

import java.util.ArrayList;
import java.util.List;

/**
 * Takes FOE+'s buttons off your inventory (setting hideFoePlusButtons): its F menu button, the hat and rod
 * position arrows, the button drawer with its toggle, editor button and command buttons, and its search bar
 * (tacklebox's item search takes its place), and the SORT panel left of chests and personal vaults. FOE+ has no
 * setting for most of them.
 *
 * <p>Tacklebox does not reach into FOE+: the buttons are told apart only by where they sit and how big they are
 * (FOE+ 1.1.14 lays them out from the middle of the screen, see docs/dev/foe-plus.md). They are taken out of the
 * screen before each frame, because FOE+ adds them after tacklebox and again whenever its drawer opens.
 */
public final class FoePlusButtons {
    private FoePlusButtons() {}

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("fishonmcextras")) {
            return;
        }
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            boolean inventory = screen instanceof InventoryScreen;
            if (!inventory && !(screen instanceof GenericContainerScreen)) {
                return;
            }
            ScreenEvents.beforeRender(screen).register((sc, ctx, mx, my, delta) -> {
                TackleboxSettings s = TackleboxSettings.get();
                if (s != null && s.hideFoePlusButtons) {
                    var buttons = Screens.getButtons(sc);
                    List<ClickableWidget> gone = new ArrayList<>();
                    for (ClickableWidget b : buttons) {
                        boolean foe = inventory ? isFoePlus(b.getX(), b.getY(), b.getWidth(), b.getHeight(), sc.width, sc.height)
                                : isSortPanel(b.getX(), b.getWidth(), sc.width);
                        if (!(b instanceof Mine) && foe) {
                            gone.add(b);
                        }
                    }
                    gone.forEach(buttons::remove);
                }
            });
        });
    }

    /**
     * FOE+'s SORT panel left of a chest or personal vault (its box, the Bait / Pets / Armor tabs and their sort
     * buttons): 118 wide, ending 4 px left of the 176 wide panel. FOE+ has no setting for it.
     */
    public static boolean isSortPanel(int x, int w, int sw) {
        int left = sw / 2 - 88;
        return x >= left - 4 - 118 && x + w <= left - 4;
    }

    /** Marks tacklebox's own widgets on the inventory, which are never taken out. */
    public interface Mine {}

    /**
     * Whether a widget at (x, y) of size w by h on a screen sw by sh is one of FOE+'s inventory buttons.
     * Everything is relative to the middle of the screen, as FOE+ places it.
     */
    public static boolean isFoePlus(int x, int y, int w, int h, int sw, int sh) {
        int cx = sw / 2, cy = sh / 2;
        if (x == cx + 66 && y == cy - 23 && w == 14 && h == 14) {
            return true; // F: open the FOE+ menu
        }
        if (x == cx - 88 && (y == cy - 74 || y == cy + 61) && w == 7 && h == 13) {
            return true; // the hat and rod position arrows
        }
        if (x == cx - 80 && y == cy - 83 - 22 && w == 160 && h == 18) {
            return true; // its search bar over the inventory
        }
        // the button drawer under the inventory: the toggle (40 by 12), its B editor (12 by 12) and the command
        // buttons, all below the panel (it ends at cy + 83) and inside its width
        boolean below = y >= cy + 83 - 3 && x >= cx - 88 && x + w <= cx + 88;
        return below && h <= 20 && w <= 40 && (w == 40 && h == 12 || w == h);
    }
}
