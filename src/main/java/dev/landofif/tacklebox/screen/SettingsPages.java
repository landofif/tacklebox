package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.display.DisplayCull;
import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.ui.Hypr;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The mods settings as pages of groups (see {@link SettingsScreen}); a group is a {@link Tile}.
 * Each row is a label and one control that applies its value right away.
 */
public final class SettingsPages {
    /** {@code icon} is the path of a vanilla item, drawn next to the name. */
    public record Page(String name, String icon, List<Tile> tiles) {
        /** A page of links only (tools): its one group's rows are listed where other pages list their groups. */
        public boolean links() {
            return tiles.size() == 1 && tiles.get(0).rows().stream().allMatch(r -> r.icon != null);
        }
    }

    /** A group of a page. {@code main} is its on/off switch, shown next to its name in the list of groups, or null.
     * {@code above} is a heading over it in that list, or null. {@code sections} are its settings as shown when it is picked; {@code rows}
     * are what a search finds. An alert also has a title {@code preview}. With {@code press} it is a button: a click runs that. */
    public record Tile(String title, String icon, Text heading, List<Row> rows, Row main, String above, AlertsPage.Preview preview, List<Section> sections, Runnable press) {
        Tile(String title, String icon, Text heading, List<Row> rows, Row main) {
            this(title, icon, heading, rows, main, null, null, List.of(new Section(null, rows, false)), null);
        }
    }

    /** Rows of the right column under one heading (null: none). With room for two columns, {@code right} ones go in the second. */
    public record Section(String heading, List<Row> rows, boolean right) {}

    /** A setting: a label, a tooltip and a control drawn at the right of the row. */
    public abstract static class Row {
        public static final int H = 14;
        public final String label, desc;
        public final String name;
        /** The item drawn before a link on the tools page, or null. */
        public String icon;
        public float hot;
        /** Where the row was drawn last, for hit tests. */
        public int x, y, w;

        Row(String name, String desc) {
            this.name = name;
            this.label = Foe.label(name);
            this.desc = desc;
        }

        public abstract int width(TextRenderer tr);

        /** The control with its top left at {@code cx, cy}, {@link #H} tall. */
        public abstract void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt);

        public void click(double mx, int button) {}

        /** A key on the focused row: {@code dir} 0 for Enter or Space, -1 and 1 for the left and right arrows. */
        public void key(int dir) {
            if (dir == 0) {
                click(0, 0);
            }
        }

        public void drag(double mx) {}

        public boolean drags() {
            return false;
        }

