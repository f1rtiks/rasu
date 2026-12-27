package ua.rasy.client.gfx;

import static ua.rasy.client.gfx.Art.*;

import java.util.Arrays;
import ua.rasy.client.gfx.Races.*;

/** Дерево навичок раси: стовбур з п'ятьма орбами, гілки, сік, що біжить від орба до орба, і перехід-коріння з інвентаря. */
public final class Tree {
    public final Race race;
    public final Sparks sparks = new Sparks();
    /** Наскільки сік дійшов до орбів і навичок, 0..1. */
    private final double[] orbOn = new double[5], nodeOn;

    public Tree(Race race) { this.race = race; nodeOn = new double[race.nodes.length]; }

    /** passed — пройдені орби, tier — ступінь (навички I доступні одразу). */
    public record View(int passed, int tier, int quest, int[] levels, String selected) {
        boolean open(Node n) { return n.tier() <= Math.max(1, tier); }
    }

    public void reset(boolean full, View v) {
        for (int i = 0; i < 5; i++) orbOn[i] = full && i < v.passed ? 1 : 0;
        for (int i = 0; i < nodeOn.length; i++) nodeOn[i] = full && v.open(race.nodes[i]) ? 1 : 0;
    }

    /** Перший орб уже горить: у нього перетворилась серцевина кнопки. */
    public void lightRoot(View v) { if (v.passed > 0) orbOn[0] = 1; }

    public boolean lit(int node) { return nodeOn[node] >= 1; }

    private int index(String id) { for (int i = 0; i < race.nodes.length; i++) if (race.nodes[i].id().equals(id)) return i; return -1; }

    public void draw(Px g, double t, double dt, View v) {
        int c = race.color;
        Theme T = race.theme;
        g.reset();
        bg(g, race, t);
        if (Scenes.PROP[race.index] != null) Scenes.PROP[race.index].a(g, t, q -> tone(c, q));
        g.alpha = 1;
        boolean bare = T.kind().equals("star") || T.kind().equals("bolt"), noTwigs = switch (T.kind()) { case "star", "float", "wire", "rail", "bolt" -> true; default -> false; };
        for (int pass = 0; pass < 3; pass++) {
            if (!bare) for (int i = 0; i < race.roots.length; i++) limb(g, T, race.roots[i].path(), race.roots[i].w(), 2, pass, t, i * 5);
            for (int i = 0; i < race.trunk.length; i++) { Trunk q = race.trunk[i]; limb(g, T, q.path(), race.width * (1 - q.a() * .13), race.width * (1 - q.b() * .13) + 1, pass, t, i * 9); }
            for (int i = 0; i < race.nodes.length; i++) limb(g, T, race.nodes[i].path(), race.nodes[i].up() >= 0 ? Math.min(10, race.width * .6 + 1) : 6, 5, pass, t, i * 3);
        }
        for (int j = 0; j < race.nodes.length; j++) twigs(g, j, t, noTwigs);
        // сік: від попереднього орба до наступного, далі гілками
        double step = dt * 2.4;
        for (int i = 0; i < 5; i++) {
            if (i >= v.passed) { orbOn[i] = 0; continue; }
            if (orbOn[i] >= 1 || i > 0 && (orbOn[i - 1] < 1 || orbOn[race.parent[i]] < 1)) continue;
            if ((orbOn[i] = Math.min(1, orbOn[i] + step)) >= 1) sparks.burst(race.orbX[i], race.orbY[i], 34, 42);
        }
        for (int i = 0; i < nodeOn.length; i++) {
            Node n = race.nodes[i];
            if (!v.open(n)) { nodeOn[i] = 0; continue; }
            boolean free = v.passed == 0 && n.tier() == 1;
            boolean fed = free || orbOn[n.tier() - 1] >= 1 && (n.up() >= 0 ? orbOn[n.up()] : nodeOn[index(n.upNode())]) >= 1;
            if (nodeOn[i] < 1 && fed && (nodeOn[i] = Math.min(1, nodeOn[i] + step)) >= 1) sparks.burst(n.x(), n.y(), 14, 36);
        }
        for (Trunk q : race.trunk) sap(g, q.path(), orbOn[q.b()], 3, t);
        for (int i = 0; i < nodeOn.length; i++) sap(g, race.nodes[i].path(), nodeOn[i], 2, t);
        for (int i = 0; i < nodeOn.length; i++) {
            Node n = race.nodes[i];
            boolean on = nodeOn[i] >= 1;
            node(g, c, n.icon(), n.spell(), n.x(), n.y(), on);
            int max = n.levels().length == 0 ? 3 : n.levels().length, l = on ? v.levels[i] : 0;
            for (int q = 0; q < max; q++) { double x = n.x() - max * 2 + q * 4 + .5; r(g, 0xFF000000, x - 1, n.y() + 8, 5, 4); r(g, q < l ? 0xFFFFD84A : 0xFF5A5260, x, n.y() + 9, 3, 2); }
            if (n.id().equals(v.selected)) mark(g, n.x(), n.y(), 13, t);
        }
        for (int i = 0; i < 5; i++) {
            int x = race.orbX[i], y = race.orbY[i];
            boolean on = orbOn[i] >= 1, next = i == v.passed;
            if (on || next) disc(g, next ? 0xFF8A5A1E : tone(c, -.5), x, y, 12 + (next ? 2 + Math.round((Math.sin(t * 3) + 1) * 1.5) : 1));
            orb(g, c, x, y, i, t, 11, on, next, on ? 1 : next ? fill(v.quest) : 0, true);
            if (next) for (int m = 0; m < 4; m++) { double b = t * 1.6 + m * 1.571; r(g, 0xFFFFE08A, x + Math.cos(b) * 15 - .5, y + Math.sin(b) * 15 - .5, 2, 2); }
            if (("q" + i).equals(v.selected)) mark(g, x, y, 16, t);
        }
        motes(g, race, t, 40, 290);
        sparks.draw(g, c, dt, 30, 2);
        r(g, 0xB808080D, 0, 205, 400, 20);
    }

