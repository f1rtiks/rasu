package ua.rasy.client.gfx;

import java.util.*;
import java.util.function.ToDoubleFunction;
import ua.rasy.client.gfx.Races.Race;

import static ua.rasy.client.gfx.Art.*;

/** Оверлей квесту: назва, кроки, відлік і підказка, що робити. Малюється біля верху полотна, притиснутий до свого боку. */
public final class QuestHud extends Board {
    public static final int W = 200, H = 180, COUNT = 3;
    private static final int TOP = 6, BLACK = 0xFF000000, OLD = 0xFFB9A4AA;
    /** Стрілки 7×7: угору і вгору праворуч; решта — повороти. */
    private static final String[] UP = {"...#...", "..###..", ".#####.", "...#...", "...#...", "...#...", "......."}, SLANT = {".......", "..####.", "...###.", "..####.", ".###.#.", ".##....", "......."};

    public static final class Step {
        public String name = "";
        public int have, need = 1;
        public boolean percent;
        /** Плавне значення для смужки й згасання спалаху виконаного кроку. */
        public double shown, flash;
        /** Здоров'я підопічного: лише показник, а не крок. */
        boolean health() { return need == 0; }
        boolean done() { return !health() && have >= need; }
        String count() { return health() ? have + "%" : percent ? 100 - have + "%" : need == 1 ? "" : Math.round(shown) + "/" + need; }
    }

    public enum Kind { SELL, POOR, ON, INFO }

    public static final class Data {
        public Race race = Races.ALL[0];
        public String name = "", time = "", hint = "";
        public final List<Step> steps = new ArrayList<>();
        /** Секунди до кінця відліку, -1 — його немає. */
        public int left = -1;
        /** Напрям до мети: 0..7 за годинниковою стрілкою від «прямо», -1 — стрілки немає. */
        public int arrow = -1;
        /** Відстань до мети, поки є лінія; окремо її пише лише орб, у якого підказка ховається. */
        public String far = "";
        /** Рядок про лінію до мети й чим він є: кнопка, кнопка без досвіду, куплено, просто пояснення. */
        public String offer = "";
        public Kind kind = Kind.INFO;
        /** Скільки кнопку вже утримують, 0..1. */
        public double fill;
        /** Клавішу дотримали, сервер шукає місце. */
        public boolean busy;
        /** Наскільки висунута підказка 0..1. */
        public double open = 1;
        double part() { return steps.stream().filter(s -> !s.health()).mapToDouble(s -> c1(s.shown / s.need)).average().orElse(1); }
    }

    private final Px scene = new Px(W, H), back = new Px(400, 225);
    private final String todo;
    private double drawn = -9;
    private Data d;
    private int c;
    private double t;
    private Theme T;
    private boolean right;

    public QuestHud(Px g, ToDoubleFunction<String> wide, String todo) { super(g, wide); this.todo = todo; }

    public void paint(Data data, int v, boolean right, double time) {
        d = data; c = d.race.color; T = d.race.theme; t = time; this.right = right;
        g.reset().clear();
        labels.clear();
        switch (v) { case 1 -> window(); case 2 -> branch(); default -> ball(); }
        g.reset();
    }

    private String clock() { return d.left < 0 ? "" : d.left / 60 + ":" + (d.left % 60 < 10 ? "0" : "") + d.left % 60; }

    // ── 1. Віконце ─────────────────────────────────────────────────────────

