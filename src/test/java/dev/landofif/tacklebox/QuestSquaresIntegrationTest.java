package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.menu.QuestSquares;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * One round through /quests (research doc, quest menu: the list, the difficulty page and the tier page share the title
 * `U+EEE4 U+D539`), with lime concrete in your own inventory. Return and Close are stand-ins (arrow, barrier): any item
 * that is not a coloured block.
 */
class QuestSquaresIntegrationTest {
    record Slot(int id, String path, boolean own) {
    }

    static final List<Slot> LIST = List.of(new Slot(12, "green_shulker_box", false), new Slot(13, "red_shulker_box", false),
            new Slot(14, "shulker_box", false), new Slot(20, "orange_shulker_box", false), new Slot(21, "yellow_shulker_box", false),
            new Slot(22, "white_shulker_box", false), new Slot(23, "shulker_box", false), new Slot(24, "shulker_box", false),
            new Slot(40, "barrier", false), new Slot(60, "lime_concrete", true));
    static final List<Slot> DIFFICULTY = List.of(new Slot(11, "yellow_shulker_box", false), new Slot(13, "orange_shulker_box", false),
            new Slot(15, "red_shulker_box", false), new Slot(37, "arrow", false), new Slot(40, "barrier", false), new Slot(60, "lime_concrete", true));
    static final List<Slot> TIER = List.of(new Slot(11, "blue_terracotta", false), new Slot(12, "orange_terracotta", false),
            new Slot(13, "light_blue_concrete", false), new Slot(14, "lime_concrete", false), new Slot(15, "orange_concrete", false),
            new Slot(37, "arrow", false), new Slot(40, "barrier", false), new Slot(60, "lime_concrete", true));

    static List<Integer> flat(boolean on, String menu, List<Slot> slots) {
        List<Integer> ids = new ArrayList<>();
        for (Slot s : slots) {
            if (QuestSquares.flat(on, menu, s.own(), s.path())) {
                ids.add(s.id());
            }
        }
        return ids;
    }

    @Test
    void aRoundThroughQuests() {
        assertEquals(List.of(12, 13, 14, 20, 21, 22, 23, 24), flat(true, "quests", LIST));
        assertEquals(List.of(11, 13, 15), flat(true, "quests", DIFFICULTY));
        assertEquals(List.of(11, 12, 13, 14, 15), flat(true, "quests", TIER));
    }

    @Test
    void offOrAnotherMenuDrawsTheBlocks() {
        assertTrue(flat(false, "quests", TIER).isEmpty());
        assertTrue(flat(true, "collections", TIER).isEmpty()); // level pages are concrete too
    }

    @Test
    void onForOldSettingsAndSavedWhenOff() {
        assertTrue(new Gson().fromJson("{\"flatMenus\": true}", TackleboxSettings.class).questSquares);
        TackleboxSettings s = new TackleboxSettings();
        s.questSquares = false;
        Gson gson = new Gson();
        assertEquals(false, gson.fromJson(gson.toJson(s), TackleboxSettings.class).questSquares);
    }
}