    private static double fill(int quest) { return quest == 0 ? .18 : quest == 1 ? .5 : .95; }

    private void twigs(Px g, int j, double t, boolean bare) {
        Theme T = race.theme;
        double[][] p = race.nodes[j].path();
        for (int n = 0; n < 2; n++) {
            double[] at = p[(int) Math.floor((n == 0 ? .35 : .7) * (p.length - 1))];
            int d = (j + n) % 2 != 0 ? 1 : -1;
            if (!bare) for (int i = 0; i < 8; i++) r(g, T.edge(), at[0] + i * d * .8, at[1] - i, 2, 2);
            for (int m = 0; m < 3; m++) {
                double lx = at[0] + new int[]{7, 3, 9}[m] * d + Math.sin(t * 1.4 + j + m) * .6, ly = at[1] + new int[]{-9, -11, -5}[m];
                if (nodeOn[j] > .9) leaf(g, T, T.leaf()[m], lx, ly); else r(g, 0xFF2A2430, lx, ly, T.lw(), T.lh());
            }
        }
    }

    private void sap(Px g, double[][] p, double a, int w, double t) {
        int n = (int) Math.floor(p.length * ramp(a, .75)), s0 = race.color, s1 = tone(s0, .35), s2 = tone(s0, .8);
        for (int i = 0; i < n; i++) { double h = mod1(i * .055 - t * .9); r(g, h > .82 ? s2 : h > .6 ? s1 : s0, p[i][0] - w / 2.0, p[i][1] - w / 2.0, w, w); }
    }

    private static void mark(Px g, double x, double y, double rad, double t) {
        double k = rad + (Math.sin(t * 5) > 0 ? 1 : 0);
        for (int u = -1; u < 2; u += 2) for (int v = -1; v < 2; v += 2) {
            double px = x + u * k, py = y + v * k;
            r(g, WHITE, u < 0 ? px : px - 4, py - (v > 0 ? 1 : 0), 4, 1);
            r(g, WHITE, px - (u > 0 ? 1 : 0), v < 0 ? py : py - 4, 1, 4);
        }
    }

