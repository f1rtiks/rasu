package ua.rasy.client.gfx;

import java.util.*;
import ua.rasy.client.gfx.Races.Race;

/** Спільні фігури: диски, гори, піктограми, гілки з матеріалу раси, орби й рамки навичок. */
public final class Art {
    public static final int DARK = 0xFF09090F, WHITE = 0xFFFFFFFF;

    // ── кольори й числа ────────────────────────────────────────────────────

    public static int mix(double a, double b, double k) {
        int x = (int) a, y = (int) b, o = 0xFF;
        for (int s = 16; s >= 0; s -= 8) {
            int u = x >> s & 255, v = y >> s & 255;
            o = o << 8 | Math.max(0, Math.min(255, (int) Math.round(u + (v - u) * k)));
        }
        return o;
    }

    /** Відтінок кольору: q < 0 темніше, q > 0 світліше. */
    public static int tone(int c, double q) { return q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q); }

    static int rgb(double r, double g, double b) { return 0xFF000000 | (int) r << 16 | (int) g << 8 | (int) b; }

    static double pick(double i, double... v) { return v[(int) i]; }

    static double rnd(double n) { double x = Math.sin(n * 127.1 + 11.7) * 43758.5453; return x - Math.floor(x); }

    static double mod1(double x) { return (x % 1 + 1) % 1; }

    public static double c1(double v) { return Math.max(0, Math.min(1, v)); }

    public static double seg(double p, double a, double b) { return c1((p - a) / (b - a)); }

    /** Speed ramp: повільний старт, розгін посередині, м'яке гальмо; k — сила. */
    public static double ramp(double u, double k) {
        u = c1(u);
        double e = u < .5 ? 8 * u * u * u * u : 1 - 8 * Math.pow(1 - u, 4);
        return u + k * (e - u);
    }

    // ── фігури ─────────────────────────────────────────────────────────────

    static void r(Px g, int c, double x, double y, double w, double h) { g.f(c, Math.round(x), Math.round(y), w, h); }

    static void disc(Px g, int c, double cx, double cy, double r) {
        for (int y = (int) -r; y <= r; y++) {
            double w = Math.round(Math.sqrt(Math.max(0, r * r + r * .8 - y * y)));
            g.f(c, cx - w, cy + y, w * 2 + 1, 1);
        }
    }

    static void tri(Px g, int c, double cx, double top, double h, double k) {
        for (int y = 0; y < h; y++) { double w = Math.floor(y * k); g.f(c, Math.round(cx) - w, top + y, w * 2 + 1, 1); }
    }

    static void pine(Px g, int c, double x, double y, double s) {
        r(g, c, x, y - 2, 1, 3);
        tri(g, c, x, y - s, Math.floor(s * .45), .5);
        tri(g, c, x, y - Math.floor(s * .65), Math.floor(s * .6), .55);
    }

    static void cog(Px g, int c, int h, double cx, double cy, double rr, double a) {
        for (int i = 0; i < 8; i++) { double b = a + i * Math.PI / 4; r(g, c, cx + Math.cos(b) * (rr + 1) - 1, cy + Math.sin(b) * (rr + 1) - 1, 4, 4); }
        disc(g, c, cx, cy, rr);
        disc(g, h, cx, cy, Math.floor(rr * .4));
    }

    static void cloud(Px g, int c, double x, double y) { r(g, c, x, y, 20, 4); r(g, c, x + 4, y - 3, 11, 3); }

    static void isle(Px g, int top, int body, double x, double y, double w) {
        r(g, top, x, y, w, 3);
        for (int i = 0; i < w / 4; i++) r(g, body, x + i * 2, y + 3 + i * 2, w - i * 4, 2);
    }

    static void bolt(Px g, int c, double x, double y) {
        r(g, c, x, y, 3, 8); r(g, c, x - 3, y + 7, 3, 8); r(g, c, x - 3, y + 7, 6, 2); r(g, c, x - 5, y + 14, 3, 9);
    }

    static void sky(Px g, Scenes.K k, double a, double b) {
        for (int y = 0; y < 23; y++) r(g, k.a(a + (b - a) * Math.min(1, y / 20.0)), 0, y * 10, 400, 10);
    }

    static void stars(Px g, double t, int c, double n) {
        for (int i = 0; i < n; i++) r(g, Math.sin(t * 1.5 + i) > -.3 ? c : 0xFF5A5468, rnd(i) * 400, rnd(i + 50) * 130, 1, 1);
    }

    static void moon(Px g, Scenes.K k, double r, double q) { disc(g, k.a(q - .2), 137, 70, r + 8); disc(g, k.a(q), 137, 70, r); }

    static void ground(Px g, int c, double y0, double amp, double ph) {
        for (int x = 0; x < 400; x += 2) r(g, c, x, y0 + Math.sin(x * .05 + ph) * amp + Math.sin(x * .017 + ph) * amp, 2, 60);
    }

    static void grave(Px g, double x, double y) {
        r(g, 0xFF3A2430, x, y, 9, 12); r(g, 0xFF3A2430, x + 1, y - 2, 7, 2); r(g, 0xFF543645, x + 1, y - 1, 6, 1);
        r(g, 0xFF12060D, x + 4, y + 2, 1, 5); r(g, 0xFF12060D, x + 3, y + 3, 3, 1);
    }

    static void peaks(Px g, int c, int cap, double[][] a) {
        for (double[] p : a) { tri(g, c, p[0], p[1], 210 - p[1], p[2]); if (cap != 0) tri(g, cap, p[0], p[1], 9, p[2]); }
    }

    /** Піктограма 12×12: # основа, o світле, x темне, r акцент. */
    static void icon(Px g, String[] rows, double x, double y, double s, int m, int o, int d, int e) {
        for (int j = 0; j < 12; j++) for (int i = 0; i < 12; i++) {
            char ch = rows[j].charAt(i);
            if (ch != '.') g.f(ch == 'o' ? o : ch == 'x' ? d : ch == 'r' ? e : m, x + i * s, y + j * s, s, s);
        }
    }

    static void icon(Px g, String[] rows, double x, double y, int c) { icon(g, rows, x, y, 1, c, c, c, c); }

    public static double[][] curve(double[] a, double[] b, double bend) {
        double mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2 + bend;
        int n = (int) Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]) * 1.3);
        double[][] o = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double q = n == 0 ? 0 : (double) i / n, u = 1 - q;
            o[i] = new double[]{u * u * a[0] + 2 * u * q * mx + q * q * b[0], u * u * a[1] + 2 * u * q * my + q * q * b[1]};
        }
        return o;
    }

    static double[][] join(double[][]... p) { return Arrays.stream(p).flatMap(Arrays::stream).toArray(double[][]::new); }

    static double[][] head(double[][] p, double part) { return Arrays.copyOf(p, Math.max(0, Math.min(p.length, (int) Math.ceil(p.length * part)))); }

    // ── гілки ──────────────────────────────────────────────────────────────

    /** Матеріал, з якого росте дерево раси. */
    public record Theme(String kind, int edge, int body, int hi, int[] leaf, int lw, int lh) {
        static Theme wood(int edge, int body, int hi) { return new Theme("wood", edge, body, hi, new int[]{body, body, body}, 1, 1); }
    }

    private static final double[] JX = {0, 3, -2, 4, -3, 1}, JY = {0, 2, -2, 3};
    private static final int[] WIRE = {0xFFC3392E, 0xFF7F8A92, 0xFF8FC22E};

    /** Одна гілка. pass: 0 контур, 1 тіло, 2 деталі. */
    static void limb(Px g, Theme T, double[][] p, double w0, double w1, int pass, double t, double sd) {
        String kind = T.kind;
        int edge = T.edge, body = T.body, hi = T.hi, n = p.length;
        for (int i = 0; i < n; i++) {
            double x = p[i][0], y = p[i][1], w = Math.max(1, Math.round(w0 + (w1 - w0) * i / n));
            double[] a = p[Math.max(0, i - 2)], b = p[Math.min(n - 1, i + 2)];
            boolean vert = Math.abs(b[1] - a[1]) >= Math.abs(b[0] - a[0]);
            switch (kind) {
                case "star" -> {
                    if (pass == 1 && i % 5 == 0) r(g, i / 5 % 3 != 0 ? body : hi, x, y, 1, 1);
                    if (pass == 2 && i % 22 == 11 && Math.sin(t * 2 + i + sd) > -.4) { r(g, hi, x - 2, y, 5, 1); r(g, hi, x, y - 2, 1, 5); }
                    continue;
                }
                case "float" -> { if (i % 11 > 7) continue; y += Math.round(Math.sin(t * 1.3 + i / 11 + sd) * 1.2); }
                case "bolt" -> {
                    x += JX[(int) Math.floor(i / 5.0 + sd) % 6] * (vert ? 1 : .2);
                    if (!vert) y += JY[i / 5 % 4];
                    w = Math.max(2, Math.round(w * .3));
                    if (pass == 0) { r(g, 0xFF6B6424, x - w / 2 - 1, y - w / 2 - 1, w + 3, w + 3); continue; }
                }
                case "wire" -> {
                    if (pass < 2) for (int j = 0; j < 3; j++) {
                        double o = Math.sin(i * .16 + j * 2.1) * w * .42, d = pass == 1 ? 1 : 2, q = pass == 1 ? 2 : 4;
                        r(g, pass == 1 ? WIRE[j] : edge, x + (vert ? o : 0) - d, y + (vert ? 0 : o) - d, q, q);
                    } else if (i % 26 == 13 && (int) Math.floor(t * 8 + i) % 5 == 0) r(g, 0xFFFFF2A0, x - 1, y - 3, 2, 2);
                    continue;
                }
                default -> { }
            }
            if (pass == 0) { r(g, edge, x - w / 2 - 1, y - w / 2 - 1, w + 2, w + 2); continue; }
            if (pass == 1) { r(g, body, x - w / 2, y - w / 2, w, w); continue; }
            if (kind.equals("bolt")) { r(g, hi, x, y, 1, 1); continue; }
            double o = w * .3;
            if (!kind.equals("rail")) r(g, hi, vert ? x - o : x, vert ? y : y - o, 1, 1);
            if (w > 9 && !kind.equals("ice") && !kind.equals("crystal")) r(g, edge, vert ? x + o : x, vert ? y : y + o, 1, 1);
            switch (kind) {
                case "stone" -> { if (i % 11 == 5) band(g, edge, x, y, w, 1, 0, vert); if (rnd(i + sd) > .72) r(g, T.leaf[i % 3], x - w / 2 + rnd(i) * w * .6, y - w / 2, 2, 1); }
                case "pipe" -> { if (i % 24 == 12) band(g, edge, x, y, w, 5, 2, vert); if (i % 24 == 13) band(g, hi, x, y, w, 3, 1, vert); }
                case "ice" -> {
                    if (i % 9 == 4) { double h = 3 + Math.floor(rnd(i + sd) * 5); r(g, hi, x, y + w / 2, 2, h); r(g, body, x, y + w / 2 + h, 1, 2); }
                    if (rnd(i + sd) > .8) r(g, hi, x + rnd(i) * w / 2, y, 1, 2);
                }
                case "rail" -> { if (i % 5 == 0) band(g, 0xFF7A5A40, x, y, w, 2, 2, vert); double q = w * .32; for (double k : new double[]{-q, q}) r(g, hi, vert ? x + k : x, vert ? y : y + k, 1, 1); }
                case "bone" -> { if (i % 20 == 3) band(g, edge, x, y, w, 1, 0, vert); if (i % 20 == 4) band(g, hi, x, y, w, 3, 1, vert); }
                case "chain" -> { if (i % 9 == 4) band(g, edge, x, y, w, 2, 0, vert); if (i % 9 == 0 && w > 4) r(g, edge, x - 1, y - 1, 3, 3); if (rnd(i + sd) > .9) r(g, 0xFFFF9A3A, x, y, 1, 1); }
                case "crystal" -> { if (i % 13 == 6) { r(g, hi, x - 1, y - w / 2 - 4, 2, 5); r(g, body, x + 1, y - w / 2 - 2, 2, 4); } if (rnd(i + sd) > .75) r(g, hi, x + (rnd(i) - .5) * w, y, 1, 1); }
                case "basalt" -> { if (rnd(i + sd) > .55) r(g, Math.sin(t * 2 + i) > 0 ? 0xFFFF8A2A : 0xFFE0480F, x + (rnd(i + 3) - .5) * w * .8, y, 2, 1); }
                case "beam" -> { if (i % 22 == 9) band(g, edge, x, y, w, 1, 0, vert); if (i % 22 == 11) r(g, 0xFFC9A15A, x - 1, y, 1, 1); }
                case "chorus" -> { if (i % 13 == 6) band(g, hi, x, y, w, 3, 1, vert); if (i % 13 == 0) band(g, edge, x, y, w, 1, 0, vert); }
                case "rune" -> { if (i % 14 == 7) { int c = Math.sin(t * 2 + i) > -.2 ? 0xFFD9C6FF : 0xFF7D55DD; r(g, c, x, y - 2, 1, 5); r(g, c, x - 1, y - 1, 3, 1); } }
                default -> { }
            }
        }
    }

    private static void band(Px g, int c, double x, double y, double w, double th, double ex, boolean vert) {
        r(g, c, vert ? x - w / 2 - ex : x, vert ? y : y - w / 2 - ex, vert ? w + ex * 2 : th, vert ? th : w + ex * 2);
    }

    static void leaf(Px g, Theme T, int color, double x, double y) {
        r(g, T.edge, x - 1, y - 1, T.lw + 2, T.lh + 2);
        r(g, color, x, y, T.lw, T.lh);
    }

    // ── орби й навички ─────────────────────────────────────────────────────

    /** Римська цифра 1..5 (n = 0..4). */
    static void roman(Px g, int c, int n, double cx, double cy) {
        double x = cx - new int[]{1, 3, 5, 7, 5}[n] / 2;
        if (n < 3) { for (int i = 0; i <= n; i++) { r(g, c, x, cy - 3, 1, 7); x += 2; } return; }
        if (n == 3) { r(g, c, x, cy - 3, 1, 7); x += 2; }
        for (int[] q : new int[][]{{0, 0, 4}, {4, 0, 4}, {1, 4, 2}, {3, 4, 2}, {2, 6, 1}}) r(g, c, x + q[0], cy - 3 + q[1], 1, q[2]);
    }

    /** Скляний орб: full — пройдено, next — доступний, lvl — рівень рідини 0..1. */
    static void orb(Px g, int c, double x, double y, int i, double t, int r, boolean full, boolean next, double lvl, boolean num) {
        disc(g, 0xFF000000, x, y, r + 1);
        disc(g, full ? tone(c, .65) : next ? 0xFFFFD84A : 0xFF5C5460, x, y, r);
        disc(g, full ? tone(c, -.5) : 0xFF17121C, x, y, r - 1);
        int q = r - 2, a = tone(c, .4), b = c, d = tone(c, -.25);
        for (int v = -q; v <= q; v++) {
            if (v < q - lvl * 2 * q) continue;
            int m = (int) Math.round(Math.sqrt(q * q + q * .8 - v * v));
            for (int u = -m; u <= m; u++) {
                double h = Math.sin(u * .7 + t * 2.2 + i) + Math.sin(v * .8 - t * 1.7);
                g.f(h > 1.05 ? a : h > -.2 ? b : d, x + u, y + v, 1, 1);
            }
        }
        int shine = full ? WHITE : 0xFF8D8494;
        r(g, shine, x - Math.round(r * .5), y - Math.round(r * .6), 3, 1);
        r(g, shine, x - Math.round(r * .6), y - Math.round(r * .5), 1, 2);
        if (!num) return;
        int o = tone(c, -.85);
        roman(g, o, i, x - 1, y); roman(g, o, i, x + 1, y); roman(g, o, i, x, y - 1); roman(g, o, i, x, y + 1);
        roman(g, full || next ? WHITE : 0xFFA59CAA, i, x, y);
    }

    private static void box(Px g, int c, double x, double y, int r) {
        r(g, c, x - r, y - r + 1, r * 2, r * 2 - 2);
        r(g, c, x - r + 1, y - r, r * 2 - 2, r * 2);
    }

    static void node(Px g, int c, String[] ic, boolean spell, double x, double y, boolean a) {
        box(g, 0xFF000000, x, y, 9);
        box(g, a ? spell ? tone(c, .45) : 0xFFC9BEB4 : 0xFF4A434F, x, y, 8);
        box(g, a ? tone(c, spell ? -.5 : -.75) : 0xFF18131C, x, y, 7);
        if (a) icon(g, ic, x - 6, y - 5, 0x80000000);
        icon(g, ic, x - 6, y - 6, 1, a ? tone(c, .5) : 0xFF58505E, a ? WHITE : 0xFF6F6676, a ? tone(c, -.8) : 0xFF100C14, a ? tone(c, -.85) : 0xFF18131C);
    }

    /** Знак раси з темним обведенням. */
    static void sign(Px g, Race r, double x, double y, int main, int light) {
        int q = tone(r.color, -.88);
        icon(g, r.icon, x - 7, y - 6, q); icon(g, r.icon, x - 5, y - 6, q); icon(g, r.icon, x - 6, y - 7, q); icon(g, r.icon, x - 6, y - 5, q);
        icon(g, r.icon, x - 6, y - 6, 1, main, light, q, q);
    }

    /** Частинки раси: сніг, листя, іскри. */
    static void motes(Px g, Race r, double t, int n, double w) {
        for (int i = 0; i < n; i++) {
            double s = .5 + rnd(i + 3) * .9;
            double x = ((rnd(i) * w + r.fall[0] * s * t) % w + w) % w - 10, y = ((rnd(i + 90) * 240 + r.fall[1] * s * t) % 240 + 240) % 240 - 8;
            r(g, r.fallColor[i % 2], x, y, r.fall[2], r.fall[3]);
        }
    }

    static void bg(Px g, Race r, double t) { Scenes.BG[r.index].a(g, t, q -> tone(r.color, q)); }

    /** Іскри, що розлітаються й падають. */
    public static final class Sparks {
        private final List<double[]> list = new ArrayList<>();

        public void burst(double x, double y, int n, double v0) {
            for (int i = 0; i < n; i++) {
                double a = i / (double) n * 6.283 + rnd(i) * .5, v = v0 * (.45 + rnd(i + 9) * .8);
                list.add(new double[]{x, y, Math.cos(a) * v, Math.sin(a) * v - 6, .45 + rnd(i + 4) * .5});
            }
        }

        void draw(Px g, int c, double dt, double gravity, double size) {
            int hot = tone(c, .7);
            list.removeIf(p -> {
                p[0] += p[2] * dt; p[1] += p[3] * dt; p[3] += gravity * dt; p[4] -= dt;
                g.f(p[4] > .4 ? hot : c, Math.round(p[0] * 2) / 2.0, Math.round(p[1] * 2) / 2.0, size, size);
                return p[4] <= 0;
            });
        }

        void clear() { list.clear(); }
    }

    private Art() {}
}
