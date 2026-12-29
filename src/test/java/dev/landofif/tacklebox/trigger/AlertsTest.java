package dev.landofif.tacklebox.trigger;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.display.SoundQueue;
import dev.landofif.tacklebox.display.TitleOverlay;
import dev.landofif.tacklebox.display.TotemPop;
import net.minecraft.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The built-in alerts: every one fires on its line and not on other players', each keeps the look you gave it, and old triggers move over once. */
class AlertsTest {
    private int sounds;
    /** The engine's cooldowns outlive a test, so each one starts a minute later. */
    private static long clock = 900_000;
    private final long[] now = {clock += 60_000};

    @BeforeEach
    void setUp() {
        TriggerEngine.clock = () -> now[0];
        TriggerEngine.playSound = s -> sounds++;
        TriggerEngine.assumeFishOnMc = true;
        TriggerEngine.forgetFires();
        reset();
        TriggerStore.all().clear();
        TitleOverlay.clear();
    }

    @AfterEach
    void tearDown() {
        TriggerEngine.clock = System::currentTimeMillis;
        TriggerEngine.playSound = SoundQueue::play;
        TriggerEngine.assumeFishOnMc = false;
        reset();
        TriggerStore.all().clear();
        TitleOverlay.clear();
    }

    private static void reset() {
        TackleboxSettings s = TackleboxSettings.get();
        s.alertsMigrated = false;
        Alerts.ALL.forEach(Alerts.Alert::reset);
    }

    private static void chat(String line) {
        TriggerEngine.onGameMessage(Text.literal(line), false);
    }

    /** The alerts that answer to a line. */
    private static List<String> keys(String line) {
        return Alerts.ALL.stream().filter(a -> a.match(line) != null).map(a -> a.key).toList();
    }

    private static Trigger alert(String key) {
        return Alerts.get(key).trigger();
    }

    @Test
    void everyAlertAnswersToItsSampleAndNoOther() {
        for (Alerts.Alert a : Alerts.ALL) {
            assertEquals(List.of(a.key), keys(a.sample), a.sample);
            assertTrue(a.trigger().enabled, a.key + " starts switched on");
            for (String text : List.of(a.trigger().title.title, a.trigger().title.subtitle, a.trigger().totem.item)) {
                String filled = TriggerEngine.fill(text, a.sampleValues());
                assertFalse(filled.contains("{"), a.key + " leaves a placeholder: " + filled);
            }
        }
        assertEquals(Alerts.ALL.size(), Alerts.ALL.stream().map(a -> a.key).distinct().count());
    }

    @Test
    void otherPlayersLinesNeverShow() {
        for (Alerts.Alert a : Alerts.ALL) {
            if (a.chat) {
                assertEquals(List.of(), keys("! [366] meowfih » " + a.sample), a.key);
            }
        }
        assertEquals(List.of(), keys("PET DROP! Cyrinacle caught a  Hippo Pet"));
    }

    /** FOE+ shows these (docs/dev/foe-plus.md). */
    @Test
    void dropsAndVariantsAreLeftToFoePlus() {
        for (String line : List.of("PET DROP! You pulled a [COMMON] Capybara Pet", "RARE CATCH! You pulled a 1x Subtropical Shard",
                "RARE CATCH! You pulled 1x Lightning in a Bottle", "MELANISTIC! You caught a Grass Carp", " +  Lynx Pet")) {
            assertEquals(List.of(), keys(line), line);
            chat(line);
        }
        assertEquals(List.of(), titles());
        assertEquals(0, sounds);
    }

    private static final String MAX = "PETS » Your Duck Pet is now level 99 → 100 (+1)";

    @Test
    void anAlertShowsItsTitlePopAndSound() {
        chat(MAX);
        assertEquals(List.of("duck max level!"), titles());
        assertEquals("pet:Duck", TotemPop.last());
        assertEquals(1, sounds, "one sound request, the queue repeats it");
    }

    @Test
    void eachPartCanBeOffAlone() {
        alert("pet-max").title.enabled = false;
        alert("pet-max").sound.enabled = false;
        chat(MAX);
        assertEquals(List.of(), titles());
        assertEquals(0, sounds);
        assertEquals("pet:Duck", TotemPop.last());
        alert("pet-max").title.enabled = true;
        alert("pet-max").totem.enabled = false;
        now[0] += 60_000;
        chat(MAX.replace("Duck", "Lynx"));
        assertEquals(List.of("lynx max level!"), titles());
        assertEquals("pet:Duck", TotemPop.last(), "no pop for the second");
    }