    private void window() {
        int w = 128, n = d.steps.size(), x = right ? W - w - 7 : 7, y = TOP, al = right ? RIGHT : LEFT, far = -al;
        boolean clock = d.left >= 0;
        int h = 20 + n * 9 + (clock ? 9 : 0) + (n > 0 || clock ? 4 : 0);
        List<String> hint = wrap(d.hint, w - 20);
        if (d.open > 0 && !hint.isEmpty()) tray(hint, x + 5, y + h, w - 10);
        R(BLACK, x + 1, y - 1, w - 2, h + 2); R(BLACK, x - 1, y + 1, w + 2, h - 2); R(BLACK, x, y, w, h);
        R(tone(c, -.15), x + 1, y, w - 2, h); R(tone(c, -.15), x, y + 1, w, h - 2);
        backdrop();
        g.img(scene, 0, 0, w - 2, h - 2, x + 1, y + 1, w - 2, h - 2);
        R(tone(c, .45), x + 3, y, w - 6, 1);
        text(cut(d.name, w - (d.arrow < 0 ? 25 : 37)), side(x, w, 21), y + 9, GOLD, al);
        if (d.arrow >= 0) arrow(right ? x + 5 : x + w - 12, y + 3);
        bar(right ? x + 6 : x + 21, y + 13, w - 27);
        for (int i = 0; i < n; i++) {
            Step s = d.steps.get(i);
            int Y = y + 20 + i * 9;
            box(right ? x + w - 11 : x + 6, Y, s);
            text(cut(s.name, w - 25 - width(s.count())), side(x, w, 15), Y + 5, s.done() ? OLD : WHITE, al);
            text(s.count(), side(x, w, w - 6), Y + 5, s.done() ? OLD : tone(c, .6), far);
        }
        if (clock) { int Y = y + 20 + n * 9; text(d.time, side(x, w, 15), Y + 5, 0xFFC9B6BC, al); text(clock(), side(x, w, w - 6), Y + 5, GOLD, far); }
        double[][] a = join(curve(pt(side(x, w, 0), y + h - 5), pt(side(x, w, 0), y + h * .4), 0), curve(pt(side(x, w, 0), y + h * .4), pt(side(x, w, 1), y), 0), curve(pt(side(x, w, 1), y), pt(side(x, w, 30), y - 1), -1)),
                b = curve(pt(side(x, w, w - 34), y + h), pt(side(x, w, w - 8), y + h), 1);
        for (int q = 0; q < 3; q++) { limb(g, T, a, 3, 1, q, t, 0); limb(g, T, b, 3, 1, q, t, 4); }
        double[] at = {.3, .62, .95};
        for (int i = 0; i < 3; i++) { small(a, at[i], i); small(b, at[i], i + 1); }
        sign(right ? x + w - 9 : x + 9, y + 9, 8);
    }

    private double side(int x, int w, double u) { return right ? x + w - u : x + u; }

    private void small(double[][] p, double part, int i) { double[] q = p[(int) (part * (p.length - 1))]; R(T.edge(), q[0] - 1, q[1] - 4, 5, 4); R(T.leaf()[i % 3], q[0], q[1] - 3, 3, 2); }

    /** Підказка висувається з-під віконця. */
    private void tray(List<String> hint, int x, int y, int w) {
        int all = 13 + hint.size() * 7, h = all + offerH(w - 12), s = (int) Math.round((h + 1) * d.open) - h, tx = right ? x + w - 6 : x + 6, al = right ? RIGHT : LEFT;
        R(BLACK, x, y, w, Math.max(0, s + h + 1));
        R(tone(c, -.84), x + 1, y, w - 2, Math.max(0, s + h));
        R(GOLD, right ? x + w - 3 : x + 1, y + 1, 2, Math.max(0, s + h - 1));
        if (d.open < .7) return;
        double was = g.alpha;
        g.alpha = c1((d.open - .7) / .3);
        text(todo, tx, y + s + 8, GOLD, al);
        for (int i = 0; i < hint.size(); i++) text(hint.get(i), tx, y + s + 15 + i * 7, WHITE, al);
        offer(x + 6, y + s + all - 1, w - 12);
        g.alpha = was;
    }

    /** Висота рядка про лінію разом із проміжком. */
    private int offerH(int w) { return d.offer.isEmpty() ? 0 : d.kind == Kind.SELL || d.kind == Kind.POOR ? 14 : 2 + wrap(d.offer, w).size() * 7; }

    /** Кнопка купівлі, яка наповнюється, поки тримають клавішу, або рядок пояснення. */
    private void offer(double x, double y, int w) {
        if (d.offer.isEmpty()) return;
        if (d.kind == Kind.ON || d.kind == Kind.INFO) {
            List<String> l = wrap(d.offer, w);
            for (int i = 0; i < l.size(); i++) text(l.get(i), right ? x + w : x, y + 7 + i * 7, d.kind == Kind.ON ? 0xFF9BE36A : 0xFFB4ADB8, right ? RIGHT : LEFT);
            return;
        }
        boolean live = d.kind == Kind.SELL;
        R(BLACK, x - 1, y, w + 2, 12); R(live ? 0xFF56505C : 0xFF3A363E, x, y + 1, w, 10); R(live ? 0xFF38343C : 0xFF26232A, x + 1, y + 2, w - 1, 9);
        int f = (int) Math.round(w * c1(d.fill));
        if (f > 0) { R(tone(c, .45), x, y + 1, f, 10); R(tone(c, -.15), x + 1, y + 2, Math.max(0, f - 1), 9); }
        if (d.busy) for (int i = 0; i < 14; i++) {                 // відблиск біжить, доки сервер шукає
            int u = (int) (mod1(t * .9) * (w + 28)) - 14 + i;
            if (u > 0 && u < w) R(tone(c, .15 + .3 * (1 - Math.abs(i - 6.5) / 7)), x + u, y + 2, 1, 9);
        }
        text(cut(d.offer, w - 4), x + w / 2.0, y + 8, live ? WHITE : 0xFF8B8490, MID);
    }

