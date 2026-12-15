package dev.landofif.tacklebox.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Text colours against the fills they sit on reach WCAG AA (4.5:1 for normal text). */
class TextContrastTest {
    private static double lum(int rgb) {
        double[] c = new double[3];
        for (int i = 0; i < 3; i++) {
            double v = ((rgb >> (16 - 8 * i)) & 0xFF) / 255.0;
            c[i] = v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    private static double ratio(int fg, int bg) {
        double a = lum(fg & 0xFFFFFF), b = lum(bg & 0xFFFFFF);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    @Test
    void mutedTextReadsOnEveryFillOfTheSettings() {
        for (int fill : new int[]{Hypr.SURFACE, Hypr.BASE, Hypr.BAR}) {
            double r = ratio(Hypr.MUTED, fill);
            assertTrue(r >= 4.5, String.format("%06x on %06x: %.2f", Hypr.MUTED & 0xFFFFFF, fill & 0xFFFFFF, r));
        }
    }

    @Test
    void everyTextColourReadsOnEveryFill() {
        for (int text : new int[]{Hypr.TEXT, Hypr.SUB, Hypr.MUTED, Hypr.RED}) {
            for (int fill : new int[]{Hypr.SURFACE, Hypr.BASE, Hypr.BAR}) {
                assertTrue(ratio(text, fill) >= 4.5, String.format("%06x on %06x", text & 0xFFFFFF, fill & 0xFFFFFF));
            }
        }
    }

    @Test
    void pickedPageTextReadsOnTheDefaultAccent() {
        assertTrue(ratio(Hypr.CRUST, 0x33CCFF) >= 4.5);
    }

    @Test
    void thePaletteIsNeutralGrey() {
        for (int c : new int[]{Hypr.BASE, Hypr.BAR, Hypr.SURFACE, Hypr.OVERLAY, Hypr.CRUST}) {
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            assertTrue(Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= 8, String.format("%06x is tinted", c & 0xFFFFFF));
        }
    }

    @Test
    void hintTextReadsOnBlack() {
        assertTrue(ratio(Foe.DIM, 0xFF000000) >= 4.5);
    }

    @Test
    void faintIsNotForText() {
        assertTrue(ratio(Foe.FAINT, 0xFF000000) < 4.5, "if this changes, FAINT could carry text again");
    }
}
