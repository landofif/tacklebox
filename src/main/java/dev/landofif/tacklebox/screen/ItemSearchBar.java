package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.menu.ItemSearch;
import dev.landofif.tacklebox.mixin.HandledScreenAccessor;
import dev.landofif.tacklebox.ui.Foe;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The item search bar (setting itemSearch; matching in menu/ItemSearch) over your inventory, personal vaults and
 * unnamed chests. Matching items get a see-through green square behind them (HandledScreenMixin). What you typed
 * stays while you go between those screens and is cleared when another menu opens. While the bar has focus,
 * keys are for typing: E, number keys and Q do not act on the inventory.
 */
public final class ItemSearchBar {
    private static final int W = 160, H = 16;
    private static final int MARK = 0x9955FF55;

    private static String text = "";
    private static ItemSearch.Query query = ItemSearch.parse("");
    /** Whether a stack matches, by identity; cleared when the query changes. */
    private static final Map<ItemStack, Boolean> hits = new WeakHashMap<>();
    private static Screen on;

    private ItemSearchBar() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof HandledScreen<?>)) {
                return;
            }
            TackleboxSettings s = TackleboxSettings.get();
            if (!shows(screen)) {
                if (s != null && s.itemSearch) {
                    set(""); // like foecollab: another menu starts the search over
                }
                return;
            }
            if (s == null || !s.itemSearch) {
                return;
            }
            Field field = new Field(screen);
            Screens.getButtons(screen).add(field);
            on = screen;
            ScreenEvents.remove(screen).register(sc -> {
                if (on == sc) {
                    on = null;
                }
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((sc, input) -> {
                if (!field.isFocused() || input.key() == GLFW.GLFW_KEY_ESCAPE) {
                    return true;
                }
                if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER) {
                    sc.setFocused(null);
                } else {
                    field.keyPressed(input);
                }
                return false; // the inventory never sees it
            });
            ScreenMouseEvents.allowMouseClick(screen).register((sc, click) -> {
                if (field.isMouseOver(click.x(), click.y())) {
                    if (click.button() == 1) {
                        field.setText(""); // right click empties it
                        return false;
                    }
                    return true;
                }
                if (field.isFocused()) {
                    field.setFocused(false);
                    sc.setFocused(null);
                }
                return true;
            });
        });
    }

    /** Your inventory, a personal vault, or a chest with no name (a placed chest, not a server menu). */
    static boolean shows(Screen screen) {
        if (screen instanceof InventoryScreen) {
            return true;
        }
        if (!(screen instanceof GenericContainerScreen)) {
            return false;
        }
        String title = screen.getTitle().getString();
        return title.isBlank() || title.contains("Personal Vault");
    }

    private static void set(String value) {
        if (!value.equals(text)) {
            text = value;
            query = ItemSearch.parse(value);
            hits.clear();
        }
    }

    /** Called for each slot before it is drawn: a match gets the green square. */
    public static void mark(DrawContext ctx, Object screen, Slot slot) {
        if (screen != on || query.blank() || !slot.hasStack()) {
            return;
        }
        ItemStack st = slot.getStack();
        if (hits.computeIfAbsent(st, x -> ItemSearch.matches(query, x))) {
            ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, MARK);
        }
    }

    /** The bar: centred over the panel, above any command buttons on the inventory's top edge. */
    private static final class Field extends TextFieldWidget implements FoePlusButtons.Mine {
        private final Screen screen;

        Field(Screen screen) {
            super(MinecraftClient.getInstance().textRenderer, 0, 0, W, H, Foe.text("search items"));
            this.screen = screen;
            setMaxLength(128);
            setText(text);
            setPlaceholder(Foe.text("search items").withColor(Foe.DIM & 0xFFFFFF));
            setChangedListener(ItemSearchBar::set);
            setTooltip(Tooltip.of(Text.empty()
                    .append(Foe.sentence("searches names and tooltips. every word has to be there."))
                    .append("\n\n")
                    .append(Foe.sentence("filters: quality, level, rating, luck, scale").formatted(Formatting.GRAY))
                    .append("\n")
                    .append(Foe.sentence("with >, <, >=, <= or =, like rating>=80").formatted(Formatting.GRAY))
                    .append("\n")
                    .append(Foe.sentence("right click empties it").formatted(Formatting.GRAY))));
            place();
        }

        private void place() {
            var a = (HandledScreenAccessor) screen;
            int top = screen instanceof InventoryScreen inv ? InvButtonOverlay.topEdge(inv) : a.tacklebox$y();
            setX(a.tacklebox$x() + (a.tacklebox$width() - W) / 2);
            setY(Math.max(2, top - H - 4));
        }

        @Override
        public void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            place(); // the recipe book and the command buttons move what is above the panel
            super.renderWidget(ctx, mouseX, mouseY, delta);
        }
    }
}