    /** Притемнена сцена раси за текстом; оновлюється рідко, бо велика. */
    private void backdrop() {
        if (t - drawn < .25 && t >= drawn) return;
        drawn = t;
        back.reset();
        bg(back, d.race, t);
        scene.reset().clear();
        scene.img(back, 40, 136, W, 89, 0, 0, W, 89);
        scene.f(0xB308080D, 0, 0, W, H);
    }

    private void box(double x, double y, Step s) {
        boolean on = s.done();
        R(BLACK, x - 1, y - 1, 7, 7); R(on ? tone(c, .35) : 0xFF5C5460, x, y, 5, 5); R(on ? tone(c, -.35) : 0xFF17121C, x + 1, y + 1, 3, 3);
        if (on) { R(WHITE, x + 1, y + 2, 1, 2); R(WHITE, x + 2, y + 3, 1, 1); R(WHITE, x + 3, y + 1, 1, 2); R(WHITE, x + 4, y, 1, 1); }
        if (s.flash > 0) R((int) (c1(s.flash) * 255) << 24 | 0xFFFFFF, x - 1, y - 1, 7, 7);
    }

    private void bar(int x, int y, int w) {
        R(BLACK, x - 1, y - 1, w + 2, 4); R(0xFF2A1A20, x, y, w, 2);
        int f = (int) Math.round(w * d.part()), u = right ? x + w - f : x;
        R(tone(c, .1), u, y, f, 2); R(tone(c, .5), u, y, f, 1);
    }

    private void sign(double x, double y, int r) {
        orb(g, c, x, y, 3, t, r, true, false, .15 + .85 * d.part(), false);
        Art.sign(g, d.race, x, y, tone(c, .6), WHITE);
    }

    private void arrow(double x, double y) {
        String[] a = d.arrow % 2 == 0 ? UP : SLANT;
        for (int pass = 0; pass < 2; pass++) for (int j = 0; j < 7; j++) for (int i = 0; i < 7; i++) if (a[j].charAt(i) == '#') {
            int u = i, v = j;
            for (int k = d.arrow / 2; k > 0; k--) { int q = u; u = 6 - v; v = q; }
            if (pass == 0) R(BLACK, x + u - 1, y + v - 1, 3, 3); else R(GOLD, x + u, y + v, 1, 1);
        }
    }

    // ── 2. Гілочка ─────────────────────────────────────────────────────────

