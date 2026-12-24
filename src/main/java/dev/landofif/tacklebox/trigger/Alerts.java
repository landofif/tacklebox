package dev.landofif.tacklebox.trigger;

import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.landofif.tacklebox.Tacklebox;
import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.hud.Timers;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The built-in alerts: which line each one waits for, and its look (title, sound, totem pop), which the player edits in settings >
 * alerts. Lines that start with "tacklebox >" are made by the mod itself (hud/AlertWatch, display/RodIdle) for things the server
 * says in several lines or not at all. A changed look is saved in {@code config/tacklebox/alerts.json}; an untouched one is not, so
 * it follows the defaults here.
 */
public final class Alerts {
    private static final String ID = "alert:";
    /** The pet drop alert's id: its title gets the pet's rating (display/PetRating). */
    public static final String PET = ID + "pet";

    /** A line an alert waits for; {@code when} tells lines of the same shape apart (a shard or another rare catch). */
    private record Rule(Matcher matcher, Predicate<Matcher.Result> when) {}

    public static final class Alert {
        public final String key, group, name, desc, icon;
        /** False when the mod makes the line, so there is no chat line to hide. */
        public final boolean chat;
        /** A line it answers to, for the preview. */
        public final String sample;
        private final Supplier<Trigger> look;
        private final List<Rule> rules = new ArrayList<>();
        private final Trigger trigger;

        private Alert(String key, String group, String name, String desc, String icon, boolean chat, String sample, Supplier<Trigger> look) {
            this.key = key;
            this.group = group;
            this.name = name;
            this.desc = desc;
            this.icon = icon;
            this.chat = chat;
            this.sample = sample;
            this.look = look;
            trigger = fresh();
        }

        private Alert on(String regex) {
            return on(regex, true, r -> true);
        }

        private Alert on(String regex, boolean ignoreCase, Predicate<Matcher.Result> when) {
            rules.add(new Rule(Matcher.of(regex, Trigger.MatchMode.REGEX, ignoreCase), when));
            return this;
        }

        /** The look as it came. */
        Trigger fresh() {
            Trigger t = look.get();
            t.id = ID + key;
            t.name = name;
            t.pattern = "";
            return t;
        }

        /** The live alert: edits to it apply at once. */
        public Trigger trigger() {
            return trigger;
        }

        /** Takes the title, sound, totem pop and switches of {@code from}; the id and name stay. */
        public void take(Trigger from) {
            Trigger c = from.copyKeepId();
            c.sanitize();
            trigger.enabled = c.enabled;
            trigger.hideMessage = c.hideMessage && chat;
            trigger.cooldownSeconds = c.cooldownSeconds;
            trigger.title = c.title;
            trigger.sound = c.sound;
            trigger.totem = c.totem;
        }

        public void reset() {
            take(fresh());
        }

        public boolean changed() {
            return !TriggerStore.GSON.toJson(trigger).equals(TriggerStore.GSON.toJson(fresh()));
        }

        public Matcher.Result match(String line) {
            for (Rule rule : rules) {
                Matcher.Result r = rule.matcher.match(line);
                if (r != null && rule.when.test(r)) {
                    String n = r.values().get("n");
                    r.values().put("plus", n == null || n.equals("1") ? "+" : "+" + n);
                    return r;
                }
            }
            return null;
        }

        /** What {@link #sample} puts in the placeholders, by name. */
        public Map<String, String> sampleValues() {
            Matcher.Result r = match(sample);
            Map<String, String> v = r == null ? new LinkedHashMap<>() : r.values();
            v.put("s", "");
            v.put("matches", "1");
            return v;
        }
    }

    public static final String EVENTS = "events", SHOPS = "tackle and shops", CATCHES = "your catches", YOU = "you", OTHERS = "other players";

