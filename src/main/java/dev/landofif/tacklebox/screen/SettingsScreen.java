package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.display.TitleOverlay;
import dev.landofif.tacklebox.screen.SettingsPages.Page;
import dev.landofif.tacklebox.screen.SettingsPages.Row;
import dev.landofif.tacklebox.screen.SettingsPages.Section;
import dev.landofif.tacklebox.screen.SettingsPages.TextRow;
import dev.landofif.tacklebox.screen.SettingsPages.Tile;
import dev.landofif.tacklebox.trigger.Alerts;
import dev.landofif.tacklebox.trigger.Trigger;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import dev.landofif.tacklebox.trigger.TriggerStore;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.ui.Hypr;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /tacklebox: the mods own settings as three columns. The pages at the left (an item and a name each), the groups of the
 * picked page in the middle with their on/off switch, and the settings of the picked group at the right. The tools page
 * lists its links in the middle; the alerts page has headings there and a preview over the settings of an alert. Search shows
 * the matching settings of every page at the right. The columns fill the window. Nothing slides or pops: the screen and the
 * right column fade in over {@link #FADE_MS}.
 */
public class SettingsScreen extends Screen {
    private static final int GAP = 6, PAD = 8, HEAD_H = 28, ROW_H = 22, LIST_H = 24, R = 4, FADE_MS = 200;
    /** Settings do not stretch past this, so a label stays near its control. */
    private static final int MAX_ROW = 480;
    /** From this width on, the settings of an alert sit in two columns. */
    private static final int TWO_COLUMNS = 330;

    private final Screen parent;
    private final List<Page> pages = SettingsPages.build(this::opened);
    private final SettingsNav nav = new SettingsNav(pages.size());
    private final Map<String, ItemStack> icons = new HashMap<>();
    private final long openedAt = Util.getMeasuringTimeMs();
    private long last = openedAt, closeAt = -1, detailAt = openedAt, tipSince;
    private float dt, scroll, scrollTarget;
    private int groupScroll, contentH;
    private String query = "";
    private List<Section> found = List.of();
    private TextFieldWidget search;
    private Row dragging, tipRow;
    /** The line of text being edited and the field over it, or null. */
    private TextRow editing;
    private TextFieldWidget field;
    /** 1 while "play it" shows an alert: the settings are out of the way. */
    private float aside;
    /** Keyboard focus: which column ({@link SettingsNav#SEARCH} and on), the link or setting in it, and whether to draw it. */
    private int area = SettingsNav.SEARCH, cursor;
    private boolean keys, reveal;
    /** The columns: left edge, then the widths of pages, groups and settings; and the top and height of all three. */
    private int[] col = new int[4];
    private int top, panelH;

    public SettingsScreen(Screen parent) {
        this(parent, null);
    }

    /** Opens on the page called {@code page}, or the first one. */
    public SettingsScreen(Screen parent, String page) {
        super(Foe.text("tacklebox"));
        this.parent = parent;
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).name().equals(page)) {
                nav.page(i);
            }
        }
    }

    private boolean narrow() {
        return width < SettingsNav.NARROW;
    }

    private int groupsX() {
        return col[0] + col[1] + GAP;
    }

    private int detailX() {
        return groupsX() + col[2] + GAP;
    }

    private Page page() {
        return pages.get(nav.page);
    }

    @Override
    protected void init() {
        endEdit();
        col = SettingsNav.columns(width, GAP);
        top = SettingsNav.OUT;
        panelH = height - 2 * top;
        // the search sits over the pages; when those are icons only, in the heading of the groups
        int sx = narrow() ? groupsX() + 6 : col[0] + 6, sw = (narrow() ? col[2] : col[1]) - 12;
        search = new TextFieldWidget(textRenderer, sx + 7, top + 9, sw - 14, 10, Text.empty());
        search.setDrawsBackground(false);
        search.setMaxLength(40);
        search.setEditableColor(Hypr.TEXT);
        search.setPlaceholder(Foe.text("search").withColor(Hypr.MUTED & 0xFFFFFF));
        search.setText(query);
        search.setChangedListener(this::onQuery);
        addDrawableChild(search);
        setInitialFocus(search);
    }

    @Override
    public void removed() {
        endEdit();
        stopPlaying();
        TackleboxSettings.save();
        Alerts.save();
        TriggerStore.save();
    }

    /** Closes with a fade; the screen goes away in {@link #tick}. */
    @Override
    public void close() {
        if (closeAt < 0) {
            closeAt = Util.getMeasuringTimeMs();
        }
    }

    @Override
    public void tick() {
        if (closeAt >= 0 && Util.getMeasuringTimeMs() - closeAt >= FADE_MS) {
            client.setScreen(parent);
        }
    }

    // state changes

    /** The right column shows something else: start at its top and fade it in. */
    private void changed() {
        endEdit();
        detailAt = Util.getMeasuringTimeMs();
        scroll = scrollTarget = 0;
        dragging = null;
        cursor = 0;
    }

    private void go(int to) {
        if (closeAt < 0 && nav.page(to)) {
            groupScroll = 0;
            clearSearch();
            changed();
        }
    }

    private void pick(int group) {
        boolean wasSearch = !query.isEmpty();
        clearSearch();
        if (wasSearch || group != nav.group()) {
            nav.group(group);
            changed();
        }
    }

    /** The list of alerts changed: show {@code alert}, or what took the place of a deleted one (null). */
    private void opened(Trigger alert) {
        List<Tile> tiles = page().tiles();
        int at = Math.min(nav.group(), tiles.size() - 1);
        for (int i = 0; i < tiles.size(); i++) {
            if (alert != null && tiles.get(i).preview() != null && tiles.get(i).preview().trigger() == alert) {
                at = i;
            }
        }
        nav.group(at);
        clearSearch();
        changed();
        revealGroup(at);
    }

    /** A line of text is clicked: a real text field takes its place until Enter, Escape, Tab or a click elsewhere. */
    private void edit(TextRow row) {
        endEdit();
        editing = row;
        row.editing = true;
        field = new TextFieldWidget(textRenderer, row.bx + 5, row.by + 3, row.box - 10, 10, Text.literal(row.name));
        field.setDrawsBackground(false);
        field.setMaxLength(row.max);
        field.setEditableColor(Hypr.TEXT);
        field.setText(row.get.get());
        field.setChangedListener(row.set);
        addSelectableChild(field);
        setFocused(field);
    }

    private void endEdit() {
        if (editing != null) {
            editing.editing = false;
            editing = null;
            remove(field);
            field = null;
            setFocused(null);
            area = SettingsNav.SETTINGS;
        }
    }

    private boolean playing() {
        return Util.getMeasuringTimeMs() < AlertsPage.playUntil;
    }

    private void stopPlaying() {
        if (playing()) {
            AlertsPage.playUntil = 0;
            TitleOverlay.clear();
        }
    }

    private void clearSearch() {
        if (!query.isEmpty()) {
            query = "";
            found = List.of();
            search.setText("");
        }
    }

    private void onQuery(String text) {
        String q = text.trim().toLowerCase(Locale.ROOT);
        if (q.equals(query)) {
            return;
        }
        boolean wasSearch = !query.isEmpty();
        query = q;
        List<Section> hits = new ArrayList<>();
        if (!q.isEmpty()) {
            for (Page p : pages) {
                for (Tile t : p.tiles()) {
                    List<Row> rows = t.rows().stream().filter(r -> r.name.contains(q) || r.desc.toLowerCase(Locale.ROOT).contains(q)).toList();
                    if (!rows.isEmpty()) {
                        hits.add(new Section(Foe.smallCaps(p.name() + " › " + title(t)), rows, false));
                    }
                }
            }
        }
        found = hits;
        if (wasSearch && !q.isEmpty()) {
            scroll = scrollTarget = 0; // typing more letters updates the list in place
        } else {
            changed();
        }
    }

    /** The headings and rows of the right column. */
    private List<Section> sections() {
        if (!query.isEmpty()) {
            return found;
        }
        if (page().links()) {
            return List.of();
        }
        return tile().sections();
    }

    private Tile tile() {
        return page().tiles().get(page().links() ? 0 : nav.group());
    }

    /** The alert whose preview is over the settings, or null. */
    private AlertsPage.Preview preview() {
        return query.isEmpty() ? tile().preview() : null;
    }

    /** An alert you made is called what you type. */
    private static String title(Tile t) {
        String name = t.preview() == null ? t.title() : t.preview().trigger().name;
        return name.isBlank() ? "(no name)" : name;
    }

    /** The rows of the middle column: the links of the tools page, or one row per group. */
    private int listSize() {
        return page().links() ? page().tiles().get(0).rows().size() : page().tiles().size();
    }

    private int maxGroupScroll() {
        int[] tops = tops();
        return Math.max(0, tops[tops.length - 1] + 4 - (panelH - HEAD_H));
    }

    /** Where the entries of the middle column start, counted from its top; the last number is its end. */
    private int[] tops() {
        boolean[] heading = new boolean[listSize()];
        for (int i = 0; i < heading.length && !page().links(); i++) {
            heading[i] = page().tiles().get(i).above() != null;
        }
        return SettingsNav.tops(heading, LIST_H);
    }

    private void revealGroup(int i) {
        boolean heading = !page().links() && page().tiles().get(i).above() != null;
        int up = heading ? SettingsNav.HEADING_H : 0; // the heading comes along
        groupScroll = Math.min(maxGroupScroll(), SettingsNav.reveal(groupScroll, tops()[i] - up, LIST_H + up, panelH - HEAD_H));
    }

    /** All pages fit, also in a small window. */
    private int pageH() {
        return Math.min(LIST_H, (top + panelH - 4 - pagesTop()) / pages.size());
    }

    private int listTop() {
        return top + HEAD_H - groupScroll;
    }

    private int previewH() {
        return Math.max(56, Math.min(130, panelH * 36 / 100));
    }

    /** The top of the part that scrolls in the right column. */
    private int settingsTop() {
        return top + HEAD_H + (preview() == null ? 0 : previewH() + 4);
    }

    private int pagesTop() {
        return top + (narrow() ? 6 : HEAD_H);
    }

    // input

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closeAt >= 0) {
            return true;
        }
        keys = false;
        double mx = click.x(), my = click.y();
        if (playing()) {
            stopPlaying();
            return true;
        }
        if (editing != null) {
            if (in(mx, my, editing.bx, editing.by, editing.box, Row.H)) {
                return super.mouseClicked(click, doubled);
            }
            endEdit();
        }
        if (in(mx, my, detailX() + col[3] - 22, top + 4, 20, 20)) {
            close();
            return true;
        }
        if (in(mx, my, col[0], pagesTop(), col[1], pages.size() * pageH())) {
            go((int) (my - pagesTop()) / pageH());
            return true;
        }
        if (in(mx, my, groupsX(), top + HEAD_H, col[2], panelH - HEAD_H)) {
            int i = SettingsNav.at(tops(), LIST_H, my - listTop());
            if (i >= 0) {
                if (page().links()) {
                    page().tiles().get(0).rows().get(i).click(mx, click.button());
                } else {
                    Row main = page().tiles().get(i).main();
                    if (page().tiles().get(i).press() != null) {
                        page().tiles().get(i).press().run();
                    } else if (main != null && mx >= groupsX() + col[2] - PAD - main.width(textRenderer) - 4) {
                        main.click(mx, click.button());
                    } else {
                        pick(i);
                    }
                }
            }
            return true;
        }
        if (in(mx, my, detailX(), top + HEAD_H, col[3], panelH - HEAD_H)) {
            for (Row r : detailRows()) {
                boolean scrolls = preview() == null || r != preview().play();
                if (in(mx, my, r.x, r.y, r.w, ROW_H) && (!scrolls || my >= settingsTop())) { // not the part of a row under the preview
                    if (r instanceof TextRow text) {
                        edit(text);
                    } else {
                        r.click(mx, click.button());
                    }
                    if (r.drags()) {
                        dragging = r;
                    }
                    return true;
                }
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging != null) {
            dragging.drag(click.x());
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        endEdit(); // its row may scroll away
        if (mx < groupsX()) {
            go(nav.page - (int) Math.signum(vertical)); // scrolling the pages walks through them
        } else if (mx < detailX()) {
            groupScroll = Math.max(0, Math.min(maxGroupScroll(), groupScroll - (int) Math.signum(vertical) * LIST_H));
        } else {
            scrollTarget -= (float) vertical * 30; // clamped when drawn
        }
        return true;
    }

    /** Every setting the right column shows, top to bottom; "play it" sits over them. */
    private List<Row> detailRows() {
        List<Row> rows = new ArrayList<>();
        if (preview() != null) {
            rows.add(preview().play());
        }
        sections().forEach(s -> rows.addAll(s.rows()));
        return rows;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (playing()) {
            stopPlaying();
            return true;
        }
        if (editing != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_TAB) {
                endEdit();
            } else {
                field.keyPressed(input);
            }
            return true;
        }
        int n = key - GLFW.GLFW_KEY_1;
        if ((input.modifiers() & GLFW.GLFW_MOD_ALT) != 0 && n >= 0 && n < pages.size()) {
            go(n);
            return true;
        }
        if (closeAt >= 0) {
            return true;
        }
        if (search.isFocused()) {
            area = SettingsNav.SEARCH;
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            area = SettingsNav.nextArea(area, (input.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0);
            if (area == SettingsNav.GROUPS && !page().links()) {
                cursor = 0;
            }
            setFocused(area == SettingsNav.SEARCH ? search : null);
            keys = reveal = true;
            return true;
        }
        if (area == SettingsNav.SEARCH) {
            return super.keyPressed(input);
        }
        int move = key == GLFW.GLFW_KEY_UP ? -1 : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
        int dir = key == GLFW.GLFW_KEY_LEFT ? -1 : key == GLFW.GLFW_KEY_RIGHT ? 1 : 0;
        boolean press = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE;
        if (move == 0 && dir == 0 && !press) {
            return super.keyPressed(input);
        }
        keys = reveal = true;
        switch (area) {
            case SettingsNav.PAGES -> go(SettingsNav.step(nav.page, move, pages.size()));
            case SettingsNav.GROUPS -> {
                if (page().links()) {
                    cursor = SettingsNav.step(cursor, move, listSize());
                    if (press) {
                        page().tiles().get(0).rows().get(cursor).key(0);
                    }
                } else if (move != 0) {
                    pick(SettingsNav.step(nav.group(), move, listSize()));
                } else if (press && tile().press() != null) {
                    tile().press().run();
                } else if (tile().main() != null) {
                    tile().main().key(dir);
                }
                revealGroup(page().links() ? cursor : nav.group());
            }
            default -> {
                List<Row> rows = detailRows();
                cursor = SettingsNav.step(cursor, move, rows.size());
                if (move == 0 && !rows.isEmpty()) {
                    if (rows.get(cursor) instanceof TextRow text) {
                        if (press) {
                            edit(text);
                        }
                    } else {
                        rows.get(cursor).key(dir);
                    }
                }
            }
        }
        return true;
    }

    // drawing

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        float fade = Hypr.clamp01((now - openedAt) / (float) FADE_MS) * (closeAt < 0 ? 1 : 1 - Hypr.clamp01((now - closeAt) / (float) FADE_MS));
        aside = Hypr.clamp01(aside + (playing() ? dt : -dt) * 1000 / FADE_MS);
        fade *= 1 - aside;
        boolean live = closeAt < 0 && aside == 0;
        if (aside == 1) { // "play it": only the alert, over the game
            TitleOverlay.render(ctx);
            return;
        }
        Row tip = null;

        drawPages(ctx, mouseX, mouseY, fade, live);
        Row t1 = drawGroups(ctx, mouseX, mouseY, fade, live);
        Row t2 = drawDetail(ctx, mouseX, mouseY, fade * Hypr.clamp01((now - detailAt) / (float) FADE_MS), fade, live);
        tip = t1 != null ? t1 : t2;
        int tipX = mouseX, tipY = mouseY;
        if (tip == null && keys && area == SettingsNav.SETTINGS) {
            List<Row> rows = detailRows();
            if (editing == null && !rows.isEmpty() && rows.get(Math.min(cursor, rows.size() - 1)).y > -9999) {
                tip = rows.get(Math.min(cursor, rows.size() - 1));
                tipX = tip.x + PAD;
                tipY = tip.y + ROW_H - 12;
            }
        }
        if (tip != tipRow) {
            tipRow = tip;
            tipSince = now;
        }
        drawTip(ctx, tipX, tipY, now, fade);
        TitleOverlay.render(ctx);
    }

    /** The game stays sharp behind an alert that plays, like when it shows for real. */
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (!playing()) {
            super.renderBackground(ctx, mouseX, mouseY, delta);
        }
    }

    /** The keyboard focus: a light ring, only after a key moved it. */
    private void focusRing(DrawContext ctx, int x, int y, int w, int h, int r, float fade) {
        Hypr.ring(ctx, x, y, w, h, r, 1, Hypr.alpha(Hypr.TEXT, fade));
    }

    /** A vanilla item as an icon; items cannot fade, so they only show once the screen is mostly there. */
    private void icon(DrawContext ctx, String id, int x, int y, float fade) {
        if (id == null || fade < 0.6f) {
            return;
        }
        ctx.drawItem(icons.computeIfAbsent(id, k -> new ItemStack(Registries.ITEM.get(Identifier.ofVanilla(k)))), x, y);
    }

    private void drawPages(DrawContext ctx, int mouseX, int mouseY, float fade, boolean live) {
        int x = col[0], w = col[1];
        Hypr.rrect(ctx, x, top, w, panelH, 5, Hypr.alpha(Hypr.BAR, fade));
        if (!narrow()) {
            drawSearch(ctx, mouseX, mouseY, fade);
        }
        int y = pagesTop(), h = pageH();
        for (int i = 0; i < pages.size(); i++, y += h) {
            boolean on = i == nav.page, hot = live && in(mouseX, mouseY, x, y, w, h);
            if (on) {
                Hypr.rrect(ctx, x + 4, y + 1, w - 8, h - 2, narrow() ? R : (h - 2) / 2, Hypr.alpha(Hypr.acc(), fade));
            } else if (hot) {
                Hypr.rrect(ctx, x + 4, y + 1, w - 8, h - 2, narrow() ? R : (h - 2) / 2, Hypr.alpha(Hypr.SURFACE, fade));
            }
            if (on && keys && area == SettingsNav.PAGES) {
                focusRing(ctx, x + 2, y, w - 4, h, narrow() ? R : h / 2, fade);
            }
            icon(ctx, pages.get(i).icon(), narrow() ? x + (w - 16) / 2 : x + 10, y + (h - 16) / 2, fade);
            if (!narrow()) {
                ctx.drawText(textRenderer, Foe.smallCaps(pages.get(i).name()), x + 32, y + (h - 8) / 2, Hypr.alpha(on ? Hypr.CRUST : hot ? Hypr.TEXT : Hypr.SUB, fade), !on);
            }
        }
    }

    private void drawSearch(DrawContext ctx, int mouseX, int mouseY, float fade) {
        Hypr.rrect(ctx, search.getX() - 7, top + 6, search.getWidth() + 14, 16, 8, Hypr.alpha(Hypr.SURFACE, fade));
        if (search.isFocused()) { // a ring, not a lighter fill: the placeholder stays readable
            Hypr.ring(ctx, search.getX() - 7, top + 6, search.getWidth() + 14, 16, 8, 1, Hypr.alpha(Hypr.acc(), fade));
        }
        search.setAlpha(fade);
        search.render(ctx, mouseX, mouseY, 0); // render() never calls super.render, so the field is drawn here
    }

    /** The groups of the page with their switch, or the links of the tools page. Returns the switch or link under the mouse. */
    private Row drawGroups(DrawContext ctx, int mouseX, int mouseY, float fade, boolean live) {
        int x = groupsX(), w = col[2];
        Hypr.rrect(ctx, x, top, w, panelH, R, Hypr.alpha(Hypr.BASE, fade));
        if (narrow()) {
            drawSearch(ctx, mouseX, mouseY, fade);
        } else {
            ctx.drawTextWithShadow(textRenderer, Foe.bold(page().name()), x + PAD + 2, top + 10, Hypr.alpha(Hypr.TEXT, fade));
        }
        Row tip = null;
        boolean links = page().links();
        List<Tile> tiles = page().tiles();
        groupScroll = Math.min(groupScroll, maxGroupScroll());
        ctx.enableScissor(x, top + HEAD_H, x + w, top + panelH - 2);
        boolean inside = live && in(mouseX, mouseY, x, top + HEAD_H, w, panelH - HEAD_H);
        int[] tops = tops();
        for (int i = 0; i < listSize(); i++) {
            int y = listTop() + tops[i];
            if (y > top + panelH || y + LIST_H < top + HEAD_H) {
                continue;
            }
            if (!links && tiles.get(i).above() != null) {
                ctx.drawText(textRenderer, Foe.smallCaps(tiles.get(i).above()), x + PAD + 2, y - 11, Hypr.alpha(Hypr.MUTED, fade), false);
            }
            boolean hot = inside && mouseY >= y && mouseY < y + LIST_H;
            boolean on = !links && query.isEmpty() && i == nav.group();
            if (on || hot) {
                Hypr.rrect(ctx, x + 4, y + 1, w - 8, LIST_H - 2, R, Hypr.alpha(Hypr.OVERLAY, (on ? 0.55f : 0.3f) * fade));
            }
            if (on) {
                Hypr.ring(ctx, x + 4, y + 1, w - 8, LIST_H - 2, R, 1, Hypr.alpha(Hypr.acc(), fade));
            }
            if (keys && area == SettingsNav.GROUPS && i == (links ? cursor : nav.group())) {
                focusRing(ctx, x + 2, y, w - 4, LIST_H, R, fade);
            }
            Row link = links ? tiles.get(0).rows().get(i) : null;
            Row main = links ? null : tiles.get(i).main();
            icon(ctx, links ? link.icon : tiles.get(i).icon(), x + 10, y + 4, fade);
            int room = w - 32 - PAD - (main == null ? 0 : main.width(textRenderer) + 6);
            String name = fit(links ? link.label : Foe.smallCaps(title(tiles.get(i))), room);
            ctx.drawTextWithShadow(textRenderer, name, x + 32, y + 8, Hypr.alpha(on || hot ? Hypr.TEXT : Hypr.SUB, fade));
            if (main != null) {
                int sx = x + w - PAD - main.width(textRenderer);
                boolean hotSwitch = hot && mouseX >= sx - 4;
                main.draw(ctx, textRenderer, sx, y + (LIST_H - Row.H) / 2, fade, hotSwitch, dt);
                if (hotSwitch) {
                    tip = main;
                }
            } else if (hot && links) {
                tip = link;
            }
        }
        ctx.disableScissor();
        return tip;
    }

    private String fit(String s, int room) {
        return textRenderer.getWidth(s) <= room ? s : textRenderer.trimToWidth(s, Math.max(0, room - textRenderer.getWidth("…"))) + "…";
    }

    /** The settings of the picked group, or what the search found. Returns the row under the mouse. */
    private Row drawDetail(DrawContext ctx, int mouseX, int mouseY, float fade, float frame, boolean live) {
        int x = detailX(), w = col[3];
        Hypr.rrect(ctx, x, top, w, panelH, R, Hypr.alpha(Hypr.BASE, frame));
        boolean hotClose = live && in(mouseX, mouseY, x + w - 22, top + 4, 20, 20);
        Hypr.rrect(ctx, x + w - 16, top + 10, 8, 8, 4, Hypr.alpha(hotClose ? Hypr.RED : Hypr.mix(Hypr.RED, Hypr.SURFACE, 0.4f), frame));

        boolean searching = !query.isEmpty();
        Tile tile = tile();
        AlertsPage.Preview preview = preview();
        int hx = x + PAD;
        if (!searching) {
            icon(ctx, tile.icon(), hx, top + 6, fade);
            hx += 22;
        }
        Text heading = searching ? Foe.bold("search") : preview != null ? Foe.bold(title(tile)) : tile.heading();
        ctx.drawTextWithShadow(textRenderer, heading, hx, top + 10, Hypr.alpha(Hypr.TEXT, fade));
        if (preview != null && tile.main() != null) {
            int from = hx + textRenderer.getWidth(heading) + 8, room = x + w - 24 - from;
            if (room > 60) {
                ctx.drawText(textRenderer, fit(Foe.smallCaps(tile.main().desc), room), from, top + 10, Hypr.alpha(Hypr.MUTED, fade), false);
            }
        }

        Row tip = null;
        int index = 0, clipTop = top + HEAD_H, clipBottom = top + panelH - 4;
        boolean focus = keys && area == SettingsNav.SETTINGS;
        if (preview != null) {
            if (drawPreview(ctx, preview, x + PAD, clipTop, w - 2 * PAD, previewH(), mouseX, mouseY, fade, live, focus && cursor == 0)) {
                tip = preview.play();
            }
            index = 1;
            clipTop = settingsTop();
        }

        List<Section> sections = sections();
        int view = clipBottom - clipTop;
        scrollTarget = Math.max(0, Math.min(Math.max(0, contentH - view), scrollTarget));
        scroll = Hypr.approach(scroll, scrollTarget, dt, 18);
        String note = searching && sections.isEmpty() ? "nothing found" : !searching && page().links() ? "pick a screen in the list" : null;
        if (note != null) {
            ctx.drawText(textRenderer, Foe.smallCaps(note), x + PAD, clipTop + 6, Hypr.alpha(Hypr.MUTED, fade), false);
        }
        boolean inside = live && dragging == null && in(mouseX, mouseY, x, clipTop, w, clipBottom - clipTop);
        ctx.enableScissor(x, clipTop, x + w, clipBottom);
        boolean two = preview != null && w >= TWO_COLUMNS;
        int rowW = two ? w / 2 : Math.min(w, MAX_ROW);
        int start = clipTop - Math.round(scroll);
        int[] end = {start, start};
        for (Section s : sections) {
            int side = two && s.right() ? 1 : 0, cx = x + side * rowW, y = end[side];
            if (s.heading() != null) {
                ctx.drawText(textRenderer, s.heading(), cx + PAD, y + 8, Hypr.alpha(Hypr.MUTED, fade), false);
                y += 20;
            }
            for (Row r : s.rows()) {
                boolean focused = focus && index++ == cursor;
                if (focused && reveal) {
                    scrollTarget = SettingsNav.reveal(Math.round(scrollTarget), y - start, ROW_H, view);
                    reveal = false;
                }
                if (y + ROW_H < clipTop || y > clipBottom) { // rows scrolled out of view cost nothing and cannot be clicked
                    r.y = -9999;
                } else {
                    boolean hover = inside && mouseY >= y && mouseY < y + ROW_H && mouseX >= cx && mouseX < cx + rowW;
                    if (hover) {
                        tip = r;
                    }
                    drawRow(ctx, r, cx, y, rowW, mouseX, mouseY, fade, hover, focused);
                }
                y += ROW_H;
            }
            end[side] = y;
        }
        ctx.disableScissor();
        contentH = Math.max(end[0], end[1]) - start;
        if (contentH > view) {
            int thumb = Math.max(16, view * view / contentH);
            int ty = clipTop + Math.round((view - thumb) * (scroll / (contentH - view)));
            Hypr.rrect(ctx, x + w - 4, ty, 2, thumb, 1, Hypr.alpha(Hypr.acc(), 0.7f * fade));
        }
        return tip;
    }

    private void drawRow(DrawContext ctx, Row r, int x, int y, int w, int mouseX, int mouseY, float fade, boolean hover, boolean focused) {
        r.x = x;
        r.y = y;
        r.w = w;
        r.hot = Hypr.approach(r.hot, hover || r == dragging ? 1 : 0, dt, 20);
        if (r.hot > 0.02f) {
            Hypr.rrect(ctx, x + 3, y + 1, w - 6, ROW_H - 2, 3, Hypr.alpha(Hypr.OVERLAY, 0.4f * r.hot * fade));
        }
        if (focused) {
            focusRing(ctx, x + 2, y, w - 4, ROW_H, 3, fade);
        }
        if (r instanceof TextRow text) {
            text.box = Math.max(60, w - 2 * PAD - Math.max(38, textRenderer.getWidth(r.label) + 8));
        }
        int cw = r.width(textRenderer);
        ctx.drawTextWithShadow(textRenderer, fit(r.label, w - 2 * PAD - cw - 8), x + PAD, y + 7, Hypr.alpha(Hypr.mix(Hypr.SUB, Hypr.TEXT, r.hot), fade));
        r.draw(ctx, textRenderer, x + w - PAD - cw, y + (ROW_H - Row.H) / 2, fade, hover || r == dragging, dt);
        if (r == editing) {
            field.setX(editing.bx + 5);
            field.setY(editing.by + 3);
            field.setAlpha(fade);
            field.render(ctx, mouseX, mouseY, 0); // like the search, it is not drawn by the screen
        }
    }

    /** The title as it looks now, in a box shaped like the screen, with "play it" in the corner. True with the mouse on that button. */
    private boolean drawPreview(DrawContext ctx, AlertsPage.Preview preview, int x, int y, int w, int h, int mouseX, int mouseY, float fade, boolean live, boolean focused) {
        Trigger t = preview.trigger();
        Hypr.rrect(ctx, x, y, w, h, R, Hypr.alpha(Hypr.CRUST, fade));
        if (fade > 0.6f) { // the title cannot fade with the screen
            ctx.enableScissor(x, y, x + w, y + h);
            if (t.title.enabled) {
                Map<String, String> values = preview.values();
                TitleOverlay.still(ctx, t.title, TriggerEngine.fill(t.title.title, values), TriggerEngine.fill(t.title.subtitle, values), x, y, w, h);
            } else {
                String none = Foe.smallCaps("no title");
                ctx.drawText(textRenderer, none, x + (w - textRenderer.getWidth(none)) / 2, y + h / 2 - 4, Hypr.alpha(Hypr.MUTED, fade), false);
            }
            ctx.disableScissor();
        }
        Row play = preview.play();
        play.w = play.width(textRenderer);
        play.x = x + w - play.w - 5;
        play.y = y + h - ROW_H;
        boolean hover = live && in(mouseX, mouseY, play.x, play.y, play.w, ROW_H);
        play.draw(ctx, textRenderer, play.x, play.y + 3, fade, hover, dt);
        if (focused) {
            focusRing(ctx, play.x - 2, play.y + 1, play.w + 4, Row.H + 4, 8, fade);
        }
        return hover;
    }

    /** What a setting does, as a small popup that fades in after the mouse rests on it. */
    private void drawTip(DrawContext ctx, int mouseX, int mouseY, long now, float fade) {
        if (tipRow == null || tipRow == editing || tipRow.desc.isEmpty() || dragging != null || closeAt >= 0) {
            return;
        }
        float a = Hypr.clamp01((now - tipSince - 400) / 160f) * fade;
        if (a < 0.03f) {
            return;
        }
        List<OrderedText> lines = textRenderer.wrapLines(Foe.sentence(tipRow.desc), 190);
        int w = 0;
        for (OrderedText l : lines) {
            w = Math.max(w, textRenderer.getWidth(l));
        }
        w += 14;
        int h = lines.size() * 10 + 10;
        int x = Math.min(mouseX + 12, width - w - 4), y = Math.min(mouseY + 12, height - h - 4);
        Hypr.rrect(ctx, x, y, w, h, 4, Hypr.alpha(0xF0111113, a));
        Hypr.ring(ctx, x, y, w, h, 4, 1, Hypr.alpha(Hypr.acc(), 0.8f * a));
        for (int i = 0; i < lines.size(); i++) {
            ctx.drawText(textRenderer, lines.get(i), x + 7, y + 6 + i * 10, Hypr.alpha(Hypr.TEXT, a), false);
        }
    }
}
