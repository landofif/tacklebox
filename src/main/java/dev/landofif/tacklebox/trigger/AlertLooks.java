package dev.landofif.tacklebox.trigger;

/**
 * How the built-in alerts look out of the box ({@link Alerts} says when each one shows). The patterns are the ones of the old trigger
 * presets, which {@link Alerts#migrate} still knows a saved trigger by.
 */
public final class AlertLooks {
    private AlertLooks() {}

    /** A trigger to give a look; captured words keep their chat colours. */
    private static Trigger look(String name) {
        Trigger t = new Trigger();
        t.name = name;
        t.title.chatColors = true;
        return t;
    }

    /** A new alert of your own: nothing to look for yet. */
    public static Trigger blank() {
        Trigger t = look("my alert");
        t.title.title = "&lhello!";
        return t;
    }

    /** A title in one colour with a line under it and one sound; the look of the alerts that never were presets. */
    static Trigger plain(String name, String title, String subtitle, String color, Trigger.Animation animation, String sound) {
        Trigger t = look(name);
        t.title.title = "&l" + title;
        t.title.subtitle = subtitle;
        t.title.titleColor = color;
        t.title.scale = 2.5;
        t.title.staySeconds = 4;
        t.title.animation = animation;
        t.sound.soundId = sound;
        return t;
    }

    public static Trigger questComplete() {
        Trigger t = look("quest completed");
        t.pattern = "quests > quest #{n} has been completed!";
        t.title.title = "&lquest{s} {n} complete";
        t.title.subtitle = "type /quests to claim it";
        t.title.titleColor = "#55ff55";
        t.title.animation = Trigger.Animation.POP;
        t.sound.soundId = "minecraft:ui.toast.challenge_complete";
        return t;
    }

    /** Anchored: other players' drops are broadcast as "! [366] name » PET DROP! ..." and must not fire. The rarity is a tag glyph (removed before matching), a word or a word in brackets ("[COMMON]", as the game log shows it), so it is optional here. */
    static final String PET_DROP = "^pet drop! you (?:pulled|caught) (?:an? )?(?:\\[?(?<rarity>common|rare|epic|legendary|mythic|mythical)]? )?(?<pet>.+?) pet\\b";

    /** A quest's pet reward, the line " + <rarity glyph> Lynx Pet" under the quest's other rewards. */
    static final String QUEST_PET = "^\\+ (?:\\[?(?<rarity>common|rare|epic|legendary|mythic|mythical)]? )?(?<pet>.+?) pet(?: \\(x\\d+\\))?$";

    public static Trigger petDrop() {
        Trigger t = look("pet drop");
        t.mode = Trigger.MatchMode.REGEX;
        t.pattern = PET_DROP;
        t.title.title = "&l+ {pet} Pet"; // the server's capitals: "+ Capybara Pet"; display/PetRating adds the rating at the end
        t.title.titleColor = "#fd95f6";
        t.title.animation = Trigger.Animation.SHAKE;
        t.totem.enabled = true;
        t.totem.item = "pet:{pet}";
        t.sound.soundId = "minecraft:entity.player.levelup";
        t.sound.plays = 2;
        t.sound.secondsBetween = 0.3;
        return t;
    }

    /** "PETS » Your Bullfrog Pet is now level 99 → 100 (+1)", also jumps like "97 → 100 (+3)". 100 is the top: no log line goes past it. */
    static final String PET_MAX = "^pets > your (?<pet>.+?) pet is now level \\d+ → 100\\b";

    public static Trigger petMaxLevel() {
        Trigger t = look("pet max level");
        t.mode = Trigger.MatchMode.REGEX;
        t.pattern = PET_MAX;
        t.title.title = "&l{pet.lower} max level!";
        t.title.titleColor = "#55ff55";
        t.title.subtitle = "level 100";
        t.title.animation = Trigger.Animation.POP;
        t.totem.enabled = true;
        t.totem.item = "pet:{pet}";
        t.sound.soundId = "minecraft:block.bell.use";
        t.sound.pitch = 2.0;
        return t;
    }

    /**
     * Own rare catches only, anchored like {@link #PET_DROP}: "RARE CATCH! You pulled a 1x Subtropical Shard", "... pulled 1x Lightning in a Bottle".
     * The pop shows the item itself ({@code {item}} is its name, see display/TotemPop).
     */
    static final String RARE_CATCH = "^rare catch! you (?:pulled|caught) (?:an? )?(?<n>\\d+)x (?<item>.+?)!?$";

