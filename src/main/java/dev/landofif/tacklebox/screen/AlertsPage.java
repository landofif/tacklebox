package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.display.RodIdle;
import dev.landofif.tacklebox.display.SoundQueue;
import dev.landofif.tacklebox.display.TitleOverlay;
import dev.landofif.tacklebox.display.TotemPop;
import dev.landofif.tacklebox.hud.SlotsLeft;
import dev.landofif.tacklebox.screen.SettingsPages.Row;
import dev.landofif.tacklebox.screen.SettingsPages.Section;
import dev.landofif.tacklebox.screen.SettingsPages.Tile;
import dev.landofif.tacklebox.trigger.AlertLooks;
import dev.landofif.tacklebox.trigger.Alerts;
import dev.landofif.tacklebox.trigger.Matcher;
import dev.landofif.tacklebox.trigger.Trigger;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import dev.landofif.tacklebox.trigger.TriggerStore;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.util.RichText;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/**
 * The alerts page of the settings: every built-in alert under its heading, then the ones you made. An alert is a {@link Tile} whose
 * rows edit its look; {@link SettingsScreen} draws the title preview above them. Edits apply at once and are saved with the settings.
 */
final class AlertsPage {
    static final String NAME = "alerts", MINE = "made by you";

    /** What the preview of an alert needs. */
    interface Preview {
        Trigger trigger();

        /** The words that stand in for the placeholders. */
        Map<String, String> values();

        /** The button that shows the alert for real. */
        Row play();
    }

    /** Until when "play it" shows an alert; the settings step aside that long. */
    static long playUntil;

    private record Sound(String label, String id) {}

    private static final List<Sound> SOUNDS = List.of(
            new Sound("challenge", "minecraft:ui.toast.challenge_complete"),
            new Sound("level up", "minecraft:entity.player.levelup"),
            new Sound("xp pickup", "minecraft:entity.experience_orb.pickup"),
            new Sound("bell", "minecraft:block.bell.use"),
            new Sound("note bell", "minecraft:block.note_block.bell"),
            new Sound("pling", "minecraft:block.note_block.pling"),
            new Sound("chime", "minecraft:block.note_block.chime"),
            new Sound("amethyst", "minecraft:block.amethyst_block.chime"),
            new Sound("beacon", "minecraft:block.beacon.activate"),
            new Sound("totem", "minecraft:item.totem.use"),
            new Sound("firework", "minecraft:entity.firework_rocket.twinkle"),
            new Sound("thunder", "minecraft:entity.lightning_bolt.thunder"),
            new Sound("anvil", "minecraft:block.anvil.land"),
            new Sound("villager", "minecraft:entity.villager.yes"));

    private final List<Tile> tiles;
    private final Consumer<Trigger> pick;

    /** {@code tiles} is the page's list, filled here; {@code pick} opens the alert just made, or the first one after a delete (null). */
    private AlertsPage(List<Tile> tiles, Consumer<Trigger> pick) {
        this.tiles = tiles;
        this.pick = pick;
    }

    static void fill(List<Tile> tiles, Consumer<Trigger> pick) {
        new AlertsPage(tiles, pick).fill();
    }

    private void fill() {
        tiles.clear();
        String group = "";
        for (Alerts.Alert a : Alerts.ALL) {
            tiles.add(builtIn(a, a.group.equals(group) ? null : a.group));
            group = a.group;
        }
        String heading = MINE;
        for (Trigger t : TriggerStore.all()) {
            tiles.add(own(t, heading));
            heading = null;
        }
        tiles.add(button("+ new alert", "an alert for any chat line you like.", "nether_star", heading, () -> {
            Trigger t = AlertLooks.blank();
            TriggerStore.all().add(t);
            refill(t);
        }));
        tiles.add(button("paste code", "adds an alert from a share code on your clipboard. a code of a built-in alert changes that one.", "paper", null, () -> {
            Trigger t = TriggerStore.readCode(MinecraftClient.getInstance().keyboard.getClipboard());
            Alerts.Alert a = t == null ? null : Alerts.byId(t.id);
            if (a != null) {
                a.take(t);
                refill(a.trigger());
            } else if (t != null) {
                t = t.copy(); // a new id, so pasting twice does not overwrite
                TriggerStore.all().add(t);
                refill(t);
            }
        }));
    }

    private void refill(Trigger open) {
        fill();
        TriggerEngine.invalidate();
        pick.accept(open);
    }

