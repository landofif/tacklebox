package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.input.InvButtons;
import dev.landofif.tacklebox.menu.VaultButtons;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.ui.Hypr;
import dev.landofif.tacklebox.ui.TackleboxScreen;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;

import java.util.List;
import java.util.Map;

/**
 * Where the command buttons go: an outline of your inventory where it sits on screen, with the buttons around
 * it. Drag a button to a spot (a button already there swaps places), scroll to make all of them bigger or
 * smaller. The only place the buttons move; in the inventory they are click only.
 */
public class InvButtonPlaceScreen extends TackleboxScreen {
    private static final int PW = 176, PH = 166;

    private final Screen parent;
    private final TackleboxSettings s = TackleboxSettings.get();
    private List<InvButtons.Spot> spots = List.of();
    private Map<InvButtons.Entry, InvButtons.Spot> placed = Map.of();
    private InvButtons.Entry pressed;
    private double pressX, pressY;
    private boolean dragging;

    public InvButtonPlaceScreen(Screen parent) {
        super(Foe.text("tacklebox · place buttons"));
        this.parent = parent;
    }

    private int px() {
        return (width - PW) / 2;
    }

    private int py() {
        return (height - PH) / 2;
    }

    @Override
    protected void init() {
        int bw = 90;
        int y = height - 24;
        addDrawableChild(ButtonWidget.builder(Foe.text("reset places"), b -> s.invButtonList.forEach(e -> e.spot = -1))
                .dimensions(width / 2 - bw - 2, y, bw, 20)
                .tooltip(Tooltip.of(Foe.sentence("puts every button back down the right edge of the inventory"))).build());
        addDrawableChild(ButtonWidget.builder(Foe.text("done"), b -> close()).dimensions(width / 2 + 2, y, bw, 20).build());
    }

    private void layout() {
        spots = InvButtonOverlay.spots(px(), py(), PW, PH, width, height, true);
        placed = InvButtons.place(s.invButtonList, spots);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        layout();
        int x = px(), y = py();
        // the inventory, as an outline and its 36 slots, so the spots read as "around the inventory"
        Hypr.ring(ctx, x, y, PW, PH, 4, 1, Foe.FAINT);
        for (int row = 0; row < 4; row++) {
            int sy = row == 3 ? y + 142 : y + 84 + row * 18;
            for (int col = 0; col < 9; col++) {
                Foe.buttonOff(ctx, x + 8 + col * 18, sy, 16, 16);
            }
        }
        if (s.vaultButtons) {
            var row = VaultButtons.layout(x, y, PW, PH, height, 0);
            for (int n = 1; n <= 7; n++) {
                Foe.buttonOff(ctx, row.x(n), row.top(), VaultButtons.SIZE, VaultButtons.SIZE);
                ctx.drawCenteredTextWithShadow(textRenderer, String.valueOf(n), row.x(n) + VaultButtons.SIZE / 2 + 1, row.top() + 4, Foe.FAINT);
            }
        }
        InvButtons.Spot target = dragging ? InvButtons.nearest(mouseX, mouseY, spots) : null;
        if (target != null) {
            Hypr.ring(ctx, target.x() - 1, target.y() - 1, target.size() + 2, target.size() + 2, 4, 1, Hypr.acc());
        }
        InvButtons.Entry hot = dragging ? null : InvButtons.at(mouseX, mouseY, placed);
        for (var p : placed.entrySet()) {
            InvButtons.Spot sp = p.getValue();
            if (dragging && p.getKey() == pressed) {
                Foe.buttonOff(ctx, sp.x(), sp.y(), sp.size(), sp.size()); // the place it was lifted from
            } else {
                InvButtonOverlay.face(ctx, sp.x(), sp.y(), sp.size(), p.getKey(), p.getKey() == hot);
            }
        }
        if (dragging && pressed != null) {
            int size = s.invButtonSize;
            InvButtonOverlay.face(ctx, mouseX - size / 2, mouseY - size / 2, size, pressed, true);
        }

        String hint = placed.isEmpty() ? "no buttons with a label and a command yet. add them in the editor."
                : "drag a button to move it. scroll to make them bigger or smaller.";
        ctx.drawCenteredTextWithShadow(textRenderer, Foe.text(hint).withColor(Foe.DIM & 0xFFFFFF), width / 2, 6, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Foe.text("size " + s.invButtonSize).withColor(Foe.DIM & 0xFFFFFF), width / 2, 18, 0xFFFFFFFF);
        if (hot != null) {
            ctx.drawTooltip(textRenderer, net.minecraft.text.Text.literal("/" + InvButtons.command(hot)), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) {
            return true;
        }
        if (click.button() != 0) {
            return false;
        }
        layout();
        pressed = InvButtons.at(click.x(), click.y(), placed);
        pressX = click.x();
        pressY = click.y();
        dragging = false;
        return pressed != null;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (pressed != null && !dragging) {
            dragging = InvButtons.dragging(pressX, pressY, click.x(), click.y());
        }
        return pressed != null || super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (pressed == null) {
            return super.mouseReleased(click);
        }
        if (dragging) {
            layout();
            InvButtons.Spot target = InvButtons.nearest(click.x(), click.y(), spots);
            if (target != null) {
                InvButtons.drop(pressed, target, placed);
            }
        }
        pressed = null;
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int size = InvButtons.resize(s.invButtonSize, vertical);
        if (size != s.invButtonSize) {
            s.invButtonSize = size;
        }
        return true;
    }

    @Override
    public void close() {
        TackleboxSettings.save();
        client.setScreen(parent);
    }
}