    /** Glyphs and punctuation the server may put before a line; a name before it (another player's line) does not fit. */
    private static final String START = "^[^A-Za-z0-9]*";
    private static final String OWN = "^tacklebox > ";
    private static final String CHIME = "minecraft:block.note_block.chime", BELL = "minecraft:block.bell.use", PLING = "minecraft:block.note_block.pling";
    private static final Trigger.Animation SLIDE = Trigger.Animation.SLIDE, POP = Trigger.Animation.POP, SHAKE = Trigger.Animation.SHAKE;

    /** In the order the settings list them. */
    public static final List<Alert> ALL = List.of(
            new Alert("fabled", EVENTS, "fabled event", "a fabled event started, and where.", "nether_star", false,
                    "TACKLEBOX » fabled event at Key West", AlertLooks::fabled).on(OWN + "fabled event at (?<place>.+)$"),
            new Alert("fabled-caught", EVENTS, "fabled fish caught", "the fabled fish is gone, and who caught it.", "tropical_fish", false,
                    "TACKLEBOX » fabled caught by cnoble at Cape Cod",
                    () -> AlertLooks.plain("", "fabled fish caught", "by {who} {at}", "#f7453e", SLIDE, CHIME))
                    .on(OWN + "fabled caught by (?<who>.+?)(?<at> at .+)?$"),
            new Alert("frenzy", EVENTS, "fish frenzy", "a fish frenzy started: where, and for how long.", "cod", false,
                    "TACKLEBOX » fish frenzy at Kenai for 1h",
                    () -> AlertLooks.plain("", "fish frenzy", "at {place.lower} for {time}", "#55ffff", POP, BELL))
                    .on(OWN + "fish frenzy at (?<place>.+?) for (?<time>.+)$"),
            new Alert("storm", EVENTS, "storms", "a thunderstorm or supercell formed.", "lightning_rod", false,
                    "TACKLEBOX » storm: Supercell (anywhere lightning bottle 1/250)", () -> under(AlertLooks.storm(), "{where}"))
                    .on(OWN + "storm: (?<kind>.+?) \\((?<where>.*)\\)$"),
            new Alert("weather", EVENTS, "weather", "a rainbow, gold rush, blooming oasis or rain shower started, and what it gives.", "water_bucket", false,
                    "TACKLEBOX » weather: Rainbow (danube garaboncias 1/250)",
                    () -> AlertLooks.plain("", "{event.lower}", "{where}", "#7fd18b", SLIDE, CHIME))
                    .on(OWN + "weather: (?<event>.+?) \\((?<where>.*)\\)$"),
            new Alert("moon", EVENTS, "moon rises", "a full, blue, super or blood moon rose, and where to fish.", "ender_pearl", false,
                    "TACKLEBOX » moon: Blood Moon (toledo rougarou 1/300 · great lakes bessie 1/500)", () -> under(AlertLooks.moon(), "{where}"))
                    .on(OWN + "moon: (?<moon>.+?) moon \\((?<where>.*)\\)$"),
            new Alert("moon-soon", EVENTS, "moon rises soon", "five minutes before the next moon. counted from the last moonrise you saw, so it stays quiet when that was over a day ago.",
                    "clock", false, "TACKLEBOX » moon in 5m",
                    () -> AlertLooks.plain("", "moon in {minutes} min", "toledo and great lakes", "#60c2e9", SLIDE, CHIME))
                    .on(OWN + "moon in (?<minutes>\\d+)m$"),
            new Alert("hours", EVENTS, "cryptid hours", "bigfoot, titanoboa or bessie can bite now, by the in-game clock. each of the three has a switch in huds > cryptids.",
                    "ender_eye", false, "TACKLEBOX » hours: Bigfoot (cypress bigfoot 1/300)",
                    () -> quick(AlertLooks.plain("", "{who.lower} hours", "{where}", "#7fd18b", SLIDE, CHIME)))
                    .on(OWN + "hours: (?<who>.+?) \\((?<where>.*)\\)$"),

            new Alert("tackle", SHOPS, "tackle shop restock", "the tackle shop has new items.", "chest", true,
                    "TACKLE SHOP » » Tackle items restocked! Check the Fish Pro Shop to see your selection.",
                    () -> AlertLooks.plain("", "tackle shop", "restocked", "#ffffff", SLIDE, CHIME)).on(Timers.RESTOCK_LINE),
            new Alert("tackle-soon", SHOPS, "restock soon", "five minutes before the tackle shop restocks.", "clock", false, "TACKLEBOX » tackle shop in 5m",
                    () -> AlertLooks.plain("", "tackle shop", "restocks in {minutes} min", "#ffffff", SLIDE, CHIME))
                    .on(OWN + "tackle shop in (?<minutes>\\d+)m$"),
            new Alert("bait", SHOPS, "bait running out", "the bait or lure on your rod is almost used up.", "wheat_seeds", false,
                    "TACKLEBOX » bait low: Worm, 20 left",
                    () -> AlertLooks.plain("", "{item} running out", "{left} uses left", "#ffaa00", SHAKE, PLING))
                    .on(OWN + "bait low: (?<item>.+), (?<left>\\d+) left$"),
            new Alert("cosmetic", SHOPS, "cosmetic store reset", "the cosmetic store has new items, at midnight utc.", "leather_helmet", false,
                    "TACKLEBOX » cosmetic store reset",
                    () -> AlertLooks.plain("", "cosmetic store", "reset", "#ffffff", SLIDE, CHIME)).on(OWN + "cosmetic store reset$"),

            new Alert("pet", CATCHES, "pet drop", "a pet you fished up or got from a quest, with its rating.", "egg", true,
                    "PET DROP! You pulled a [COMMON] Capybara Pet", AlertLooks::petDrop).on(AlertLooks.PET_DROP).on(AlertLooks.QUEST_PET),
            rare("shard", "shards", "a shard of any climate.", "prismarine_shard", "Subtropical Shard"),
            rare("bottle", "lightning in a bottle", "a lightning in a bottle.", "glass_bottle", "Lightning in a Bottle"),
            rare("capsule", "infusion capsule", "an infusion capsule.", "redstone", "Infusion Capsule"),
            rare("amulet", "prospecting amulet", "a prospecting amulet.", "amethyst_shard", "Prospecting Amulet"),
            rare("bigfoot", "bigfoot items", "bigfoot fur, bigfoot tooth and the other bigfoot gifts.", "bone", "Bigfoot Tooth"),
            rare("other", "other rare catch", "any other rare catch line.", "diamond", "Silver Scale"),
            new Alert("variant", CATCHES, "variant catch", "you caught an albino, melanistic, trophy, fabled or event fish.", "pufferfish", true,
                    "MELANISTIC! You caught a Grass Carp", AlertLooks::variant).on(AlertLooks.VARIANT, false, r -> true),
            new Alert("compendium", CATCHES, "new in compendium", "a catch that was missing in your compendium. needs one look at that species page first.",
                    "writable_book", false, "COMPENDIUM » New albino fish: Common Stingray at med", AlertLooks::compendium)
                    .on("^compendium > new (?<variant>.+?) fish: (?<fish>.+?) at (?<place>.+)$"),

            new Alert("quest", YOU, "quest completed", "a quest is done and can be claimed.", "book", true,
                    "QUESTS » Quest #3 has been completed! Type /quests to claim it.", AlertLooks::questComplete)
                    .on(START + "quests > quest #(?<n>\\d+) has been completed"),
            new Alert("pet-max", YOU, "pet level 100", "your pet reached level 100.", "experience_bottle", true,
                    "PETS » Your Bullfrog Pet is now level 99 → 100 (+1)", AlertLooks::petMaxLevel).on(AlertLooks.PET_MAX),
            new Alert("rod", YOU, "rod not cast", "your rod is in your hand with no bobber out. it never casts for you.", "fishing_rod", false,
                    "TACKLEBOX » Rod not cast for 60s", AlertLooks::rodIdle).on(OWN + "rod not cast for (?<seconds>\\d+)s$"),
            new Alert("bag", YOU, "inventory almost full", "only a few empty inventory slots left.", "bundle", false, "TACKLEBOX » 5 slots left",
                    () -> AlertLooks.plain("", "inventory almost full", "{slots} slots left", "#ffaa00", SHAKE, PLING))
                    .on(OWN + "(?<slots>\\d+) slots left$"),
            new Alert("sold", YOU, "fish sold", "what you earned from selling your fish.", "emerald", true,
                    "SELL » You just earned $38.48K from selling your fish!", AlertLooks::sold)
                    .on(START + "sell > you just earned (?<amount>\\S+) from selling your fish"),

            new Alert("booster", OTHERS, "global booster", "someone started a global booster.", "beacon", true,
                    "BOOSTER » Ewiksen has activated a Global Luck Booster » 2x for 30m! (/tipall)",
                    () -> quick(AlertLooks.plain("", "{times} {type.lower} booster", "by {who} for {time}", "#ffd83d", POP, "minecraft:block.beacon.activate")))
                    .on(START + "booster > (?<who>\\w+) has activated a global (?<type>.+?) booster > (?<times>\\d+x) for (?<time>\\d+[hms])"),
            new Alert("ran-out", OTHERS, "booster or chummer over", "a global booster ended or a chummer ran out.", "cod_bucket", true,
                    "CHUMMER » Chummer has run out of stock.",
                    () -> quick(AlertLooks.plain("", "{what.lower} over", "", "#ffaa00", SLIDE, CHIME)))
                    .on(START + "booster > global (?<what>.+? booster) from \\w+ has expired")
                    .on(START + "chummer > (?<what>chummer) has run out of stock"),
            new Alert("crew", OTHERS, "crew mission", "your crew finished a mission.", "white_banner", true,
                    "CREWS » Mission completed! Catch 3x Gigantic → + 50Kxp",
                    () -> quick(AlertLooks.plain("", "crew mission done", "{mission}", "#55ff55", POP, "minecraft:entity.player.levelup")))
                    .on(START + "crews > mission completed! ?(?<mission>.*?)(?: → .*)?$"));