    /** Великий значок для бокової панелі, полотно 18×18. */
    public void badge(Px g, double t, View v, String id) {
        g.reset().clear();
        int n = index(id);
        if (n >= 0) { node(g, race.color, race.nodes[n].icon(), race.nodes[n].spell(), 9, 9, nodeOn[n] >= 1); return; }
        int i = id.charAt(1) - '0';
        orb(g, race.color, 9, 9, i, t, 8, i < v.passed, i == v.passed, i < v.passed ? 1 : i == v.passed ? fill(v.quest) : 0, true);
    }

    // ── перехід «Притягування» ─────────────────────────────────────────────

    private static final double[][][] FAN = new double[34][][];
    static {
        for (int i = 0; i < 34; i++) {
            double a = i / 34.0 * 6.283 + rnd(i) * .12, m = 60 + rnd(i + 5) * 40, s = i % 2 != 0 ? 16 : -16;
            double[] p1 = {Math.cos(a) * m - Math.sin(a) * s, Math.sin(a) * m + Math.cos(a) * s}, p2 = {Math.cos(a) * 345, Math.sin(a) * 345};
            FAN[i] = join(curve(new double[]{0, 0}, p1, s * .4), curve(p1, p2, -s * .8));
        }
    }

    /** Коріння поверх кадру: спершу затуляє інвентар, на середині підмінюється світ, далі втягується в перший орб. */
    public void roots(Px g, double p, double t, double bx, double by) {
        int c = race.color;
        Theme T = race.theme;
        int body = mix(c, T.body(), .35);
        Theme U = Theme.wood(tone(c, -.84), rgb((body >> 16 & 255) * .6, (body >> 8 & 255) * .6, (body & 255) * .6), tone(c, .05));
        double[] btn = {bx, by}, base = {race.orbX[0], race.orbY[0]};
        double q = p < .5 ? seg(p, 0, .4) : 1 - seg(p, .62, 1), z = seg(p, .25, .78), mv = z * z * (3 - 2 * z);
        double[] o = {bx + (base[0] - bx) * mv, by + (base[1] - by) * mv};
        if (q > 0) {
            double u = c1(q * 1.12), len = c1((u * .45 + u * u * (3 - 2 * u) * .55) * 1.04), w = 3 + q * q * q * 54;
            if (q > .985) r(g, U.body(), 0, 0, 400, 225);
            g.at(Math.round(o[0]), Math.round(o[1]));
            double[][][] cut = Arrays.stream(FAN).map(f -> head(f, len)).toArray(double[][][]::new);
            for (int s = 0; s < 3; s++) for (int i = 0; i < cut.length; i++) if (s < 2 || i % 2 != 0) limb(g, U, cut[i], w, Math.max(2, w * .8), s, t, i);
            int hot = tone(c, .55);
            for (int i = 0; i < cut.length; i++) {
                double[][] f = cut[i];
                for (int j = i * 7 % 26 + 8; j < f.length; j += 26) leaf(g, T, T.leaf()[(i + j) % 3], f[j][0] + (i % 2 != 0 ? 1 : -1) * (w * .3 + 2), f[j][1] - 2);
                for (int j = 0; j < f.length; j += 2) if (mod1(j * .02 - p * 3 + i * .3) > .8) r(g, hot, f[j][0], f[j][1], 2, 2);
            }
            g.at(0, 0);
        }
        double L = seg(p, .06, .27);
        if (mv < 1 && L > 0) {       // натягнутий корінь тягне серцевину до землі
            double[] end = {bx + (base[0] - bx) * L, by + (base[1] - by) * L};
            double[][] rope = curve(o, end, Math.sin(p * 60) * (mv > 0 && mv < 1 ? 1.6 : 0) + (1 - L) * 14);
            Theme V = Theme.wood(0xFF0B0407, tone(c, .22), tone(c, .7));
            for (int s = 0; s < 3; s++) limb(g, V, rope, 9 - mv * 2, 6, s, t, 3);
            for (int i = 0; i < rope.length; i++) if (mod1(i * .06 - p * 9) > .7) r(g, WHITE, rope[i][0] - 1, rope[i][1] - 1, 2, 2);
            if (L >= 1) {
                double rr = 16 * (1 - mv * .5);
                g.alpha = .45;
                disc(g, tone(c, -.35), base[0], base[1], (int) rr); disc(g, tone(c, -.1), base[0], base[1], (int) (rr * .7)); disc(g, tone(c, .4), base[0], base[1], (int) (rr * .4));
                g.alpha = 1;
            }
        }
        core(g, o, seg(p, .4, .66), Math.sin(mv * Math.PI) * .18, t);
    }

