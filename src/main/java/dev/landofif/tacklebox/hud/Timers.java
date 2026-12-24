package dev.landofif.tacklebox.hud;

import java.time.Instant;
import java.util.regex.Pattern;

/**
 * The server's shop clocks and the titles they give (docs/huds/timers.md); pure, so the tests run it. The tackle shop is a fixed UTC
 * grid, so it needs no saved anchor. Idea and store facts from FOE+ (itshaxr/FOE-Plus, StoreTimerHandler).
 */
public final class Timers {
    public static final long TACKLE_PERIOD = 4L * 60 * 60 * 1000;
    static final long TACKLE_ANCHOR = Instant.parse("2026-11-05T23:00:00Z").toEpochMilli();
    public static final long DAY = 24L * 60 * 60 * 1000;

    // "TACKLE SHOP » » Tackle items restocked! Check the Fish Pro Shop ..." after Matcher.normalize; a player quoting it has "name >" in front
    private static final Pattern RESTOCK = Pattern.compile("^tackle shop >(?: >)? tackle items restocked", Pattern.CASE_INSENSITIVE);

    /** The last cosmetic store reset seen this session (0 = none yet), so each reset gives one title. */
    private static long cosmeticSeen;

    private Timers() {}

    /** A title to show: its big line and the line under it. */
    public record Popup(String title, String subtitle) {}

    public static boolean restockLine(String normalized) {
        return RESTOCK.matcher(normalized).find();
    }

    /** Milliseconds until the next tackle shop restock. */
    public static long tackleIn(long now) {
        return TACKLE_PERIOD - Math.floorMod(now - TACKLE_ANCHOR, TACKLE_PERIOD);
    }

    /** Milliseconds until the cosmetic store resets (midnight UTC). */
    public static long cosmeticIn(long now) {
        return DAY - Math.floorMod(now, DAY);
    }

    /** The title for a restock line. */
    public static Popup restocked() {
        return new Popup("tackle shop", "restocked");
    }

    /**
     * Called while in game: the title for a cosmetic store reset, once per reset, or null. The first call only remembers the last
     * reset, so joining after one gives no title.
     */
    public static Popup cosmeticReset(long now) {
        long last = now - Math.floorMod(now, DAY);
        Popup p = cosmeticSeen != 0 && last > cosmeticSeen ? new Popup("cosmetic store", "reset") : null;
        cosmeticSeen = last;
        return p;
    }

    /** Leaving the server: the next join starts over. */
    public static void reset() {
        cosmeticSeen = 0;
    }
}