    private Alerts() {}

    /** A rare catch line; which of them it is depends on the item. */
    private static Alert rare(String key, String name, String desc, String icon, String item) {
        return new Alert(key, CATCHES, name, desc, icon, true, "RARE CATCH! You pulled a 1x " + item, AlertLooks::rareCatch)
                .on(AlertLooks.RARE_CATCH, true, r -> key.equals(kind(r.values().getOrDefault("item", ""))));
    }

    private static String kind(String item) {
        String i = item.toLowerCase(Locale.ROOT);
        if (i.contains("shard")) return "shard";
        if (i.contains("lightning in a bottle")) return "bottle";
        if (i.contains("infusion capsule")) return "capsule";
        if (i.contains("prospecting amulet")) return "amulet";
        if (i.contains("bigfoot")) return "bigfoot";
        return "other";
    }

    private static Trigger under(Trigger t, String subtitle) {
        t.title.subtitle = subtitle;
        return t;
    }

    /** Two of these in the same second are two things, not one line sent twice. */
    private static Trigger quick(Trigger t) {
        t.cooldownSeconds = 0;
        return t;
    }

    public static Alert get(String key) {
        for (Alert a : ALL) {
            if (a.key.equals(key)) {
                return a;
            }
        }
        return null;
    }

    /** The built-in alert a shared code came from, or null. */
    public static Alert byId(String id) {
        return id != null && id.startsWith(ID) ? get(id.substring(ID.length())) : null;
    }

