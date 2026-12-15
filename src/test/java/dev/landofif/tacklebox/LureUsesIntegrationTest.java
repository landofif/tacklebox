package dev.landofif.tacklebox;

import com.google.gson.Gson;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.landofif.tacklebox.display.UsesCount;
import net.minecraft.nbt.StringNbtReader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The switch is on for old settings and survives a save, and the items of a real vault end as their slot text. */
class LureUsesIntegrationTest {
    private static TackleboxSettings load(String json) {
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        return s;
    }

    @Test
    void oldSettingsTurnItOn() {
        assertTrue(load("{\"swingSlowness\": 2.0}").lureUses);
    }

    @Test
    void offRoundTrips() {
        TackleboxSettings s = load("{\"lureUses\": false}");
        assertFalse(s.lureUses);
        assertFalse(load(new Gson().toJson(s)).lureUses);
    }

    /** Slot 0 (a crankbait, "Remaining Uses: 685") and a bread bait of the Personal Vault #4 dump, 2026-12-15. */
    @Test
    void vaultItemsShowTheirUsesLeft() throws CommandSyntaxException {
        var crankbait = StringNbtReader.readCompound("{base:[{cur:-30,id:\"freshwater_bite+speed\"},{cur:70,id:\"freshwater_basses+likelihood\"},"
                + "{cur:2,id:\"freshwater_basses+sizes\"}],counter:685,intricacy:\"advanced\",location:\"spawn/biwa/everglades/toledobend/greatlakes\","
                + "name:\"crankbait\",rarity:\"rare\",size:\"1/2oz\",totalUses:30,type:\"lure\",water:\"freshwater\"}");
        var bread = StringNbtReader.readCompound("{base:[{cur:30,id:\"freshwater_bite+speed\"}],counter:16950,intricacy:\"standard\","
                + "location:\"spawn/biwa/toledobend/nile\",name:\"bread\",rarity:\"common\",type:\"bait\",water:\"freshwater\"}");
        assertEquals("685", UsesCount.of(crankbait));
        assertEquals("16k", UsesCount.of(bread));
    }
}
