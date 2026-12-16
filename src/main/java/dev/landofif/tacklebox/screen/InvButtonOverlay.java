package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.input.InvButtons;
import dev.landofif.tacklebox.menu.VaultButtons;
import dev.landofif.tacklebox.mixin.HandledScreenAccessor;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.ui.Hypr;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;

/**
 * Draws the command buttons (input/InvButtons) around your own inventory. A left press on one sends its command
 * at once, so there is no wait for the release; the buttons do not move here (they are placed and resized in
 * InvButtonPlaceScreen). Mouse presses on a button never reach the inventory, so holding an item and clicking a
 * button does not drop it.
 */
public final class InvButtonOverlay {
    private InvButtonOverlay() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            TackleboxSettings s = TackleboxSettings.get();
            if (!(screen instanceof InventoryScreen inv) || s == null || !s.invButtons) {
                return;
            }
            State st = new State(inv, s.invButtonList);
            for (InvButtons.Entry e : s.invButtonList) {
                if (InvButtons.shown(e)) {
                    Screens.getButtons(screen).add(new Btn(st, e));
                }
            }
            if (Screens.getButtons(screen).stream().noneMatch(b -> b instanceof Btn)) {
                return;
            }
            ScreenMouseEvents.allowMouseClick(screen).register((sc, click) -> !st.press(click));
            ScreenMouseEvents.allowMouseRelease(screen).register((sc, click) -> !st.release());
        });
    }

    /** The spots around this inventory, with the vault row kept clear; shared with the place screen. */
    static List<InvButtons.Spot> spots(int x, int y, int w, int h, int sw, int sh, boolean leftFree) {
        int[] vaultRow = null;
        TackleboxSettings set = TackleboxSettings.get();
        if (set != null && set.vaultButtons) {
            var row = VaultButtons.layout(x, y, w, h, sh, 0);
            vaultRow = new int[]{row.left(), row.top(), VaultButtons.Row.width(), VaultButtons.SIZE};
        }
        return InvButtons.spots(x, y, w, h, sw, sh, leftFree, vaultRow, set == null ? InvButtons.SIZE : set.invButtonSize);
    }

    /**
     * The highest y a button takes over the inventory, or the panel's own top when none sits there, so the
     * item search can go above them.
     */
    public static int topEdge(InventoryScreen screen) {
        var a = (HandledScreenAccessor) screen;
        TackleboxSettings set = TackleboxSettings.get();
        int top = a.tacklebox$y();
        if (set == null || !set.invButtons) {
            return top;
        }
        State st = new State(screen, set.invButtonList);
        st.layout();
        for (InvButtons.Spot s : st.placed.values()) {
            top = Math.min(top, s.y());
        }
        return top;
    }

    /** The open inventory's buttons, where they are this frame, and whether a press on one is held. */
    private static final class State {
        private final InventoryScreen screen;
        private final List<InvButtons.Entry> entries;
        private Map<InvButtons.Entry, InvButtons.Spot> placed = Map.of();
        private boolean holding;

        State(InventoryScreen screen, List<InvButtons.Entry> entries) {
            this.screen = screen;
            this.entries = entries;
        }

        /** The panel moves when the recipe book opens, so the spots are worked out every frame. */
        void layout() {
            var a = (HandledScreenAccessor) screen;
            int x = a.tacklebox$x(), y = a.tacklebox$y(), w = a.tacklebox$width(), h = a.tacklebox$height();
            boolean leftFree = x <= (screen.width - w) / 2; // shifted right means the recipe book sits on the left
            placed = InvButtons.place(entries, spots(x, y, w, h, screen.width, screen.height, leftFree));
        }

        /** A left press on a button sends it right away; any press on a button is kept from the inventory. */
        boolean press(Click click) {
            InvButtons.Entry e = InvButtons.at(click.x(), click.y(), placed);
            if (e == null) {
                return false;
            }
            if (click.button() == 0) {
                run(e);
            }
            holding = true;
            return true;
        }

        /** The release of a press that went to a button is kept from the inventory too. */
        boolean release() {
            boolean was = holding;
            holding = false;
            return was;
        }
    }

    static void run(InvButtons.Entry e) {
        var mc = MinecraftClient.getInstance();
        String cmd = InvButtons.command(e);
        if (mc.player != null && !cmd.isEmpty()) {
            mc.player.networkHandler.sendChatCommand(cmd);
        }
    }

    /** The button itself: the flat button fill and the label in the middle, at any size. */
    static void face(DrawContext ctx, int x, int y, int size, InvButtons.Entry e, boolean hot) {
        Foe.button(ctx, x, y, size, size, hot);
        var tr = MinecraftClient.getInstance().textRenderer;
        String label = InvButtons.cleanLabel(e.label);
        int tw = tr.getWidth(label);
        ctx.drawTextWithShadow(tr, label, x + (size - tw + 1) / 2, y + (size - 8) / 2, 0xFFFFFFFF);
    }

    /** A real widget for each button, so Tab reaches it and Enter or Space runs it. The mouse goes through State. */
    private static final class Btn extends ClickableWidget implements FoePlusButtons.Mine {
        private final State st;
        private final InvButtons.Entry entry;

        Btn(State st, InvButtons.Entry entry) {
            super(0, 0, 0, 0, Text.literal(InvButtons.cleanLabel(entry.label) + ", /" + InvButtons.command(entry)));
            this.st = st;
            this.entry = entry;
            setTooltip(Tooltip.of(Text.literal("/" + InvButtons.command(entry))));
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            st.layout();
            InvButtons.Spot s = st.placed.get(entry);
            if (s == null) { // no room on this window
                setDimensions(0, 0);
                return;
            }
            setX(s.x());
            setY(s.y());
            setDimensions(s.size(), s.size());
            face(ctx, s.x(), s.y(), s.size(), entry, isHovered() || isFocused());
            if (isFocused()) {
                Hypr.ring(ctx, s.x() - 1, s.y() - 1, s.size() + 2, s.size() + 2, 4, 1, Hypr.acc());
            }
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            int k = input.key();
            if (isFocused() && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER || k == GLFW.GLFW_KEY_SPACE)) {
                run(entry);
                return true;
            }
            return false;
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }
}
