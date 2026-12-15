package dev.landofif.tacklebox.ui;

import net.minecraft.client.gui.DrawContext;

/**
 * The mod's drawing kit: neutral dark greys, one flat accent colour from the settings, rounded rectangles and outlines.
 * No gradients: the accent marks what is on or picked, everything else is grey. See docs/ui/look-and-settings.md.
 */
public final class Hypr {
    public static final int BASE = 0xB417171A, BAR = 0xBE111113, SURFACE = 0xFF2C2C31, OVERLAY = 0xFF3E3E45;
    public static final int TEXT = 0xFFEDEDF0, SUB = 0xFFBDBDC6, MUTED = 0xFFA0A0AA, CRUST = 0xFF101012, RED = 0xFFFF7A7A;
    // MUTED is the faintest text colour: 5.4:1 on SURFACE, the lightest fill text sits on.
    /** The outline of a tile that is not hovered or picked. */
    public static final int INACTIVE = 0xAA595959;

    private Hypr() {}

    /** The accent colour, from the settings: on switches, the picked page, slider fills, focus rings, titles. */
    public static int acc() {
        return 0xFF000000 | dev.landofif.tacklebox.TackleboxSettings.get().accent1;
    }

    /** A cubic bezier easing curve: time in, progress out. */
    public static final class Bezier {
        public static final Bezier OUT_QUINT = new Bezier(0.23, 1, 0.32, 1);
        private static final int N = 128;
        private final float[] table = new float[N + 1];

        private Bezier(double x1, double y1, double x2, double y2) {
            for (int i = 0; i <= N; i++) { // solved once, so a frame only looks values up
                double t = i / (double) N, lo = 0, hi = 1, s = t;
                for (int k = 0; k < 20; k++) {
                    if (curve(x1, x2, s) < t) {
                        lo = s;
                    } else {
                        hi = s;
                    }
                    s = (lo + hi) / 2;
                }
                table[i] = (float) curve(y1, y2, s);
            }
        }

        public float at(float t) {
            if (t <= 0) {
                return 0;
            }
            if (t >= 1) {
                return 1;
            }
            float f = t * N;
            int i = (int) f;
            return table[i] + (table[i + 1] - table[i]) * (f - i);
        }

        private static double curve(double a, double b, double s) {
            double u = 1 - s;
            return 3 * u * u * s * a + 3 * u * s * s * b + s * s * s;
        }
    }

    /** Moves {@code cur} toward {@code target}, frame rate independent ({@code rate} is per second). */
    public static float approach(float cur, float target, float dt, float rate) {
        return cur + (target - cur) * (1 - (float) Math.exp(-rate * dt));
    }

    public static float clamp01(float v) {
        return Math.max(0, Math.min(1, v));
    }

    /** The colour with its alpha scaled, for fading things in and out. */
    public static int alpha(int argb, float a) {
        return ((int) ((argb >>> 24) * clamp01(a)) << 24) | (argb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = clamp01(t);
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = (a >>> shift) & 0xFF, cb = (b >>> shift) & 0xFF;
            out |= (int) (ca + (cb - ca) * t) << shift;
        }
        return out;
    }

    /** How many pixels the corner of a circle of radius {@code r} cuts off on row {@code i} (from the edge). */
    private static int cut(int r, int i) {
        if (r <= 0) {
            return 0;
        }
        double dy = r - i - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    private static void seg(DrawContext c, int x1, int y1, int x2, int y2, int color) {
        if (x2 > x1 && y2 > y1 && (color >>> 24) != 0) {
            c.fill(x1, y1, x2, y2, color);
        }
    }

    /** A rounded rectangle, one fill per row of the corners and one for the middle. */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0, k; i < r; i = k) { // corner rows with the same inset are one fill
            int o = cut(r, i);
            for (k = i + 1; k < r && cut(r, k) == o; k++) {
            }
            seg(c, x + o, y + i, x + w - o, y + k, color);
            seg(c, x + o, y + h - k, x + w - o, y + h - i, color);
        }
        seg(c, x, y + r, x + w, y + h - r, color);
    }

    /** The outline of a rounded rectangle, {@code t} pixels thick (at most {@code r}). */
    public static void ring(DrawContext c, int x, int y, int w, int h, int r, int t, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        t = Math.min(t, r);
        int ri = r - t;
        for (int i = 0; i < r; i++) {
            int o = cut(r, i);
            for (int side = 0; side < 2; side++) {
                int yy = side == 0 ? y + i : y + h - 1 - i;
                if (i < t) {
                    seg(c, x + o, yy, x + w - o, yy + 1, color);
                } else {
                    int in = t + cut(ri, i - t);
                    seg(c, x + o, yy, x + in, yy + 1, color);
                    seg(c, x + w - in, yy, x + w - o, yy + 1, color);
                }
            }
        }
        seg(c, x, y + r, x + t, y + h - r, color);
        seg(c, x + w - t, y + r, x + w, y + h - r, color);
    }
}