    public static void load() {
        ALL.forEach(Alert::reset);
        Path path = TackleboxSettings.dir().resolve("alerts.json");
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            read(Files.readString(path, StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException e) {
            Tacklebox.LOGGER.error("Could not read {}; the alerts look like new", path, e);
            try {
                Files.copy(path, path.resolveSibling("alerts.broken.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // nothing more we can do
            }
        }
    }

    static void read(String json) {
        List<Trigger> saved = TriggerStore.GSON.fromJson(json, new TypeToken<List<Trigger>>() {}.getType());
        if (saved != null) {
            for (Trigger t : saved) {
                Alert a = t == null ? null : byId(t.id);
                if (a != null) {
                    a.take(t);
                }
            }
        }
    }

    static String write() {
        return TriggerStore.GSON.toJson(ALL.stream().filter(Alert::changed).map(Alert::trigger).toList());
    }

    public static void save() {
        TriggerStore.write("alerts.json", write());
    }

    /** The old presets: the pattern a trigger made from one has, the look it started with, and the alert that took its place. */
    private record Old(String key, Supplier<Trigger> look) {}

    private static final List<Old> OLD = List.of(new Old("quest", AlertLooks::questComplete), new Old("pet-max", AlertLooks::petMaxLevel),
            new Old("variant", AlertLooks::variant), new Old("compendium", AlertLooks::compendium), new Old("fabled", AlertLooks::fabled),
            new Old("storm", AlertLooks::storm), new Old("moon", AlertLooks::moon), new Old("sold", AlertLooks::sold), new Old("rod", AlertLooks::rodIdle),
            new Old("pet", AlertLooks::petDrop), new Old("shard", AlertLooks::rareCatch));

    /**
     * Once: triggers made from the old presets go into the built-in alert for the same thing. An edited look moves over (the switched on
     * one wins when there are several), an untouched one is dropped. Triggers with a pattern of your own stay as they are. The old rare
     * drops switches (title, pop, sound per kind) carry over too. Every alert ends up switched on.
     */
    public static void migrate() {
        TackleboxSettings s = TackleboxSettings.get();
        if (s.alertsMigrated) {
            return;
        }
        s.alertsMigrated = true;
        for (Old old : OLD) {
            Trigger was = old.look.get();
            List<Trigger> made = TriggerStore.all().stream().filter(t -> t.mode == was.mode && was.pattern.equals(t.pattern)).toList();
            // pet drop and rare catch triggers were already switched off once for the built-ins, so an edited one just stays
            boolean moves = !old.key.equals("pet") && !old.key.equals("shard");
            Trigger pick = null;
            for (Trigger t : made) {
                if (same(t, was)) {
                    TriggerStore.all().remove(t);
                } else if (moves) {
                    TriggerStore.all().remove(t);
                    if (pick == null || t.enabled && !pick.enabled) {
                        pick = t;
                    }
                }
            }
            if (pick != null) {
                Alert a = get(old.key);
                a.take(pick);
                a.trigger.enabled = true;
            }
        }
        off(s.dropTitleOff, t -> t.title.enabled = false);
        off(s.dropPopOff, t -> t.totem.enabled = false);
        off(s.dropSoundOff, t -> t.sound.enabled = false);
    }

    private static void off(Set<String> kinds, java.util.function.Consumer<Trigger> part) {
        for (String kind : kinds) {
            Alert a = get(kind);
            if (a != null) {
                part.accept(a.trigger);
            }
        }
        kinds.clear();
    }

    /** Whether two triggers show the same thing, whatever they are called and whether they are on. */
    private static boolean same(Trigger a, Trigger b) {
        Trigger x = a.copyKeepId(), y = b.copyKeepId();
        x.sanitize();
        y.sanitize();
        x.id = y.id;
        x.name = y.name;
        x.enabled = y.enabled;
        x.title.title = x.title.title.replace("{plus}", "+"); // the rare catch look had a plain + then
        y.title.title = y.title.title.replace("{plus}", "+");
        return TriggerStore.GSON.toJson(x).equals(TriggerStore.GSON.toJson(y));
    }
}
