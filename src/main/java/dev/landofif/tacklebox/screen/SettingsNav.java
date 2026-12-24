package dev.landofif.tacklebox.screen;

/**
 * Where {@link SettingsScreen} is: a page and the group picked on it. Every page remembers its group, so coming back to a
 * page shows what was open there; a page seen for the first time shows its first group.
 */
final class SettingsNav {
    /** Screens narrower than this show the pages as icons only. */
    static final int NARROW = 520;
    int page;
    private final int[] group;

    SettingsNav(int pages) {
        group = new int[pages];
    }

    int group() {
        return group[page];
    }

    void group(int g) {
        group[page] = g;
    }

    /** False when {@code to} is not a page or is the page already shown. */
    boolean page(int to) {
        if (to < 0 || to >= group.length || to == page) {
            return false;
        }
        page = to;
        return true;
    }

    /** Keyboard focus: the search, then the pages, groups and settings columns, in Tab order. */
    static final int SEARCH = 0, PAGES = 1, GROUPS = 2, SETTINGS = 3;

    /** The next column for Tab, or the one before for Shift+Tab. */
    static int nextArea(int area, boolean back) {
        return Math.floorMod(area + (back ? -1 : 1), 4);
    }

    /** Index {@code i} moved by {@code delta} and kept inside a list of {@code size}. */
    static int step(int i, int delta, int size) {
        return size <= 0 ? 0 : Math.max(0, Math.min(size - 1, i + delta));
    }

    /** The scroll that shows the item at {@code y}..{@code y + h} (content coordinates) in a {@code view} tall window. */
    static int reveal(int scroll, int y, int h, int view) {
        if (y < scroll) {
            return y;
        }
        return y + h > scroll + view ? y + h - view : scroll;
    }

    /** Room around the columns; they fill the rest of the screen. */
    static final int OUT = 6;
    /** The heading over a few entries of the middle column. */
    static final int HEADING_H = 18;

    /**
     * The three columns for a screen {@code width} wide with {@code gap} between them: the left edge, then the widths of the pages,
     * the groups and the settings, which get everything that is left.
     */
    static int[] columns(int width, int gap) {
        int total = width - 2 * OUT;
        int side = width >= NARROW ? 120 : 28;
        int groups = total >= 800 ? 200 : total >= 420 ? 150 : 110;
        return new int[]{OUT, side, groups, total - side - groups - 2 * gap};
    }

    /** The tops of the entries of the middle column, each {@code rowH} tall, and the end of the last one; {@code heading[i]} has one above entry i. */
    static int[] tops(boolean[] heading, int rowH) {
        int[] y = new int[heading.length + 1];
        int at = 0;
        for (int i = 0; i < heading.length; i++) {
            at += heading[i] ? HEADING_H : 0;
            y[i] = at;
            at += rowH;
        }
        y[heading.length] = at;
        return y;
    }

    /** The entry at {@code y} (from {@link #tops}), or -1 on a heading or outside. */
    static int at(int[] tops, int rowH, double y) {
        for (int i = 0; i < tops.length - 1; i++) {
            if (y >= tops[i] && y < tops[i] + rowH) {
                return i;
            }
        }
        return -1;
    }
}
