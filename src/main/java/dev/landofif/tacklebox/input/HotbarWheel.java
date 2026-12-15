package dev.landofif.tacklebox.input;

/**
 * Whether the mouse wheel may change the held hotbar slot (setting {@code hotbarWheel}). Asked only while playing with no
 * screen open, so menus and chat keep their wheel. Spectators keep it too: there the wheel sets fly speed, not a slot.
 */
public final class HotbarWheel {
    private HotbarWheel() {}

    public static boolean blocked(boolean wheelOn, boolean spectator) {
        return !wheelOn && !spectator;
    }
}