    public static Trigger rareCatch() {
        Trigger t = look("rare catch");
        t.mode = Trigger.MatchMode.REGEX;
        t.pattern = RARE_CATCH;
        t.title.title = "&l{plus} {item}"; // the server's capitals: "+ Lightning in a Bottle", "+3 Arctic Shard"
        t.title.titleColor = "#ffaa00";
        t.title.animation = Trigger.Animation.POP;
        t.totem.enabled = true;
        t.totem.item = "{item}";
        t.sound.soundId = "minecraft:block.amethyst_block.chime";
        t.sound.plays = 3;
        t.sound.secondsBetween = 0.15;
        return t;
    }

    static final String VARIANT = "^(?<variant>[A-Z]{4,})! You caught an? (?<fish>.+)$";
    /** The pattern of saved triggers made from the old preset. */
    static final String OLD_VARIANT = "^(?<variant>[A-Z]{4,})! You caught a (?<fish>.+)$";

    /** Your own variant catches: "MELANISTIC! You caught a Grass Carp" (others read "name caught ..."). */
    public static Trigger variant() {
        Trigger t = look("variant catch");
        t.mode = Trigger.MatchMode.REGEX;
        t.ignoreCase = false;
        t.pattern = OLD_VARIANT;
        t.title.title = "&l{variant.lower}!";
        t.title.titleColor = "#55ff55";
        t.title.subtitle = "{fish.lower}";
        t.title.animation = Trigger.Animation.POP;
        t.sound.soundId = "minecraft:entity.player.levelup";
        t.sound.pitch = 1.3;
        return t;
    }

    /** The line is made by the mod (menu/Compendium) when a catch fills a missing compendium entry, it is not a server line. */
    public static Trigger compendium() {
        Trigger t = look("new in compendium");
        t.pattern = "compendium > new {variant} fish: {fish} at {place}";
        t.title.title = "&lnew in compendium!";
        t.title.titleColor = "#55ff55";
        t.title.subtitle = "{fish} ({variant})";
        t.title.animation = Trigger.Animation.POP;
        t.sound.soundId = "minecraft:entity.player.levelup";
        t.sound.pitch = 1.3;
        return t;
    }

    public static Trigger fabled() {
        Trigger t = look("fabled event");
        t.pattern = "fabled > a fabled event is active at {place}";
        t.title.title = "&lfabled event";
        t.title.titleColor = "#f7453e";
        t.title.subtitle = "at {place.lower}";
        t.title.animation = Trigger.Animation.TYPEWRITER;
        t.title.staySeconds = 4;
        t.sound.soundId = "minecraft:block.bell.use";
        return t;
    }

    public static Trigger storm() {
        Trigger t = look("storm");
        t.pattern = "storm > a {kind} has formed!";
        t.title.title = "&l⚡ {kind.lower}";
        t.title.titleColor = "#ffff55";
        t.title.subtitle = "bite speed is up";
        t.title.animation = Trigger.Animation.SHAKE;
        t.sound.soundId = "minecraft:entity.lightning_bolt.thunder";
        t.sound.volume = 0.6;
        return t;
    }

    public static Trigger moon() {
        Trigger t = look("moon rising");
        t.mode = Trigger.MatchMode.REGEX;
        t.pattern = "(?<moon>full|blue|super|blood) moon > a .* has risen";
        t.title.title = "&l{moon.lower} moon";
        t.title.titleColor = "#60c2e9";
        t.title.subtitle = "has risen";
        t.title.animation = Trigger.Animation.SLIDE;
        t.sound.soundId = "minecraft:block.beacon.activate";
        return t;
    }

    public static Trigger sold() {
        Trigger t = look("fish sold");
        t.pattern = "sell > you just earned {amount} from selling your fish!";
        t.title.title = "&l+{amount}";
        t.title.titleColor = "#55ff55";
        t.title.subtitle = "fish sold";
        t.title.scale = 2.5;
        t.title.staySeconds = 1.5;
        t.title.animation = Trigger.Animation.SLIDE;
        t.sound.soundId = "minecraft:entity.experience_orb.pickup";
        return t;
    }

    /** The line is made by the mod ({@code display/RodIdle}), not the server: the rod has been in hand with no bobber out for {@code rodIdleSeconds}. */
    public static Trigger rodIdle() {
        Trigger t = look("rod not cast");
        t.pattern = "tacklebox > rod not cast for {seconds}s";
        t.title.title = "&lcast your rod";
        t.title.titleColor = "#ffaa00";
        t.title.subtitle = "not cast for {seconds}s";
        t.title.animation = Trigger.Animation.SHAKE;
        t.sound.soundId = "minecraft:block.note_block.bell";
        t.sound.plays = 2;
        t.sound.secondsBetween = 0.2;
        return t;
    }
}
