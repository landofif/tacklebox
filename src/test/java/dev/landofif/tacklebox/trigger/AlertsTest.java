package dev.landofif.tacklebox.trigger;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.display.PetRating;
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
        PetRating.clock = () -> now[0];
        PetRating.reset();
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
        PetRating.clock = System::currentTimeMillis;
        PetRating.reset();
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
        s.dropTitleOff.clear();
        s.dropPopOff.clear();
        s.dropSoundOff.clear();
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

    @Test
    void everyKindOfDropHasItsAlert() {
        assertEquals(List.of("pet"), keys("PET DROP! You pulled a [COMMON] Capybara Pet"));
        assertEquals(List.of("shard"), keys("RARE CATCH! You pulled a 1x Subtropical Shard"));
        assertEquals(List.of("shard"), keys("RARE CATCH! You pulled a 3x Arctic Shard"));
        assertEquals(List.of("bottle"), keys("RARE CATCH! You pulled 1x Lightning in a Bottle"));
        assertEquals(List.of("capsule"), keys("RARE CATCH! You pulled 1x Infusion Capsule"));
        assertEquals(List.of("amulet"), keys("RARE CATCH! You pulled 1x Prospecting Amulet"));
        assertEquals(List.of("bigfoot"), keys("RARE CATCH! You pulled 1x Bigfoot Tooth"));
        assertEquals(List.of("other"), keys("RARE CATCH! You pulled 1x Something New"));
        assertEquals(List.of("pet"), keys(" +  Lynx Pet"), "a quest's pet reward is a pet drop too");
        assertEquals(List.of(), keys(" + 2x Mediterranean Shard (x3)"));
        assertEquals(List.of(), keys(" - \uD83C\uDFA3 Lynx Pet  \n    ┗ (0/1) ∞ x5\n"));
    }

    @Test
    void variantsTakeAAndAn() {
        assertEquals(List.of("variant"), keys("ALBINO! You caught an Arctic Char"));
        assertEquals(List.of("variant"), keys("MELANISTIC! You caught a Grass Carp"));
    }

    @Test
    void everythingOnByDefault() {
        chat("RARE CATCH! You pulled a 1x Subtropical Shard");
        assertEquals(List.of("+ Subtropical Shard"), titles());
        assertEquals("Subtropical Shard", TotemPop.last());
        assertEquals(1, sounds, "one sound request, the queue repeats it");
    }

    @Test
    void titleIsPlusTheItemInItsChatColour() {
        TriggerEngine.onGameMessage(TriggerColorsTest.line("RARE CATCH! ", 0xFFAA00, "You pulled a 1x ", 0xFFFFFF, "Subtropical Shard", 0x55FF55), false);
        TitleOverlay.Shown shown = TitleOverlay.shown().get(0);
        assertEquals("", shown.subtitle().getString());
        List<String> chars = TriggerColorsTest.chars(shown.title());
        assertEquals("+:ffaa00:b", chars.get(0));
        assertEquals("S:55ff55:b", chars.get(2));
    }

    @Test
    void countShowsOnlyWhenMoreThanOne() {
        chat("RARE CATCH! You pulled a 3x Arctic Shard");
        assertEquals(List.of("+3 Arctic Shard"), titles());
        assertEquals("Arctic Shard", TotemPop.last());
        TitleOverlay.clear();
        now[0] += 60_000;
        chat("RARE CATCH! You pulled a 1x Arctic Shard");
        assertEquals(List.of("+ Arctic Shard"), titles());
    }

    private static List<String> titles() {
        return TitleOverlay.shown().stream().map(s -> s.title().getString()).toList();
    }

    @Test
    void titleOffKeepsThePopAndTheSound() {
        alert("shard").title.enabled = false;
        chat("RARE CATCH! You pulled a 1x Subtropical Shard");
        assertEquals(List.of(), titles());
        assertEquals("Subtropical Shard", TotemPop.last());
        assertTrue(sounds > 0);
    }

    @Test
    void popOffKeepsTheTitle() {
        alert("pet").totem.enabled = false;
        String before = TotemPop.last();
        chat("PET DROP! You pulled a [COMMON] Capybara Pet");
        assertEquals(List.of("+ Capybara Pet"), titles());
        assertEquals(before, TotemPop.last(), "no pop for the pet");
    }

    @Test
    void soundOffIsSilent() {
        alert("bottle").sound.enabled = false;
        chat("RARE CATCH! You pulled 1x Lightning in a Bottle");
        assertEquals(List.of("+ Lightning in a Bottle"), titles());
        assertEquals(0, sounds);
    }

    @Test
    void oneKindOffLeavesTheOthers() {
        alert("shard").title.enabled = false;
        chat("RARE CATCH! You pulled 1x Lightning in a Bottle");
        assertEquals(List.of("+ Lightning in a Bottle"), titles());
    }

    @Test
    void aSwitchedOffAlertIsQuietAndLeavesItsLineInChat() {
        alert("amulet").enabled = false;
        alert("amulet").hideMessage = true;
        assertTrue(TriggerEngine.onGameMessage(Text.literal("RARE CATCH! You pulled 1x Prospecting Amulet"), false));
        assertEquals(List.of(), titles());
        assertEquals(0, sounds);
        chat("RARE CATCH! You pulled 1x Infusion Capsule");
        assertEquals(1, titles().size(), "the others still show");
    }

    @Test
    void onlyOnFishOnMc() {
        TriggerEngine.assumeFishOnMc = false;
        chat("PET DROP! You pulled a [COMMON] Capybara Pet");
        assertEquals(List.of(), titles());
    }

    @Test
    void anAlertOfYourOwnTakesThePlaceOfTheBuiltIn() {
        Trigger own = AlertLooks.blank();
        own.pattern = "pet drop! you pulled a {pet} pet";
        TriggerStore.all().add(own);
        chat("PET DROP! You pulled a [COMMON] Capybara Pet");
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
        rare.title.title = "&l+ {item}"; // how the preset was saved
        rare.enabled = false;
        Trigger editedPet = AlertLooks.petDrop();
        editedPet.title.scale = 5;
        Trigger mine = AlertLooks.fabled();
        mine.pattern = "something else";
        TriggerStore.all().addAll(List.of(untouched, sold, rare, editedPet, mine));
        TackleboxSettings s = TackleboxSettings.get();
        s.dropPopOff.add("pet");
        s.dropSoundOff.add("shard");

        Alerts.migrate();
        assertEquals(List.of(editedPet, mine), TriggerStore.all(), "only what no built-in alert stands for");
        assertFalse(Alerts.get("quest").changed());
        assertEquals("&lcash {amount}", alert("sold").title.title);
        assertTrue(alert("sold").enabled, "picked alerts start switched on");
        assertFalse(alert("pet").totem.enabled);
        assertFalse(alert("shard").sound.enabled);
        assertTrue(alert("shard").title.enabled);
        assertTrue(s.dropPopOff.isEmpty() && s.dropSoundOff.isEmpty());

        TriggerStore.all().add(untouched);
        Alerts.migrate();
        assertTrue(TriggerStore.all().contains(untouched), "never a second time");
    }

    private static String subtitle() {
        return TitleOverlay.shown().get(0).subtitle().getString();
    }

    /** The whole way: the chat line shows the title, the pet turns up in the inventory a moment later, its percent goes at the end of the title. */
    @Test
    void petDropTitleGetsTheRatingOfThePetThatArrives() {
        PetRating.scan(List.of(new PetRating.Item("old", "capybara", 12.5)));
        chat("PET DROP! You pulled a [COMMON] Capybara Pet");
        assertEquals(List.of("+ Capybara Pet"), titles(), "the capybara that was there already is not the drop");
        now[0] += 100;
        PetRating.scan(List.of(new PetRating.Item("old", "capybara", 12.5), new PetRating.Item("new", "capybara", 93.4)));
        assertEquals(List.of("+ Capybara Pet 93.4%"), titles(), "the percent, not the rating's word");
        assertEquals("", subtitle(), "no subtitle");
        List<String> chars = TriggerColorsTest.chars(TitleOverlay.shown().get(0).title());
        assertEquals("+:fd95f6:b", chars.get(0), "the title keeps its own colour");
        assertEquals("9:fc54fc:b", chars.get(chars.size() - 5), "the percent in the rating's colour, bold like the title");
        assertEquals("%:fc54fc:b", chars.get(chars.size() - 1));
    }

    @Test
    void questPetShowsLikeAPetDropWithItsRating() {
        chat(" + $5.4K (x3)");
        chat(" + 2x Mediterranean Shard (x3)");
        assertEquals(List.of(), titles());
        PetRating.scan(List.of());
        chat(" +  Lynx Pet");
        assertEquals(List.of("+ Lynx Pet"), titles());
        assertEquals(1, sounds);
        PetRating.scan(List.of(new PetRating.Item("a", "lynx", 53.25)));
        assertEquals(List.of("+ Lynx Pet 53.3%"), titles());
    }

    @Test
    void questPetFollowsThePetAlertsSwitches() {
        alert("pet").title.enabled = false;
        alert("pet").sound.enabled = false;
        chat(" +  Lynx Pet");
        assertEquals(List.of(), titles());
        assertEquals(0, sounds);
        PetRating.scan(List.of(new PetRating.Item("a", "lynx", 53.25))); // no title: nothing to add to, nothing breaks
    }
}