    @Test
    void aSwitchedOffAlertIsQuietAndLeavesItsLineInChat() {
        alert("pet-max").enabled = false;
        alert("pet-max").hideMessage = true;
        assertTrue(TriggerEngine.onGameMessage(Text.literal(MAX), false));
        assertEquals(List.of(), titles());
        assertEquals(0, sounds);
        chat("SELL » You just earned $38.48K from selling your fish!");
        assertEquals(1, titles().size(), "the others still show");
    }

    /** An alerts.json from before the drop alerts went away. */
    @Test
    void savedLooksOfAlertsThatAreGoneAreIgnored() {
        Alerts.read("[{\"id\": \"alert:pet\", \"enabled\": false}, {\"id\": \"alert:bag\"}, {\"id\": \"alert:fabled\", \"enabled\": false}]");
        assertFalse(alert("fabled").enabled);
        assertEquals(1, Alerts.ALL.stream().filter(Alerts.Alert::changed).count());
    }

    private static List<String> titles() {
        return TitleOverlay.shown().stream().map(s -> s.title().getString()).toList();
    }

    @Test
    void onlyOnFishOnMc() {
        TriggerEngine.assumeFishOnMc = false;
        chat(MAX);
        assertEquals(List.of(), titles());
    }

    @Test
    void anAlertOfYourOwnTakesThePlaceOfTheBuiltIn() {
        Trigger own = AlertLooks.blank();
        own.pattern = "your {pet} pet is now level";
        TriggerStore.all().add(own);
        chat(MAX);
        assertEquals(List.of("hello!"), titles());
        assertEquals(1, sounds, "one sound, not two");
    }

    @Test
    void onlyChangedLooksAreSavedAndComeBack() {
        assertEquals("[]", Alerts.write());
        alert("fabled").title.title = "&lgo go go";
        alert("tackle").enabled = false;
        String json = Alerts.write();
        Alerts.ALL.forEach(Alerts.Alert::reset);
        assertEquals("&lfabled event", alert("fabled").title.title);
        Alerts.read(json);
        assertEquals("&lgo go go", alert("fabled").title.title);
        assertFalse(alert("tackle").enabled);
        assertTrue(alert("storm").enabled);
        assertEquals(2, Alerts.ALL.stream().filter(Alerts.Alert::changed).count());
    }

    @Test
    void aSharedAlertFindsItsWayBack() {
        alert("sold").title.title = "&lcash";
        Trigger t = TriggerStore.readCode("look: " + TriggerStore.exportCode(alert("sold")));
        Alerts.get("sold").reset();
        Alerts.byId(t.id).take(t);
        assertEquals("&lcash", alert("sold").title.title);
        assertEquals("alert:sold", alert("sold").id);
        assertNull(Alerts.byId(AlertLooks.blank().id));
        assertNotNull(TriggerStore.importCode(TriggerStore.exportCode(alert("sold"))));
    }

    @Test
    void oldPresetTriggersMoveOverOnce() {
        Trigger untouched = AlertLooks.questComplete();
        Trigger sold = AlertLooks.sold();
        sold.title.title = "&lcash {amount}";
        sold.enabled = false;
        Trigger rare = AlertLooks.rareCatch();
        rare.enabled = false;
        Trigger editedPet = AlertLooks.petDrop();
        editedPet.title.scale = 5;
        Trigger mine = AlertLooks.fabled();
        mine.pattern = "something else";
        TriggerStore.all().addAll(List.of(untouched, sold, rare, editedPet, mine));

        Alerts.migrate();
        assertEquals(List.of(editedPet, mine), TriggerStore.all(), "only what no built-in alert stands for");
        assertFalse(Alerts.get("quest").changed());
        assertEquals("&lcash {amount}", alert("sold").title.title);
        assertTrue(alert("sold").enabled, "picked alerts start switched on");

        TriggerStore.all().add(untouched);
        Alerts.migrate();
        assertTrue(TriggerStore.all().contains(untouched), "never a second time");
    }
}
