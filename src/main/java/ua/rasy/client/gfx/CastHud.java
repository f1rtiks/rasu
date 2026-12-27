package ua.rasy.client.gfx;

import java.util.function.ToDoubleFunction;
import ua.rasy.client.gfx.Races.Race;

import static ua.rasy.client.gfx.Art.*;

/** Час дії закляття біля прицілу: коріння, дуга або крапля. Приціл у точці (AX, AY) полотна. */
public final class CastHud extends Board {
    public static final int W = 120, H = 70, COUNT = 3;
    public static final double AX = 59.5, AY = .5;
    private static final int PIT = 0xFF17080D;
    private final String seconds;
    private int c;
    private double t;
    private Theme T;

    public CastHud(Px g, ToDoubleFunction<String> wide, String seconds) { super(g, wide); this.seconds = seconds; }

    /** full — наскільки повна посудина 0..1, left — секунди до кінця, icon — знак закляття (null — знак раси). */
    public void paint(Race race, int v, double full, double left, String[] icon, double time, double alpha) {
        c = race.color; T = race.theme; t = time;
        g.reset().clear();
        labels.clear();
        g.alpha = alpha;
        switch (v) { case 1 -> roots(full); case 2 -> arc(full); default -> drop(full, icon == null ? race.icon : icon); }
        int y = v == 1 ? 38 : v == 2 ? 37 : 57;
        String n = String.format(java.util.Locale.ROOT, "%.1f", left).replace('.', ',');
        double w = n.length() * 6 - 1, all = w + 2 + width(seconds), x = Math.round(AX + .5 - all / 2);
        digits(n, x, y, WHITE, LEFT, true);
        text(seconds, x + w + 2, y, WHITE, LEFT);
        g.reset();
    }

    /** Два корені тримають жолобок із соком. */
    private void roots(double full) {
        int L = 64;
        double x = 60, y = 34;
        double[][] top = new double[L + 9][], low = new double[L + 9][];
        for (int i = 0; i <= L + 8; i++) {
            double u = x - L / 2.0 - 4 + i, k = Math.sin(i / (L + 8.0) * Math.PI);
            top[i] = pt(u, y - 2 - k * 4 + Math.sin(i * .3) * .5);
            low[i] = pt(u, y + 2 + k * 4 + Math.sin(i * .3 + 2) * .5);
        }
        for (int i = 0; i <= L; i++) { double h = Math.round(2 + Math.sin((i + 4) / (L + 8.0) * Math.PI) * 4); R(PIT, x - L / 2.0 + i, y - h, 1, h * 2); }
        int f = (int) Math.round(L * full);
        for (int i = 0; i < f; i++) {
            double u = Math.round(x - f / 2.0) + i, h = Math.max(1, Math.round(Math.sin((u - x + L / 2.0 + 4) / (L + 8) * Math.PI) * 4));
            R(tone(c, mod1(Math.abs(i - f / 2.0) * .1 - t * .7) > .8 ? .75 : .12), u, y - h, 1, h * 2);
            R(tone(c, .45), u, y - h, 1, 1);
        }
        for (int q = 0; q < 3; q++) { limb(g, T, top, 3, 2, q, t, 0); limb(g, T, low, 2, 3, q, t, 3); }
        double[][] at = {top[14], top[52], low[30], low[61]};
        for (int i = 0; i < 4; i++) leaf(g, T, T.leaf()[i % 3], at[i][0], at[i][1] + (i < 2 ? -4 : 2));
    }

    private void arc(double full) {
        int n = 90;
        double a1 = Math.PI - .55, a0 = .55;
        double[][] p = new double[n + 1][];
        for (int i = 0; i <= n; i++) { double a = a1 - (a1 - a0) * i / n; p[i] = pt(AX + Math.cos(a) * 24, AY + Math.sin(a) * 24); }
        Theme U = Theme.wood(T.edge(), T.body(), T.hi());       // прозорі матеріали тут губилися б
        limb(g, U, p, 5, 5, 0, t, 0); limb(g, U, p, 5, 5, 1, t, 0);
        for (double[] q : p) R(PIT, q[0] - 1, q[1] - 1, 3, 3);
        for (int i = 0; i <= n; i++) if (full > 0 && Math.abs(i - n / 2) <= n / 2.0 * full) R(tone(c, mod1(Math.abs(i - n / 2) * .06 - t * .7) > .8 ? .75 : .2), p[i][0] - 1, p[i][1] - 1, 2, 2);
        for (int j = 0; j < 2; j++) { double[] q = p[j * n]; R(T.edge(), q[0] - 2, q[1] - 3, 5, 5); R(T.leaf()[j], q[0] - 1, q[1] - 2, 3, 3); }
    }

    private void drop(double full, String[] icon) {
        int x = 60, y = 36, r = 10;
        body(0xFF000000, x, y, r, 2); body(tone(c, .45), x, y, r, 1); body(PIT, x, y, r, 0);
        double top = y + r + 1 - Math.round(29 * full), al = g.alpha;
        boolean[] m = new boolean[g.w * g.h];
        for (int j = (int) Math.max(0, top); j < g.h; j++) java.util.Arrays.fill(m, j * g.w, (j + 1) * g.w, true);
        g.clip(m);
        body(tone(c, -.1), x, y, r, 0);
        for (int v = -r; v <= r; v++) for (int u = -r; u <= r; u++) if (u * u + v * v < r * r && Math.sin(u * .7 + t * 2.2) + Math.sin(v * .8 - t * 1.7) > 1.05) R(tone(c, .35), x + u, y + v, 1, 1);
        g.clip(null);
        g.alpha = al;
        int q = tone(c, -.88);
        icon(g, icon, x - 7, y - 7, q); icon(g, icon, x - 5, y - 7, q); icon(g, icon, x - 6, y - 8, q); icon(g, icon, x - 6, y - 6, q);
        icon(g, icon, x - 6, y - 7, 1, tone(c, .6), WHITE, q, q);
    }

    private void body(int color, int x, int y, int r, int e) {
        disc(g, color, x, y, r + e);
        for (int i = 0; i < 9; i++) { double w = Math.round((9 - i) * .72) + e; R(color, x - w, y - r - i + 1, w * 2 + 1, 1); }
        R(color, x - e, y - r - 8 - e, 1 + e * 2, 2);
    }
}