    /** Серцевина: m = 0 кнопка зі знаком раси, m = 1 перший орб. */
    private void core(Px g, double[] o, double m, double squash, double t) {
        int c = race.color;
        g.at(Math.round(o[0]), Math.round(o[1])).scale(1 + squash, 1 - squash);
        if (m < .5) {
            int s = (int) Math.round(11 * (1 - m * .4)), z = (int) Math.round(m * 12);
            int[] col = {tone(c, -.85), tone(c, .2), tone(c, -.55)};
            for (int i = 0; i < 3; i++) { int d = 2 - i; for (int v = -s - d; v < s + d; v++) { double w = s + d - Math.round(Math.max(0, Math.abs(v + .5) - (s + d - 2 - z)) * .8); g.f(col[i], -w, v, w * 2, 1); } }
            int q = tone(c, -.88);
            icon(g, race.icon, -6, -5, q);
            icon(g, race.icon, -6, -6, 1, tone(c, .6), WHITE, q, q);
        } else orb(g, c, 0, 0, 0, t, 11 + (int) Math.round(Math.sin(m * Math.PI) * 2), true, false, 1, m > .8);
        g.at(0, 0).scale(1, 1);
    }

    // ── кнопка, вросла в інвентар ──────────────────────────────────────────

    /** Полотно в координатах панелі інвентаря зі зсувом (ox, oy); grow — вростання 0..1, hover — наведення 0..1. */
    public void button(Px g, double t, double grow, double hover, boolean news, Veins v, int ox, int oy) {
        int c = race.color;
        Theme T = race.theme;
        g.reset().clear();
        g.at(ox, oy);
        double a = ramp(grow, .7), beat = Math.pow(Math.max(0, Math.sin(t * 2.4)), 6);
        v.draw(g, race, t, a);
        int s = (int) Math.round(Math.min(1, grow * 3) * 10), h = (int) Math.round(hover * 2 + beat);
        if (s <= 2) return;
        double x = v.x, y = v.y;
        if (h > 0) knob(g, tone(c, -.2), x, y, s + 2 + h);
        knob(g, tone(c, -.85), x, y, s + 2); knob(g, tone(c, -.35), x, y, s + 1);
        r(g, tone(c, .35), x - s + 1, y - s, s * 2 - 3, 1); r(g, tone(c, .35), x - s, y - s + 1, 1, s * 2 - 3);
        knob(g, tone(c, -.62 + hover * .25), x, y, s - 1);
        if (s > 8) { int q = tone(c, -.85); icon(g, race.icon, x - 6, y - 5, q); icon(g, race.icon, x - 6, y - 6, 1, tone(c, .55 + beat * .3), WHITE, q, q); }
        int[][] corner = {{-s - 1, -s}, {s - 1, -s - 1}, {-s - 1, s - 2}, {s - 1, s - 1}};
        for (int i = 0; i < 4; i++) { r(g, T.edge(), x + corner[i][0] - 1, y + corner[i][1] - 1, 5, 5); r(g, T.leaf()[i % 3], x + corner[i][0], y + corner[i][1], 3, 3); }
        if (news) { r(g, 0xFF000000, x + s - 2, y - s - 3, 6, 6); r(g, Math.sin(t * 4) > -.3 ? 0xFFFFD84A : 0xFFC98F1E, x + s - 1, y - s - 2, 4, 4); }
    }

    private static void knob(Px g, int q, double x, double y, int m) {
        r(g, q, x - m, y - m + 2, m * 2, m * 2 - 4); r(g, q, x - m + 2, y - m, m * 2 - 4, m * 2); r(g, q, x - m + 1, y - m + 1, m * 2 - 2, m * 2 - 2);
    }
}
