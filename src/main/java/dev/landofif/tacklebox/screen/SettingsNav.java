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

    /**
     * The three columns for a screen {@code width} wide, centred with {@code gap} between them: the left edge, then the
     * widths of the pages, the groups and the settings.
     */
    static int[] columns(int width, int gap) {
        int total = Math.min(width - 20, 760);
        int side = width >= NARROW ? 120 : 28;
        int groups = total >= 640 ? 190 : total >= 420 ? 150 : 110;
        return new int[]{(width - total) / 2, side, groups, total - side - groups - 2 * gap};
    }
}
