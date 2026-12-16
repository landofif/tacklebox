package dev.landofif.tacklebox.input;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Command buttons around your own inventory: a label of one or two characters and a command that is sent
 * once when you click it. The buttons sit on snap spots just outside the inventory's edges, lined up with
 * the slot grid, and never on the vault buttons' row. They are only moved and resized in the editor
 * ({@code screen/InvButtonPlaceScreen}); in the inventory a press sends the command at once. This class is the
 * layout and the rules, without the game, so it can be tested; {@code screen/InvButtonOverlay} draws them.
 */
public final class InvButtons {
    /** One button: what it shows, what it sends, and the spot it was dropped on ({@code -1} until it is moved). */
    public static class Entry {
        public String label = "";
        public String command = "";
        public int spot = -1;
    }

    public static final int MAX = 9;
    /** The default size, a slot's 16 px; the setting {@code invButtonSize} goes from MIN_SIZE to MAX_SIZE. */
    public static final int SIZE = 16;
    public static final int MIN_SIZE = 10, MAX_SIZE = 24;
    /** Spot to spot at the default size: the slot grid's 18 px, so a 2 px gap between buttons. */
    public static final int PITCH = 18;
    /** Sides of the panel. BOTTOM is the row under it, UNDER the row under the vault buttons when they are on. */
    public static final int RIGHT = 0, TOP = 1, LEFT = 2, BOTTOM = 3, UNDER = 4;
    /** Order new buttons fill the spots in: down the right edge first. */
    private static final int[] SIDES = {RIGHT, TOP, LEFT, BOTTOM, UNDER};

    /** A place a button can sit: its id ({@code side * 100 + index}) and top left corner. */
    public record Spot(int id, int x, int y, int size) {
        public Spot(int id, int x, int y) {
            this(id, x, y, SIZE);
        }

        public double distanceTo(double px, double py) {
            double dx = x + size / 2.0 - px, dy = y + size / 2.0 - py;
            return Math.sqrt(dx * dx + dy * dy);
        }

        public boolean contains(double px, double py) {
            return px >= x && px < x + size && py >= y && py < y + size;
        }
    }

    /** A size from the settings, kept between MIN_SIZE and MAX_SIZE. */
    public static int clampSize(int size) {
        return Math.max(MIN_SIZE, Math.min(MAX_SIZE, size));
    }

    /** One scroll step: up makes the buttons bigger, down smaller, two pixels at a time. */
    public static int resize(int size, double scroll) {
        return scroll == 0 ? clampSize(size) : clampSize(size + (scroll > 0 ? 2 : -2));
    }

    private InvButtons() {}

    /** The label cut to two characters (emoji and other wide characters count as one). */
    public static String cleanLabel(String label) {
        if (label == null) {
            return "";
        }
        String s = label.strip();
        int end = s.offsetByCodePoints(0, Math.min(2, s.codePointCount(0, s.length())));
        return s.substring(0, end);
    }

    /** The command as it is sent: no leading slash, no outer spaces. */
    public static String command(Entry e) {
        return e.command == null ? "" : e.command.strip().replaceFirst("^/+", "").strip();
    }

    /** Only a button with a label and a command is shown. */
    public static boolean shown(Entry e) {
        return e != null && !cleanLabel(e.label).isEmpty() && !command(e).isEmpty();
    }

    /** The spots around a panel with nothing below it to keep clear of. */
    public static List<Spot> spots(int px, int py, int pw, int ph, int sw, int sh, boolean leftFree) {
        return spots(px, py, pw, ph, sw, sh, leftFree, null);
    }

    /**
     * The spots around a panel at (px, py) of size pw by ph, that fit on a screen sw by sh.
     * {@code leftFree} is false while the recipe book covers the left side. {@code avoid} is the vault row
     * ({x, y, w, h}) or null: no spot overlaps it, and when it sits under the panel the bottom spots line up
     * with it (beside it) and a second row goes under it.
     */
    public static List<Spot> spots(int px, int py, int pw, int ph, int sw, int sh, boolean leftFree, int[] avoid) {
        return spots(px, py, pw, ph, sw, sh, leftFree, avoid, SIZE);
    }

