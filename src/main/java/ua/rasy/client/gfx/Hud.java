package ua.rasy.client.gfx;

import java.util.*;
import java.util.function.ToDoubleFunction;
import ua.rasy.client.gfx.Races.Race;

import static ua.rasy.client.gfx.Art.*;

/**
 * Десять оверлеїв навичок і мани. Кожен малюється на полотні W×H у розмірі 100%, притиснутий до свого краю;
 * де він стане на справжньому екрані, вирішує той, хто малює.
 */
public final class Hud {
    public static final int W = 400, H = 225, COUNT = 10;
    /** Край ліворуч і праворуч від хотбара: низ, притиснутий до нього. */
    public static final String LEFT = "H", RIGHT = "B", AIM = "C";

    /** Навичка на кнопці. left і cd у секундах; flash і deny — згасання спалаху й відмови. */
    public static final class Skill {
        final String[] icon;
        final String name;
        public String key = "";
        public int cost;
        public double left, cd = 1, flash, deny;
        public boolean on;

        public Skill(String[] icon, String name) { this.icon = icon; this.name = name; }
    }

    /** Усе, що показує оверлей. undying: -1 — навички немає, 0 — готова, інакше секунди. */
    public static final class Data {
        public Race race = Races.ALL[0];
        public final List<Skill> skills = new ArrayList<>();
        public double mana, shown, max = 100, miss, undying = -1, undyingCd = 1;
        /** У меню налаштувань оверлей не тьмяніє. */
        public boolean awake;
    }

    /** Напис шрифтом раси; y — нижня лінія літер. Малюється поверх полотна. */
    public record Label(String text, double x, double y, double size, int color, double alpha) {}

    /** Чи стоїть оверлей де завгодно, а не тулиться до краю. */
    public static boolean free(int variant) { return variant > 7; }

    private static final int BLUE = 0xFF3A8EEC, KEY = 0xFFFFE08A, GREY = 0xFFD8D0DC, LEFT_AL = -1, MID = 0, RIGHT_AL = 1;
    static final String GLYPHS = "0123456789/";
    static final int[][] D3 = {{7, 5, 5, 5, 7}, {2, 6, 2, 2, 7}, {7, 1, 7, 4, 7}, {7, 1, 3, 1, 7}, {5, 5, 7, 1, 1}, {7, 4, 7, 1, 7},
            {7, 4, 7, 5, 7}, {7, 1, 2, 2, 2}, {7, 5, 7, 5, 7}, {7, 5, 7, 1, 7}, {1, 1, 2, 4, 4}};
    static final int[][] D5 = {{14, 17, 17, 17, 17, 17, 14}, {4, 12, 4, 4, 4, 4, 14}, {14, 17, 1, 6, 8, 16, 31}, {30, 1, 1, 14, 1, 1, 30}, {17, 17, 17, 31, 1, 1, 1},
            {31, 16, 30, 1, 1, 17, 14}, {14, 16, 30, 17, 17, 17, 14}, {31, 1, 2, 4, 4, 4, 4}, {14, 17, 17, 14, 17, 17, 14}, {14, 17, 17, 15, 1, 1, 14}};

    public final List<Label> labels = new ArrayList<>();
    private final Px g;
    /** Ширина напису шрифтом раси за кегля 6. */
    private final ToDoubleFunction<String> wide;
    private final String minutes, of;
    private Data d;
    private List<Skill> sk;
    private int n, c;
    private double t, dy, fade = 1, shift;
    private Theme T;
    private boolean und, mirror;

    public Hud(Px g, ToDoubleFunction<String> wide, String minutes, String of) { this.g = g; this.wide = wide; this.minutes = minutes; this.of = of; }

    /**
     * Малює варіант v. place: L R T край, H B біля хотбара, C біля прицілу, TL TR BL BR кут; для вільних варіантів неважливий.
     * down — на скільки опустити верхній оверлей під смугу боса; right — вільний оверлей стоїть у правій половині екрана.
     */
    public void paint(Data data, int v, String place, double time, double down, boolean right) {
        d = data; sk = d.skills; n = Math.min(4, sk.size()); t = time; dy = down; c = d.race.color; T = d.race.theme; und = d.undying >= 0;
        g.reset().clear();
        labels.clear();
        shift = 0;
        if (free(v)) {
            if (v == 8) amulet(right); else if (v == 9) window(); else square(right);
        } else if (place.length() > 1) {
            boolean L = place.charAt(1) == 'L', top = place.charAt(0) == 'T';
            switch (v) {
                case 1 -> cornerCells(L, top);
                case 2 -> cornerBranch(L, top);
                case 3 -> cornerOrb(L, top);
                case 4 -> cornerArc(L, top);
                case 5 -> cornerBeads(L, top);
                case 6 -> cornerCloth(L, top);
                default -> line(L ? 'L' : 'R', top ? 'T' : 'B');
            }
        } else {
            char e = place.charAt(0);
            mirror = e == 'H';
            if (mirror) { g.at(W, 0).scale(-1, 1); e = 'B'; dy = 0; }
            switch (v) {
                case 1 -> cells(e);
                case 2 -> branch(e);
                case 3 -> orb(e);
                case 4 -> { if (e == 'C') aim(); else arc(e); }
                case 5 -> beads(e);
                case 6 -> cloth(e);
                default -> line(e, ' ');
            }
            mirror = false;
        }
        g.reset();
    }

    /** Межі намальованого разом із написами: ліво, верх, право, низ. */
    public int[] bounds() {
        int a = W, b = H, p = 0, q = 0;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (g.a[y * W + x] >>> 24 > 20) {
            if (x < a) a = x;
            if (x >= p) p = x + 1;
            if (y < b) b = y;
            if (y >= q) q = y + 1;
        }
        for (Label l : labels) {
            a = Math.min(a, (int) Math.floor(l.x - .75)); p = Math.max(p, (int) Math.ceil(l.x + wide.applyAsDouble(l.text) * l.size / 6 + .75));
            b = Math.min(b, (int) Math.floor(l.y - l.size * .8)); q = Math.max(q, (int) Math.ceil(l.y + 1));
        }
        return a >= p ? new int[]{0, 0, 1, 1} : new int[]{Math.max(0, a), Math.max(0, b), Math.min(W, p), Math.min(H, q)};
    }

    /** Миттєво повертає повну яскравість варіантам, які тьмяніють без діла. */
    public void wake() { fade = 1; }

    // ── спільне ────────────────────────────────────────────────────────────

    private void R(int color, double x, double y, double w, double h) { r(g, color, x, y, w, h); }

    private static double[] pt(double x, double y) { return new double[]{x, y}; }

    private static double[] at(double[][] p, int i) { return p[Math.max(0, Math.min(p.length - 1, i))]; }

    private static int ri(double x) { return (int) Math.round(x); }

    /** У дзеркальному місці написи й значки малюються неперевернутими: f малює навколо осі x. */
    private void flip(double x, Runnable f) {
        mirror = false;
        shift = W - 2 * x;
        g.at(shift, 0).scale(1, 1);
        f.run();
        g.at(W, 0).scale(-1, 1);
        shift = 0;
        mirror = true;
    }

    private void text(String s, double x, double y, int color, int al) { text(s, x, y, color, al, false); }

    private void text(String s, double x, double y, int color) { text(s, x, y, color, MID, false); }

    private void text(String s, double x, double y, int color, int al, boolean big) {
        if (s.isEmpty()) return;
        if (mirror) { flip(x, () -> text(s, x, y, color, -al, big)); return; }
        int k = 0;
        while (k < s.length() && (GLYPHS.indexOf(s.charAt(k)) >= 0 || s.charAt(k) == ' ')) k++;
        if (k == s.length()) { digits(s, x, y, color, al, big); return; }
        if (k > 0 && s.endsWith(minutes) && k == s.length() - minutes.length()) {       // «12хв»: число своїми цифрами
            double w = k * 4 - 1, all = w + 1.5 + wide.applyAsDouble(minutes), X = al < 0 ? x : al > 0 ? x - all : x - all / 2;
            digits(s.substring(0, k), X, y, color, LEFT_AL, false);
            label(minutes, Math.round(X) + w + 1.5, y, color);
            return;
        }
        double w = wide.applyAsDouble(s);
        label(s, al < 0 ? x : al > 0 ? x - w : x - w / 2, y, color);
    }