    private static Tile button(String name, String desc, String icon, String heading, Runnable press) {
        Row row = new SettingsPages.Action(name, desc, name, press);
        return new Tile(name, icon, Foe.bold(name), List.of(row), null, heading, null, List.of(new Section(null, List.of(row), false)), press);
    }

    private Tile builtIn(Alerts.Alert a, String heading) {
        Trigger t = a.trigger();
        TackleboxSettings s = TackleboxSettings.get();
        List<Row> when = new ArrayList<>();
        switch (a.key) {
            case "bait" -> when.add(slider("uses left", "shows when your bait or lure has this many uses left.", 1, 200, 1, "", () -> s.alertBaitAt, v -> s.alertBaitAt = (int) Math.round(v)));
            case "bag" -> when.add(slider("slots left", "shows when this many of your 36 inventory slots are empty.", 0, SlotsLeft.SLOTS, 1, "",
                    () -> s.alertSlotsAt, v -> s.alertSlotsAt = (int) Math.round(v)));
            case "rod" -> when.add(slider("after", "how long your rod is in your hand with no bobber out. it never casts for you.", RodIdle.MIN_SECONDS, RodIdle.MAX_SECONDS, 5, "s",
                    () -> s.rodIdleSeconds, v -> s.rodIdleSeconds = (int) Math.round(v)));
            default -> { }
        }
        if (a.chat) {
            when.add(hide(t));
        }
        List<Row> more = new ArrayList<>(more(t));
        more.add(new SettingsPages.Action("start over", "puts this alert back to how it came.", "reset", a::reset));
        return tile(a.name, a.icon, a.desc, t, a::sampleValues, heading, when, more);
    }

    private Tile own(Trigger t, String heading) {
        List<Row> when = new ArrayList<>();
        String[] test = {sampleLine(t)};
        when.add(new SettingsPages.TextRow("name", "what the list calls it.", 64, () -> t.name, v -> t.name = v));
        when.add(new SettingsPages.TextRow("chat says", "the chat text to look for. * is anything, {name} keeps that part for the title, > also finds ».", 512,
                () -> t.pattern, v -> {
                    t.pattern = v;
                    test[0] = sampleLine(t);
                    TriggerEngine.invalidate();
                }));
        when.add(new SettingsPages.Cycle<>("match", "part: the line contains your text. whole: the line is exactly your text. regex: a java regular expression, (?<name>...) keeps a part.",
                Trigger.MatchMode.values(), m -> switch (m) {
                    case SIMPLE -> "part";
                    case EXACT -> "whole";
                    case REGEX -> "regex";
                }, () -> t.mode, v -> {
                    t.mode = v;
                    TriggerEngine.invalidate();
                }));
        when.add(new SettingsPages.Toggle("ignore capitals", "on: big and small letters are the same.", () -> t.ignoreCase, v -> {
            t.ignoreCase = v;
            TriggerEngine.invalidate();
        }));
        when.add(new SettingsPages.TextRow("test line", "paste a chat line here to see if the alert shows for it.", 512, () -> test[0], v -> test[0] = v));
        when.add(new SettingsPages.Note("result", "whether the test line sets this alert off.", () -> {
            Matcher m = Matcher.of(t);
            return m.error() != null ? "no text yet or a mistake" : m.match(test[0]) == null ? "stays quiet" : "shows";
        }));
        when.add(new SettingsPages.Toggle("fishonmc only", "off: also works on other servers.", () -> t.fishOnMcOnly, v -> t.fishOnMcOnly = v));
        when.add(hide(t));
        when.add(slider("wait", "seconds before it can show again.", 0, 30, 0.5, "s", () -> t.cooldownSeconds, v -> t.cooldownSeconds = v));

        Supplier<Map<String, String>> values = () -> {
            Matcher m = Matcher.of(t);
            Matcher.Result r = m.error() == null ? m.match(test[0]) : null;
            Map<String, String> v = r == null ? new LinkedHashMap<>() : r.values();
            v.putIfAbsent("s", "");
            v.putIfAbsent("matches", "1");
            return v;
        };
        List<Row> more = new ArrayList<>(more(t));
        boolean[] sure = {false};
        more.add(new SettingsPages.Action("remove it", "deletes this alert. press twice. a share code keeps a copy.", () -> sure[0] ? "really delete" : "delete", () -> {
            if (!sure[0]) {
                sure[0] = true;
                return;
            }
            TriggerStore.all().remove(t);
            refill(null);
        }));
        String name = t.name.isBlank() ? "(no name)" : t.name;
        return tile(name, "name_tag", "shows when chat says: " + t.pattern, t, values, heading, when, more);
    }

