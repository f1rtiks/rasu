package ua.rasy.client.gfx;

import static ua.rasy.client.gfx.Art.*;

import ua.rasy.client.gfx.Races.Race;

/** Сповіщення-крапля: вилітає з хотбара, розтікається у віконце, а потім стікається назад. Сітка: 400×225, центр знизу. */
public final class Drop {
    public static final int TAKEN = 0, STEP = 1, DONE = 2, FAIL = 3, TIER = 4;
    /** Ліва й верхня межа видимої частини сітки та її розмір. */
    public static final int X0 = 50, Y0 = 130, W = 300, H = 95;
    static final double UP = .22, M0 = .13, M1 = .46, HOLD = 3.3, B1 = 3.65, END = 3.9;
    public static final double LIFE = END + .9;
    private final Px off = new Px(400, 225);
    private final boolean[] mask = new boolean[W * 2 * H * 2];
    private final Sparks sparks = new Sparks();
    private double before = -1;

    private static double ss(double v) { return v * v * v * (v * (v * 6 - 15) + 10); }

    /** Видимість тексту в мить s. */
    public static float text(double s) { return (float) Math.min(seg(s, .36, .46), 1 - seg(s, HOLD - .12, HOLD - .02)); }

    public void start() { before = -1; sparks.clear(); }

    public void draw(Px g, Race race, int ev, int tier, double s, double dt, double t, double wide) {
        int c = race.color;
        Theme T = race.theme;
        boolean fail = ev == FAIL, big = ev == TIER || ev == DONE;
        g.reset().clear();
        g.at(-X0 * 2, -Y0 * 2).scale(2, 2);
        double m = s < HOLD ? ss(seg(s, M0, M1)) : 1 - ss(seg(s, HOLD, B1));
        double rise = s < HOLD ? ramp(s / UP, .5) : 1 - Math.pow(seg(s, B1, END), 2.2);
        if (before < .03 && s >= .03) sparks.burst(200, 200, 12, 46);
        if (before < END && s >= END) sparks.burst(200, 200, 12, 40);
        before = s;
        if (s <= END) {
            double v = s < UP ? 1 - ramp(s / UP, .5) : s > B1 ? seg(s, B1, END) : 0, mv = Math.sin(m * Math.PI);
            double settle = s < M1 ? 0 : Math.exp(-(s - M1) * 9) * Math.sin((s - M1) * 28);
            double cy = 166 + (1 - rise) * 38, hw = 10 + (wide / 2 - 10) * m + settle * 2.2 - v * 1.6, hh = 10 + v * 2.4 - mv * 1.3 - settle * .5;
            double rad = Math.min(hh, 10 - 6.5 * ss(c1(m * 1.2 - .2))), wob = mv * 1.1 + v * .5;
            if (v > .05) for (int i = 1; i < 6; i++) { double q = Math.max(.5, 6 - i * 1.1) * v; g.f(tone(c, -.1 * i), 200 - q, cy + hh + i * 3 * v, q * 2, 3 * v + .5); }
            blob(g, 0xFF000000, cy, hw + 1, hh + 1, rad + 1, wob, t, false);
            blob(g, fail ? 0xFF6A6470 : tone(c, .2), cy, hw, hh, rad, wob, t, false);
            java.util.Arrays.fill(mask, false);
            blob(g, 0, cy, hw - 1, hh - 1, Math.max(1, rad - 1), wob, t, true);
            g.clip(mask);
            off.reset();
            bg(off, race, t);
            double left = 200 - wide / 2;
            g.img(off, race.toast[0] + 30, race.toast[1] + 6, wide, 24, left, 154, wide, 24);
            for (int i = 0; i < wide; i += 3) { double q = i / wide; g.f((int) ((q < .65 ? .68 : .68 - (q - .65) * 1.5) * 255) << 24 | (fail ? 0x121016 : 0x08080D), left + i, 154, 3, 24); }
            double bg = c1(m * 1.6 - .6);
            if (bg < 1) {
                g.alpha = 1 - bg;
                int a = fail ? 0xFF57505E : tone(c, .4), b = fail ? 0xFF38333E : c, d = fail ? 0xFF38333E : tone(c, -.28);
                for (double y = Math.floor(cy - hh - 1); y < cy + hh + 1; y++) for (double x = Math.floor(199 - hw); x < 201 + hw; x++) {
                    double h = Math.sin(x * .35 + t * 5) + Math.sin(y * .6 - t * 4) + Math.sin((x + y) * .22 + t * 3) * .6;
                    g.f(h > (fail ? .6 : 1.2) ? a : h > -.3 ? b : d, x, y, 1, 1);
                }
                g.alpha = 1;
            }
            g.clip(null);
            g.f(fail ? 0xFF8D8494 : tone(c, .6), 200 - hw + rad, cy - hh, Math.max(2, (hw - rad) * 1), .5);
            double X = Math.round((210 - hw) * 2) / 2.0, Y = Math.round(cy * 2) / 2.0;
            double o = c1(m * 2 - .8);
            g.at((X - X0) * 2, (Y - Y0) * 2);
            g.alpha = o;
            if (o > 0) orb(g, c, 0, 0, Math.max(0, tier - 1), t, 8, big, !big && !fail, new double[]{.35, .55, 1, .06, 1}[ev], ev == TIER);
            g.alpha = ev == TIER ? 1 - o : 1;
            if (g.alpha > 0) sign(g, race, 0, 0, fail ? 0xFF8D8494 : tone(c, .6), fail ? 0xFFA59CAA : WHITE);
            g.alpha = 1;
            g.at(-X0 * 2, -Y0 * 2);
            frame(g, T, s, t, wide, fail);
        }
        sparks.draw(g, c, dt, 90, 1.5);
        g.reset();
    }