    private void label(String s, double x, double y, int color) { labels.add(new Label(s, x + shift, y, 6, color, g.alpha)); }

    /** Власні цифри: у шрифті раси вісімка погано читається. */
    private void digits(String s, double x, double y, int color, int al, boolean big) {
        int w = big ? 5 : 3, h = big ? 7 : 5, all = -1;
        for (int i = 0; i < s.length(); i++) all += s.charAt(i) == ' ' ? 2 : w + 1;
        int X = ri(al < 0 ? x : al > 0 ? x - all : x - all / 2.0), Y = ri(y) - h;
        for (int pass = 0; pass < 2; pass++) for (int i = 0, u = X; i < s.length(); i++) {
            if (s.charAt(i) == ' ') { u += 2; continue; }
            int[] rows = (big ? D5 : D3)[GLYPHS.indexOf(s.charAt(i))];
            for (int j = 0; j < h; j++) for (int k = 0; k < w; k++) if ((rows[j] >> (w - 1 - k) & 1) != 0) {
                if (pass == 0) R(0xFF000000, u + k - 1, Y + j - 1, 3, 3); else R(color, u + k, Y + j, 1, 1);
            }
            u += w + 1;
        }
    }

    private String secs(double v) { return v >= 60 ? (int) Math.ceil(v / 60) + minutes : String.valueOf((int) Math.ceil(v)); }

    private void cool(Skill s, double x, double y) { text(secs(s.left), x, y, WHITE, MID, s.left < 60); }

    private String num() { return String.valueOf(Math.round(d.shown)); }

    private String mana() { return Math.round(d.shown) + " / " + Math.round(d.max); }

    private double full() { return d.max <= 0 ? 0 : c1(d.shown / d.max); }

    private boolean hot() { return d.miss > 0 && ((int) (d.miss * 12) & 1) != 0; }

    private int blue() { return hot() ? 0xFFFF9494 : 0xFFBFE0FF; }

    private int light() { return hot() ? 0xFFFF9494 : WHITE; }

    /** 0 готова, 1 перезарядка, 2 бракує мани. */
    private int mode(Skill s) { return s.left > 0 ? 1 : d.mana < s.cost ? 2 : 0; }

    private static double shake(Skill s) { return s.deny > 0 ? Math.round(Math.sin(s.deny * 60)) : 0; }

    private void key(int i, double x, double y) { text(sk.get(i).key, x + .5, y + 2.5, KEY); }

    private void ico(Skill s, double x, double y, int mode) {
        if (mirror) { flip(x, () -> ico(s, x, y, mode)); return; }
        int m = mode == 0 ? tone(c, .5) : mode == 1 ? 0xFF4C4550 : 0xFF5D6F96, o = mode == 0 ? WHITE : mode == 1 ? 0xFF5C5460 : 0xFF8FA3CC, k = tone(c, -.8);
        icon(g, s.icon, x - 6, y - 5, 0xB3000000);
        icon(g, s.icon, x - 6, y - 6, 1, m, o, k, k);
    }

    /** Крапля: навичці бракує мани. */
    private void drop(double x, double y) {
        R(0xFF000000, x - 1, y - 1, 5, 7);
        R(0xFFFF5A5A, x + 1, y, 1, 1); R(0xFFFF5A5A, x, y + 1, 3, 3); R(0xFFFF5A5A, x + 1, y + 4, 1, 1); R(0xFFFFB0B0, x, y + 2, 1, 1);
    }

    private void flash(Skill s, Runnable f) { flash(s, 1, f); }

    private void flash(Skill s, double max, Runnable f) {
        if (s.flash <= 0) return;
        double a = g.alpha;
        g.alpha = Math.min(max, s.flash * 2);
        f.run();
        g.alpha = a;
    }

    /** Маленький череп Невмирущого. */
    private void skull(double x, double y) {
        int m = d.undying > 0 ? 0xFF6A626E : WHITE, k = 0xFF140810;
        R(m, x - 3, y - 4, 7, 5); R(m, x - 2, y + 1, 5, 2);
        R(k, x - 2, y - 2, 2, 2); R(k, x + 1, y - 2, 2, 2); R(k, x - 1, y + 2, 1, 1); R(k, x + 1, y + 2, 1, 1);
        if (d.undying > 0) R(tone(c, .3), x - 3, y + 4, Math.round(7 * (1 - d.undying / d.undyingCd)), 1);
    }

    private void skullTime(double x, double y, int al) { if (d.undying > 0) text(secs(d.undying), x, y, GREY, al); }

    private void skullBox(double x, double y, double tx, double ty, int al) {
        if (!und) return;
        R(0xFF000000, x, y, 14, 16); R(d.undying > 0 ? 0xFF4A434F : 0xFFFFD84A, x + 1, y + 1, 12, 14); R(tone(c, -.85), x + 2, y + 2, 10, 12);
        skull(x + 7, y + 8);
        skullTime(tx, ty, al);
    }

    private void skullOrb(double x, double y, double tx, double ty, int al) {
        if (!und) return;
        disc(g, 0xFF000000, x, y, 7); disc(g, d.undying > 0 ? 0xFF5C5460 : 0xFFFFD84A, x, y, 6); disc(g, 0xFF17121C, x, y, 5);
        skull(x, y - 1);
        skullTime(tx, ty, al);
    }

    private void skullTile(double x, double y) { R(0x8C08080D, x - 6, y - 6, 12, 13); skull(x, y); }

    /** Орб навички: рідина піднімається, доки йде перезарядка; pie — заповнення по колу. */
    private void ball(Skill s, double x, double y, int r, int i, boolean pie) {
        int md = mode(s), q = r - 1;
        double lvl = md == 1 ? 1 - s.left / s.cd : 1;
        x += shake(s);
        disc(g, 0xFF000000, x, y, r + 1);
        disc(g, s.on ? WHITE : md == 0 ? tone(c, .6) : md == 1 ? 0xFF5C5460 : 0xFF4D5F8C, x, y, r);
        disc(g, 0xFF17121C, x, y, r - 1);
        double base = md == 1 ? .55 : s.on ? .1 : .42;
        int a = md == 2 ? 0xFF1C2540 : tone(c, -base), b = md == 2 ? a : mix(c, DARK, base - .12);
        for (int v = -q; v <= q; v++) {
            int m = ri(Math.sqrt(q * q + q * .8 - v * v));
            for (int u = -m; u <= m; u++) {
                boolean on = pie ? turn(u, v) <= lvl : v >= q - lvl * (2 * q + 1);
                if (on) R(Math.sin(u * .7 + t * 2.2 + i) + Math.sin(v * .8 - t * 1.7) > 1 ? b : a, x + u, y + v, 1, 1);
            }
        }
        ico(s, x, y, md);
        if (md == 1) cool(s, x + .5, y + 3.5);
        if (md == 2) drop(x + 4, y + 3);
        double X = x;
        flash(s, () -> disc(g, WHITE, X, y, r));
    }

    /** Частка повного оберту від дванадцятої години. */
    private double turn(double u, double v) {
        if (mirror) u = -u;
        double a = Math.atan2(u, -v);
        return (a < 0 ? a + 2 * Math.PI : a) / (2 * Math.PI);
    }

    /** Комірка 20×20 зі стінками, як у хотбарі. */
    private void slot(int i, double x, double y, boolean keyRight, boolean keyLow, boolean plain) {
        Skill s = sk.get(i);
        int md = mode(s);
        x += shake(s);
        R(s.on ? WHITE : 0xFF6D6D6D, x, y, 20, 20);
        R(tone(c, s.on ? -.35 : md != 0 ? -.86 : -.68), x + 1, y + 1, 18, 18);
        ico(s, x + 10, y + 11, md);
        if (md == 1) {
            double h = Math.ceil(18 * Math.min(1, s.left / s.cd));
            R(0x80000000, x + 1, y + 19 - h, 18, h); R(tone(c, .35), x + 1, y + 19 - h, 18, 1);
            cool(s, x + 10.5, y + 14);
        } else text(s.key, x + (keyRight ? 16.5 : 4), y + (keyLow ? 18 : 6.5), KEY);
        if (md == 2) drop(x + (plain || keyRight ? 15 : 2), y + (keyLow ? 2 : 13));
        double X = x;
        flash(s, () -> R(WHITE, X + 1, y + 1, 18, 18));
    }

