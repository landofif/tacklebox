package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.input.InvButtons;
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
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;

/**
 * Draws the command buttons (input/InvButtons) around your own inventory. A press that does not move sends
 * the command, once; a press that moves drags the button, and letting go snaps it to the nearest spot.
 * Mouse presses on a button never reach the inventory, so holding an item and clicking a button does not drop it.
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
            ScreenEvents.afterRender(screen).register((sc, ctx, mx, my, delta) -> st.drawDrag(ctx, mx, my));
            ScreenMouseEvents.allowMouseClick(screen).register((sc, click) -> !st.press(click));
            ScreenMouseEvents.allowMouseRelease(screen).register((sc, click) -> !st.release(click));
        });
    }

    /** The open inventory's buttons, where they are this frame, and the one being pressed. */
    private static final class State {
        private final InventoryScreen screen;
        private final List<InvButtons.Entry> entries;
        private List<InvButtons.Spot> spots = List.of();
        private Map<InvButtons.Entry, InvButtons.Spot> placed = Map.of();
        private InvButtons.Entry pressed;
        private double pressX, pressY;
        private boolean dragging;

        State(InventoryScreen screen, List<InvButtons.Entry> entries) {
            this.screen = screen;
            this.entries = entries;
        }

        /** The panel moves when the recipe book opens, so the spots are worked out every frame. */
        void layout() {
            var a = (HandledScreenAccessor) screen;
            int x = a.tacklebox$x(), y = a.tacklebox$y(), w = a.tacklebox$width(), h = a.tacklebox$height();
            boolean leftFree = x <= (screen.width - w) / 2; // shifted right means the recipe book sits on the left
            int[] vaultRow = null;
            TackleboxSettings set = TackleboxSettings.get();
            if (set != null && set.vaultButtons) {
                var row = dev.landofif.tacklebox.menu.VaultButtons.layout(x, y, w, h, screen.height, 0);
                vaultRow = new int[]{row.left(), row.top(), dev.landofif.tacklebox.menu.VaultButtons.Row.width(), dev.landofif.tacklebox.menu.VaultButtons.SIZE};
            }
            spots = InvButtons.spots(x, y, w, h, screen.width, screen.height, leftFree, vaultRow);
            placed = InvButtons.place(entries, spots);
        }

        InvButtons.Entry at(double mx, double my) {
            for (var p : placed.entrySet()) {
                InvButtons.Spot s = p.getValue();
                if (mx >= s.x() && mx < s.x() + InvButtons.SIZE && my >= s.y() && my < s.y() + InvButtons.SIZE) {
                    return p.getKey();
                }
            }
            return null;
        }

        boolean press(Click click) {
            if (click.button() != 0) {
                return at(click.x(), click.y()) != null; // other buttons do nothing on a command button
            }
            pressed = at(click.x(), click.y());
            pressX = click.x();
            pressY = click.y();
            dragging = false;
            return pressed != null;
        }

        boolean release(Click click) {
            if (pressed == null) {
                return false;
            }
            InvButtons.Entry e = pressed;
            pressed = null;
            if (dragging || InvButtons.dragging(pressX, pressY, click.x(), click.y())) {
                dragging = false;
                InvButtons.Spot target = InvButtons.nearest(click.x(), click.y(), spots);
                if (target != null) {
                    InvButtons.drop(e, target, placed);
                    TackleboxSettings.save();
                    layout();
                }
            } else if (at(click.x(), click.y()) == e) {
                run(e);
            }
            return true;
        }

        void drawDrag(DrawContext ctx, int mx, int my) {
            if (pressed == null) {
                return;
            }
            if (!dragging) {
                dragging = InvButtons.dragging(pressX, pressY, mx, my);
                if (!dragging) {
                    return;
                }
            }
            InvButtons.Spot target = InvButtons.nearest(mx, my, spots);
            if (target != null) {
                Hypr.ring(ctx, target.x() - 1, target.y() - 1, InvButtons.SIZE + 2, InvButtons.SIZE + 2, 4, 1, Hypr.acc());
            }
            int x = mx - InvButtons.SIZE / 2, y = my - InvButtons.SIZE / 2;
            face(ctx, x, y, pressed, true);
        }
    }

    static void run(InvButtons.Entry e) {
        var mc = MinecraftClient.getInstance();
        String cmd = InvButtons.command(e);
        if (mc.player != null && !cmd.isEmpty()) {
            mc.player.networkHandler.sendChatCommand(cmd);
        }
    }

    /** The button itself: the flat button fill and the label in the middle. */
    static void face(DrawContext ctx, int x, int y, InvButtons.Entry e, boolean hot) {
        Foe.button(ctx, x, y, InvButtons.SIZE, InvButtons.SIZE, hot);
        var tr = MinecraftClient.getInstance().textRenderer;
        String label = InvButtons.cleanLabel(e.label);
        int tw = tr.getWidth(label);
        ctx.drawTextWithShadow(tr, label, x + (InvButtons.SIZE - tw + 1) / 2, y + 4, 0xFFFFFFFF);
    }

    /** A real widget for each button, so Tab reaches it and Enter or Space runs it. The mouse goes through State. */
    private static final class Btn extends ClickableWidget {
        private final State st;
        private final InvButtons.Entry entry;

        Btn(State st, InvButtons.Entry entry) {
            super(0, 0, 0, 0, Text.literal(InvButtons.cleanLabel(entry.label) + ", /" + InvButtons.command(entry)));
            this.st = st;
            this.entry = entry;
            setTooltip(Tooltip.of(Text.literal("/" + InvButtons.command(entry)).append("\n")
                    .append(Foe.sentence("drag to move").formatted(Formatting.GRAY))));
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
            setDimensions(InvButtons.SIZE, InvButtons.SIZE);
            if (st.pressed == entry && st.dragging) {
                Foe.buttonOff(ctx, s.x(), s.y(), InvButtons.SIZE, InvButtons.SIZE); // the empty place it was lifted from
                return;
            }
            face(ctx, s.x(), s.y(), entry, isHovered() || isFocused());
            if (isFocused()) {
                Hypr.ring(ctx, s.x() - 1, s.y() - 1, InvButtons.SIZE + 2, InvButtons.SIZE + 2, 4, 1, Hypr.acc());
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