    private void branch() {
        int n = d.steps.size(), y = TOP, k = right ? -1 : 1, x = right ? W - 7 : 7, al = right ? RIGHT : LEFT;
        List<String> hint = wrap(d.hint, 112);
        int h = 14 + n * 11 + (d.left >= 0 ? 11 : 0), tail = hint.isEmpty() ? 0 : 9 + hint.size() * 7 + offerH(112);
        double[][] p = new double[h + tail + 3][];
        for (int i = 0; i < p.length; i++) p[i] = pt(x + Math.sin(i * .13) * 1.4, y - 2 + i);
        double[][][] twig = new double[n + 1][][];
        for (int i = 0; i <= n; i++) { int v = i == 0 ? y + 5 : y + 17 + (i - 1) * 11; twig[i] = curve(pt(x, v + 3), pt(x + k * 9, v), 1); }
        for (int q = 0; q < 3; q++) { limb(g, T, p, 5, 3, q, t, 0); for (int i = 0; i <= n; i++) limb(g, T, twig[i], 2, 2, q, t, i); }
        for (int i = 2; i < d.part() * (p.length - 4); i++) R(tone(c, mod1(i * .05 - t * .7) > .8 ? .8 : .2), p[i][0] - 1, p[i][1], 2, 1);
        for (int i = 0; i < 2; i++) { double[] q = p[(int) ((i == 0 ? .3 : .7) * h)]; double lx = q[0] - k * 4 - 1; R(T.edge(), lx - 1, q[1] - 1, 5, 4); R(T.leaf()[i], lx, q[1], 3, 2); }
        text(d.name, x + k * 13, y + 7, GOLD, al);
        if (d.arrow >= 0) arrow(right ? x - 13 - width(d.name) - 13 : x + 13 + width(d.name) + 6, y + 1);
        for (int i = 0; i < n; i++) {
            Step s = d.steps.get(i);
            int v = y + 17 + i * 11, u = x + k * 11, color = s.done() ? OLD : WHITE;
            disc(g, BLACK, u, v, 4); disc(g, s.done() || s.flash > 0 ? WHITE : 0xFF8A6F78, u, v, 3); disc(g, s.done() ? tone(c, .1) : 0xFF17121C, u, v, 2);
            text(s.name, x + k * 18, v + 2, color, al);
            text(s.count(), x + k * (22 + width(s.name)), v + 2, s.done() ? OLD : tone(c, .6), al);
        }
        if (d.left >= 0) { text(d.time, x + k * 13, y + 19 + n * 11, 0xFFE8C9CF, al); text(clock(), x + k * (17 + width(d.time)), y + 19 + n * 11, GOLD, al); }
        if (hint.isEmpty()) return;
        text(todo, x + k * 9, y + h + 6, GOLD, al);
        for (int i = 0; i < hint.size(); i++) text(hint.get(i), x + k * 9, y + h + 13 + i * 7, WHITE, al);
        offer(right ? x - 9 - 112 : x + 9, y + h + 9 + hint.size() * 7, 112);
    }

    // ── 3. Орб ─────────────────────────────────────────────────────────────

    private void ball() {
        int x = right ? W - 20 : 20, y = TOP + 18, k = right ? -1 : 1, al = right ? RIGHT : LEFT;
        List<String> hint = wrap(d.hint, 104);
        if (d.open > 0 && !hint.isEmpty()) {
            int text = 13 + hint.size() * 7, h = text + offerH(104);
            double full = d.offer.isEmpty() ? hint.stream().mapToDouble(this::width).reduce(width(todo), Math::max) : 104;
            double w = Math.round((full + 27) * d.open), u = right ? x - w : x, v = Math.max(1, y - h / 2);
            R(BLACK, u - 1, v - 1, w + 2, h + 2); R(tone(c, -.82), u, v, w, h); R(GOLD, right ? u : u + w - 2, v, 2, h);
            if (d.open > .7) {
                g.alpha = c1((d.open - .7) / .3);
                text(todo, x + k * 19, v + 7, GOLD, al);
                for (int i = 0; i < hint.size(); i++) text(hint.get(i), x + k * 19, v + 14 + i * 7, WHITE, al);
                offer(right ? x - 19 - 104 : x + 19, v + text - 2, 104);
                g.alpha = 1;
            }
        }
        double[][] p = new double[71][];
        for (int i = 0; i <= 70; i++) { double b = -1.57 + i / 70.0 * 6.283; p[i] = pt(x + Math.cos(b) * 14, y + Math.sin(b) * 14); }
        limb(g, T, p, 4, 4, 0, t, 0); limb(g, T, p, 4, 4, 1, t, 0);
        for (int i = 0; i <= Math.round(70 * d.part()); i++) R(tone(c, mod1(i * .05 - t * .6) > .8 ? .8 : .3), p[i][0] - 1, p[i][1] - 1, 2, 2);
        double[] at = {-.9, 2.4, .8};
        for (int i = 0; i < 3; i++) { double u = x + Math.cos(at[i]) * 17 - 1, v = y + Math.sin(at[i]) * 17 - 1; R(T.edge(), u - 1, v - 1, 5, 4); R(T.leaf()[i], u, v, 3, 2); }
        sign(x, y, 10);
        if (d.steps.isEmpty()) return;
        Step now = d.steps.stream().filter(s -> !s.done()).findFirst().orElse(d.steps.getLast());
        String s = now.count().isEmpty() ? d.steps.stream().filter(Step::done).count() + "/" + d.steps.size() : now.count();
        double w = s.length() * 6 - 1, cx = Math.max(w / 2 + 3, Math.min(W - 3 - w / 2, x + .5));
        digits(s, cx, y + 27, WHITE, MID, true);
        if (d.arrow >= 0) { arrow(x - 3, y + 30); text(d.far, x + .5, y + 45, GOLD, MID); } else text(clock(), x + .5, y + 35, GOLD, MID);
    }
}