    private static Tile tile(String name, String icon, String desc, Trigger t, Supplier<Map<String, String>> values, String heading, List<Row> when, List<Row> more) {
        Row main = new SettingsPages.Toggle(name.toLowerCase(Locale.ROOT), desc, () -> t.enabled, v -> t.enabled = v);
        List<Section> sections = new ArrayList<>();
        sections.add(new Section(Foe.smallCaps("title"), title(t), false));
        if (!when.isEmpty()) {
            sections.add(new Section(Foe.smallCaps("when"), when, true));
        }
        sections.add(new Section(Foe.smallCaps("sound"), sound(t), true));
        sections.add(new Section(Foe.smallCaps("totem pop"), totem(t), true));
        sections.add(new Section(Foe.smallCaps("this alert"), more, true));
        Row play = new SettingsPages.Action("play it", "shows the alert now, with its sound and totem pop.", "play it", () -> play(t, values.get()));
        Preview preview = new Preview() {
            @Override
            public Row play() {
                return play;
            }

            @Override
            public Trigger trigger() {
                return t;
            }

            @Override
            public Map<String, String> values() {
                return values.get();
            }
        };
        return new Tile(name, icon, Foe.bold(name), List.of(main), main, heading, preview, sections, null);
    }

    private static List<Row> title(Trigger a) {
        List<Row> rows = new ArrayList<>();
        // a.title is read again every time: reset and paste put another object there
        rows.add(new SettingsPages.Toggle("show title", "the big text on your screen.", () -> a.title.enabled, v -> a.title.enabled = v));
        rows.add(new SettingsPages.TextRow("text", "{words in brackets} come from the chat line. {word.lower} writes them small. &a and &#ff8800 change the colour from there on.", 256,
                () -> bold(a.title.title) ? a.title.title.substring(2) : a.title.title, v -> a.title.title = (bold(a.title.title) ? "&l" : "") + v));
        rows.add(new SettingsPages.TextRow("below", "the smaller line under the title. empty hides it.", 256, () -> a.title.subtitle, v -> a.title.subtitle = v));
        rows.add(new SettingsPages.Color("colour", "the title's colour.", () -> RichText.parseColor(a.title.titleColor, 0xFFFFFF), c -> a.title.titleColor = hex(c)));
        rows.add(new SettingsPages.Color("below colour", "the colour of the line under the title.", () -> RichText.parseColor(a.title.subtitleColor, 0xBBBBBB), c -> a.title.subtitleColor = hex(c)));
        rows.add(new SettingsPages.Toggle("bold", "thick letters for the title.", () -> bold(a.title.title),
                v -> a.title.title = v == bold(a.title.title) ? a.title.title : v ? "&l" + a.title.title : a.title.title.substring(2)));
        rows.add(slider("size", "how big the title is.", 0.5, 8, 0.1, "x", () -> a.title.scale, v -> a.title.scale = v));
        rows.add(slider("height", "where it sits: 0 is the top of the screen, 100 the bottom.", 0, 100, 1, "%", () -> a.title.heightPercent, v -> a.title.heightPercent = v));
        rows.add(slider("stays", "how long it stays on screen.", 0, 15, 0.1, "s", () -> a.title.staySeconds, v -> a.title.staySeconds = v));
        rows.add(new SettingsPages.Cycle<>("entrance", "how the title comes in.", Trigger.Animation.values(), v -> v.name().toLowerCase(Locale.ROOT),
                () -> a.title.animation, v -> a.title.animation = v));
        rows.add(slider("fades in", "seconds the entrance takes.", 0, 3, 0.1, "s", () -> a.title.fadeInSeconds, v -> a.title.fadeInSeconds = v));
        rows.add(slider("fades out", "seconds it takes to go.", 0, 3, 0.1, "s", () -> a.title.fadeOutSeconds, v -> a.title.fadeOutSeconds = v));
        rows.add(new SettingsPages.Toggle("shadow", "a dark shadow behind the letters.", () -> a.title.shadow, v -> a.title.shadow = v));
        rows.add(new SettingsPages.Toggle("chat colours", "words from the chat line keep the colour they had there.", () -> a.title.chatColors, v -> a.title.chatColors = v));
        return rows;
    }