    private void empty(double x, double y) { R(0xFF4A4A4A, x, y, 20, 20); R(0xFF1C1A20, x + 1, y + 1, 18, 18); }

    /** Смужка мани; vert росте знизу вгору. */
    private void bar(double x, double y, double len, boolean vert) {
        double L = Math.round((len - 2) * full());
        int bg = hot() ? 0xFF8A1F1F : 0xFF14233F, a = 0xFFA9D8FF, b = 0xFF255FA8;
        if (vert) {
            double q = y + len - 1 - L;
            R(0xFF000000, x, y, 6, len); R(bg, x + 1, y + 1, 4, len - 2);
            R(BLUE, x + 1, q, 4, L); R(a, x + 1, q, 1, L); R(b, x + 4, q, 1, L);
            for (int i = 10; i < len - 2; i += 10) R(0x59000000, x + 1, y + len - 1 - i, 4, 1);
        } else {
            R(0xFF000000, x, y, len, 6); R(bg, x + 1, y + 1, len - 2, 4);
            R(BLUE, x + 1, y + 1, L, 4); R(a, x + 1, y + 1, L, 1); R(b, x + 1, y + 4, L, 1);
            for (int i = 10; i < len - 2; i += 10) R(0x59000000, x + 1 + i, y + 1, 1, 4);
        }
    }

    /** Точка біля краю: a уздовж, q углиб екрана. */
    private double[] pt(char e, double a, double q) { return edge(e, a, q, dy); }

    private static double[] edge(char e, double a, double q, double dy) {
        return switch (e) { case 'R' -> pt(399 - q, a); case 'L' -> pt(q, a); case 'T' -> pt(a, q + dy); default -> pt(a, 224 - q); };
    }

    /** Прямокутник у координатах краю: a уздовж від A, q углиб. */
    private void along(char e, int color, double A, double a, double q, double w, double h) {
        switch (e) {
            case 'R' -> R(color, 400 - q - h, A + a, h, w);
            case 'L' -> R(color, q, A + a, h, w);
            case 'T' -> R(color, A + a, q + dy, w, h);
            default -> R(color, A + a, 225 - q - h, w, h);
        }
    }

    // ── 1: комірки ─────────────────────────────────────────────────────────

    private void cells(char e) {
        int w = n * 20 + 2, L = Math.max(w, 42);
        if (e == 'B' || e == 'T') {
            boolean B = e == 'B';
            double x = B ? 297 : 200 - w / 2.0, y = B ? 202 : 4 + dy, by = B ? y - 7 : y + 23;
            R(0xFF000000, x, y, w, 22);
            for (int i = 0; i < n; i++) slot(i, x + 1 + i * 20, y + 1, false, false, true);
            bar(x + (w - L) / 2.0, by, L, false);
            text(mana(), x + w / 2.0, B ? by - 1.5 : by + 12.5, blue());
            if (B) skullBox(x + w + 3, y + 6, x + w + 10, y + 4.5, MID); else skullBox(x + w + 3, y + 3, x + w + 19, y + 13.5, LEFT_AL);
            return;
        }
        boolean r = e == 'R';
        double x = r ? 376 : 2, y = 112 - w / 2.0, bx = r ? x - 7 : x + 23;
        R(0xFF000000, x, y, 22, w);
        for (int i = 0; i < n; i++) slot(i, x + 1, y + 1 + i * 20, false, false, true);
        bar(bx, y + (w - L) / 2.0, L, true);
        text(num(), bx + 3, y + (w - L) / 2.0 - 2, blue());
        skullBox(x + 4, y + w + 3, r ? x + 1 : x + 21, y + w + 13.5, r ? RIGHT_AL : LEFT_AL);
    }

    private void cornerCells(boolean L, boolean top) {
        boolean two = n > 2;
        int w = n > 1 ? 42 : 22, v = two ? 42 : 22;
        corner(0xFF000000, L, top, 2, 2, w, v);
        for (int i = 0; i < (two ? 4 : n); i++) {
            double[] p = uv(L, top, 3 + i % 2 * 20, 3 + (two && !top ? 1 - i / 2 : i / 2) * 20);
            double x = L ? p[0] : p[0] - 19, y = top ? p[1] : p[1] - 19;
            if (i < n) slot(i, x, y, false, false, true); else empty(x, y);
        }
        double[] b = uv(L, top, 2, v + 3);
        bar(L ? b[0] : b[0] - 41, top ? b[1] : b[1] - 5, 42, false);
        side(mana(), L, top, 3, v + 14, blue());
        double[] p = uv(L, top, w + 4, 2);
        skullBox(L ? p[0] : p[0] - 13, top ? p[1] : p[1] - 15, L ? p[0] + 7 : p[0] - 6, top ? p[1] + 24.5 : p[1] - 18, MID);
    }

    // ── 2: гілка раси ──────────────────────────────────────────────────────

    private void branch(char e) {
        double[][] tr, O = new double[n][], K = new double[n][];
        List<double[][]> tw = new ArrayList<>();
        double[] up = null, ut = null, tx;
        int utAl = MID, txAl, s0, s1;
        boolean vert = e == 'R' || e == 'L';
        if (vert) {
            boolean r = e == 'R';
            double top = 190 - (n - 1) * 23 - (und ? 29 : 14);
            tr = curve(pt(389, 224), pt(386, top), 0);
            for (double[] p : tr) p[0] = side(r, p[0] + Math.round(Math.sin(p[1] * .06) * 2.4));
            s0 = 16; s1 = 8;
            for (int i = 0; i < n; i++) {
                double y = 190 - i * 23;
                O[i] = pt(side(r, 366), y); K[i] = pt(side(r, 351), y);
                tw.add(curve(pt(side(r, 387), y + 7), pt(side(r, 370), y), 1));
            }
            if (und) {
                tw.add(curve(pt(side(r, 386), top + 10), pt(side(r, 374), top + 6), 1));
                up = pt(side(r, 370), top + 6); ut = pt(side(r, 360), top + 8.5); utAl = r ? RIGHT_AL : LEFT_AL;
            }
            tx = pt(side(r, 379), 215); txAl = r ? RIGHT_AL : LEFT_AL;
        } else if (e == 'T') {
            double L = n * 23 + (und ? 24 : 8), xr = 200 + L / 2, yy = 9 + dy;
            double[][] flat = curve(pt(xr, yy), pt(xr - L, yy), 0);
            for (double[] p : flat) p[1] += Math.sin(p[0] * .06) * 1.6;
            tr = join(curve(pt(xr + 10, -6), pt(xr, yy), 0), flat);
            s0 = (int) (14 + dy); s1 = 6;
            for (int i = 0; i < n; i++) {
                double x = xr - 14 - i * 23;
                O[i] = pt(x, yy + 19); K[i] = pt(x, yy + 34);
                tw.add(curve(pt(x + 6, yy), pt(x, yy + 14), 0));
            }
            if (und) { double u = xr - L + 6; tw.add(curve(pt(u + 6, yy), pt(u, yy + 12), 0)); up = pt(u, yy + 16); ut = pt(u, yy + 29); }
            tx = pt(xr + 13, yy + 4.5); txAl = LEFT_AL;
        } else {
            double last = 385 - (n - 1) * 23;
            double[][] flat = curve(pt(394, 215), pt(last - 13, 215), 0);
            for (double[] p : flat) p[1] += Math.sin(p[0] * .08) * 1.5;
            tr = join(curve(pt(404, 224), pt(394, 215), 0), flat);
            s0 = 12; s1 = 5;
            for (int i = 0; i < n; i++) {
                double x = 385 - i * 23;
                O[i] = pt(x, 196); K[i] = pt(x, 181);
                tw.add(curve(pt(x + 5, 214), pt(x, 201), 0));
            }
            if (und) { tw.add(curve(pt(399, 214), pt(397, 177), 2)); up = pt(391, 169); ut = pt(382, 171.5); utAl = RIGHT_AL; }
            tx = pt(n > 3 ? 336 : (385 + last) / 2, 173.5); txAl = MID;
        }
        for (int q = 0; q < 3; q++) {
            for (int j = 0; j < tw.size(); j++) limb(g, T, tw.get(j), 5, 3, q, t, j * 5);
            limb(g, T, tr, vert ? 13 : 11, 7, q, t, 0);
        }
        sap(tr, s0, tr.length - s1, false);
        double[] where = {.14, .3, .46, .62, .8, .95};
        for (int i = 0; i < 6; i++) {
            double[] p = tr[(int) (where[i] * (tr.length - 1))];
            int s = i % 2 == 0 ? -1 : 1;
            foliage(i, p[0] + (vert ? s * 6 : 0), p[1] + (vert ? 0 : s * 5));
        }
        for (int i = 0; i < n; i++) { ball(sk.get(i), O[i][0], O[i][1], 10, i, false); key(i, K[i][0], K[i][1]); }
        if (up != null) skullOrb(up[0], up[1], ut[0], ut[1], utAl);
        text(mana(), tx[0], tx[1], light(), txAl);
    }