        static void pill(DrawContext c, int cx, int cy, int w, float fade, boolean hover) {
            Hypr.rrect(c, cx, cy, w, H, H / 2, Hypr.alpha(hover ? Hypr.OVERLAY : Hypr.SURFACE, fade));
        }
    }

    static final class Toggle extends Row {
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;
        private float on = -1;

        Toggle(String name, String desc, BooleanSupplier get, Consumer<Boolean> set) {
            super(name, desc);
            this.get = get;
            this.set = set;
        }

        @Override
        public int width(TextRenderer tr) {
            return 24;
        }

        @Override
        public void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt) {
            float target = get.getAsBoolean() ? 1 : 0;
            on = on < 0 ? target : Hypr.approach(on, target, dt, 22);
            if (on < 0.98f) { // settled toggles are one layer, not two
                Hypr.rrect(c, cx, cy + 1, 24, 12, 6, Hypr.alpha(Hypr.OVERLAY, fade));
            }
            if (on > 0.02f) {
                Hypr.rrect(c, cx, cy + 1, 24, 12, 6, Hypr.alpha(Hypr.acc(), fade * on));
            }
            Hypr.rrect(c, cx + 2 + Math.round(on * 12), cy + 3, 8, 8, 4, Hypr.alpha(0xFFFFFFFF, fade));
        }

        @Override
        public void click(double mx, int button) {
            set.accept(!get.getAsBoolean());
        }

        @Override
        public void key(int dir) {
            set.accept(dir == 0 ? !get.getAsBoolean() : dir > 0);
        }
    }

    static final class Cycle<E extends Enum<E>> extends Row {
        private final E[] values;
        private final Function<E, String> text;
        private final Supplier<E> get;
        private final Consumer<E> set;
        private int cw = -1;

        Cycle(String name, String desc, E[] values, Function<E, String> text, Supplier<E> get, Consumer<E> set) {
            super(name, desc);
            this.values = values;
            this.text = text;
            this.get = get;
            this.set = set;
        }

        @Override
        public int width(TextRenderer tr) {
            if (cw < 0) {
                for (E v : values) {
                    cw = Math.max(cw, tr.getWidth(Foe.label(text.apply(v))) + 14);
                }
            }
            return cw;
        }

        @Override
        public void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt) {
            pill(c, cx, cy, width(tr), fade, hover);
            String s = Foe.label(text.apply(get.get()));
            c.drawTextWithShadow(tr, s, cx + (width(tr) - tr.getWidth(s)) / 2, cy + 3, Hypr.alpha(Hypr.TEXT, fade));
        }

        @Override
        public void click(double mx, int button) {
            set.accept(values[Math.floorMod(get.get().ordinal() + (button == 1 ? -1 : 1), values.length)]);
        }

        @Override
        public void key(int dir) {
            click(0, dir < 0 ? 1 : 0);
        }
    }

    static final class Slider extends Row {
        private final int track;
        private final double min, max, step;
        private final String unit;
        private final DoubleSupplier get;
        private final DoubleConsumer set;
        private float shown = -1;
        private int trackX;

        Slider(String name, String desc, double min, double max, double step, String unit, DoubleSupplier get, DoubleConsumer set) {
            this(name, desc, min, max, step, unit, get, set, 70);
        }

        /** {@code track} is the length of the bar. */
        Slider(String name, String desc, double min, double max, double step, String unit, DoubleSupplier get, DoubleConsumer set, int track) {
            super(name, desc);
            this.track = track;
            this.min = min;
            this.max = max;
            this.step = step;
            this.unit = unit;
            this.get = get;
            this.set = set;
        }

        @Override
        public int width(TextRenderer tr) {
            return 32 + track;
        }

        @Override
        public void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt) {
            double v = get.getAsDouble();
            float target = (float) ((v - min) / (max - min));
            shown = shown < 0 ? target : Hypr.approach(shown, target, dt, 24);
            String s = step >= 1 ? (int) Math.round(v) + unit : String.format(Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", v) + unit;
            c.drawTextWithShadow(tr, s, cx + 26 - tr.getWidth(s), cy + 3, Hypr.alpha(Hypr.SUB, fade));
            trackX = cx + 32;
            Hypr.rrect(c, trackX, cy + 5, track, 4, 2, Hypr.alpha(Hypr.OVERLAY, fade));
            int knob = trackX + Math.round(Hypr.clamp01(shown) * (track - 8));
            Hypr.rrect(c, trackX, cy + 5, knob - trackX + 4, 4, 2, Hypr.alpha(Hypr.acc(), fade));
            Hypr.rrect(c, knob, cy + 3, 8, 8, 4, Hypr.alpha(0xFFFFFFFF, fade));
        }

        @Override
        public void click(double mx, int button) {
            drag(mx);
        }

        @Override
        public void drag(double mx) {
            double frac = Math.max(0, Math.min(1, (mx - trackX - 4) / (track - 8)));
            double v = min + Math.round(frac * (max - min) / step) * step;
            set.accept(Math.max(min, Math.min(max, v)));
        }

        @Override
        public boolean drags() {
            return true;
        }

        @Override
        public void key(int dir) {
            double v = min + (Math.round((get.getAsDouble() - min) / step) + dir) * step;
            set.accept(Math.max(min, Math.min(max, v)));
        }
    }

    static final class Color extends Row {
        private final IntSupplier get;
        private final IntConsumer set;

        Color(String name, String desc, IntSupplier get, IntConsumer set) {
            super(name, desc);
            this.get = get;
            this.set = set;
        }

        @Override
        public int width(TextRenderer tr) {
            return 72;
        }

        @Override
        public void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt) {
            int rgb = get.getAsInt() & 0xFFFFFF;
            c.drawTextWithShadow(tr, String.format(Locale.ROOT, "#%06x", rgb), cx, cy + 3, Hypr.alpha(Hypr.SUB, fade));
            Hypr.rrect(c, cx + 44, cy, 28, H, 7, Hypr.alpha(hover ? Hypr.TEXT : Hypr.OVERLAY, fade));
            Hypr.rrect(c, cx + 45, cy + 1, 26, H - 2, 6, Hypr.alpha(0xFF000000 | rgb, fade));
        }

        @Override
        public void click(double mx, int button) {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.setScreen(new ColorPickerScreen(mc.currentScreen, name, get.getAsInt(), rgb -> set.accept(rgb & 0xFFFFFF)));
        }
    }

    static final class Action extends Row {
        private final Supplier<String> button;
        private final Runnable press;

        Action(String name, String desc, String button, Runnable press) {
            this(name, desc, () -> button, press);
        }

        /** {@code button} may change its words, like a delete that asks again. */
        Action(String name, String desc, Supplier<String> button, Runnable press) {
            super(name, desc);
            this.button = () -> Foe.label(button.get());
            this.press = press;
        }

        @Override
        public int width(TextRenderer tr) {
            return tr.getWidth(button.get()) + 14;
        }

        @Override
        public void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt) {
            int w = width(tr);
            if (hover) {
                Hypr.rrect(c, cx, cy, w, H, H / 2, Hypr.alpha(Hypr.acc(), fade));
            } else {
                pill(c, cx, cy, w, fade, false);
            }
            c.drawTextWithShadow(tr, button.get(), cx + 7, cy + 3, Hypr.alpha(hover ? Hypr.CRUST : Hypr.TEXT, fade));
        }

        @Override
        public void click(double mx, int button) {
            press.run();
        }
    }

    /** One of a few named values, or a word for a value that is none of them. */
    static final class Pick extends Row {
        private final List<String> names;
        private final String none;
        private final IntSupplier get;
        private final IntConsumer set;
        private int pw = -1;

        Pick(String name, String desc, List<String> names, String none, IntSupplier get, IntConsumer set) {
            super(name, desc);
            this.names = names.stream().map(Foe::label).toList();
            this.none = Foe.label(none);
            this.get = get;
            this.set = set;
        }

        @Override
        public int width(TextRenderer tr) {
            if (pw < 0) {
                pw = tr.getWidth(none) + 14;
                for (String n : names) {
                    pw = Math.max(pw, tr.getWidth(n) + 14);
                }
            }
            return pw;
        }

        @Override
        public void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt) {
            pill(c, cx, cy, width(tr), fade, hover);
            int i = get.getAsInt();
            String s = i < 0 ? none : names.get(i);
            c.drawTextWithShadow(tr, s, cx + (width(tr) - tr.getWidth(s)) / 2, cy + 3, Hypr.alpha(Hypr.TEXT, fade));
        }

        @Override
        public void click(double mx, int button) {
            int i = get.getAsInt();
            set.accept(i < 0 ? 0 : Math.floorMod(i + (button == 1 ? -1 : 1), names.size()));
        }

        @Override
        public void key(int dir) {
            click(0, dir < 0 ? 1 : 0);
        }
    }

    /** A line of text; {@link SettingsScreen} puts a real text field over it while it is edited. */
    static final class TextRow extends Row {
        /** How wide the box is; the screen gives it the room its label leaves. */
        int box = 108;
        final int max;
        final Supplier<String> get;
        final Consumer<String> set;
        /** The screen draws its field here instead of the text. */
        boolean editing;
        /** Where the box was drawn last. */
        int bx, by = -9999;

        TextRow(String name, String desc, int max, Supplier<String> get, Consumer<String> set) {
            super(name, desc);
            this.max = max;
            this.get = get;
            this.set = set;
        }

        @Override
        public int width(TextRenderer tr) {
            return box;
        }

        @Override
        public void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt) {
            bx = cx;
            by = cy;
            Hypr.rrect(c, cx, cy, box, H, 4, Hypr.alpha(hover ? Hypr.OVERLAY : Hypr.SURFACE, fade));
            if (editing) {
                Hypr.ring(c, cx, cy, box, H, 4, 1, Hypr.alpha(Hypr.acc(), fade));
                return;
            }
            String s = get.get();
            boolean empty = s.isEmpty();
            String shown = empty ? Foe.label("empty") : tr.getWidth(s) <= box - 10 ? s : tr.trimToWidth(s, box - 10 - tr.getWidth("…")) + "…";
            c.drawText(tr, shown, cx + 5, cy + 3, Hypr.alpha(empty ? Hypr.MUTED : Hypr.TEXT, fade), false);
        }
    }

    /** Something to read, no control. */
    static final class Note extends Row {
        private final Supplier<String> text;

        Note(String name, String desc, Supplier<String> text) {
            super(name, desc);
            this.text = () -> Foe.label(text.get());
        }

        @Override
        public int width(TextRenderer tr) {
            return tr.getWidth(text.get());
        }

        @Override
        public void draw(DrawContext c, TextRenderer tr, int cx, int cy, float fade, boolean hover, float dt) {
            c.drawText(tr, text.get(), cx, cy + 3, Hypr.alpha(Hypr.TEXT, fade), false);
        }
    }

    private final TackleboxSettings s = TackleboxSettings.get();
    private final List<Page> pages = new ArrayList<>();
    private final List<Tile> tiles = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private String pageName, pageIcon, tileName, tileIcon;
    private Row main;

    private final Consumer<dev.landofif.tacklebox.trigger.Trigger> opened;

    private SettingsPages(Consumer<dev.landofif.tacklebox.trigger.Trigger> opened) {
        this.opened = opened;
    }

    public static List<Page> build() {
        return build(t -> { });
    }

    /**
     * A fresh set of pages reading and writing the live settings. {@code opened} hears when the list of alerts changed: the alert to
     * show, or null after a delete.
     */
    static List<Page> build(Consumer<dev.landofif.tacklebox.trigger.Trigger> opened) {
        SettingsPages p = new SettingsPages(opened);
        p.page("look", "brush");
        p.lookPage();
        p.page("menus", "book");
        p.menusPage();
        p.page("huds", "spyglass");
        p.hudsPage();
        p.page(AlertsPage.NAME, "bell");
        p.page("inventory", "bundle");
        p.inventoryPage();
        p.page("fishing", "fishing_rod");
        p.fishingPage();
        p.page("chat", "writable_book");
        p.chatPage();
        p.page("world", "oak_sapling");
        p.worldPage();
        p.page("tools", "iron_pickaxe");
        p.toolsPage();
        p.page(null, null);
        return p.pages;
    }

    private void page(String name, String icon) {
        header(null, null);
        if (pageName != null) {
            Page page = new Page(pageName, pageIcon, new ArrayList<>(tiles));
            if (pageName.equals(AlertsPage.NAME)) {
                AlertsPage.fill(page.tiles(), opened);
            }
            pages.add(page);
        }
        tiles.clear();
        pageName = name;
        pageIcon = icon;
    }

    private void header(String name, String icon) {
        if (tileName != null && !rows.isEmpty()) {
            tiles.add(new Tile(tileName, tileIcon, Foe.bold(tileName), new ArrayList<>(rows), main));
        }
        rows.clear();
        main = null;
        tileName = name;
        tileIcon = icon;
    }

    /** A row that opens one of the mods screens; closing it returns here. */
    private void link(String name, String desc, Function<Screen, Screen> screen) {
        action(name, desc, "open", () -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            Screen next = screen.apply(mc.currentScreen);
            if (next != null) {
                mc.setScreen(next);
            }
        });
    }

    /** A link on the tools page, with its item. */
    private void tool(String name, String icon, String desc, Function<Screen, Screen> screen) {
        link(name, desc, screen);
        rows.get(rows.size() - 1).icon = icon;
    }

    /** The row just added switches the whole tile on and off, so the grid shows it on the tile. */
    private void main() {
        main = rows.get(rows.size() - 1);
    }

    private void action(String name, String desc, String button, Runnable press) {
        rows.add(new Action(name, desc, button, press));
    }

    private void toggle(String name, String desc, Supplier<Boolean> get, Consumer<Boolean> set) {
        rows.add(new Toggle(name, desc, get::get, set));
    }

    private <E extends Enum<E>> void cycle(String name, String desc, E[] values, Function<E, String> label,
                                           Supplier<E> get, Consumer<E> set) {
        rows.add(new Cycle<>(name, desc, values, label, get, set));
    }

    private void slider(String name, String desc, double min, double max, double step, String unit,
                        DoubleSupplier get, DoubleConsumer set) {
        rows.add(new Slider(name, desc, min, max, step, unit, get, set));
    }

    private void color(String name, String desc, IntSupplier get, IntConsumer set) {
        rows.add(new Color(name, desc, get, set));
    }

    private void lookPage() {
        header("accent", "cyan_dye");
        color("accent colour", "the colour of switches that are on, the picked page, sliders, focus rings and titles in every screen of the mod.",
                () -> s.accent1, v -> s.accent1 = v);
        header("pause menu", "oak_door");
        toggle("ask before disconnect", "the disconnect button in the pause menu asks yes or no first.",
                () -> s.confirmDisconnect, v -> s.confirmDisconnect = v);
        main();
        header("hotbar", "item_frame");
        toggle("scroll hotbar with wheel", "the mouse wheel changes the slot you hold. off, only the number keys do. menus, chat and spectator flying still scroll.",
                () -> s.hotbarWheel, v -> s.hotbarWheel = v);
        toggle("health bar", "the hearts above the hotbar. off hides them, so a resource pack or another hud can show your health its own way.",
                () -> s.healthBar, v -> s.healthBar = v);
        toggle("hunger bar", "the food icons above the hotbar. off hides them.",
                () -> s.hungerBar, v -> s.hungerBar = v);
        toggle("armor bar", "the armor points above the hearts. off hides them.",
                () -> s.armorBar, v -> s.armorBar = v);
        toggle("air bar", "the bubbles that show under water. off hides them.",
                () -> s.airBar, v -> s.airBar = v);
    }

    private void menusPage() {
        header("menus", "cod");
        toggle("simple menus", "chests, your inventory and fishonmc menus with no box and no slot boxes, just the items. hides the menu art from the server pack.",
                () -> s.flatMenus, v -> s.flatMenus = v);
        color("menu background", "the colour behind chests, your inventory and fishonmc menus when simple menus is on.",
                () -> s.menuBgColor, v -> s.menuBgColor = v);
        slider("menu background opacity", "how strong that colour is. 0 is see-through.", 0, 100, 5, "%",
                () -> s.menuBgOpacity, v -> s.menuBgOpacity = (int) Math.round(v));
        slider("menu picture opacity", "how strong your own picture is behind the menus. 0 hides it.", 0, 100, 5, "%",
                () -> s.menuImageOpacity, v -> s.menuImageOpacity = (int) Math.round(v));
        action("menu picture", "the picture shown behind the menus, config/tacklebox/menu.png. opens the folder.", "open folder", () -> {
            try {
                java.nio.file.Files.createDirectories(dev.landofif.tacklebox.display.MenuBackground.IMAGE.getParent());
            } catch (java.io.IOException ignored) {
            }
            net.minecraft.util.Util.getOperatingSystem().open(dev.landofif.tacklebox.display.MenuBackground.IMAGE.getParent());
        });
        toggle("flat buttons", "every button as a flat see-through fill instead of the bevelled texture, in the game menus too.",
                () -> s.flatButtons, v -> s.flatButtons = v);
        header("presets", "armor_stand");
        toggle("presets screen", "/presets as a wardrobe of cards with player models. off gives the chest back.",
                () -> s.presetsMenu, v -> s.presetsMenu = v);
        main();
        slider("presets size", "how much of the screen the presets screen fills.", 40, 100, 1, "%",
                () -> s.presetsSize, v -> s.presetsSize = (int) Math.round(v));
        toggle("other page boxes", "draws the card boxes behind the dimmed presets of the other page. off shows only the models.",
                () -> s.presetsOtherBg, v -> s.presetsOtherBg = v);
        header("chest menus", "chest_minecart");
        slider("chest menu scale", "the gui scale of server chest menus while one is open, in whole steps like the games gui scale. the hud behind it changes with it. 0 keeps the games scale.", 0, 6, 1, "",
                () -> s.chestScale, v -> s.chestScale = (int) Math.round(v));
        toggle("flat quest buttons", "the coloured blocks in the /quests chest as flat squares of their colour, and a clicked one stays in place instead of jumping onto the mouse.",
                () -> s.questSquares, v -> s.questSquares = v);
        toggle("tackle shop marks", "a green square behind every item in the tackle shop you have not bought yet. only changes what you see.",
                () -> s.tackleShopMarks, v -> s.tackleShopMarks = v);
        header("vaults", "iron_door");
        toggle("vault overview", "/pv as all seven personal vaults on one screen with a search. a vault shows what it held when you last opened it. off gives the chest back.",
                () -> s.vaultMenu, v -> s.vaultMenu = v);
        toggle("vault buttons", "buttons 1 to 7 under your inventory and under an open vault. clicking one opens that vault with /pv.",
                () -> s.vaultButtons, v -> s.vaultButtons = v);
        header("tooltips", "oak_sign");
        toggle("short fish tooltips", "a caught fish with no scientific name, value or ecosystem line, no kg or cm, weight and length on one line and the rarity mark next to the name. only changes what you see.",
                () -> s.shortFishTooltips, v -> s.shortFishTooltips = v);
        toggle("short pet tooltips", "a pet with no line for its kind, no equipped skin, item or trail line when nothing is equipped, no right click hint, and the rarity mark next to the name. only changes what you see.",
                () -> s.shortPetTooltips, v -> s.shortPetTooltips = v);
        toggle("compendium levels", "in the fish compendium each location shows its level like a stack count, and its tooltip your total xp out of what level 20 needs. only changes what you see.",
                () -> s.compendiumLevels, v -> s.compendiumLevels = v);
        toggle("scroll tall tooltips", "a tooltip taller than the screen starts at its top and the mouse wheel scrolls it.",
                () -> s.tooltipScroll, v -> s.tooltipScroll = v);
        toggle("pet profit marks", "in the auction house, a pet you could sell to the pet store for more than it costs gets a green tint, and every pet gets a line with what the store pays. only common and rare pets, the other rarities are not known yet. only changes what you see.",
                () -> s.petProfitMarks, v -> s.petProfitMarks = v);
    }

    private void hudsPage() {
        header("quests left", "map");
        toggle("quests left hud", "quests until your next level and the next level of your location. it learns from /menu, /quests and the compendium. move it with move huds.",
                () -> s.questsHud, v -> s.questsHud = v);
        main();
        toggle("quests left heading", "the quests left title above the hud.", () -> s.questsHeading, v -> s.questsHeading = v);
        cycle("quests left align", "how the text of the quests left hud lines up inside it: left, centre or right.",
                TackleboxSettings.HudAlign.values(), k -> k.label, () -> s.questsAlign, v -> s.questsAlign = v);
        header("active boosts", "firework_rocket");
        toggle("active boosts hud", "what is on right now: player boosters with a countdown, the chummer, and the weather events and moon. read from chat lines only. the server hud shows the events and moon too, switch its weather and moon lines off if you only want them here. move it with move huds.",
                () -> s.boostsHud, v -> s.boostsHud = v);
        main();
        toggle("active boosts heading", "the active title above the boosts.", () -> s.boostsHeading, v -> s.boostsHeading = v);
        cycle("active boosts align", "how the text of the active boosts hud lines up inside it: left, centre or right.",
                TackleboxSettings.HudAlign.values(), k -> k.label, () -> s.boostsAlign, v -> s.boostsAlign = v);
        header("cryptids", "ender_eye");
        toggle("cryptids hud", "what can be caught where right now (moons, rainbow, storms, fabled, and the cryptids of the in-game clock) with the odds and the drops, then when the next moon and clock window come. read from chat and the clock in the top bar. move it with move huds.",
                () -> s.cryptidHud, v -> s.cryptidHud = v);
        main();
        toggle("cryptids heading", "the cryptids title above the hud.", () -> s.cryptidHeading, v -> s.cryptidHeading = v);
        cycle("cryptids align", "how the text of the cryptids hud lines up inside it: left, centre or right.",
                TackleboxSettings.HudAlign.values(), k -> k.label, () -> s.cryptidAlign, v -> s.cryptidAlign = v);
        for (String[] k : new String[][]{{"moons", "rougarou at toledo and bessie at the great lakes during any moon, and the infusion capsule in a blood moon."},
                {"rainbow", "garaboncias at the danube."}, {"storms", "lightning in a bottle anywhere, 1/500 in a thunderstorm and 1/250 in a supercell."},
                {"fabled", "the fabled fish at the place the chat names."}, {"bigfoot", "cypress between 1 and 3 am in-game."},
                {"titanoboa", "the amazon between 2 and 4 am in-game."}, {"bessie", "the great lakes between 4 and 6 am in-game."}}) {
            toggle("cryptids: " + k[0], "shows " + k[0] + " on the cryptids hud: " + k[1],
                    () -> !s.cryptidOff.contains(k[0]), v -> {
                        if (v) s.cryptidOff.remove(k[0]);
                        else s.cryptidOff.add(k[0]);
                    });
        }
        header("server hud", "oak_hanging_sign");
        toggle("server hud", "a sidebar styled hud: time, location, wallet and credits, the tackle shop and moon timers, and the weather events and moon that are active. move and resize it with move huds.",
                () -> s.serverHud, v -> s.serverHud = v);
        main();
        cycle("server hud align", "how the text of the server hud (the title stays centred) lines up inside it: left, centre or right.",
                TackleboxSettings.HudAlign.values(), k -> k.label, () -> s.serverHudAlign, v -> s.serverHudAlign = v);
        link("choose lines", "which lines the server hud shows, in what order.", ServerHudScreen::new);
        header("now playing", "music_disc_cat");
        toggle("now playing hud", "shows what is playing on your computer (spotify, youtube in a browser, anything that works with playerctl): title, artist and the time. linux only, needs playerctl installed. shows only, it never controls the player. move it with move huds.",
                () -> s.nowPlaying, v -> s.nowPlaying = v);
        main();
        toggle("now playing heading", "the green now playing title above the track.",
                () -> s.nowPlayingHeading, v -> s.nowPlayingHeading = v);
        toggle("now playing album art", "the cover next to the text. it is fetched once per track from the address the player gives (spotify, youtube thumbnails).",
                () -> s.nowPlayingArt, v -> s.nowPlayingArt = v);
        toggle("now playing artist", "the artist or channel under the title.",
                () -> s.nowPlayingArtist, v -> s.nowPlayingArtist = v);
        toggle("now playing progress bar", "a thin bar showing how far into the track you are. not shown for live streams.",
                () -> s.nowPlayingBar, v -> s.nowPlayingBar = v);
        toggle("now playing time", "the time played and the length of the track.",
                () -> s.nowPlayingTime, v -> s.nowPlayingTime = v);
        cycle("now playing align", "how the text of the now playing hud lines up inside it: left, centre or right.",
                TackleboxSettings.HudAlign.values(), k -> k.label, () -> s.nowPlayingAlign, v -> s.nowPlayingAlign = v);
    }

    private void inventoryPage() {
        header("inventory hud", "hopper");
        toggle("inventory hud", "your inventory on the hud without opening it: the 27 slots above the hotbar as three rows of nine, with the item counts. display only. hidden while a chest or the inventory is open. move and resize it with move huds.",
                () -> s.inventoryHud.on, v -> s.inventoryHud.on = v);
        main();
        toggle("inventory hud slots", "a faint dark square behind every slot of the inventory hud, so empty slots can be told apart.",
                () -> s.inventoryHudCells, v -> s.inventoryHudCells = v);
        header("slots left", "shulker_shell");
        toggle("slots left hud", "how many inventory slots are still empty (hotbar and inventory, 36 in all), shown once that is at or under the number below. red at 0. move it with move huds.",
                () -> s.slotsLeftHud.on, v -> s.slotsLeftHud.on = v);
        main();
        toggle("slots left heading", "the inventory title above the hud.", () -> s.slotsLeftHud.heading, v -> s.slotsLeftHud.heading = v);
        slider("slots left shows at", "the slots left hud shows once this many or fewer slots are empty. 36 shows it always, 0 only when the inventory is full.", 0, 36, 1, "",
                () -> s.slotsLeftAt, v -> s.slotsLeftAt = (int) Math.round(v));
        cycle("slots left align", "how the text of the slots left hud lines up inside it: left, centre or right.",
                TackleboxSettings.HudAlign.values(), k -> k.label, () -> s.slotsLeftHud.align, v -> s.slotsLeftHud.align = v);
        header("command buttons", "stone_button");
        toggle("command buttons", "small buttons around your own inventory. each shows a label of one or two characters and sends its command as soon as you click it. move and resize them with place buttons in the editor.",
                () -> s.invButtons, v -> s.invButtons = v);
        main();
        link("edit buttons", "the label and command of each button, up to nine, and where they sit.", InvButtonScreen::new);
        header("item search", "spyglass");
        toggle("item search", "a search bar over your inventory, personal vaults and unnamed chests. it looks through item names and tooltips and marks what matches in green. hover it for filters like rating>=80.",
                () -> s.itemSearch, v -> s.itemSearch = v);
        main();
        header("foe+ buttons", "barrier");
        toggle("hide foe+ buttons", "takes foe+'s buttons off your inventory (its menu button, the hat and rod position buttons, the button drawer) and its sort panel off chests and vaults. does nothing without foe+.",
                () -> s.hideFoePlusButtons, v -> s.hideFoePlusButtons = v);
        main();
    }

    private void fishingPage() {
        header("bobber", "slime_ball");
        toggle("still bobber", "keeps your bobber still on the water. it still dips on a bite.",
                () -> s.stillBobber, v -> s.stillBobber = v);
        toggle("smooth cast", "on a laggy connection your cast flies smoothly instead of jumping back. the landing spot stays exact.",
                () -> s.smoothCast, v -> s.smoothCast = v);
        toggle("hide other bobbers", "hides other players bobbers and their lines.",
                () -> s.hideOtherBobbers, v -> s.hideOtherBobbers = v);
        header("line", "string");
        toggle("custom line colour", "colours your own fishing line.",
                () -> s.customLineColor, v -> s.customLineColor = v);
        main();
        color("line colour", "the colour of your fishing line.",
                () -> s.lineColor, v -> s.lineColor = v);
    }

    private void chatPage() {
        header("chat", "paper");
        toggle("hide login messages", "hides the welcome lines fishonmc prints every time you join: the instance, the fish and shader pack lines, the welcome, help, rules and discord lines.",
                () -> s.hideLoginChat, v -> s.hideLoginChat = v);
        toggle("hide empty lines", "hides chat lines with nothing in them, the blank gaps the server sends around some messages. announcements lose their spacing lines too.",
                () -> s.hideEmptyChat, v -> s.hideEmptyChat = v);
        toggle("hide huds behind chat", "huds that would sit under the chat, a chat box or the player list are hidden while they overlap. off by default.",
                () -> s.hideBehindChat, v -> s.hideBehindChat = v);
    }

    private void worldPage() {
        header("nametags", "name_tag");
        toggle("hide my nametag", "hides the rank, name and power tag over your own head. others still see it.",
                () -> s.hideOwnNametag, v -> s.hideOwnNametag = v);
        toggle("hide all nametags", "hides every players nametag, the servers and the vanilla one.",
                () -> s.hideAllNametags, v -> s.hideAllNametags = v);
        header("clutter", "cobweb");
        toggle("hide xp popups", "hides the +66xp line above the hotbar after a catch.",
                () -> s.hideXpPopups, v -> s.hideXpPopups = v);
        toggle("mute catch sound", "mutes the challenge complete sound the server plays after every catch. alerts that use that sound still play it.",
                () -> s.muteCatchSound, v -> s.muteCatchSound = v);
        toggle("flat leaves", "draws leaves flat like vanilla instead of the packs 3d leaves. reloads resources.",
                () -> s.flatLeaves, v -> {
                    if (s.flatLeaves != v) {
                        s.flatLeaves = v;
                        net.minecraft.client.MinecraftClient.getInstance().reloadResources();
                    }
                });
        toggle("black sky", "makes the sky flat black, always midnight to your eyes: no sun, moon, stars, sunsets or rain. the server's real time and weather are untouched.",
                () -> s.blackSky, v -> s.blackSky = v);
        toggle("hide block outline", "hides the outline around the block you are looking at.",
                () -> s.hideBlockOutline, v -> s.hideBlockOutline = v);
        toggle("hide armor", "hides every players chestplate, leggings and boots, yours too. helmets still show. only you see it.",
                () -> s.hideArmor, v -> s.hideArmor = v);
        toggle("hide pets", "hides every players pet, yours too, and its name. only you see it.",
                () -> s.hidePets, v -> s.hidePets = v);
        link("particles", "switch off particle types, like rain splashes. lists every particle seen since the game started. a switched off type is hidden for everyone, your own too.", ParticleScreen::new);
        header("crowds", "totem_of_undying");
        toggle("only my fish", "hides the fish particles swimming to other players bobbers, so only the fish coming to yours shows.",
                () -> s.ownFishOnly, v -> s.ownFishOnly = v);
        header("lag", "redstone");
        toggle("hide far displays", "stops drawing the servers item, block and text displays (spawn decor, shop signs, holograms) beyond the range below. at spawn this can double your fps. nearby ones stay.",
                () -> s.hideFarDisplays, v -> s.hideFarDisplays = v);
        main();
        slider("display range", "how far away displays still get drawn, in blocks.", DisplayCull.MIN_RANGE, DisplayCull.MAX_RANGE, 2, " blocks",
                () -> s.farDisplayRange, v -> s.farDisplayRange = (int) v);
        header("server pack", "bundle");
        toggle("keep server pack", "keeps fishonmc's resource pack in your resource packs folder and keeps it on, so it loads when the game starts. other packs can still go above it. joining then skips the download and the reload while the pack is unchanged. takes effect at the next game start. only for fishonmc.",
                () -> s.keepServerPack, v -> s.keepServerPack = v);
        main();
        header("screenshots", "painting");
        toggle("screenshot preview", "after f2 the screenshot goes to your clipboard and shows in the top right for a few seconds. open chat to click open, which shows it in your image viewer. linux only, needs wl-copy. nothing is uploaded.",
                () -> s.screenshotPreview, v -> s.screenshotPreview = v);
        main();
    }

    private void toolsPage() {
        header("tools", "iron_pickaxe");
        tool("chat", "paper", "", ChatFilterScreen::new);
        tool("key commands", "tripwire_hook", "", KeyCommandScreen::new);
        tool("command aliases", "knowledge_book", "", AliasScreen::new);
        tool("word swaps", "feather", "", WordSwapScreen::new);
        tool("bait picker", "wheat_seeds", "", BaitScreen::new);
        tool("power", "blaze_powder", "", PowerScreen::new);
        tool("bobber timer", "repeater", "", BobberScreen::new);
        tool("viewmodel", "iron_sword", "", ViewmodelScreen::new);
        tool("move huds", "lead", "", dev.landofif.tacklebox.hud.HudMover::new);
    }
}