    private static List<Row> sound(Trigger a) {
        List<Row> rows = new ArrayList<>();
        rows.add(new SettingsPages.Toggle("play sound", "a sound when the alert shows.", () -> a.sound.enabled, v -> a.sound.enabled = v));
        rows.add(new SettingsPages.Pick("sound", "goes through some good ones and plays each. right click goes back.", SOUNDS.stream().map(Sound::label).toList(), "custom", () -> {
            for (int i = 0; i < SOUNDS.size(); i++) {
                if (SOUNDS.get(i).id.equals(a.sound.soundId)) {
                    return i;
                }
            }
            return -1;
        }, i -> {
            a.sound.soundId = SOUNDS.get(i).id;
            SoundQueue.play(a.sound);
        }));
        rows.add(new SettingsPages.TextRow("sound id", "any sound of the game or the server's pack, like minecraft:block.note_block.pling.", 256, () -> a.sound.soundId, v -> a.sound.soundId = v));
        rows.add(slider("volume", "how loud, next to your master volume.", 0, 1, 0.05, "", () -> a.sound.volume, v -> a.sound.volume = v));
        rows.add(slider("pitch", "lower or higher.", 0.5, 2, 0.05, "", () -> a.sound.pitch, v -> a.sound.pitch = v));
        rows.add(slider("times", "how often it plays in a row.", 1, 10, 1, "x", () -> a.sound.plays, v -> a.sound.plays = (int) Math.round(v)));
        rows.add(slider("gap", "seconds between two plays.", 0.05, 2, 0.05, "s", () -> a.sound.secondsBetween, v -> a.sound.secondsBetween = v));
        return rows;
    }

    private static List<Row> totem(Trigger a) {
        return List.of(
                new SettingsPages.Toggle("pop an item", "the totem of undying animation with an item of your choice.", () -> a.totem.enabled, v -> a.totem.enabled = v),
                new SettingsPages.TextRow("item", "an item id like minecraft:diamond, an item's name, or pet:capybara for a pet's head.", 256, () -> a.totem.item, v -> a.totem.item = v),
                slider("pop size", "how big the item gets.", 0.25, 4, 0.05, "x", () -> a.totem.scale, v -> a.totem.scale = v));
    }

    private static List<Row> more(Trigger t) {
        return List.of(
                new SettingsPages.Action("share", "copies a code to your clipboard that others can paste.", "copy code",
                        () -> MinecraftClient.getInstance().keyboard.setClipboard(TriggerStore.exportCode(t))));
    }

    private static Row hide(Trigger t) {
        return new SettingsPages.Toggle("hide chat line", "takes the line itself out of chat.", () -> t.hideMessage, v -> t.hideMessage = v);
    }

    private static Row slider(String name, String desc, double min, double max, double step, String unit, DoubleSupplier get, DoubleConsumer set) {
        return new SettingsPages.Slider(name, desc, min, max, step, unit, get, set, 46);
    }

    /** Shows the alert for real, over the settings. */
    static void play(Trigger t, Map<String, String> values) {
        long pop = t.totem.enabled ? 2000 : 0; // the vanilla animation takes 40 ticks
        playUntil = Util.getMeasuringTimeMs() + Math.max(pop, t.title.enabled ? TitleOverlay.length(t.title) : 0);
        if (t.title.enabled) {
            TitleOverlay.preview(t.title, TriggerEngine.fill(t.title.title, values), TriggerEngine.fill(t.title.subtitle, values));
        }
        if (t.totem.enabled) {
            TotemPop.show(TriggerEngine.fill(t.totem.item, values), t.totem.scale);
        }
        if (t.sound.enabled) {
            SoundQueue.play(t.sound);
        }
    }

    private static boolean bold(String title) {
        return title.startsWith("&l");
    }

    private static String hex(int rgb) {
        return String.format(Locale.ROOT, "#%06x", rgb & 0xFFFFFF);
    }

    /** A chat line the pattern fits ({n} is 6, * is a word), to start the test line with. */
    static String sampleLine(Trigger t) {
        return t.mode == Trigger.MatchMode.REGEX ? "" : t.pattern.replaceAll("\\{[^}]*}", "6").replace("*", "something");
    }
}