    private static double side(boolean r, double x) { return r ? x : 399 - x; }

    /** Мана тече серцевиною гілки. */
    private void sap(double[][] p, int a, int b, boolean thick) {
        double fill = a + (b - a) * full();
        int hi = tone(c, .55), lo = tone(c, .12), no = hot() ? 0xFF7A1F28 : 0xFF1A141C;
        for (int pass = 0; pass < 2; pass++) for (int i = Math.max(0, a); i < b; i++) {
            double x = Math.round(p[i][0]), y = Math.round(p[i][1]);
            double[] u = at(p, i - 3), v = at(p, i + 3);
            boolean vert = Math.abs(v[1] - u[1]) >= Math.abs(v[0] - u[0]);
            if (pass == 0) { if (thick) R(T.edge(), x - 2, y - 2, 5, 5); else if (vert) R(T.edge(), x - 2, y, 5, 1); else R(T.edge(), x, y - 2, 1, 5); continue; }
            int q = i <= fill ? Math.sin(i * .4 - t * 5) > .5 ? hi : lo : no;
            if (vert) R(q, x - 1, y, 3, 1); else R(q, x, y - 1, 1, 3);
        }
    }

    private void foliage(int i, double x, double y) {
        int w = Math.min(4, T.lw()), h = Math.min(3, T.lh());
        R(T.edge(), x - 2, y - 2, w + 2, h + 2);
        R(T.leaf()[i % 3], x - 1, y - 1, w, h);
    }

    private void cornerBranch(boolean L, boolean top) {
        double[] A = {-4, new double[]{0, 52, 64, 80, 92}[n]}, C = {9, 9}, Z = {new double[]{0, 46, 56, 68, 76}[n], 8};
        double[][] tr = new double[151][];
        for (int i = 0; i <= 150; i++) tr[i] = bez(A, C, Z, i / 150.0);
        double[] pos = spread(A, C, Z, 1, 18, 23);
        List<double[][]> tw = new ArrayList<>();
        for (double q : pos) tw.add(curve(tr(A, C, Z, q, 0), tr(A, C, Z, q, 12), 0));
        if (und) tw.add(curve(bez(A, C, Z, .5), pt(13, 12), 0));
        for (double[][] p : tw) place(p, L, top);
        place(tr, L, top);
        for (int q = 0; q < 3; q++) {
            for (int j = 0; j < tw.size(); j++) limb(g, T, tw.get(j), 5, 3, q, t, j * 5);
            limb(g, T, tr, 13, 7, q, t, 0);
        }
        sap(Arrays.copyOfRange(tr, 14, 144), 0, 130, true);
        double[] where = {.2, .42, .62, .85};
        for (int i = 0; i < 4; i++) { double[] z = tr(A, C, Z, where[i], -5), p = uv(L, top, z[0], z[1]); foliage(i, Math.round(p[0]), Math.round(p[1])); }
        for (int i = 0; i < n; i++) {
            double[] a = tr(A, C, Z, pos[i], 18), b = tr(A, C, Z, pos[i], 33), p = uv(L, top, a[0], a[1]), k = uv(L, top, b[0], b[1]);
            ball(sk.get(i), Math.round(p[0]), Math.round(p[1]), 10, i, false);
            key(i, k[0], k[1]);
        }
        double[] p = uv(L, top, 11, 9), k = uv(L, top, 9, 20);
        skullOrb(p[0], p[1], k[0], k[1] + 2, MID);
        side(mana(), L, top, 3, A[1] + 12, light());
    }

    private static double[] bez(double[] a, double[] c, double[] z, double q) {
        double w = 1 - q;
        return pt(w * w * a[0] + 2 * w * q * c[0] + q * q * z[0], w * w * a[1] + 2 * w * q * c[1] + q * q * z[1]);
    }

    /** Точка збоку від кривої на відстані off. */
    private static double[] tr(double[] a, double[] c, double[] z, double q, double off) {
        double x = (1 - q) * (c[0] - a[0]) + q * (z[0] - c[0]), y = (1 - q) * (c[1] - a[1]) + q * (z[1] - c[1]), l = Math.hypot(x, y);
        double[] p = bez(a, c, z, q);
        return pt(p[0] - y / l * off, p[1] + x / l * off);
    }

    /** n місць на кривій так, щоб на відстані off від неї між сусідами був рівний крок. */
    private double[] spread(double[] a, double[] c, double[] z, int sign, double off, double step) {
        double[] len = new double[201], o = new double[n];
        double[] was = tr(a, c, z, 0, off * sign);
        for (int i = 1; i <= 200; i++) {
            double[] p = tr(a, c, z, i / 200.0, off * sign);
            len[i] = len[i - 1] + Math.hypot(p[0] - was[0], p[1] - was[1]);
            was = p;
        }
        for (int i = 0; i < n; i++) {
            double x = len[200] / 2 + (i - (n - 1) / 2.0) * step;
            int k = 0;
            while (k < 200 && len[k] < x) k++;
            o[i] = k / 200.0;
        }
        return o;
    }

    // ── 3: куля мани ───────────────────────────────────────────────────────

    private void orb(char e) {
        double X, Y, a0, a1;
        double[] u, ut;
        int al = MID;
        switch (e) {
            case 'B' -> { X = 371; Y = 198; a0 = 168; a1 = 268; u = pt(391, 171); ut = pt(391, 161.5); }
            case 'R' -> { X = 374; Y = 112; a0 = 242; a1 = 118; u = pt(382, 145); ut = pt(382, 159.5); }
            case 'L' -> { X = 25; Y = 112; a0 = 298; a1 = 422; u = pt(17, 145); ut = pt(17, 159.5); }
            default -> { X = 200; Y = 25 + dy; a0 = 152; a1 = 28; u = pt(230, 10 + dy); ut = pt(239, 12.5 + dy); al = LEFT_AL; }
        }
        double[] A = new double[n];
        for (int i = 0; i < n; i++) A[i] = Math.toRadians((a0 + a1) / 2 + (i - (n - 1) / 2.0) * (a1 - a0) / 3);
        globe(X, Y, 1, 1, A);
        skullOrb(u[0], u[1], ut[0], ut[1], al);
    }

    private void cornerOrb(boolean L, boolean top) {
        double[] o = uv(L, top, 28, 26), A = new double[n], p = uv(L, top, 8, 53), k = uv(L, top, 8, 64);
        for (int i = 0; i < n; i++) A[i] = Math.toRadians(218 + (i - (n - 1) / 2.0) * 33.4);
        globe(o[0], o[1], L ? -1 : 1, top ? -1 : 1, A);
        skullOrb(p[0], p[1], k[0], k[1] + 2.5, MID);
    }

    private static double[] ray(double X, double Y, double a, double q) { return pt(Math.round(X + Math.cos(a) * q), Math.round(Y + Math.sin(a) * q)); }

