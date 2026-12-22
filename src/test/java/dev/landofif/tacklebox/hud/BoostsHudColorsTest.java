package dev.landofif.tacklebox.hud;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.display.ChummerRing;
import dev.landofif.tacklebox.util.ChatColors;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Each kind of active hud row takes the colours of the chat line it came from (formats of luna's logs, colours made up). The fish
 * frenzy row is checked in {@link FrenzyHudIntegrationTest}: a frenzy line here would leave its "last seen" time behind for that test.
 */
class BoostsHudColorsTest {
    private static final int GREY = 0x555555, WHITE = 0xFFFFFF, YELLOW = 0xFFFF55, GREEN = 0x55FF55, GOLD = 0xFFAA00, BLUE = 0x7B9CFF, RED = 0xE0413A;

    private final long savedRise = TackleboxSettings.get().moonRiseAt;

    static Text line(Object... parts) {
        MutableText t = Text.empty();
        for (int i = 0; i < parts.length; i += 2) {
            MutableText p = Text.literal((String) parts[i]);
            if (parts[i + 1] != null) {
                int c = (Integer) parts[i + 1];
                p = p.styled(st -> st.withColor(c));
            }
            t.append(p);
        }
        return t;
    }

    /** Both chat handlers, in the order {@code Tacklebox} calls them. */
    static void chat(Text line) {
        ServerHud.onChat(line);
        BoostsHud.onChat(line);
    }

    static BoostsHud.Row row(String name) {
        for (BoostsHud.Row r : BoostsHud.rows()) {
            if (r.label().get(0).text().equals(name)) {
                return r;
            }
        }
        return null;
    }

    @AfterEach
    void clear() {
        BoostsHud.onChat(Text.literal("BOOSTER » Global Scale Booster from Rexblis1905 has expired!"));
        BoostsHud.reset();
        ServerHud.reset();
        ServerInfo.time = "";
        ServerInfo.ampm = "";
        TackleboxSettings.get().moonRiseAt = savedRise;
    }

    /** What the moon row says is left, in seconds; the bonus moves to the left of it. */
    private static int moonSeconds() {
        BoostsHud.Row r = row("Full Moon");
        assertEquals(List.of(new BoostsHud.Part("Full Moon", YELLOW), new BoostsHud.Part("+120 Bite Speed", GREEN)), r.label());
        String[] t = r.value().text().split(":");
        return Integer.parseInt(t[0]) * 60 + Integer.parseInt(t[1]);
    }

    /** A moon sets at 6 am in-game, 10 minutes after its rise: from the rise when it was seen, else from the top bar clock. */
    @Test
    void moonCountsDownToSixInTheMorning() {
        chat(line("FULL MOON", YELLOW, " » A ", WHITE, "Full Moon", YELLOW, " is active ", WHITE, "(+120 Bite Speed)", GREEN));
        ServerInfo.time = "12:00";
        ServerInfo.ampm = "AM";
        assertEquals(300, moonSeconds());
        ServerInfo.time = "4:48";
        assertEquals(60, moonSeconds());

        TackleboxSettings.get().moonRiseAt = System.currentTimeMillis() - 200_000;
        assertEquals(400, moonSeconds(), 2);
    }

    @Test
    void boosterNameAndTimesInTheirColoursTimerUncoloured() {
        chat(line("BOOSTER", YELLOW, " » ", GREY, "Rexblis1905", WHITE, " has activated a ", WHITE, "Global Scale Booster", BLUE, " » ", GREY,
                "2x", GOLD, " for 60m! ", WHITE, "(/tipall)", GREY));
        BoostsHud.Row r = row("Scale booster");
        assertNotNull(r);
        assertEquals(List.of(new BoostsHud.Part("Scale booster", BLUE), new BoostsHud.Part("2x", GOLD)), r.label());
        assertEquals(ChatColors.NONE, r.value().color());
    }

    @Test
    void weatherNameAndBonus() {
        chat(line("STORM", YELLOW, " » A ", WHITE, "Thunderstorm", YELLOW, " has formed! ", WHITE, "(+100 Bite Speed)", GREEN));
        assertEquals(new BoostsHud.Row(List.of(new BoostsHud.Part("Thunderstorm", YELLOW)), new BoostsHud.Part("+100 Bite Speed", GREEN)), row("Thunderstorm"));
    }

    @Test
    void goldRushKeepsTheColourOfTheShortenedBonus() {
        chat(line("GOLD RUSH", GOLD, " » A ", WHITE, "Gold Rush", GOLD, " has begun! ", WHITE, "(Base Shard Chance → 1 in 50 25)", GREEN));
        assertEquals(new BoostsHud.Row(List.of(new BoostsHud.Part("Gold Rush", GOLD)), new BoostsHud.Part("Shards → 1 in 25", GREEN)), row("Gold Rush"));
    }

    @Test
    void moonNameAndBonus() {
        chat(line("BLUE MOON", BLUE, " » A ", WHITE, "Blue Moon", BLUE, " has risen. ", WHITE, "(2x Fishing XP)", GREEN));
        assertEquals(new BoostsHud.Row(List.of(new BoostsHud.Part("Blue Moon", BLUE)), new BoostsHud.Part("2x Fishing XP", GREEN)), row("Blue Moon"));
        chat(line("BLUE MOON", BLUE, " » The Blue Moon has set.", WHITE));
        assertEquals(null, row("Blue Moon"));
    }

    @Test
    void chummerFromChatInTheColourOfItsBonus() {
        chat(line("CHUMMER", GREEN, " » ", GREY, "meowfih", WHITE, " activated a ", GREEN, "", null, " Chummer (+130 Bite Speed)", GREEN));
        BoostsHud.Row r = row("chummer +130 Bite Speed");
        assertNotNull(r);
        assertEquals(GREEN, r.label().get(0).color());
    }

    @Test
    void fabledHeaderColourAndPlace() {
        chat(line("FABLED FISH EVENT", RED));
        chat(line("Visit the ", WHITE, "Cypress Lake", YELLOW, " to catch the fabled fish!", WHITE));
        assertEquals(new BoostsHud.Row(List.of(new BoostsHud.Part("Fabled Event", RED)), new BoostsHud.Part("at Cypress Lake", YELLOW)), row("Fabled Event"));
    }

    /** The end as in the log of 2026-12-22: FOE+ writes its own line between the server's header and "Caught by". */
    @Test
    void fabledEventEndsWithAnotherModsLineAfterTheHeader() {
        for (String s : List.of("FABLED FISH EVENT", "Visit the Cape Cod to", "try and catch it!")) {
            chat(Text.literal(s));
        }
        assertNotNull(row("Fabled Event"));
        for (String s : List.of("FABLED FISH EVENT", "[FOE+] FABLED CAUGHT Cape Cod · by cnoble", "Caught by cnoble", "\uF144 Winter Flounder")) {
            chat(Text.literal(s));
        }
        assertNull(row("Fabled Event"));
        assertEquals("", ServerHud.fabledPlace());
    }

    /** /events, also sent on joining, lists what is already up as "is active" (logs of 2026-12-22; the storm by the same pattern). */
    @Test
    void eventsReplyShowsTheMoonAndWeatherThatAreUp() {
        chat(line("FULL MOON", YELLOW, " » A ", WHITE, "Full Moon", YELLOW, " is active ", WHITE, "(+120 Bite Speed)", GREEN));
        assertEquals(new BoostsHud.Row(List.of(new BoostsHud.Part("Full Moon", YELLOW)), new BoostsHud.Part("+120 Bite Speed", GREEN)), row("Full Moon"));
        assertEquals("Full Moon", ServerHud.moon());
        chat(Text.literal("FULL MOON » The Full Moon has set."));
        assertNull(row("Full Moon"));

        chat(Text.literal("BLOOMING OASIS » A Blooming Oasis is active (+100% Pet Luck)"));
        assertEquals("+100% Pet Luck", row("Blooming Oasis").value().text());
        chat(Text.literal("STORM » A Thunderstorm is active (+100 Bite Speed)"));
        assertNotNull(row("Thunderstorm"));
    }

    /** The two fabled lines of /events (also sent on joining), from the logs of 2026-12-22. */
    @Test
    void eventsReplySaysIfAFabledEventIsOn() {
        chat(Text.literal("FABLED » Last Fabled Event was 22m 18s ago"));
        assertNull(row("Fabled Event"));

        chat(Text.literal("FABLED » A Fabled Event is active at Key West"));
        assertEquals("at Key West", row("Fabled Event").value().text());
        assertEquals("Key West", ServerHud.fabledPlace());

        chat(Text.literal("FABLED » Last Fabled Event was 5h 21m  ago"));
        assertNull(row("Fabled Event"));
        assertEquals("", ServerHud.fabledPlace());
    }

    @Test
    void chummerFromItsHologramInTheHologramGreenOwnerWhite() throws ReflectiveOperationException {
        // only ChummerRing.tick fills the list, from the world's text displays
        java.lang.reflect.Field detected = ChummerRing.class.getDeclaredField("detected");
        detected.setAccessible(true);
        detected.set(null, List.of(new ChummerRing.Detected("meowfih", 75, System.currentTimeMillis() + 600_000)));
        try {
            BoostsHud.Row r = row("chummer +75");
            assertNotNull(r);
            assertEquals(List.of(new BoostsHud.Part("chummer +75", 0x41F55B), new BoostsHud.Part("meowfih", WHITE)), r.label());
            assertEquals(ChatColors.NONE, r.value().color());
        } finally {
            detected.set(null, List.of());
        }
    }

    @Test
    void linesWithoutColoursStayGrey() {
        chat(Text.literal("STORM » A Thunderstorm has formed! (+100 Bite Speed)"));
        assertEquals(new BoostsHud.Row(List.of(new BoostsHud.Part("Thunderstorm", ChatColors.NONE)), new BoostsHud.Part("+100 Bite Speed", ChatColors.NONE)),
                row("Thunderstorm"));
    }
}