    /** Матеріал раси проростає кутами рамки. */
    private void frame(Px g, Theme T, double s, double t, double wide, boolean fail) {
        double gr = s < HOLD ? seg(s, M1, M1 + .35) : 1 - seg(s, HOLD, HOLD + .07), x1 = 200 + wide / 2, x0 = 200 - wide / 2, y = 166;
        if (gr <= 0) return;
        Theme U = switch (T.kind()) { case "star", "bolt", "ice", "crystal" -> Theme.wood(T.kind().equals("bolt") ? 0xFF3A3310 : T.edge(), T.body(), T.hi()); default -> T; };
        double[] a = {x1 - 1, y + 7}, b = {x1, y - 6}, d = {x1 - 9, y - 11};
        double[][][] all = {join(curve(a, b, 0), curve(b, d, 0), curve(d, new double[]{x1 - 30, y - 11}, -1)), curve(new double[]{x0 + 26, y + 10}, new double[]{x0 + 52, y + 11}, 1)};
        for (int q = 0; q < 3; q++) for (int j = 0; j < 2; j++) limb(g, U, head(all[j], ss(gr)), 3, 1, q, t, j * 4);
        for (int j = 0; j < 2; j++) for (int n = 0; n < 2; n++) {
            int i = (int) ((n == 0 ? .35 : .8) * all[j].length), w = Math.min(3, T.lw()), h = Math.min(3, T.lh());
            if (i >= head(all[j], ss(gr)).length) continue;
            r(g, T.edge(), all[j][i][0] - 1, all[j][i][1] - 4, w + 2, h + 2);
            r(g, fail ? 0xFF5A5560 : T.leaf()[n + j], all[j][i][0], all[j][i][1] - 3, w, h);
        }
    }

    /** Прямокутник із круглими кутами, краї якого хвилюються; toMask — записати форму в маску. */
    private void blob(Px g, int color, double cy, double hw, double hh, double rad, double wob, double t, boolean toMask) {
        for (double y = -hh; y < hh; y += .5) {
            double d = Math.max(0, Math.abs(y + .25) - (hh - rad)), w = hw - rad + Math.sqrt(Math.max(0, rad * rad - d * d));
            double s = Math.sin(y * .45 + t * 11) * wob, z = Math.cos(y * .5 - t * 9) * wob;
            double x = Math.round((200 - w + s) * 2) / 2.0, yy = Math.round((cy + y) * 2) / 2.0, ww = Math.max(0, Math.round((w * 2 + z - s) * 2) / 2.0);
            if (!toMask) { g.f(color, x, yy, ww, .5); continue; }
            int row = (int) ((yy - Y0) * 2), a = Math.max(0, (int) ((x - X0) * 2)), b = Math.min(W * 2, (int) ((x + ww - X0) * 2));
            if (row >= 0 && row < H * 2 && a < b) java.util.Arrays.fill(mask, row * W * 2 + a, row * W * 2 + b, true);
        }
    }
}
