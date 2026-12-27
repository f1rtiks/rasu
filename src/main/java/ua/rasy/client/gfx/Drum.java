package ua.rasy.client.gfx;

import static ua.rasy.client.gfx.Art.*;

import ua.rasy.client.gfx.Races.Race;

/** Барабан вибору: коло рас, рухомий кружок і жива сцена в центрі з переходом-порталом. */
public final class Drum {
    public static final int CX = 200, CY = 81, RING = 64;
    private static final int N = Races.ALL.length;
    private static final double STEP = Math.PI * 2 / N;
    private final Px a = new Px(100, 100), b = new Px(100, 100), o = new Px(100, 100);
    private final boolean[] mask = new boolean[400 * 225];
    private double ang, goal, vel, turn = 1;
    private final double[] col = new double[3];
    private int from, to;

    public Drum() {
        Px m = new Px(400, 225);
        disc(m, WHITE, CX, CY, 49);
        for (int i = 0; i < mask.length; i++) mask[i] = m.a[i] != 0;
        for (int i = 0; i < 3; i++) col[i] = Races.ALL[0].color >> 16 - 8 * i & 255;
    }

    public int selected() { return to; }

    public void go(int i) {
        int n = Math.floorMod(i, N), d = n - to;
        if (d == 0) return;
        if (d > N / 2) d -= N;
        if (d < -N / 2) d += N;
        goal += d;
        if (turn > .5) from = to;
        to = n;
        turn = 0;
    }

    public static int x(double i, double r) { return (int) Math.round(CX + Math.cos(i * STEP - Math.PI / 2) * r); }
    public static int y(double i, double r) { return (int) Math.round(CY + Math.sin(i * STEP - Math.PI / 2) * r); }

    private void scene(Px g, int i, double t) {
        Race r = Races.ALL[i];
        int c = r.color;
        for (int q = 0; q < 10; q++) r(g, mix(mix(c, DARK, .72), mix(c, WHITE, .12), q / 11.0), 0, q * 10, 100, 10);
        Scenes.SCENES[i].a(g, t, q -> tone(c, q));
        g.alpha = 1;
        for (int[] q : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 4}, {-2, 2}, {2, 2}}) icon(g, r.icon, 26 + q[0], 26 + q[1], 4, 0xFF08080D, 0xFF08080D, 0xFF08080D, 0xFF08080D);
        if (r.night) icon(g, r.icon, 26, 26, 4, 0xFF1B0B14, 0xFF1B0B14, 0xFF1B0B14, 0xFFFF5A6E);
        else icon(g, r.icon, 26, 26, 4, mix(c, WHITE, .3), mix(c, WHITE, .78), mix(c, DARK, .6), WHITE);
    }

    /** Новий світ розходиться кільцем від слота обраної раси. */
    private void portal(double p, double t) {
        scene(a, from, t);
        scene(b, to, t);
        o.img(a, 0, 0);
        double dir = to * STEP - Math.PI / 2, sx = 50 + Math.cos(dir) * 50, sy = 50 + Math.sin(dir) * 50, rad = p * 122;
        int c = Races.ALL[to].color;
        for (int y = 0; y < 100; y += 2) for (int x = 0; x < 100; x += 2) {
            double an = Math.atan2(y - sy, x - sx), d = Math.hypot(x - sx, y - sy) + Math.sin(an * 9 + t * 14) * 3 + (rnd(x * 1.5 + y * 35.5) - .5) * 5;
            if (d < rad - 9) o.img(b, x, y, 2, 2, x, y, 2, 2);
            else if (d < rad) { double z = (rad - d) / 9; r(o, z > .66 ? mix(c, WHITE, .75) : z > .33 ? c : mix(c, DARK, .45), x, y, 2, 2); }
        }
    }

    public void draw(Px g, double t, double dt) {
        Race now = Races.ALL[to];
        for (int n = 0; n < 4; n++) { double h = dt / 4; vel += ((goal - ang) * 210 - vel * 27) * h; ang += vel * h; }
        double ease = 1 - Math.exp(-dt * 9);
        for (int i = 0; i < 3; i++) col[i] += ((now.color >> 16 - 8 * i & 255) - col[i]) * ease;
        int c = rgb(col[0], col[1], col[2]);
        turn = Math.min(1, turn + dt / .72);
        g.reset();
        r(g, mix(c, DARK, .9), 0, 0, 400, 225);
        disc(g, mix(c, DARK, .86), CX, CY, 176); disc(g, mix(c, DARK, .81), CX, CY, 138); disc(g, mix(c, DARK, .75), CX, CY, 104);
        motes(g, now, t, 70, 420);
        disc(g, 0xFF000000, CX, CY, 78); disc(g, mix(c, WHITE, .25), CX, CY, 77); disc(g, mix(c, DARK, .45), CX, CY, 76); disc(g, mix(c, DARK, .72), CX, CY, 74);
        for (int i = 0; i < N; i++) {
            double q = (i + .5) * STEP - Math.PI / 2;
            for (int k : new int[]{54, 73}) r(g, mix(c, WHITE, .25), CX + Math.cos(q) * k - .5, CY + Math.sin(q) * k - .5, 2, 2);
            disc(g, mix(c, DARK, .86), x(i, RING), y(i, RING), 8);
        }
        double gap = goal - ang;
        if (Math.abs(gap) > .02) for (int i = 1; i < 7; i++) { double q = ang - gap * i * .13; disc(g, mix(c, DARK, .25 + i * .09), x(q, RING), y(q, RING), 8 - i); }
        int mx = x(ang, RING), my = y(ang, RING), pulse = Math.sin(t * 4) > .4 ? 1 : 0;
        disc(g, 0xFF000000, mx, my, 11 + pulse); disc(g, mix(c, WHITE, .72), mx, my, 10 + pulse); disc(g, c, mx, my, 9);
        r(g, mix(c, WHITE, .35), mx - 4, my - 8, 8, 1);
        for (int i = 0; i < N; i++) {
            Race r = Races.ALL[i];
            int x = x(i, RING), y = y(i, RING);
            double d = ((ang - i) % N + N) % N, near = Math.max(0, 1 - Math.min(d, N - d));
            boolean on = near > .5;
            if (near > .3) icon(g, r.icon, x - 6, y - 5, mix(c, DARK, .6));
            icon(g, r.icon, x - 6, y - 6, 1, mix(mix(r.color, WHITE, .28), WHITE, near), mix(mix(r.color, WHITE, .75), on ? mix(r.color, WHITE, .6) : WHITE, near),
                    mix(r.color, DARK, on ? .6 : .35), on ? r.color : DARK);
        }
        disc(g, 0xFF000000, CX, CY, 52); disc(g, mix(c, WHITE, .45), CX, CY, 51);
        if (turn >= 1) scene(o, to, t); else portal(ramp(turn, .7), t);
        g.clip(mask);
        g.img(o, CX - 50, CY - 50);
        g.clip(null);
    }
}
