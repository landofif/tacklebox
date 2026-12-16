package dev.landofif.tacklebox.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The /quests buttons from the research doc (quest menu section) and their square colours. */
class QuestSquaresTest {
    @Test
    void questListAndDifficultyShulkers() {
        assertEquals(0xFF976B97, QuestSquares.color("shulker_box")); // a quest not started yet is the plain one
        assertEquals(0xFFF9FFFE, QuestSquares.color("white_shulker_box"));
        assertEquals(0xFFFED83D, QuestSquares.color("yellow_shulker_box")); // easy
        assertEquals(0xFFF9801D, QuestSquares.color("orange_shulker_box")); // medium
        assertEquals(0xFFB02E26, QuestSquares.color("red_shulker_box")); // hard
        assertEquals(0xFF5E7C16, QuestSquares.color("green_shulker_box")); // complete
    }

    @Test
    void tierButtons() {
        assertEquals(0xFF4C3E5C, QuestSquares.color("blue_terracotta")); // adult
        assertEquals(0xFF9F5224, QuestSquares.color("orange_terracotta")); // large
        assertEquals(0xFF3AB3DA, QuestSquares.color("light_blue_concrete")); // rare
        assertEquals(0xFF80C71F, QuestSquares.color("lime_concrete")); // epic
        assertEquals(0xFFF9801D, QuestSquares.color("orange_concrete")); // legendary
    }

    @Test
    void terracottaStaysApartFromConcrete() {
        assertFalse(QuestSquares.color("blue_terracotta") == QuestSquares.color("blue_concrete"));
        assertEquals(0xFFD87F33, QuestSquares.color("terracotta"));
        assertEquals(0xFF334CB2, QuestSquares.color("blue_glazed_terracotta")); // the blue map colour, like the block
    }

    @Test
    void otherItemsAreLeftAlone() {
        for (String path : new String[]{"lime_concrete_powder", "barrier", "arrow", "player_head", "chest", "shulker_shell", "air"}) {
            assertEquals(0, QuestSquares.color(path), path);
        }
    }

    @Test
    void onlyTheQuestsMenuWithTheSettingOn() {
        assertTrue(QuestSquares.flat(true, "quests", false, "red_shulker_box"));
        assertFalse(QuestSquares.flat(false, "quests", false, "red_shulker_box"));
        assertFalse(QuestSquares.flat(true, "travel", false, "red_shulker_box"));
        assertFalse(QuestSquares.flat(true, "quests", true, "red_shulker_box")); // your own inventory
        assertFalse(QuestSquares.flat(true, "quests", false, "barrier"));
    }
}
