package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.input.InvButtons;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.ui.TackleboxScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Formatting;

import java.util.List;

/** The inventory command buttons: a label of one or two characters and the command each one sends. */
public class InvButtonScreen extends TackleboxScreen {
    private static final int LABEL_W = 34;

    private final Screen parent;
    private final TackleboxSettings s = TackleboxSettings.get();
    private RowListWidget list;
    private ButtonWidget add;

    public InvButtonScreen(Screen parent) {
        super(Foe.text("tacklebox · command buttons"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = Math.min(440, width - 20);
        int left = (width - w) / 2;
        list = new RowListWidget(client, left, 40, w, height - 40 - 36, 24);
        addDrawableChild(list);
        int bw = (w - 8) / 3;
        int y = height - 28;
        add = addDrawableChild(ButtonWidget.builder(Foe.text("+ button"), b -> {
            s.invButtonList.add(new InvButtons.Entry());
            rebuild();
        }).dimensions(left, y, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Foe.text("place buttons"), b -> {
            TackleboxSettings.save();
            client.setScreen(new InvButtonPlaceScreen(this));
        }).dimensions(left + bw + 4, y, bw, 20)
                .tooltip(Tooltip.of(Foe.sentence("drag the buttons around your inventory and scroll to resize them"))).build());
        addDrawableChild(ButtonWidget.builder(Foe.text("done"), b -> close()).dimensions(left + 2 * (bw + 4), y, bw, 20).build());
        rebuild();
    }

    private void rebuild() {
        double scroll = list.getScrollY();
        list.clearRows();
        int cmdW = Math.max(60, list.getRowWidth() - LABEL_W - 20 - 2 * 4);
        for (InvButtons.Entry e : s.invButtonList) {
            TextFieldWidget label = new TextFieldWidget(textRenderer, 0, 0, LABEL_W, 20, Foe.text("label"));
            label.setMaxLength(4); // two characters, an emoji takes two of these
            label.setTextPredicate(v -> v.codePointCount(0, v.length()) <= 2);
            label.setText(e.label);
            label.setPlaceholder(Foe.text("ab").formatted(Formatting.DARK_GRAY));
            label.setChangedListener(v -> e.label = InvButtons.cleanLabel(v));
            label.setTooltip(Tooltip.of(Foe.sentence("what the button shows, one or two characters")));

            TextFieldWidget command = new TextFieldWidget(textRenderer, 0, 0, cmdW, 20, Foe.text("command"));
            command.setMaxLength(256);
            command.setText(e.command);
            command.setPlaceholder(Foe.text("command, like /pv 1").formatted(Formatting.DARK_GRAY));
            command.setChangedListener(v -> e.command = v);

            ButtonWidget delete = ButtonWidget.builder(Foe.text("✕").formatted(Formatting.RED), b -> {
                s.invButtonList.remove(e);
                rebuild();
            }).dimensions(0, 0, 20, 20).tooltip(Tooltip.of(Foe.sentence("remove this button"))).build();
            list.addRow(new RowListWidget.Row(List.<ClickableWidget>of(label, command, delete)));
        }
        list.setScrollY(scroll);
        add.active = s.invButtonList.size() < InvButtons.MAX;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        String hint = s.invButtons ? "click a button in your inventory to send its command. move them with place buttons."
                : "command buttons are off. switch them on in settings, inventory page.";
        ctx.drawCenteredTextWithShadow(textRenderer, Foe.text(hint).withColor(Foe.DIM & 0xFFFFFF), width / 2, 23, 0xFFFFFFFF);
        if (s.invButtonList.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Foe.text("no buttons yet. click + button to add one.")
                    .withColor(Foe.DIM & 0xFFFFFF), width / 2, 70, 0xFFFFFFFF);
        }
    }

    @Override
    public void close() {
        TackleboxSettings.save();
        client.setScreen(parent);
    }
}