    private void globe(double X, double Y, int sx, int sy, double[] A) {
        int r = 21, far = 37;
        for (int i = 0; i < n; i++) A[i] = Math.atan2(sy * Math.sin(A[i]), sx * Math.cos(A[i]));
        double[][] rim = new double[151][];
        for (int i = 0; i <= 150; i++) { double a = i / 150.0 * 6.2832; rim[i] = pt(X + Math.cos(a) * (r + 1), Y + Math.sin(a) * (r + 1)); }
        for (int q = 0; q < 3; q++) {
            for (int i = 0; i < n; i++) limb(g, T, curve(ray(X, Y, A[i], r), ray(X, Y, A[i], far - 8), 0), 4, 3, q, t, i);
            limb(g, T, rim, 5, 5, q, t, 0);
        }
        disc(g, 0xFF000000, X, Y, r);
        pool(X, Y, r - 1);
        text(num(), X + .5, Y + 1, WHITE);
        text(of + " " + Math.round(d.max), X + .5, Y + 8.5, 0xFFF0D8DC);
        for (int i = 0; i < n; i++) { double[] p = ray(X, Y, A[i], far), k = ray(X, Y, A[i], far + 14.5); ball(sk.get(i), p[0], p[1], 9, i, true); key(i, k[0], k[1]); }
    }

    private void pool(double X, double Y, int q) {
        disc(g, hot() ? 0xFF5A1620 : 0xFF140D16, X, Y, q);
        double l = q - full() * 2 * q;
        int top = tone(c, .6), hi = tone(c, .25), lo = tone(c, -.28);
        for (int v = -q; v <= q; v++) {
            int m = ri(Math.sqrt(q * q + q * .8 - v * v));
            for (int u = -m; u <= m; u++) {
                double w = l + Math.sin(u * .28 + t * 3) * 1.3;
                if (v < w || full() <= 0) continue;
                double h = Math.sin(u * .3 + t * 1.6) + Math.sin(v * .42 - t * 1.9) + Math.sin((u + v) * .2 + t);
                R(v < w + 1.4 ? top : h > 1.5 ? hi : h > -.4 ? c : lo, X + u, Y + v, 1, 1);
            }
        }
        R(0xBFFFFFFF, X - Math.round(q * .55), Y - Math.round(q * .65), 7, 2);
        R(0xBFFFFFFF, X - Math.round(q * .7), Y - Math.round(q * .5), 2, 5);
    }

    // ── 4: дуга ────────────────────────────────────────────────────────────

    /** Без діла тьмяніє, щоб не заважати дивитися. */
    private void rest(double low) {
        boolean busy = d.awake || d.mana < d.max * .98 || d.miss > 0;
        for (Skill s : sk) busy |= s.left > 0 || s.on || s.flash > 0;
        fade += ((busy ? 1 : low) - fade) * .15;
        g.alpha = fade;
    }

    private void tile(int i, double x, double y) {
        Skill s = sk.get(i);
        int md = mode(s);
        x += shake(s);
        R(0x8C08080D, x - 8, y - 8, 16, 16);
        ico(s, x, y, md);
        if (s.on) { R(WHITE, x - 9, y - 9, 18, 1); R(WHITE, x - 9, y + 8, 18, 1); R(WHITE, x - 9, y - 9, 1, 18); R(WHITE, x + 8, y - 9, 1, 18); }
        R(0xFF000000, x - 8, y + 9, 16, 3);
        R(md == 1 ? tone(c, .15) : md == 2 ? 0xFF3A4A74 : 0xFF7DDC3C, x - 7, y + 10, Math.round(14 * (md == 1 ? 1 - s.left / s.cd : 1)), 1);
        if (md == 1) cool(s, x + .5, y + 3.5); else text(s.key, x - 5, y - 3.5, KEY);
        if (md == 2) drop(x + 4, y + 2);
        double X = x;
        flash(s, () -> R(WHITE, X - 8, y - 8, 16, 16));
    }

    private void arc(char e) {
        rest(.45);
        boolean vert = e == 'R' || e == 'L', B = e == 'B';
        double st = vert ? 21 : 17, A = B ? 296 + Math.max(n * 8.5, 20) : e == 'T' ? 200 : 110, L = Math.max(n * st / 2 + (vert ? 0 : 1), 14),
                d0 = B ? 25 : e == 'T' ? 26 : 22, S = new double[]{0, 3, 4, 5, 6}[n], f = -.97 + 1.94 * full();
        // пологий лук мани, вигнутий до середини екрана
        for (int k = -1; k <= 3; k++) bow(e, vert, A, L, d0, S, 0xFF000000, k, -1, 1);
        for (int k = 0; k <= 2; k++) bow(e, vert, A, L, d0, S, hot() ? 0xFF8A1F1F : 0xFF1A2A48, k, -.97, .97);
        for (int k = 0; k <= 2; k++) bow(e, vert, A, L, d0, S, k == 2 ? 0xFFA9D8FF : BLUE, k, -.97, f);
        double[] m = pt(e, A, d0 + S + 9);
        text(vert ? num() : mana(), m[0], m[1] + 2.5, blue(), e == 'R' ? RIGHT_AL : e == 'L' ? LEFT_AL : MID);
        for (int i = 0; i < n; i++) { double[] p = pt(e, A + (i - (n - 1) / 2.0) * st, B ? 14 : 12); tile(i, Math.round(p[0]), Math.round(p[1])); }
        if (und) {
            double[] p = pt(e, A + (n - 1) * st / 2 + (vert ? 19 : 15), B ? 14 : 12);
            double x = Math.round(p[0]), y = Math.round(p[1]);
            skullTile(x, y);
            if (vert) skullTime(x + (e == 'R' ? -10 : 10), y + 2.5, e == 'R' ? RIGHT_AL : LEFT_AL); else skullTime(x + 3, y + (B ? -8.5 : 15), MID);
        }
        g.alpha = 1;
    }

    private void bow(char e, boolean vert, double A, double L, double d0, double S, int color, double k, double q0, double q1) {
        // точки, що збіглися, не малюємо двічі: інакше напівпрозорий лук стає плямистим
        double lx = -9, ly = -9;
        for (int i = 0; i <= 400; i++) {
            double q = i / 200.0 - 1, f = vert ? -q : q;
            if (f < q0 || f > q1) continue;
            double[] p = pt(e, A + q * L, d0 + S * (1 - q * q) + k);
            double x = Math.round(p[0]), y = Math.round(p[1]);
            if (x == lx && y == ly) continue;
            R(color, lx = x, ly = y, 1, 1);
        }
    }

    /** Біля прицілу. */
    private void aim() {
        rest(.3);
        double X = 199, Y = 112, M = .86, f = -M + 2 * M * full(), x0 = X + 1 - (n - 1) * 9;
        for (int r = 20; r <= 24; r++) ring(X, Y, 0xFF000000, r, -M - .05, M + .05);
        for (int r = 21; r <= 23; r++) ring(X, Y, hot() ? 0xFF8A1F1F : 0xFF1A2A48, r, -M, M);
        for (int r = 21; r <= 23; r++) ring(X, Y, r == 23 ? 0xFFA9D8FF : BLUE, r, -M, f);
        text(num(), X - 28, Y + 2.5, blue(), RIGHT_AL);
        for (int i = 0; i < n; i++) tile(i, Math.round(x0 + i * 18), Y + 29);
        if (und) { skullTile(X + 31, Y - 1); skullTime(X + 40, Y + 2.5, LEFT_AL); }
        g.alpha = 1;
    }

    private void ring(double X, double Y, int color, double r, double a0, double a1) {
        double lx = -9, ly = -9;
        for (double a = a0; a <= a1; a += .012) {
            double x = Math.round(X - Math.cos(a) * r), y = Math.round(Y - Math.sin(a) * r);
            if (x == lx && y == ly) continue;
            R(color, lx = x, ly = y, 1, 1);
        }
    }

