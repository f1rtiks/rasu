package ua.rasy.client.gfx;

import java.util.*;
import java.util.function.ToDoubleFunction;

import static ua.rasy.client.gfx.Art.*;

/** Спільне для невеликих оверлеїв: полотно, написи, власні цифри й межі намальованого. */
abstract class Board {
    static final int LEFT = -1, MID = 0, RIGHT = 1, GOLD = 0xFFFFE08A;
    private static final String GLYPHS = Hud.GLYPHS + ":%,";
    private static final int[][] D3 = more(Hud.D3, new int[]{0, 2, 0, 2, 0}, new int[]{5, 1, 2, 4, 5}, new int[]{0, 0, 0, 2, 4}),
            D5 = more(Hud.D5, new int[]{1, 1, 2, 4, 8, 16, 16}, new int[]{0, 0, 4, 0, 4, 0, 0}, new int[]{17, 1, 2, 4, 8, 16, 17}, new int[]{0, 0, 0, 0, 0, 4, 8});

    public final List<Hud.Label> labels = new ArrayList<>();
    final Px g;
    /** Ширина напису шрифтом раси за кегля 6. */
    private final ToDoubleFunction<String> wide;

    Board(Px g, ToDoubleFunction<String> wide) { this.g = g; this.wide = wide; }

    private static int[][] more(int[][] a, int[]... b) { int[][] o = Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, o, a.length, b.length); return o; }

    void R(int color, double x, double y, double w, double h) { r(g, color, x, y, w, h); }

    static double[] pt(double x, double y) { return new double[]{x, y}; }

    double width(String s) { return digits(s) ? s.length() * 4 - 1 : wide.applyAsDouble(s); }

    private static boolean digits(String s) { return !s.isEmpty() && s.chars().allMatch(c -> GLYPHS.indexOf(c) >= 0); }

    /** Напис; y — нижня лінія літер, x — лівий край, середина чи правий край залежно від al. */
    void text(String s, double x, double y, int color, int al) {
        if (s.isEmpty()) return;
        if (digits(s)) { digits(s, x, y, color, al, false); return; }
        double w = wide.applyAsDouble(s);
        labels.add(new Hud.Label(s, al < 0 ? x : al > 0 ? x - w : x - w / 2, y, 6, color, g.alpha));
    }

    void digits(String s, double x, double y, int color, int al, boolean big) {
        int w = big ? 5 : 3, h = big ? 7 : 5, all = s.length() * (w + 1) - 1, X = (int) Math.round(al < 0 ? x : al > 0 ? x - all : x - all / 2.0), Y = (int) Math.round(y) - h;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < s.length(); i++) {
            int[] rows = (big ? D5 : D3)[GLYPHS.indexOf(s.charAt(i))];
            for (int j = 0; j < h; j++) for (int k = 0; k < w; k++) if ((rows[j] >> (w - 1 - k) & 1) != 0) {
                int u = X + i * (w + 1) + k;
                if (pass == 0) R(0xFF000000, u - 1, Y + j - 1, 3, 3); else R(color, u, Y + j, 1, 1);
            }
        }
    }

    /** Скорочує напис, щоб він уліз у w: імена босів з інших модів бувають довгі. */
    String cut(String s, double w) {
        if (width(s) <= w) return s;
        while (!s.isEmpty() && wide.applyAsDouble(s + "..") > w) s = s.substring(0, s.length() - 1).stripTrailing();
        return s + "..";
    }

    /** Розбиває напис на рядки не ширші за w. */
    List<String> wrap(String s, double w) {
        List<String> o = new ArrayList<>();
        String now = "";
        for (String q : s.split(" ")) {
            String next = now.isEmpty() ? q : now + " " + q;
            if (!now.isEmpty() && wide.applyAsDouble(next) > w) { o.add(now); now = q; } else now = next;
        }
        if (!now.isEmpty()) o.add(now);
        return o;
    }

    /** Межі намальованого разом із написами: ліво, верх, право, низ. */
    public int[] bounds() {
        int a = g.w, b = g.h, p = 0, q = 0;
        for (int y = 0; y < g.h; y++) for (int x = 0; x < g.w; x++) if (g.a[y * g.w + x] >>> 24 > 20) {
            a = Math.min(a, x); p = Math.max(p, x + 1); b = Math.min(b, y); q = Math.max(q, y + 1);
        }
        for (Hud.Label l : labels) {
            a = Math.min(a, (int) Math.floor(l.x() - .75)); p = Math.max(p, (int) Math.ceil(l.x() + wide.applyAsDouble(l.text()) * l.size() / 6 + .75));
            b = Math.min(b, (int) Math.floor(l.y() - l.size() * .8)); q = Math.max(q, (int) Math.ceil(l.y() + 1));
        }
        return a >= p ? new int[]{0, 0, 1, 1} : new int[]{a, b, p, q};
    }
}
