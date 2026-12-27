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
    public static final int W = 400, H = 225, COUNT = 10, SPELLS = 16;
    /** Край ліворуч і праворуч від хотбара: низ, притиснутий до нього. */
    public static final String LEFT = "H", RIGHT = "B", AIM = "C";

    /** Навичка на кнопці. left і cd у секундах; flash і deny — згасання спалаху й відмови. */
    public static class Skill {
        final String[] icon;
        final String name;
        public String key = "";
        public int cost;
        public double left, cd = 1, flash, deny;
        public boolean on;
        /** Вибрано в колі заклять: золота рамка. */
        public boolean picked;

        public Skill(String[] icon, String name) { this.icon = icon; this.name = name; }

        public String name() { return name; }
    }

    /** Закляття, яке не належить расі: з книги, зброї чи спорядження. */
    public static final class Spell extends Skill {
        public final String id;
        /** Значок 16×16 у трьох станах: готове, перезарядка, бракує мани. */
        final int[][] art = new int[3][256];

        public Spell(String id, String name, int[] icon) {
            super(null, name);
            this.id = id;
            for (int i = 0; i < 256; i++) {
                int a = icon[i] & 0xFF000000, q = icon[i] | 0xFF000000;
                art[0][i] = icon[i];
                art[1][i] = a | mix(mix(q, 0xFF46464E, .55), DARK, .35) & 0xFFFFFF;
                art[2][i] = a | mix(mix(q, 0xFF283C82, .6), DARK, .2) & 0xFFFFFF;
            }
        }
    }

    /** Усе, що показує оверлей. undying: -1 — навички немає, 0 — готова, інакше секунди. */
    public static final class Data {
        public Race race = Races.ALL[0];
        public final List<Skill> skills = new ArrayList<>();
        /** Чужі закляття й номер вибраного серед них; -1, якщо не вибрано жодного. */
        public final List<Spell> spells = new ArrayList<>();
        public int picked = -1;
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
    /** Чужі закляття. Коли вони є, підписи клавіш і час Невмирущого переходять на самі значки, щоб звільнити місце. */
    private List<? extends Skill> fr;
    private int m, pick;

    public Hud(Px g, ToDoubleFunction<String> wide, String minutes, String of) { this.g = g; this.wide = wide; this.minutes = minutes; this.of = of; }

    /**
     * Малює варіант v. place: L R T край, H B біля хотбара, C біля прицілу, TL TR BL BR кут; для вільних варіантів неважливий.
     * down — на скільки опустити верхній оверлей під смугу боса; right — вільний оверлей стоїть у правій половині екрана.
     */
    public void paint(Data data, int v, String place, double time, double down, boolean right) {
        d = data; sk = d.skills; n = Math.min(4, sk.size()); t = time; dy = down; c = d.race.color; T = d.race.theme; und = d.undying >= 0; own(); m = Math.min(SPELLS, fr.size());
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

    /** Варіанти мають чотири місця для навичок раси; п'ята й шоста стають першими в ряду заклять. */
    private void own() {
        fr = d.spells;
        pick = d.picked;
        int more = sk.size() - 4;
        if (more <= 0) return;
        List<Skill> all = new ArrayList<>(sk.subList(4, sk.size()));
        all.addAll(d.spells);
        fr = all;
        if (pick >= 0) pick += more;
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

    /** Клавіша на розі навички, коли поруч стоять чужі закляття. */
    private void tag(Skill s, double x, double y) { if (m > 0 && s.left <= 0) text(s.key, x, y, KEY); }

    private void key(int i, double x, double y) { if (m == 0) text(sk.get(i).key, x + .5, y + 2.5, KEY); }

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
        if (m > 0) { tx = x + 7; ty = y + 16; al = MID; }
        R(0xFF000000, x, y, 14, 16); R(d.undying > 0 ? 0xFF4A434F : 0xFFFFD84A, x + 1, y + 1, 12, 14); R(tone(c, -.85), x + 2, y + 2, 10, 12);
        skull(x + 7, y + 8);
        skullTime(tx, ty, al);
    }

    private void skullOrb(double x, double y, double tx, double ty, int al) {
        if (!und) return;
        if (m > 0) { tx = x + .5; ty = y + 8; al = MID; }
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
        disc(g, s.on ? WHITE : s.picked ? GOLD : md == 0 ? tone(c, .6) : md == 1 ? 0xFF5C5460 : 0xFF4D5F8C, x, y, r);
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
        tag(s, x - r + 2.5, y - r + 6);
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
        R(s.on ? WHITE : s.picked ? GOLD : 0xFF6D6D6D, x, y, 20, 20);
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

    // ── чужі закляття ──────────────────────────────────────────────────────

    private static final int GOLD = 0xFFFFCF3A;

    /** На чому лежить значок: монета, плитка, сам значок, клаптик тканини, комірка. */
    private enum On { COIN, TILE, BARE, PATCH, CELL }

    /** Чуже закляття з серединою в (cx, cy); вибране має золоту рамку. */
    private void spell(int j, double cx, double cy, On on) {
        Skill s = fr.get(j);
        int md = mode(s), frame = s.on ? WHITE : j == pick || s.picked ? GOLD : 0, h = on == On.COIN ? 7 : 8;
        double x = Math.round(cx) + shake(s), y = Math.round(cy);
        switch (on) {
            case COIN -> {
                disc(g, 0xFF000000, x, y, 9);
                disc(g, frame != 0 ? frame : md != 0 ? 0xFF4A4652 : tone(c, .2), x, y, 8);
                if (frame != 0) disc(g, 0xFFFFF3B0, x, y - 1, 7);
                disc(g, 0xFF000000, x, y, 7);
            }
            case CELL -> { R(frame != 0 ? frame : 0xFF565B69, x - 10, y - 10, 20, 20); R(frame != 0 ? 0xFF7A5A10 : 0xFF14161F, x - 9, y - 9, 18, 18); }
            case PATCH -> {
                R(frame != 0 ? frame : tone(c, -.18), x - 9, y - 9, 18, 18);
                if (frame == 0) for (int i = -8; i < 9; i += 3) { R(CLOTH, x + i, y - 9, 1, 1); R(CLOTH, x + i, y + 8, 1, 1); R(CLOTH, x - 9, y + i, 1, 1); R(CLOTH, x + 8, y + i, 1, 1); }
            }
            default -> R(frame != 0 ? frame : on == On.BARE ? 0xFF000000 : 0xBF08080D, x - 9, y - 9, 18, 18);
        }
        if (on != On.COIN && frame != 0) R(0xFF14101A, x - 8, y - 8, 16, 16);        // під прозорим значком рамка не має просвічувати
        if (s instanceof Spell own) {
            Runnable pic = () -> art(own.art[md], x, y, on == On.COIN);
            if (mirror) flip(on == On.COIN ? x + .5 : x, pic); else pic.run();
        } else {
            if (on == On.COIN) disc(g, tone(c, md != 0 ? -.86 : -.68), x, y, 6); else R(tone(c, md != 0 ? -.86 : -.68), x - 8, y - 8, 16, 16);
            ico(s, x, y, md);
        }
        if (md == 1) {
            if (on != On.COIN) { double f = Math.ceil(16 * Math.min(1, s.left / s.cd)); R(0x73000000, x - 8, y + 8 - f, 16, f); R(0xFFB9B4C4, x - 8, y + 8 - f, 16, 1); }
            cool(s, x + .5, y + 3.5);
        }
        if (!(s instanceof Spell)) tag(s, x - 5, y - 3);
        if (md == 2) drop(x + 3, y + 1);
        flash(s, () -> { if (on == On.COIN) disc(g, WHITE, x, y, h); else R(WHITE, x - h, y - h, 16, 16); });
    }

    private void art(int[] px, double x, double y, boolean round) {
        for (int v = round ? -7 : -8; v < 8; v++) {
            int w = round ? Math.min(7, ri(Math.sqrt(54.6 - v * v))) : 8, o = round ? 7 : 8;
            for (int u = -w; u < (round ? w + 1 : w); u++) R(px[(v + o) * 16 + u + o], x + u, y + v, 1, 1);
        }
    }

    /** Комірка спільної сітки: спершу вроджені навички, далі чужі закляття, решта порожні. */
    private void cell(int k, double x, double y, boolean right, boolean low) {
        if (k < 0) { R(0xFF3A3A3A, x, y, 20, 20); R(0xFF141218, x + 1, y + 1, 18, 18); }
        else if (k < n) slot(k, x, y, right, low, true);
        else spell(k - n, x + 10, y + 10, On.CELL);
    }

    /** Сітка cols×rows, де вроджені навички лишаються квадратом 2×2 у куті, а чужі заповнюють решту. out — клавіші в зовнішніх кутах, бо посередині квадрата череп. */
    private void block(int cols, int rows, boolean low, boolean out, java.util.function.BiFunction<Integer, Integer, double[]> at) {
        int next = n;
        for (int b = 0; b < rows; b++) for (int a = 0; a < cols; a++) {
            int home = a > 1 || b > 1 ? 9 : (low && n > 2 ? 1 - b : b) * 2 + a;
            double[] p = at.apply(a, b);
            cell(home < n ? home : next < n + m ? next++ : -1, p[0], p[1], out && a == 1, out && b == 1);
        }
    }

    private void vine(double[][] p, double seed) {
        for (int q = 0; q < 3; q++) limb(g, T, p, 5, 3, q, t, seed);
        int w = Math.min(3, T.lw()), h = Math.min(3, T.lh());
        for (int i = 12; i < p.length - 4; i += 17) {
            int z = i % 2 != 0 ? 3 : -3;
            R(T.edge(), p[i][0] + z - 1, p[i][1] + z - 1, w + 2, h + 2);
            R(T.leaf()[i % 3], p[i][0] + z, p[i][1] + z, w, h);
        }
    }

    /** Гілочки ведуть від кожної монети до найближчого сусіда: навички або ближчої монети. */
    private void twigs(double[][] coins, double[][] base, double seed) {
        for (int q = 0; q < 3; q++) for (int j = 0; j < coins.length; j++) {
            double[] p = coins[j], best = null;
            for (double[] b : base) if (best == null || far(b, p) < far(best, p)) best = b;
            for (int i = 0; i < j; i++) if (best == null || far(coins[i], p) < far(best, p)) best = coins[i];
            if (best != null) limb(g, T, curve(best, p, 0), 4, 4, q, t, seed + j);
        }
    }

    private static double far(double[] a, double[] b) { return Math.hypot(a[0] - b[0], a[1] - b[1]); }

    private void coins(double[][] p) { for (int j = 0; j < p.length; j++) spell(j, p[j][0], p[j][1], On.COIN); }

    /** Ряди значків уздовж краю e: середина A, перший ряд на глибині q0, далі через step. */
    private void rows(char e, int[] rows, double A, double q0, double across, double step, On on) {
        for (int r = 0, j = 0; r < rows.length; r++) for (int i = 0; i < rows[r]; i++) {
            double[] p = pt(e, A + Rows.mid(i, rows[r], across), q0 + r * step);
            spell(j++, p[0] + (on == On.PATCH && e == 'R' ? 1 : 0), p[1], on);
        }
    }

    /** Ряди під навичками, які займають len пікселів; біля хотбара місця на п'ять у ряд, угорі три ряди, щоб не діставати до прицілу. */
    private int[] under(char e, double len, double step) {
        return e == 'B' ? Rows.deal(m, 5, 5, 5, 5) : Rows.under(m, len, step, e == 'T' ? 3 : 4);
    }

    private static int most(int[] rows) { int k = 0; for (int r : rows) k = Math.max(k, r); return k; }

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
        if (m > 0) { manyCells(e); return; }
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

    private void manyCells(char e) {
        boolean B = e == 'B', T = e == 'T', r = e == 'R';
        int all = n + m;
        int[] q = B ? Rows.grid(all, Math.max(n, Math.min(all, 3)), Math.max(n, und ? 4 : 5), 1) : Rows.grid(all, Math.max(n, 2), T ? 8 : 7, T ? 2.4 : 2);
        double w = q[0] * 20 + 2, h = q[1] * 20 + 2, x = B ? 297 : T ? 200 - w / 2 : r ? 398 - h : 2, y = B ? 224 - h : T ? 4 + dy : 112 - w / 2;
        if (B || T) R(0xFF000000, x, y, w, h); else R(0xFF000000, x, y, h, w);
        for (int i = 0; i < q[0] * q[1]; i++) {
            int a = 1 + i % q[0] * 20, b = i / q[0] * 20, k = i < all ? i : -1;
            if (B || T) cell(k, x + a, T ? y + 1 + b : 203 - b, false, false); else cell(k, r ? 377 - b : 3 + b, y + a, false, false);
        }
        if (B || T) {
            double by = B ? y - 7 : y + h + 1, L = Math.max(w, 42);
            bar(x + (w - L) / 2, by, L, false);
            text(mana(), x + w / 2, B ? by - 1.5 : by + 12.5, blue());
            skullBox(x + w + 2, B ? 205 : y + 3, 0, 0, MID);
        } else {
            double bx = r ? x - 7 : x + h + 1;
            bar(bx, y, w, true);
            text(num(), bx + 3, y - 2, blue());
            skullBox(r ? 380 : 6, y + w + 2, 0, 0, MID);
        }
    }

    private void manyCorner(boolean L, boolean top) {
        int[] q = Rows.grid(n + m, 2, 5, 1);
        int w = q[0] * 20 + 2, v = q[1] * 20 + 2;
        corner(0xFF000000, L, top, 2, 2, w, v);
        block(q[0], q[1], !top, false, (a, b) -> { double[] p = uv(L, top, 3 + a * 20, 3 + b * 20); return pt(L ? p[0] : p[0] - 19, top ? p[1] : p[1] - 19); });
        double[] b = uv(L, top, 2, v + 3), p = uv(L, top, w + 3, 2);
        bar(L ? b[0] : b[0] - w + 1, top ? b[1] : b[1] - 5, w, false);
        side(mana(), L, top, 3, v + 14, blue());
        skullBox(L ? p[0] : p[0] - 13, top ? p[1] : p[1] - 15, 0, 0, MID);
    }

    private void cornerCells(boolean L, boolean top) {
        if (m > 0) { manyCorner(L, top); return; }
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
            if (m > 0 && und) { up = pt(390, 176); tw.set(tw.size() - 1, curve(pt(399, 214), pt(397, 182), 2)); }
        }
        if (m > 0) { double high = vines(e); if (e == 'B') { tx = pt(396, high - 17); txAl = RIGHT_AL; } }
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

    /** Друга гілка: чужі закляття висять на ній монетами. Повертає верх найвищого ряду. */
    private double vines(char e) {
        List<double[]> p = new ArrayList<>();
        List<double[][]> v = new ArrayList<>();
        double high = 0;
        if (e == 'B') {
            int[] rows = Rows.deal(m, und ? 4 : 5, 5, 5, 5);
            for (int r = 0; r < rows.length; r++) {
                boolean odd = r % 2 != 0;
                double y = high = 176 - r * 17.5, x = (r > 0 || !und ? 390 : 371) - (odd ? 9 : 0);
                for (int i = 0; i < rows[r]; i++) p.add(pt(x - i * 19 + (odd && rows[r] > 4 ? 6 : 0), y));
                if (!odd) v.add(curve(pt(404, y - 14), pt(x - rows[r] * 19 + 12, r + 1 < rows.length ? y - 9 : y), 3));
            }
        } else {
            int[] rows = under(e, n * 23 + (und ? 20 : 0), 19);
            boolean two = rows.length > 1, r0 = e == 'R';
            if (e == 'T') {
                double y = 9 + dy, w = rows[0] * 9.5 + 6, xr = 200 + (n * 23 + (und ? 24 : 8)) / 2.0, x = Math.max(200 + w, xr + 3), low = y + (two ? 49 : 41);
                for (int r = 0; r < rows.length; r++) for (int i = 0; i < rows[r]; i++)
                    p.add(pt(200 + Rows.mid(i, rows[r], 19) + ((rows[0] - rows[r]) % 2 != 0 ? 0 : r % 2 != 0 ? 4.7 : -4.7), y + 41 + r * 17));
                double[][] flat = curve(pt(200 + w - 4, low), pt(200 - w, low), 0);
                for (double[] q : flat) q[1] += Math.sin(q[0] * .09) * 2;
                v.add(join(curve(pt(xr, y), pt(x, y + 38), 6), curve(pt(x, y + 38), pt(200 + w - 4, low), 3), flat));
            } else {
                double x = two ? 335 : 343;
                for (int r = 0; r < rows.length; r++) for (int i = 0; i < rows[r]; i++) p.add(pt(side(r0, 343 - r * 17), 192 - i * 19 - r % 2 * 9.5));
                double[][] up = curve(pt(side(r0, x), 200), pt(side(r0, x), 198 - rows[0] * 19), 0);
                for (double[] q : up) q[0] += Math.sin(q[1] * .09) * 2;
                v.add(join(curve(pt(side(r0, x - 6), 228), pt(side(r0, x), 200), 0), up));
            }
        }
        for (int i = 0; i < v.size(); i++) vine(v.get(i), 40 + i * 9);
        coins(p.toArray(new double[0][]));
        return high;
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
        double[] pos = spread(A, C, Z, 1, 18, 23, n);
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
        double[][] coins = new double[0][];
        double low = A[1] + 12;
        if (m > 0) {        // гроно заповнює місце між гілкою і навичками
            List<double[]> busy = new ArrayList<>();
            double[][] base = new double[n][];
            for (int i = 0; i < n; i++) { base[i] = tr(A, C, Z, pos[i], 18); busy.add(new double[]{base[i][0], base[i][1], 20.5}); }
            for (int i = 0; i <= 150; i += 6) { double[] q = bez(A, C, Z, i / 150.0); busy.add(new double[]{q[0], q[1], 17}); }
            if (und) busy.add(new double[]{11, 9, 18});
            double[][] at = Rows.corner(m, busy, top ? 130 : 95);
            coins = new double[at.length][];
            for (int i = 0; i < at.length; i++) { coins[i] = uv(L, top, at[i][0], at[i][1]); if (at[i][0] < 48) low = Math.max(low, at[i][1] + 15); }
            place(base, L, top);
            twigs(coins, base, 0);
        }
        for (int i = 0; i < n; i++) {
            double[] a = tr(A, C, Z, pos[i], 18), b = tr(A, C, Z, pos[i], 33), p = uv(L, top, a[0], a[1]), k = uv(L, top, b[0], b[1]);
            ball(sk.get(i), Math.round(p[0]), Math.round(p[1]), 10, i, false);
            key(i, k[0], k[1]);
        }
        coins(coins);
        double[] p = uv(L, top, 11, 9), k = uv(L, top, 9, 20);
        skullOrb(p[0], p[1], k[0], k[1] + 2, MID);
        side(mana(), L, top, 3, low, light());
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

    /** count місць на кривій так, щоб на відстані off від неї між сусідами був рівний крок. */
    private static double[] spread(double[] a, double[] c, double[] z, int sign, double off, double step, int count) {
        double[] len = new double[201], o = new double[count];
        double[] was = tr(a, c, z, 0, off * sign);
        for (int i = 1; i <= 200; i++) {
            double[] p = tr(a, c, z, i / 200.0, off * sign);
            len[i] = len[i - 1] + Math.hypot(p[0] - was[0], p[1] - was[1]);
            was = p;
        }
        for (int i = 0; i < count; i++) {
            double x = len[200] / 2 + Rows.mid(i, count, step);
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
        if (m > 0) {
            int[] box = switch (e) { case 'B' -> new int[]{304, 60, 389, 214}; case 'T' -> new int[]{110, 10 + (int) dy, 290, 180}; default -> new int[]{10, 20, 389, 205}; };
            double z = Math.toRadians((a0 + a1) / 2);
            bunch(X, Y, 1, 1, A, u, box, Math.cos(z), Math.sin(z), e == 'B' ? 0 : .12);
        }
        globe(X, Y, 1, 1, A);
        skullOrb(u[0], u[1], ut[0], ut[1], al);
    }

    private void cornerOrb(boolean L, boolean top) {
        double[] o = uv(L, top, 28, 26), A = new double[n], p = uv(L, top, 8, 53), k = uv(L, top, 8, 64);
        for (int i = 0; i < n; i++) A[i] = Math.toRadians(218 + (i - (n - 1) / 2.0) * 33.4);
        if (m > 0) {
            int lo = 10, hi = top ? 125 : 99;
            bunch(o[0], o[1], L ? -1 : 1, top ? -1 : 1, A, p, new int[]{L ? lo : 399 - hi, top ? 10 : 64, L ? hi : 399 - lo, top ? 160 : 214}, 0, 0, 0);
        }
        globe(o[0], o[1], L ? -1 : 1, top ? -1 : 1, A);
        skullOrb(p[0], p[1], k[0], k[1] + 2.5, MID);
    }

    /** Монети туляться одна до одної навколо кулі й навичок. */
    private void bunch(double X, double Y, int sx, int sy, double[] A, double[] dead, int[] box, double ax, double ay, double lean) {
        List<double[]> busy = new ArrayList<>(List.of(new double[]{X, Y, 34}));
        double[][] base = new double[Math.max(1, n)][];
        base[0] = pt(X, Y);
        for (int i = 0; i < n; i++) { base[i] = ray(X, Y, Math.atan2(sy * Math.sin(A[i]), sx * Math.cos(A[i])), 37); busy.add(new double[]{base[i][0], base[i][1], 19}); }
        if (und) busy.add(new double[]{dead[0], dead[1], 17.5});
        double[][] p = Rows.around(m, busy, box, X, Y, ax, ay, lean);
        twigs(p, base, 30);
        coins(p);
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
        if (s.on || s.picked) { int q = s.on ? WHITE : GOLD; R(q, x - 9, y - 9, 18, 1); R(q, x - 9, y + 8, 18, 1); R(q, x - 9, y - 9, 1, 18); R(q, x + 8, y - 9, 1, 18); }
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
        double st = vert ? 21 : 17;
        int[] rows = under(e, n * st + (und ? 15 : 0), 18);
        double wide = m > 0 ? most(rows) * 9 : 0, first = B ? 32 : e == 'T' ? 33 : 30, A = B ? 296 + Math.max(Math.max(n * 8.5, 20), wide) : e == 'T' ? 200 : 110,
                L = Math.max(Math.max(n * st / 2 + (vert ? 0 : 1), 14), wide), d0 = m > 0 ? first + rows.length * 18 - 7 : B ? 25 : e == 'T' ? 26 : 22, S = new double[]{0, 3, 4, 5, 6}[n], f = -.97 + 1.94 * full();
        if (m > 0) rows(e, rows, A, first, 18, 18, On.TILE);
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
            if (this.m > 0) skullTime(x + .5, y + 9, MID); else if (vert) skullTime(x + (e == 'R' ? -10 : 10), y + 2.5, e == 'R' ? RIGHT_AL : LEFT_AL); else skullTime(x + 3, y + (B ? -8.5 : 15), MID);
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
        if (m > 0) {        // нижче двох рядів починаються серця, тож решта стає над прицілом
            int low = m > 9 ? 8 : m;
            for (int j = 0; j < m; j++) spell(j, X + 1 + (j < low ? Rows.mid(j, low, 18) : Rows.mid(j - low, m - low, 18)), j < low ? Y + 50 : Y - 36, On.TILE);
        }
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

    /** Плитки заповнюють чверть кола: що ближче до кута, то раніше. Унизу вона витягується вгору, щоб не зачепити хотбар. */
    private void manyArc(boolean L, boolean top) {
        int all = n + m + (und ? 1 : 0);
        List<double[]> free = new ArrayList<>();
        for (int a = 0; a < 7; a++) for (int b = 0; b < 7; b++) free.add(pt(11 + a * 18, (top ? 11 : 15) + b * 20));
        double k = 1, rad;
        while (true) {
            double tall = k;
            ToDoubleFunction<double[]> far = p -> Math.hypot(p[0] + 8, (p[1] + (top ? 10 : 8)) / tall);
            free.sort(Comparator.comparingDouble(far).thenComparingDouble(p -> p[1]));
            rad = Math.ceil(far.applyAsDouble(free.get(all - 1))) + 3;
            if (top || rad <= 101) break;
            k += .1;
        }
        for (double q = -1; q <= 3; q += .5) quarter(L, top, 0xFF000000, rad + q, rad * k + q, 1);
        for (double q = 0; q <= 2; q += .5) quarter(L, top, hot() ? 0xFF8A1F1F : 0xFF1A2A48, rad + q, rad * k + q, 1);
        for (double q = 0; q <= 2; q += .5) quarter(L, top, q == 2 ? 0xFFA9D8FF : BLUE, rad + q, rad * k + q, full());
        List<double[]> own = new ArrayList<>(free.subList(0, n));
        own.sort(Comparator.<double[]>comparingDouble(p -> top ? p[1] : -p[1]).thenComparingDouble(p -> p[0]));
        for (int i = 0; i < n; i++) { double[] p = uv(L, top, own.get(i)[0], own.get(i)[1]); tile(i, p[0], p[1]); }
        for (int j = 0; j < m; j++) { double[] p = uv(L, top, free.get(n + j)[0], free.get(n + j)[1]); spell(j, p[0], p[1], On.TILE); }
        if (und) { double[] p = uv(L, top, free.get(all - 1)[0], free.get(all - 1)[1]); skullTile(p[0], p[1]); skullTime(p[0] + .5, p[1] + 9, MID); }
        double[] q = uv(L, top, (rad + 7) * .72, (rad * k + 7) * .72);
        text(mana(), q[0], q[1] + 2.5, blue(), L ? LEFT_AL : RIGHT_AL);
        g.alpha = 1;
    }

    private void cornerArc(boolean L, boolean top) {
        rest(.45);
        if (m > 0) { manyArc(L, top); return; }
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
        for (double q = -1; q <= 3; q += .5) quarter(L, top, 0xFF000000, rad + q, rad + q, 1);
        for (double q = 0; q <= 2; q += .5) quarter(L, top, hot() ? 0xFF8A1F1F : 0xFF1A2A48, rad + q, rad + q, 1);
        for (double q = 0; q <= 2; q += .5) quarter(L, top, q == 2 ? 0xFFA9D8FF : BLUE, rad + q, rad + q, full());
        for (int i = 0; i < n; i++) { double[] p = uv(L, top, cells[i][0], cells[i][1]); tile(i, p[0], p[1]); }
        double[] m = uv(L, top, (rad + 7) * .72, (rad + 7) * .72);
        text(mana(), m[0], m[1] + 2.5, blue(), L ? LEFT_AL : RIGHT_AL);
        if (und) { double[] p = uv(L, top, U[0], U[1]); skullTile(p[0], p[1]); skullTime(p[0], p[1] + (top ? 14 : -8), MID); }
        g.alpha = 1;
    }

    /** Чверть кола навколо кута; мана росте від нижнього кінця. */
    private void quarter(boolean L, boolean top, int color, double r, double tall, double f) {
        double lx = -9, ly = -9;
        double steps = m > 0 ? 600 : 420;
        for (int i = 0; i <= steps * f; i++) {
            double a = i / steps * Math.PI / 2, b = top ? Math.PI / 2 - a : a;
            double[] p = uv(L, top, Math.cos(b) * r, Math.sin(b) * tall);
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
        rhomb(s.on ? WHITE : s.picked ? GOLD : md == 0 ? tone(c, .6) : md == 1 ? 0xFF5C5460 : 0xFF4D5F8C, x, y, r + 1);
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
        tag(s, x - 8, y - 5);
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
                A = B ? 294 + (m > 0 ? Math.max(w, 50) : w) : e == 'T' ? 200 : 112;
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
        double[][] net = m > 0 ? net(e, B ? 26 : 27, w, D, A) : new double[0][];
        for (int i = 0; i < n; i++) {
            double q = (i - (n - 1) / 2.0) * (B ? 26 : 27) / w, a = A + q * w, d0 = D * (1 - q * q);
            double[] z = pt(e, a + (B ? 0 : Math.sin(t * 1.4 + i * 2) * .8), d0 + 17), k = pt(e, a, d0 + 32.5);
            thread(pt(e, a, d0 + 4), z);
            gem(sk.get(i), Math.round(z[0]), Math.round(z[1]));
            key(i, k[0], k[1]);
        }
        coins(net);
        // мана й череп лежать усередині намиста
        boolean cd = d.undying > 0;
        double[] m = pt(e, A + (und ? V ? -9 : cd ? -16 : -9 : 0), V ? 9 : 6);
        text(V ? num() : mana(), m[0], m[1] + 2.5, light());
        double[] z = pt(e, A + (V ? 6 : cd ? 16 : 23), V ? 9 : 8), k = pt(e, A + (V ? 19 : 30), V ? 8 : 5);
        skullOrb(Math.round(z[0]), Math.round(z[1]), k[0], k[1] + 2, MID);
    }

    /** Монети сплетені під самоцвітами: ряд у проміжках, ряд під ними. Малює нитки й повертає місця монет. */
    private double[][] net(char e, double step, double w, double D, double A) {
        double lim = e == 'B' ? 40 : Math.max(n * step / 2, 41);
        List<double[]> p = new ArrayList<>();       // {уздовж, углиб, ряд}
        for (int r = 0; p.size() < m; r++) {
            List<Double> all = new ArrayList<>();
            for (int a = -6; a <= 6; a++) { double z = (a + ((n + r) % 2 == 0 ? 0 : .5)) * step; if (Math.abs(z) <= lim + .1) all.add(z); }
            int k = Math.min(m - p.size(), all.size()), from = all.size() - k >> 1;
            for (double z : all.subList(from, from + k)) {
                double y = 0;
                for (double[] o : p) {
                    if (o[2] == r - 1 && Math.abs(Math.abs(o[0] - z) - step / 2) < 1) y = Math.max(y, o[1] + 13);
                    if (o[2] == r - 2 && Math.abs(o[0] - z) < 1) y = Math.max(y, o[1] + 19);
                }
                for (int i = 0; i < n; i++) {
                    double a = Rows.mid(i, n, step), low = D * (1 - a * a / (w * w)) + 17;
                    if (r == 0 && Math.abs(Math.abs(a - z) - step / 2) < 1) y = Math.max(y, low + 14);
                    if (r == 1 && Math.abs(a - z) < 1) y = Math.max(y, low + 23);
                }
                p.add(new double[]{z, y > 0 ? y : D + 31, r});
            }
        }
        double[][] at = new double[m][];
        for (int j = 0; j < m; j++) { double[] q = pt(e, A + p.get(j)[0], p.get(j)[1]); at[j] = pt(Math.round(q[0]), Math.round(q[1])); }
        for (int j = 0; j < m; j++) {
            double[] a = p.get(j);
            for (int i = 0; i < j; i++) if (p.get(i)[2] == a[2] - 1 && Math.abs(Math.abs(p.get(i)[0] - a[0]) - step / 2) < 1) tie(at[j], at[i]);
            if (a[2] == 0) for (int i = 0; i < n; i++) {
                double z = Rows.mid(i, n, step);
                if (Math.abs(Math.abs(z - a[0]) - step / 2) < 1) tie(at[j], pt(e, A + z, D * (1 - z * z / (w * w)) + 17));
            }
        }
        return at;
    }

    private void tie(double[] a, double[] b) { for (double[] p : curve(a, b, 0)) { R(0xFF000000, p[0] - 1, p[1] - 1, 3, 3); R(T.hi(), p[0], p[1], 1, 1); } }

    /** У куті монети нанизані на зовнішні нитки, рівнобіжні намисту. */
    private double[][] strands(double[] A, double[] C, double[] Z, boolean L, boolean top) {
        double[] off = {38, 56, 74};
        int[] caps = new int[3];
        for (int r = 0; r < 3; r++) {
            double len = 0;
            for (int i = 1; i <= 50; i++) len += far(tr(A, C, Z, i / 50.0, -off[r]), tr(A, C, Z, (i - 1) / 50.0, -off[r]));
            caps[r] = Math.max(1, (int) Math.floor(len / 19 + .55));
        }
        int[] rows = Rows.deal(m, caps);
        List<double[]> out = new ArrayList<>();
        for (int r = 0; r < rows.length; r++) {
            double[] q = spread(A, C, Z, -1, off[r], 19, rows[r]);
            double a = q[0], b = q[q.length - 1];
            double[][] p = new double[161][];
            for (int i = 0; i <= 160; i++) p[i] = tr(A, C, Z, a + (b - a) * i / 160, -off[r]);
            place(p, L, top);
            string(p);
            for (double z : new double[]{a, b}) { double[][] h = {tr(A, C, Z, z, 20 - off[r]), tr(A, C, Z, z, -off[r])}; place(h, L, top); thread(h[0], h[1]); }
            for (double z : q) out.add(tr(A, C, Z, z, -off[r]));
        }
        double[][] at = out.toArray(new double[0][]);
        place(at, L, top);
        return at;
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
        double[] pos = spread(A, C, Z, -1, 17, 26, n);
        double[][] coins = m > 0 ? strands(A, C, Z, L, top) : new double[0][];
        for (int i = 0; i < n; i++) {
            double[] o = bez(A, C, Z, pos[i]), m = tr(A, C, Z, pos[i], -1);
            m[0] -= o[0]; m[1] -= o[1];
            double w = Math.sin(t * 1.4 + i) * .8;
            double[] z = uv(L, top, o[0] + m[0] * 17 + w * m[1], o[1] + m[1] * 17), k = uv(L, top, o[0] + m[0] * 32.5, o[1] + m[1] * 32.5);
            thread(uv(L, top, o[0] + m[0] * 4, o[1] + m[1] * 4), z);
            gem(sk.get(i), Math.round(z[0]), Math.round(z[1]));
            key(i, k[0], k[1]);
        }
        coins(coins);
        side(mana(), L, top, 3, 7, light());
        double[] u = uv(L, top, 10, 23);
        skullOrb(u[0], u[1], u[0] + (L ? 10 : -10), u[1] + 2.5, L ? LEFT_AL : RIGHT_AL);
    }

    // ── 6: вишиванка ───────────────────────────────────────────────────────

    private static final int CLOTH = 0xFFE9E0CF, WEFT = 0xFFDED3BF, INK = 0xFF241A22, BARE = 0xFFC4B8A2;

    private void stitch(Skill s, double x, double y, int red) {
        int md = mode(s);
        x += shake(s);
        if (s.picked) rhomb(GOLD, x, y, 12);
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
        tag(s, x - 7.5, y - 4);
    }

    private void cloth(char e) {
        int[] rows = under(e, n * 24 + 6, 19);
        int h = 30, L = Math.max(n * 24 + 8, m > 0 ? most(rows) * 19 + 7 : 0), deep = m > 0 ? h + rows.length * 19 + 2 : h, red = tone(c, -.18);
        boolean vert = e == 'R' || e == 'L';
        double A = e == 'B' ? 400 - L : (e == 'T' ? 200 : 112) - L / 2.0;
        along(e, 0xFF000000, A, -1, 0, L + 2, deep + 1);
        along(e, CLOTH, A, 0, 0, L, deep);
        for (int i = 0; i < L; i += 2) along(e, WEFT, A, i, 0, 1, deep);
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
        for (int q = 1; q < deep - 1; q += 3) { along(e, CLOTH, A, L + 1, q, 3, 1); along(e, CLOTH, A, -4, q, 3, 1); }
        if (m > 0) rows(e, rows, A + L / 2.0, h + 9, 19, 19, On.PATCH);
        for (int i = 0; i < n; i++) {
            double a = (L - n * 24) / 2.0 + 12 + (vert ? n - 1 - i : i) * 24;
            double[] p = pt(e, A + a, 15), k = pt(e, A + a, h + 6);
            stitch(sk.get(i), Math.round(p[0]), Math.round(p[1]), red);
            if (i < n - 1) {
                double[] u = pt(e, A + a + (vert ? -12 : 12), 15);
                for (int[] q : KNOT) R(INK, u[0] + q[0], u[1] + q[1], 1, 1);
            }
            key(i, k[0], k[1]);
        }
        if (e == 'T') { text(mana(), A - 7, 17.5 + dy, light(), RIGHT_AL); skullBox(A + L + 7, 7 + dy, A + L + 24, 17.5 + dy, LEFT_AL); }
        else if (e == 'B') { text(mana(), A + 2, (m > 0 ? 192 : 181) - deep + h, light(), LEFT_AL); skullBox(384, 168 - deep + h + (m > 0 ? 7 : 0), 381, 178.5, RIGHT_AL); }
        else {
            boolean r = e == 'R';
            text(mana(), r ? 397 : 3, A + L + 12, light(), r ? RIGHT_AL : LEFT_AL);
            skullBox(r ? 384 : 2, A - 22, r ? 381 : 19, A - 11.5, r ? RIGHT_AL : LEFT_AL);
        }
    }

    private static final int[][] KNOT = {{0, -3}, {-1, -2}, {1, -2}, {0, -1}, {0, 1}, {-1, 2}, {1, 2}, {0, 3}, {-2, 0}, {2, 0}},
            STAR = {{0, 0}, {0, -3}, {0, 3}, {-3, 0}, {3, 0}, {-2, -2}, {2, -2}, {-2, 2}, {2, 2}, {0, -6}, {0, 6}, {-6, 0}, {6, 0}, {-4, -4}, {4, -4}, {-4, 4}, {4, 4}};

    /** Найменша хустка, на якій вміщаються чужі закляття: клаптики всередині кута й на вільних кінцях плечей. Повертає ширину й висоту. */
    private int[] kerchief(int lh, int lv, boolean top, List<double[]> spots) {
        int w = 0, v = 0;
        double min = Double.MAX_VALUE;
        for (int a = 1; a < 6; a++) for (int b = 1; b < 7; b++) {
            int x = Math.max(lh, 33 + a * 19), y = Math.max(lv, 33 + b * 19);
            double cost = x * y + Math.abs(x - y) * 8;
            if ((x - 33) / 19 * ((y - 33) / 19) + (x - lh) / 19 + (y - lv) / 19 < m || !top && x > 105 || cost >= min) continue;
            min = cost; w = x; v = y;
        }
        int a = (w - 33) / 19, b = (v - 33) / 19;
        for (int q = 0; q < a + b; q++) for (int i = Math.max(0, q - b + 1); i < a && i <= q; i++)
            spots.add(pt(41 + i * 19 + (w - 33 - a * 19) / 2.0, 41 + (q - i) * 19 + (v - 33 - b * 19) / 2.0));
        for (int i = 0; i < (w - lh) / 19; i++) spots.add(pt(lh + 10 + i * 19, 15));
        for (int i = 0; i < (v - lv) / 19; i++) spots.add(pt(15, lv + 10 + i * 19));
        return new int[]{w, v};
    }

    private void cornerCloth(boolean L, boolean top) {
        int h = 30, lv = n > 2 ? 78 : n > 1 ? 54 : 30, lh = n > 3 ? 78 : 54, red = tone(c, -.18);
        List<double[]> spots = new ArrayList<>();
        if (m > 0) { int[] size = kerchief(lh, lv, top, spots); lh = size[0]; lv = size[1]; }
        int wide = m > 0 ? lv : h, tall = m > 0 ? lh : h;       // з чужими закляттями вишиванка стає суцільною хусткою
        corner(0xFF000000, L, top, 0, 0, tall + 1, lv + 1); corner(0xFF000000, L, top, 0, 0, lh + 1, wide + 1);
        corner(CLOTH, L, top, 0, 0, tall, lv); corner(CLOTH, L, top, 0, 0, lh, wide);
        for (int i = 0; i < lv; i += 2) corner(WEFT, L, top, 0, i, i < wide ? lh : h, 1);
        for (int q = 1; q < tall - 1; q += 3) corner(CLOTH, L, top, q, lv + 1, 1, 3);
        for (int q = 1; q < wide - 1; q += 3) corner(CLOTH, L, top, lh + 1, q, 3, 1);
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
        for (int j = 0; j < m; j++) { double[] q = uv(L, top, spots.get(j)[0], spots.get(j)[1]); spell(j, q[0], q[1], On.PATCH); }
        double[] p = uv(L, top, 15, 15);
        if (und) skullBox(p[0] - 7, p[1] - (m > 0 ? 8 : top ? 10 : 6), p[0], p[1] + (top ? 12.5 : -8), MID);
        else for (int i = 0; i < STAR.length; i++) R(i % 2 != 0 ? INK : red, p[0] + STAR[i][0] - 1, p[1] + STAR[i][1] - 1, 2, 2);
        side(mana(), L, top, 3, lv + 11, light());
    }

    // ── 7: тонка лінія ─────────────────────────────────────────────────────

    /** cor: T чи B, якщо лінія стоїть у верхньому чи нижньому куті, інакше пробіл. */
    private void line(char e, char cor) {
        boolean vert = e == 'R' || e == 'L', r = e == 'R';
        int[] rows = under(e, n * 20 + (und ? 16 : 0), 19);
        double L = Math.max(Math.max(n * 20, 24) + (und ? 16 : 0), m > 0 ? most(rows) * 19 : 0), A = cor == 'T' ? 2 : cor == 'B' ? 223 - L : e == 'B' ? 397 - L : (e == 'T' ? 200 : 112) - L / 2, f = Math.round(L * full());
        along(e, 0xFF000000, A, -1, 0, L + 2, 4);
        along(e, hot() ? 0xFF8A1F1F : 0xFF1A2A48, A, 0, 1, L, 2);
        along(e, BLUE, A, vert ? L - f : 0, 1, f, 2);
        if (f > 0) along(e, WHITE, A, vert ? L - f : f - 1, 1, 1, 2);
        for (int q = 0, j = 0; m > 0 && q < rows.length; q++) for (int i = 0; i < rows[q]; i++) { double[] p = pt(e, A + 9 + i * 19, 31 + q * 19); spell(j++, p[0], p[1], On.BARE); }
        for (int i = 0; i < n; i++) {
            Skill s = sk.get(i);
            int md = mode(s);
            double[] p = pt(e, A + 10 + i * 20, 13), k = pt(e, A + 10 + i * 20, 23);
            double x = Math.round(p[0] + shake(s)), y = Math.round(p[1]);
            if (s.picked) { disc(g, GOLD, x, y, 9); disc(g, 0xFF14101A, x, y, 8); }
            if (s.on) disc(g, tone(c, -.2), x, y, 8);
            ico(s, x, y, md);
            if (md == 1) cool(s, x + .5, y + 3.5);
            if (md == 2) drop(x + 5, y + 2);
            flash(s, () -> { if (mirror) flip(x, () -> icon(g, s.icon, x - 6, y - 6, WHITE)); else icon(g, s.icon, x - 6, y - 6, WHITE); });
            tag(s, x - 6.5, y - 3.5);
            key(i, k[0], k[1]);
        }
        if (und) {
            double[] p = pt(e, A + L - 7, 12), k = pt(e, A + L - 7, vert ? 21 : 24);
            skull(Math.round(p[0]), Math.round(p[1]));
            if (m > 0) skullTime(Math.round(p[0]) + .5, Math.round(p[1]) + 9, MID); else skullTime(k[0] + (r ? 3 : 0), k[1] + 2.5, r ? RIGHT_AL : e == 'L' ? LEFT_AL : MID);
        }
        if (vert) text(num(), r ? 397 : 3, cor == 'T' ? A + L + 10 : A - 4, blue(), r ? RIGHT_AL : LEFT_AL);
        else if (e == 'T') text(num(), A - 4, 6 + dy, blue(), RIGHT_AL);
        else if (m > 0) text(num(), A - 1, 224, blue(), RIGHT_AL);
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
        int s = right ? -1 : 1;
        // перші чужі закляття стають між навичками, решта короною навколо
        int[][] gap = {{s, -1}, {-s, -1}, {-s, 1}, {s, 1}};
        int near = Math.min(m, und ? 3 : 4), rest = m - near;
        double step = rest > 12 ? 360.0 / Math.max(rest, 14) : 23;
        for (int j = 0; j < near; j++) spell(j, X + gap[j][0] * 21, Y + gap[j][1] * 21, On.COIN);
        for (int j = 0; j < rest; j++) { double a = Math.toRadians(Rows.mid(j, rest, step) - 90); spell(near + j, X + Math.cos(a) * 48, Y + Math.sin(a) * 48, On.COIN); }
        skullOrb(X + s * 21, Y + 21, X + s * 30, Y + 25, right ? RIGHT_AL : LEFT_AL);
    }

    // ── 9: віконце ─────────────────────────────────────────────────────────

    private void window() {
        int rows = n + (und ? 1 : 0);
        Races.Node dead = d.race.node("undying");
        String last = und && dead != null ? dead.name() : "";
        double most = wide.applyAsDouble(last);
        for (int i = 0; i < n; i++) most = Math.max(most, wide.applyAsDouble(sk.get(i).name));
        double other = 0;
        for (int j = 0; j < m; j++) other = Math.max(other, wide.applyAsDouble(fr.get(j).name));
        double w = Math.max(Math.max(m > 0 ? 116 : 98, Math.ceil(most) + 48), m > 0 ? Math.ceil(other) + 34 : 0), list = 19 + rows * 13;
        int cols = (int) (w - 6) / 18;
        double h = m > 0 ? list + 16 + Math.ceil((double) m / cols) * 18 : list, x = Math.round(200 - w / 2), y = Math.round(112 - h / 2);
        R(0xFF000000, x - 1, y, w + 2, h); R(0xFF000000, x, y - 1, w, h + 2);
        R(tone(c, -.45), x, y, w, h); R(tone(c, -.86), x + 1, y + 1, w - 2, h - 2);
        for (int i = 0; i < 4; i++) {
            double a = i % 2 == 0 ? x - 1 : x + w - 3, b = i < 2 ? y - 1 : y + h - 3;
            R(T.edge(), a - 1, b - 1, 6, 6); R(T.leaf()[i % 3], a, b, 4, 4);
        }
        bar(x + 5, y + 5, w - 46, false);
        text(mana(), x + w - 5, y + 10.5, blue(), RIGHT_AL);
        if (m > 0) spells(x, y + list - 1, w, cols);
        for (int i = 0; i < n; i++) {
            Skill s = sk.get(i);
            int md = mode(s);
            double Y = y + 17 + i * 13;
            if (s.on) R(tone(c, -.4), x + 2, Y - 1, w - 4, 13);
            if (s.picked) { R(GOLD, x + 2, Y - 1, w - 4, 13); R(tone(c, -.86), x + 3, Y, w - 6, 11); }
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

    /** Чужі закляття у віконці: назва вибраного й сітка під нею. */
    private void spells(double x, double y, double w, int cols) {
        R(tone(c, -.45), x + 4, y, w - 8, 1);
        if (pick >= 0 && pick < m) {
            Skill s = fr.get(pick);
            int md = mode(s);
            R(GOLD, x + 5, y + 5, 3, 3);
            text(s.name, x + 11, y + 9.5, md != 0 ? 0xFFA59CAA : 0xFFFFE9A0, LEFT_AL);
            if (md == 1) text(secs(s.left), x + w - 5, y + 9.5, KEY, RIGHT_AL); else if (md == 2) drop(x + w - 9, y + 4); else R(0xFF7DDC3C, x + w - 9, y + 5, 4, 4);
        }
        double x0 = x + Math.floor((w - cols * 18) / 2) + 9;
        for (int j = 0; j < m; j++) spell(j, x0 + j % cols * 18, y + 22 + j / cols * 18, On.BARE);
    }

    // ── 10: квадрат ────────────────────────────────────────────────────────

    private void square(boolean right) {
        if (m > 0) {
            int[] q = Rows.grid(n + m, 2, 5, 1);
            int w = q[0] * 20 + 2, h = q[1] * 20 + 2;
            double x = Math.round(200 - (w + 8) / 2.0 + (right ? 8 : 0)), y = Math.round(112 - (h + 10) / 2.0);
            R(0xFF000000, x, y, w, h);
            block(q[0], q[1], false, und, (a, b) -> pt(x + 1 + a * 20, y + 1 + b * 20));
            bar(right ? x - 8 : x + w + 2, y, h, true);
            text(mana(), x + w / 2.0, y + h + 8, blue());
            skullOrb(x + 21, y + 21, 0, 0, MID);
            return;
        }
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