    private void cornerArc(boolean L, boolean top) {
        rest(.45);
        double rad = und ? 63 : new double[]{0, 33, 47, 51, 60}[n], r0 = top ? 11 : 14, r1 = r0 + 21, a = 11, b = 29, k = 47;
        // навички заповнюють чверть кола; праві кути дзеркальні до лівих
        double[][] cells = switch (n) {
            case 0 -> new double[0][];
            case 1 -> new double[][]{{a, r0}};
            case 2 -> new double[][]{{a, r0}, {b, r0}};
            case 3 -> top ? new double[][]{{a, r0}, {b, r0}, {a, r1}} : new double[][]{{a, r1}, {a, r0}, {b, r0}};
            default -> !top ? new double[][]{{a, r1}, {b, r1}, {a, r0}, {b, r0}}
                    : und ? new double[][]{{a, r0}, {b, r0}, {k, r0}, {a, r1}} : new double[][]{{a, r0}, {b, r0}, {a, r1}, {b, r1}};
        };
        double[] U = n < 3 ? pt(a, r1) : n > 3 && !top ? pt(k, r0) : pt(b, r1);
        for (double q = -1; q <= 3; q += .5) quarter(L, top, 0xFF000000, rad + q, 1);
        for (double q = 0; q <= 2; q += .5) quarter(L, top, hot() ? 0xFF8A1F1F : 0xFF1A2A48, rad + q, 1);
        for (double q = 0; q <= 2; q += .5) quarter(L, top, q == 2 ? 0xFFA9D8FF : BLUE, rad + q, full());
        for (int i = 0; i < n; i++) { double[] p = uv(L, top, cells[i][0], cells[i][1]); tile(i, p[0], p[1]); }
        double[] m = uv(L, top, (rad + 7) * .72, (rad + 7) * .72);
        text(mana(), m[0], m[1] + 2.5, blue(), L ? LEFT_AL : RIGHT_AL);
        if (und) { double[] p = uv(L, top, U[0], U[1]); skullTile(p[0], p[1]); skullTime(p[0], p[1] + (top ? 14 : -8), MID); }
        g.alpha = 1;
    }

    /** Чверть кола навколо кута; мана росте від нижнього кінця. */
    private void quarter(boolean L, boolean top, int color, double r, double f) {
        double lx = -9, ly = -9;
        for (int i = 0; i <= 420 * f; i++) {
            double a = i / 420.0 * Math.PI / 2, b = top ? Math.PI / 2 - a : a;
            double[] p = uv(L, top, Math.cos(b) * r, Math.sin(b) * r);
            double x = Math.round(p[0]), y = Math.round(p[1]);
            if (x == lx && y == ly) continue;
            R(color, lx = x, ly = y, 1, 1);
        }
    }

    // ── 5: намисто ─────────────────────────────────────────────────────────

    private void rhomb(int color, double x, double y, int k) { for (int v = -k; v <= k; v++) R(color, x - (k - Math.abs(v)), y + v, (k - Math.abs(v)) * 2 + 1, 1); }

    private void gem(Skill s, double x, double y) {
        int md = mode(s), r = 11;
        double lvl = md == 1 ? 1 - s.left / s.cd : 1;
        x += shake(s);
        rhomb(0xFF000000, x, y, r + 2);
        rhomb(s.on ? WHITE : md == 0 ? tone(c, .6) : md == 1 ? 0xFF5C5460 : 0xFF4D5F8C, x, y, r + 1);
        rhomb(0xFF17121C, x, y, r);
        for (int v = -r; v <= r; v++) {
            if (v < r - lvl * (2 * r + 1)) continue;
            int w = r - Math.abs(v);
            R(md == 2 ? 0xFF1C2540 : tone(c, md == 1 ? -.6 : v < 0 ? -.3 : -.5), x - w, y + v, w + 1, 1);
            R(md == 2 ? 0xFF161D34 : tone(c, md == 1 ? -.7 : v < 0 ? -.45 : -.62), x + 1, y + v, w, 1);
        }
        ico(s, x, y, md);
        if (md == 1) cool(s, x + .5, y + 3.5);
        if (md == 2) drop(x + 4, y + 4);
        double X = x;
        flash(s, () -> rhomb(WHITE, X, y, r));
    }

    /** Намистина світиться, поки є її частка мани. */
    private void bead(double x, double y, boolean on) {
        int q = on ? c : hot() ? 0xFF8A1F1F : 0xFF2A222C;
        R(0xFF000000, x - 2, y - 3, 5, 7); R(0xFF000000, x - 3, y - 2, 7, 5);
        R(q, x - 1, y - 2, 3, 5); R(q, x - 2, y - 1, 5, 3);
        if (on) R(tone(c, .7), x - 1, y - 1, 1, 1);
    }

    private void thread(double[] a, double[] b) { double[][] p = curve(a, b, 0); for (int j = 0; j < p.length; j++) if (j % 3 != 0) R(T.hi(), p[j][0], p[j][1], 1, 1); }

    private void string(double[][] p) {
        for (double[] q : p) R(T.edge(), q[0] - 1, q[1] - 1, 3, 3);
        for (double[] q : p) R(T.hi(), q[0], q[1], 1, 1);
    }

    private void beads(char e) {
        boolean B = e == 'B', V = e == 'R' || e == 'L';
        double w = B && n > 3 ? 53 : (V ? new double[]{0, 25, 32, 46, 62} : new double[]{0, 34, 38, 48, 62})[n], D = B && n > 3 ? 22 : new double[]{0, V ? 20 : 18, V ? 19 : 18, 19, 21}[n],
                A = B ? 294 + w : e == 'T' ? 200 : 112;
        double[][] p = new double[201][];
        for (int i = 0; i <= 200; i++) { double q = i / 100.0 - 1; p[i] = pt(e, A + q * w, D * (1 - q * q)); }
        if (e == 'T' && dy > 0) for (int q = -1; q <= 1; q += 2) { R(T.edge(), A + q * w - 1, 0, 3, dy); R(T.body(), A + q * w, 0, 1, dy); }
        string(p);
        long N = Math.round(w * .31);
        for (int i = 0; i < N; i++) {
            double q = (i + .5) / N * 2 - 1;
            double[] z = pt(e, A + q * w, D * (1 - q * q));
            bead(Math.round(z[0]), Math.round(z[1]), (V ? N - i - 1 : i) < full() * N);
        }
        for (int i = 0; i < n; i++) {
            double q = (i - (n - 1) / 2.0) * (B ? 26 : 27) / w, a = A + q * w, d0 = D * (1 - q * q);
            double[] z = pt(e, a + (B ? 0 : Math.sin(t * 1.4 + i * 2) * .8), d0 + 17), k = pt(e, a, d0 + 32.5);
            thread(pt(e, a, d0 + 4), z);
            gem(sk.get(i), Math.round(z[0]), Math.round(z[1]));
            key(i, k[0], k[1]);
        }
        // мана й череп лежать усередині намиста
        boolean cd = d.undying > 0;
        double[] m = pt(e, A + (und ? V ? -9 : cd ? -16 : -9 : 0), V ? 9 : 6);
        text(V ? num() : mana(), m[0], m[1] + 2.5, light());
        double[] z = pt(e, A + (V ? 6 : cd ? 16 : 23), V ? 9 : 8), k = pt(e, A + (V ? 19 : 30), V ? 8 : 5);
        skullOrb(Math.round(z[0]), Math.round(z[1]), k[0], k[1] + 2, MID);
    }

