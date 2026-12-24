package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.screen.SettingsPages.Row;
import dev.landofif.tacklebox.screen.SettingsPages.TextRow;
import dev.landofif.tacklebox.screen.SettingsPages.Tile;
import dev.landofif.tacklebox.trigger.AlertLooks;
import dev.landofif.tacklebox.trigger.Alerts;
import dev.landofif.tacklebox.trigger.Trigger;
import dev.landofif.tacklebox.trigger.TriggerStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

/** The alerts page of the real settings: every built-in alert and your own, edited through their rows, made and deleted. */
class AlertsPageIntegrationTest {
    private final List<Trigger> opened = new ArrayList<>();
    private List<Tile> tiles;

    @BeforeEach
    void setUp() {
        clean();
        build();
    }

    @AfterEach
    void clean() {
        Alerts.ALL.forEach(Alerts.Alert::reset);
        TriggerStore.all().clear();
        TackleboxSettings.get().alertBaitAt = 20;
    }

    private void build() {
        tiles = SettingsPages.build(opened::add).stream().filter(p -> p.name().equals("alerts")).findFirst().orElseThrow().tiles();
    }

    private Tile tile(String title) {
        return tiles.stream().filter(t -> t.title().equals(title)).findFirst().orElseThrow(() -> new AssertionError(title));
    }

    private static Row row(Tile tile, String name) {
        return tile.sections().stream().flatMap(s -> s.rows().stream()).filter(r -> r.name.equals(name)).findFirst().orElseThrow(() -> new AssertionError(name));
    }

    private static void type(Tile tile, String row, String text) {
        ((TextRow) row(tile, row)).set.accept(text);
    }

    @Test
    void everyAlertIsListedUnderItsHeading() {
        assertEquals(Alerts.ALL.stream().map(a -> a.name).toList(), tiles.subList(0, Alerts.ALL.size()).stream().map(Tile::title).toList());
        assertEquals(List.of("events", "tackle and shops", "your catches", "you", "other players", "made by you"),
                tiles.stream().map(Tile::above).filter(Objects::nonNull).toList());
        assertEquals(List.of("+ new alert", "paste code"), tiles.subList(Alerts.ALL.size(), tiles.size()).stream().map(Tile::title).toList());
    }

    @Test
    void rowsOfAnAlertHaveNamesOfTheirOwn() {
        TriggerStore.all().add(AlertLooks.blank());
        build();
        for (Tile t : tiles) {
            List<String> names = t.sections().stream().flatMap(s -> s.rows().stream()).map(r -> r.name).toList();
            assertEquals(names.size(), names.stream().distinct().count(), t.title() + " " + names);
            assertFalse(names.isEmpty(), t.title());
        }
    }

    @Test
    void theSwitchInTheListTurnsAnAlertOff() {
        tile("fabled event").main().click(0, 0);
        assertFalse(Alerts.get("fabled").trigger().enabled);
        assertTrue(Alerts.get("storm").trigger().enabled);
    }

    @Test
    void editsShowInThePreviewAtOnceAlsoAfterStartingOver() {
        Tile t = tile("tackle shop restock");
        type(t, "text", "new tackle");
        assertEquals("&lnew tackle", t.preview().trigger().title.title, "bold has its own switch");
        row(t, "bold").click(0, 0);
        assertEquals("new tackle", t.preview().trigger().title.title);
        assertTrue(Alerts.get("tackle").changed());
        row(t, "start over").click(0, 0);
        assertFalse(Alerts.get("tackle").changed());
        type(t, "below", "go look");
        assertEquals("go look", t.preview().trigger().title.subtitle, "the rows follow the look that came back");
    }

    @Test
    void thePreviewHasRealWordsInIt() {
        assertEquals("Key West", tile("fabled event").preview().values().get("place"));
        assertEquals("20", tile("bait running out").preview().values().get("left"));
    }

    @Test
    void someAlertsHaveASettingOfTheirOwn() {
        row(tile("bait running out"), "uses left").key(1);
        assertEquals(21, TackleboxSettings.get().alertBaitAt);
        assertNotNull(row(tile("inventory almost full"), "slots left"));
        assertNotNull(row(tile("rod not cast"), "after"));
    }

    @Test
    void aNewAlertIsMadeEditedTestedAndDeleted() {
        tile("+ new alert").press().run();
        assertEquals(1, TriggerStore.all().size());
        Trigger made = TriggerStore.all().get(0);
        assertSame(made, opened.get(0), "the screen opens it");
        Tile t = tile("my alert");
        assertEquals("made by you", t.above());
        assertNull(tile("+ new alert").above(), "the heading moved to the first of them");

        type(t, "chat says", "crews > {who} joined");
        type(t, "test line", "CREWS » luna joined");
        type(t, "text", "hi {who}");
        assertEquals("luna", t.preview().values().get("who"));
        assertEquals("&lhi {who}", made.title.title);

        Row delete = row(t, "remove it");
        delete.click(0, 0);
        assertEquals(1, TriggerStore.all().size(), "the first press only asks");
        delete.click(0, 0);
        assertTrue(TriggerStore.all().isEmpty());
        assertNull(opened.get(1));
    }

    @Test
    void theTestLineStartsWithOneThatFits() {
        Trigger t = AlertLooks.blank();
        t.pattern = "quest #{n} * done";
        assertEquals("quest #6 something done", AlertsPage.sampleLine(t));
        t.mode = Trigger.MatchMode.REGEX;
        assertEquals("", AlertsPage.sampleLine(t));
    }
}