    /** The same, for buttons {@code size} pixels square: 2 px apart, so fewer fit along an edge as they grow. */
    public static List<Spot> spots(int px, int py, int pw, int ph, int sw, int sh, boolean leftFree, int[] avoid, int size) {
        final int sz = clampSize(size);
        final int pitch = sz + 2;
        List<Spot> out = new ArrayList<>();
        int rows = (ph - 2) / pitch;
        int cols = (pw - 8) / pitch;
        boolean rowBelow = avoid != null && avoid[1] >= py + ph;
        int bottom = rowBelow ? avoid[1] : py + ph + 2;
        for (int side : SIDES) {
            if (side == LEFT && !leftFree || side == UNDER && !rowBelow) {
                continue;
            }
            boolean across = side == TOP || side == BOTTOM || side == UNDER;
            int n = across ? cols : rows;
            for (int i = 0; i < n; i++) {
                int x = switch (side) {
                    case RIGHT -> px + pw + 2;
                    case LEFT -> px - 2 - sz;
                    default -> px + 8 + i * pitch - 1; // over the slot columns (slots are 16 wide at px + 8)
                };
                int y = switch (side) {
                    case TOP -> py - 2 - sz;
                    case BOTTOM -> bottom;
                    case UNDER -> bottom + Math.max(sz, avoid[3]) + 2; // under the vault row and the buttons beside it
                    default -> py + 2 + i * pitch;
                };
                boolean hitsRow = avoid != null && x < avoid[0] + avoid[2] && x + sz > avoid[0] && y < avoid[1] + avoid[3] && y + sz > avoid[1];
                if (!hitsRow && x >= 0 && y >= 0 && x + sz <= sw && y + sz <= sh) {
                    out.add(new Spot(side * 100 + i, x, y, sz));
                }
            }
        }
        return out;
    }

    /**
     * Where each shown button goes. A button keeps its own spot when that spot is there and nobody earlier in
     * the list has it; the rest take the free spot nearest to where they were, or the first free one.
     */
    public static Map<Entry, Spot> place(List<Entry> entries, List<Spot> spots) {
        Map<Integer, Spot> byId = new HashMap<>();
        for (Spot s : spots) {
            byId.put(s.id(), s);
        }
        Map<Entry, Spot> out = new HashMap<>();
        Set<Integer> taken = new HashSet<>();
        List<Entry> homeless = new ArrayList<>();
        for (Entry e : entries) {
            if (!shown(e)) {
                continue;
            }
            Spot own = byId.get(e.spot);
            if (own != null && taken.add(own.id())) {
                out.put(e, own);
            } else {
                homeless.add(e);
            }
        }
        for (Entry e : homeless) {
            Spot pick = null;
            Spot was = wasAt(e.spot, spots);
            for (Spot s : spots) {
                if (taken.contains(s.id())) {
                    continue;
                }
                if (pick == null || was != null && s.distanceTo(was.x(), was.y()) < pick.distanceTo(was.x(), was.y())) {
                    pick = s;
                }
            }
            if (pick == null) {
                break; // more buttons than spots: the rest stay hidden
            }
            taken.add(pick.id());
            out.put(e, pick);
        }
        return out;
    }

    /** Roughly where a missing spot was: the nearest spot on the same side, by index. */
    private static Spot wasAt(int id, List<Spot> spots) {
        if (id < 0) {
            return null;
        }
        Spot best = null;
        for (Spot s : spots) {
            if (s.id() / 100 == id / 100 && (best == null || Math.abs(s.id() - id) < Math.abs(best.id() - id))) {
                best = s;
            }
        }
        return best;
    }

    /** The spot nearest to a point, or null when there are none. */
    public static Spot nearest(double px, double py, List<Spot> spots) {
        Spot best = null;
        for (Spot s : spots) {
            if (best == null || s.distanceTo(px, py) < best.distanceTo(px, py)) {
                best = s;
            }
        }
        return best;
    }

    /**
     * Drops {@code moved} on {@code target}. The button that sat there takes the moved one's old spot, so two
     * buttons never share a spot. Every shown button's spot is written down, so the layout stays as you see it.
     */
    public static void drop(Entry moved, Spot target, Map<Entry, Spot> placed) {
        Spot from = placed.get(moved);
        for (Map.Entry<Entry, Spot> p : placed.entrySet()) {
            p.getKey().spot = p.getValue().id();
        }
        for (Map.Entry<Entry, Spot> p : placed.entrySet()) {
            if (p.getKey() != moved && p.getValue().id() == target.id()) {
                p.getKey().spot = from == null ? -1 : from.id();
            }
        }
        moved.spot = target.id();
    }

    /** The button whose spot is under a point, or null. */
    public static Entry at(double px, double py, Map<Entry, Spot> placed) {
        for (Map.Entry<Entry, Spot> p : placed.entrySet()) {
            if (p.getValue().contains(px, py)) {
                return p.getKey();
            }
        }
        return null;
    }

    /** Has the press moved far enough to be a drag instead of a click? Only the editor drags. */
    public static boolean dragging(double fromX, double fromY, double x, double y) {
        return Math.abs(x - fromX) > 3 || Math.abs(y - fromY) > 3;
    }
}