    private void cornerBeads(boolean L, boolean top) {
        double[] A = {new double[]{0, 58, 58, 60, 64}[n], -1}, C = new double[][]{{40, 28}, {40, 28}, {40, 32}, {38, 36}, {38, 38}}[n], Z = {-1, new double[]{0, 40, 50, 66, 82}[n]};
        double[][] p = new double[201][];
        for (int i = 0; i <= 200; i++) p[i] = bez(A, C, Z, i / 200.0);
        place(p, L, top);
        string(p);
        // намистини на рівній відстані одна від одної
        double[] ln = new double[201];
        for (int i = 1; i <= 200; i++) ln[i] = ln[i - 1] + Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]);
        long N = Math.round(ln[200] / 6.5);
        for (int i = 0, k = 0; i < N; i++) {
            while (k < 200 && ln[k] < (i + .5) / N * ln[200]) k++;
            bead(Math.round(p[k][0]), Math.round(p[k][1]), i < full() * N);
        }
        double[] pos = spread(A, C, Z, -1, 17, 26);
        for (int i = 0; i < n; i++) {
            double[] o = bez(A, C, Z, pos[i]), m = tr(A, C, Z, pos[i], -1);
            m[0] -= o[0]; m[1] -= o[1];
            double w = Math.sin(t * 1.4 + i) * .8;
            double[] z = uv(L, top, o[0] + m[0] * 17 + w * m[1], o[1] + m[1] * 17), k = uv(L, top, o[0] + m[0] * 32.5, o[1] + m[1] * 32.5);
            thread(uv(L, top, o[0] + m[0] * 4, o[1] + m[1] * 4), z);
            gem(sk.get(i), Math.round(z[0]), Math.round(z[1]));
            key(i, k[0], k[1]);
        }
        side(mana(), L, top, 3, 7, light());
        double[] u = uv(L, top, 10, 23);
        skullOrb(u[0], u[1], u[0] + (L ? 10 : -10), u[1] + 2.5, L ? LEFT_AL : RIGHT_AL);
    }

    // ── 6: вишиванка ───────────────────────────────────────────────────────

    private static final int CLOTH = 0xFFE9E0CF, WEFT = 0xFFDED3BF, INK = 0xFF241A22, BARE = 0xFFC4B8A2;

    private void stitch(Skill s, double x, double y, int red) {
        int md = mode(s);
        x += shake(s);
        for (int v = -10; v <= 10; v++) {
            int w = 10 - Math.abs(v), q = md == 0 ? red : md == 2 ? 0xFF5A78B8 : 0xFFA89C88;
            if (md == 0) R(s.on ? red : 0xFFF7F1E4, x - w, y + v, w * 2 + 1, 1);
            R(q, x - w, y + v, 1, 1); R(q, x + w, y + v, 1, 1);
        }
        int m = md == 0 ? s.on ? WHITE : red : md == 1 ? 0xFFB5A994 : 0xFF7F93BD, o = md == 0 ? s.on ? WHITE : INK : md == 1 ? 0xFF9C907C : 0xFF4D66A0;
        double X = x;
        Runnable pic = () -> icon(g, s.icon, X - 6, y - 6, 1, m, o, 0xFFF7F1E4, 0xFFF7F1E4);
        if (mirror) flip(x + .5, pic); else pic.run();
        if (md == 1) { cool(s, x + .5, y + 3.5); R(red, x - 7, y + 8, Math.round(14 * (1 - s.left / s.cd)), 1); }
        if (md == 2) drop(x + 6, y + 4);
        flash(s, () -> rhomb(tone(c, .4), X, y, 10));
    }

    private void cloth(char e) {
        int h = 30, L = n * 24 + 8, red = tone(c, -.18);
        boolean vert = e == 'R' || e == 'L';
        double A = e == 'B' ? 400 - L : (e == 'T' ? 200 : 112) - L / 2.0;
        along(e, 0xFF000000, A, -1, 0, L + 2, h + 1);
        along(e, CLOTH, A, 0, 0, L, h);
        for (int i = 0; i < L; i += 2) along(e, WEFT, A, i, 0, 1, h);
        if (e == 'T' && dy > 0) { R(0xFF000000, A + 8, 0, 3, dy); R(0xFF000000, A + L - 11, 0, 3, dy); }
        // мана: дві стрічки хрестиків прошиваються вздовж краю
        int N = L / 4;
        for (int i = 0; i < N; i++) {
            boolean on = i < full() * N;
            int k = vert ? N - 1 - i : i, q = on ? i % 2 != 0 ? red : INK : hot() ? 0xFFE08A8A : BARE;
            double a = k * 4 + (L - N * 4 >> 1);
            for (int z = 0; z < 2; z++) {
                double q0 = z == 0 ? 2 : h - 5;
                boolean v = (i + z) % 2 != 0;
                along(e, q, A, a + 1, q0 + (v ? 0 : 1), 1, 1); along(e, q, A, a, q0 + (v ? 1 : 0), 1, 1);
                along(e, q, A, a + 2, q0 + (v ? 1 : 0), 1, 1); along(e, q, A, a + 1, q0 + (v ? 2 : 1), 1, 1);
                if (on) along(e, q, A, a, q0 + 2, 3, 1);
            }
        }
        for (int q = 1; q < h - 1; q += 3) { along(e, CLOTH, A, L + 1, q, 3, 1); along(e, CLOTH, A, -4, q, 3, 1); }
        for (int i = 0; i < n; i++) {
            double a = 16 + (vert ? n - 1 - i : i) * 24;
            double[] p = pt(e, A + a, 15), k = pt(e, A + a, h + 6);
            stitch(sk.get(i), Math.round(p[0]), Math.round(p[1]), red);
            if (i < n - 1) {
                double[] u = pt(e, A + a + (vert ? -12 : 12), 15);
                for (int[] q : KNOT) R(INK, u[0] + q[0], u[1] + q[1], 1, 1);
            }
            key(i, k[0], k[1]);
        }
        if (e == 'T') { text(mana(), A - 7, 17.5 + dy, light(), RIGHT_AL); skullBox(A + L + 7, 7 + dy, A + L + 24, 17.5 + dy, LEFT_AL); }
        else if (e == 'B') { text(mana(), A + 2, 181, light(), LEFT_AL); skullBox(384, 168, 381, 178.5, RIGHT_AL); }
        else {
            boolean r = e == 'R';
            text(mana(), r ? 397 : 3, A + L + 12, light(), r ? RIGHT_AL : LEFT_AL);
            skullBox(r ? 384 : 2, A - 22, r ? 381 : 19, A - 11.5, r ? RIGHT_AL : LEFT_AL);
        }
    }

    private static final int[][] KNOT = {{0, -3}, {-1, -2}, {1, -2}, {0, -1}, {0, 1}, {-1, 2}, {1, 2}, {0, 3}, {-2, 0}, {2, 0}},
            STAR = {{0, 0}, {0, -3}, {0, 3}, {-3, 0}, {3, 0}, {-2, -2}, {2, -2}, {-2, 2}, {2, 2}, {0, -6}, {0, 6}, {-6, 0}, {6, 0}, {-4, -4}, {4, -4}, {-4, 4}, {4, 4}};

    private void cornerCloth(boolean L, boolean top) {
        int h = 30, lv = n > 2 ? 78 : n > 1 ? 54 : 30, lh = n > 3 ? 78 : 54, red = tone(c, -.18);
        corner(0xFF000000, L, top, 0, 0, h + 1, lv + 1); corner(0xFF000000, L, top, 0, 0, lh + 1, h + 1);
        corner(CLOTH, L, top, 0, 0, h, lv); corner(CLOTH, L, top, 0, 0, lh, h);
        for (int i = 0; i < lv; i += 2) corner(WEFT, L, top, 0, i, i < h ? lh : h, 1);
        for (int q = 1; q < h - 1; q += 3) { corner(CLOTH, L, top, q, lv + 1, 1, 3); corner(CLOTH, L, top, lh + 1, q, 3, 1); }
        // мана: стібки йдуть двома рядами від горизонтального кінця через кут
        for (int z = 0; z < 2; z++) {
            List<int[]> row = new ArrayList<>();
            int side = z == 0 ? 1 : h - 4, from = z == 0 ? 4 : h;
            for (int a = lh - 4; a >= from; a -= 4) row.add(new int[]{a, side});
            row.add(new int[]{side, side});
            for (int a = from; a <= lv - 4; a += 4) row.add(new int[]{side, a});
            for (int i = 0; i < row.size(); i++) {
                int u = row.get(i)[0], v = row.get(i)[1], q = i < full() * row.size() ? i % 2 != 0 ? red : INK : hot() ? 0xFFE08A8A : BARE;
                if ((i + z) % 2 != 0) { corner(q, L, top, u + 1, v, 1, 3); corner(q, L, top, u, v + 1, 3, 1); }
                else for (int j = 0; j < 5; j++) corner(q, L, top, u + new int[]{0, 2, 1, 0, 2}[j], v + new int[]{0, 0, 1, 2, 2}[j], 1, 1);
            }
        }
        // навички йдуть від кінця бічного плеча до кута й далі горизонтально
        int up = n < 2 ? 0 : n < 3 ? 1 : 2;
        for (int i = 0; i < n; i++) {
            boolean v = i < up;
            double q = 18 + (v ? up - i : i - up + 1) * 24;
            double[] p = v ? uv(L, top, 15, q) : uv(L, top, q, 15), k = v ? uv(L, top, h + 6, q) : uv(L, top, q, h + 6);
            stitch(sk.get(i), p[0], p[1], red);
            key(i, k[0], k[1]);
        }
        double[] p = uv(L, top, 15, 15);
        if (und) skullBox(p[0] - 7, p[1] - (top ? 10 : 6), p[0], p[1] + (top ? 12.5 : -8), MID);
        else for (int i = 0; i < STAR.length; i++) R(i % 2 != 0 ? INK : red, p[0] + STAR[i][0] - 1, p[1] + STAR[i][1] - 1, 2, 2);
        side(mana(), L, top, 3, lv + 11, light());
    }

    // ── 7: тонка лінія ─────────────────────────────────────────────────────

    /** cor: T чи B, якщо лінія стоїть у верхньому чи нижньому куті, інакше пробіл. */
    private void line(char e, char cor) {
        boolean vert = e == 'R' || e == 'L', r = e == 'R';
        double L = Math.max(n * 20, 24) + (und ? 16 : 0), A = cor == 'T' ? 2 : cor == 'B' ? 223 - L : e == 'B' ? 397 - L : (e == 'T' ? 200 : 112) - L / 2, f = Math.round(L * full());
        along(e, 0xFF000000, A, -1, 0, L + 2, 4);
        along(e, hot() ? 0xFF8A1F1F : 0xFF1A2A48, A, 0, 1, L, 2);
        along(e, BLUE, A, vert ? L - f : 0, 1, f, 2);
        if (f > 0) along(e, WHITE, A, vert ? L - f : f - 1, 1, 1, 2);
        for (int i = 0; i < n; i++) {
            Skill s = sk.get(i);
            int md = mode(s);
            double[] p = pt(e, A + 10 + i * 20, 13), k = pt(e, A + 10 + i * 20, 23);
            double x = Math.round(p[0] + shake(s)), y = Math.round(p[1]);
            if (s.on) disc(g, tone(c, -.2), x, y, 8);
            ico(s, x, y, md);
            if (md == 1) cool(s, x + .5, y + 3.5);
            if (md == 2) drop(x + 5, y + 2);
            flash(s, () -> { if (mirror) flip(x, () -> icon(g, s.icon, x - 6, y - 6, WHITE)); else icon(g, s.icon, x - 6, y - 6, WHITE); });
            key(i, k[0], k[1]);
        }
        if (und) {
            double[] p = pt(e, A + L - 7, 12), k = pt(e, A + L - 7, vert ? 21 : 24);
            skull(Math.round(p[0]), Math.round(p[1]));
            skullTime(k[0] + (r ? 3 : 0), k[1] + 2.5, r ? RIGHT_AL : e == 'L' ? LEFT_AL : MID);
        }
        if (vert) text(num(), r ? 397 : 3, cor == 'T' ? A + L + 10 : A - 4, blue(), r ? RIGHT_AL : LEFT_AL);
        else if (e == 'T') text(num(), A - 4, 6 + dy, blue(), RIGHT_AL);
        else text(num(), A + 1, 196, blue(), LEFT_AL);
    }

    // ── кути ───────────────────────────────────────────────────────────────

    /** u: відстань від бічного краю, v: від верхнього чи нижнього. */
    private static double[] uv(boolean L, boolean top, double u, double v) { return pt(L ? u : 399 - u, top ? v : 224 - v); }

    private static void place(double[][] p, boolean L, boolean top) { for (int i = 0; i < p.length; i++) p[i] = uv(L, top, p[i][0], p[i][1]); }

    private void corner(int color, boolean L, boolean top, double u, double v, double w, double h) { R(color, L ? u : 400 - u - w, top ? v : 225 - v - h, w, h); }

    private void side(String s, boolean L, boolean top, double u, double v, int color) { double[] p = uv(L, top, u, v); text(s, p[0], p[1] + 2.5, color, L ? LEFT_AL : RIGHT_AL); }

    // ── 8: амулет ──────────────────────────────────────────────────────────

    private void amulet(boolean right) {
        double X = 200, Y = 112;
        int[] ox = {-1, 0, 1, 0}, oy = {0, -1, 0, 1};
        disc(g, 0xFF000000, X, Y, 20); disc(g, T.body(), X, Y, 19); disc(g, T.hi(), X, Y - 1, 18); disc(g, T.edge(), X, Y, 17);
        for (int v = -16; v <= 16; v++) for (int u = -16; u <= 16; u++) {
            double q = Math.hypot(u, v);
            if (q > 16.4 || q < 12.6) continue;
            R(full() > 0 && turn(u, v) <= full() ? q > 15 ? tone(c, .5) : c : hot() ? 0xFF7A1F28 : 0xFF1A141C, X + u, Y + v, 1, 1);
        }
        int q = tone(c, -.9);
        disc(g, tone(c, -.8), X, Y, 12);
        icon(g, d.race.icon, X - 6, Y - 10, 1, tone(c, .35), WHITE, q, q);
        text(num(), X + .5, Y + 9, WHITE);
        for (int i = 0; i < n; i++) { ball(sk.get(i), X + ox[i] * 27, Y + oy[i] * 27, 9, i, true); key(i, X + ox[i] * 40, Y + oy[i] * 40); }
        int m = right ? -1 : 1;
        skullOrb(X + m * 21, Y + 21, X + m * 30, Y + 25, right ? RIGHT_AL : LEFT_AL);
    }

    // ── 9: віконце ─────────────────────────────────────────────────────────

    private void window() {
        int rows = n + (und ? 1 : 0);
        Races.Node dead = d.race.node("undying");
        String last = und && dead != null ? dead.name() : "";
        double most = wide.applyAsDouble(last);
        for (int i = 0; i < n; i++) most = Math.max(most, wide.applyAsDouble(sk.get(i).name));
        double w = Math.max(98, Math.ceil(most) + 48), h = 19 + rows * 13, x = Math.round(200 - w / 2), y = Math.round(112 - h / 2);
        R(0xFF000000, x - 1, y, w + 2, h); R(0xFF000000, x, y - 1, w, h + 2);
        R(tone(c, -.45), x, y, w, h); R(tone(c, -.86), x + 1, y + 1, w - 2, h - 2);
        for (int i = 0; i < 4; i++) {
            double a = i % 2 == 0 ? x - 1 : x + w - 3, b = i < 2 ? y - 1 : y + h - 3;
            R(T.edge(), a - 1, b - 1, 6, 6); R(T.leaf()[i % 3], a, b, 4, 4);
        }
        bar(x + 5, y + 5, w - 46, false);
        text(mana(), x + w - 5, y + 10.5, blue(), RIGHT_AL);
        for (int i = 0; i < n; i++) {
            Skill s = sk.get(i);
            int md = mode(s);
            double Y = y + 17 + i * 13;
            if (s.on) R(tone(c, -.4), x + 2, Y - 1, w - 4, 13);
            if (md == 1) R(tone(c, -.68), x + 2, Y - 1, Math.round((w - 4) * (1 - s.left / s.cd)), 13);
            key(i, x + 7, Y + 6);
            ico(s, x + 19, Y + 6, md);
            text(s.name, x + 29, Y + 8.5, md == 0 ? WHITE : md == 1 ? 0xFFA59CAA : 0xFF8FA3CC, LEFT_AL);
            if (md == 1) text(secs(s.left), x + w - 5, Y + 8.5, KEY, RIGHT_AL); else if (md == 2) drop(x + w - 9, Y + 3); else R(0xFF7DDC3C, x + w - 9, Y + 4, 4, 4);
            flash(s, .8, () -> R(WHITE, x + 2, Y - 1, w - 4, 13));
        }
        if (!und) return;
        double Y = y + 17 + n * 13;
        skull(x + 19, Y + 6);
        text(last, x + 29, Y + 8.5, d.undying > 0 ? 0xFFA59CAA : WHITE, LEFT_AL);
        if (d.undying > 0) text(secs(d.undying), x + w - 5, Y + 8.5, KEY, RIGHT_AL); else R(0xFF7DDC3C, x + w - 9, Y + 4, 4, 4);
    }

    // ── 10: квадрат ────────────────────────────────────────────────────────

    private void square(boolean right) {
        double x = 200 - (right ? 17 : 25), y = 87;
        R(0xFF000000, x, y, 42, 42);
        for (int i = 0; i < 4; i++) {
            double a = x + 1 + i % 2 * 20, b = y + 1 + i / 2 * 20;
            if (i < n) slot(i, a, b, i % 2 != 0, i > 1, false); else empty(a, b);
        }
        bar(right ? x - 8 : x + 44, y, 42, true);
        text(mana(), x + (right ? 17 : 25), y + 50, blue());
        skullOrb(x + 21, y + 21, x + 21, y - 2.5, MID);
    }
}
