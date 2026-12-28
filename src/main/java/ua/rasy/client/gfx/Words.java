package ua.rasy.client.gfx;

import java.util.*;
import java.util.function.ToDoubleFunction;
import ua.rasy.client.gfx.Races.Race;

import static ua.rasy.client.gfx.Art.*;

/** Слова мода в рамці раси: вузький рядок над хотбаром і картка розмови з іменем, рядками та відповідями. */
public final class Words extends Board {
    public static final int W = 260, H = 170, WIDE = 176;
    private static final int BLACK = 0xFF000000;

    /** Один голос картки: ім'я може бути порожнє. */
    public record Voice(String who, String text) {}

    private final Px scene = new Px(W, H), back = new Px(400, 225);
    private double drawn = -9;
    private Race of;
    private int c;
    private double t;
    private Theme T;

    public Words(Px g, ToDoubleFunction<String> wide) { super(g, wide); }

    private void start(Race r, double time) { of = r; c = r.color; T = r.theme; t = time; g.reset().clear(); labels.clear(); }

    // ── рядок над хотбаром ─────────────────────────────────────────────────

    /** Низ рядка стоїть на низу полотна. kind — як у Say; open — наскільки рамка розсунулась; pop — щойно змінився текст. */
    public void line(Race r, String s, int color, int kind, double v, double open, double pop, double time) {
        start(r, time);
        int extra = kind == 0 ? 0 : 7;
        List<String> rows = wrap(s, W - 60);
        int h = 5 + rows.size() * 8 + extra, w = (int) Math.ceil(rows.stream().mapToDouble(this::width).max().orElse(0) / 2) * 2 + 26;
        if (kind != 0) w = Math.max(w, 112);
        w = (int) Math.round((w - 14) * ramp(open, .4) / 2) * 2 + 14;
        int x = (W - w) / 2, y = H - h - 6;
        plate(x, y, w, h);
        grow(x, y, w, h, open);
        diamond(x, y + h / 2.0, color); diamond(x + w, y + h / 2.0, color);
        if (open < .75) return;
        g.alpha = c1((open - .75) * 4);
        for (int i = 0; i < rows.size(); i++) text(rows.get(i), W / 2.0, y + 9 + i * 8 - Math.round(pop * 1.4), color, MID);
        int by = y + h - 7, bx = x + 9, bw = w - 18;
        if (kind == 1) gauge(bx, by, bw, v); else if (kind == 2) beat(bx, by, bw, v);
        g.alpha = 1;
    }

    private void gauge(int x, int y, int w, double v) {
        int n = w / 5, on = (int) Math.round(c1(v) * n);
        for (int i = 0; i < n; i++) {
            double q = i / (double) n; int hot = q < .45 ? 0xFF7BD65A : q < .75 ? 0xFFFFC23A : 0xFFFF5A4A;
            R(BLACK, x + i * 5, y - 1, 5, 5); R(i < on ? hot : 0xFF2A2430, x + i * 5 + 1, y, 3, 3); if (i < on) R(mix(hot, WHITE, .5), x + i * 5 + 1, y, 3, 1);
        }
    }

    /** Доріжка, зелена середина й позначка, що до неї біжить. */
    private void beat(int x, int y, int w, double v) {
        double near = Math.max(0, 1 - Math.abs(v - .5) * 7);
        int mid = x + w / 2;
        R(BLACK, x - 1, y - 1, w + 2, 5); R(0xFF2A2430, x, y, w, 3);
        for (int i = 0; i < w; i += 8) R(0xFF4A4252, x + i, y, 1, 3);
        R(BLACK, mid - 8, y - 2, 17, 7); R(mix(0xFF3F9A3A, 0xFFB8FF8A, near), mid - 7, y - 1, 15, 5); R(0xFFE8FFD8, mid, y - 1, 1, 5);
        double m = x + w * v;
        for (int i = 4; i > 0; i--) R((60 - i * 12) << 24 | 0xFFE08A, m - i * 3, y, 3, 3);
        for (int i = 0; i < 4; i++) { R(BLACK, m - 4 + i, y - 2 - i + 1, 9 - 2 * i, 5 + 2 * i - 2); }
        for (int i = 0; i < 3; i++) R(near > .3 ? WHITE : GOLD, m - 3 + i, y - i, 7 - 2 * i, 3 + 2 * i);
    }

    // ── картка розмови ─────────────────────────────────────────────────────

    /** Прямокутники кнопок останньої картки: ліво, верх, ширина, висота в клітинках полотна. */
    public final List<int[]> buttons = new ArrayList<>();

    /** chars — скільки літер уже сказано; hover — кнопка під мишею; later — підказка під відповідями. */
    public void card(Race r, List<Voice> all, List<String> options, int hover, double chars, double open, String later, double time) {
        start(r, time);
        buttons.clear();
        List<List<String>> said = new ArrayList<>();
        int h = 9;
        for (Voice v : all) { List<String> l = wrap(v.text(), WIDE - 26); said.add(l); h += (v.who().isEmpty() ? 0 : 9) + l.size() * 8 + 3; }
        List<List<String>> opts = options.stream().map(o -> wrap(o, WIDE - 42)).toList();
        int ask = h;
        for (List<String> o : opts) h += o.size() * 8 + 8;
        if (options.isEmpty()) h += 3;
        if (!options.isEmpty()) h += later.isEmpty() ? 2 : 12;
        int x = (W - WIDE) / 2, y = Math.max(8, H - h - 8), show = Math.max(8, (int) Math.round(h * ramp(open, .5)));
        int top = y + (h - show) / 2;
        plate(x, top, WIDE, show);
        grow(x, top, WIDE, show, open);
        orb(g, c, x + WIDE / 2.0, top, 2, t, 6, true, false, .8, false);
        Art.sign(g, of, x + WIDE / 2.0, top, tone(c, .6), WHITE);
        if (open < .8) return;
        double was = g.alpha = c1((open - .8) * 5);
        int v = y + 9; double left = chars;
        for (int i = 0; i < all.size(); i++) {
            String who = all.get(i).who();
            if (left <= 0) break;
            if (!who.isEmpty()) { R(tone(c, .35), x + 9, v + 1, 2, 5); text(who, x + 14, v + 7, GOLD, LEFT); v += 9; }
            for (String l : said.get(i)) { if (left > 0) text(l.substring(0, (int) Math.min(l.length(), left)), x + 14, v + 7, WHITE, LEFT); left -= l.length(); v += 8; }
            v += 3;
            if (i < all.size() - 1) for (int k = x + 14; k < x + WIDE - 14; k += 4) R(tone(c, -.3), k, v - 1, 2, 1);
        }
        v = y + ask;
        for (int i = 0; i < opts.size(); i++) {
            int bh = opts.get(i).size() * 8 + 5, bx = x + 10, bw = WIDE - 20;
            boolean on = i == hover;
            g.alpha = was * c1((chars - 12 - i * 5) / 6);
            R(BLACK, bx - 1, v, bw + 2, bh); R(BLACK, bx, v - 1, bw, bh + 2);
            R(on ? tone(c, .5) : tone(c, -.35), bx, v, bw, bh); R(on ? tone(c, -.1) : tone(c, -.7), bx + 1, v + 1, bw - 1, bh - 1);
            int b = 9; R(BLACK, bx + 3, v + bh / 2 - 4, b, b); R(on ? GOLD : 0xFF6A6070, bx + 4, v + bh / 2 - 3, b - 2, b - 2); R(on ? 0xFFB8923A : 0xFF3A3342, bx + 5, v + bh / 2 - 2, b - 3, b - 3);
            digits("" + (i + 1), bx + 7.5, v + bh / 2 + 3, WHITE, MID, false);
            for (int j = 0; j < opts.get(i).size(); j++) text(opts.get(i).get(j), bx + 17, v + 8 + j * 8, on ? WHITE : 0xFFE4DCE8, LEFT);
            buttons.add(new int[]{bx - 1, v - 1, bw + 2, bh + 2});
            v += bh + 3;
        }
        g.alpha = was;
        if (!options.isEmpty() && !later.isEmpty()) text(later, W / 2.0, v + 7, 0xFFA89CAE, MID);
        g.alpha = 1;
    }

    // ── спільне ────────────────────────────────────────────────────────────

    /** Чорний обідок, смужка кольору раси, притемнена сцена раси. */
    private void plate(int x, int y, int w, int h) {
        R(BLACK, x + 1, y - 1, w - 2, h + 2); R(BLACK, x - 1, y + 1, w + 2, h - 2); R(BLACK, x, y, w, h);
        R(tone(c, -.1), x + 1, y, w - 2, h); R(tone(c, -.1), x, y + 1, w, h - 2);
        if (t - drawn > .25 || t < drawn) {
            drawn = t;
            back.reset(); bg(back, of, t);
            scene.reset().clear();
            scene.img(back, 70, 225 - H, W, H, 0, 0, W, H);
            scene.f(0xBE08080D, 0, 0, W, H);
        }
        int from = Math.max(0, Math.min(H - h, (H - h) * 3 / 4));
        g.img(scene, x, from, w - 2, h - 2, x + 1, y + 1, w - 2, h - 2);
        R(tone(c, .5), x + 3, y, w - 6, 1);
    }

    /** Матеріал раси обростає два протилежні кути. */
    private void grow(int x, int y, int w, int h, double open) {
        double k = c1(open * 1.4 - .4);
        if (k <= 0) return;
        double[][] a = join(curve(pt(x, y + h - 2), pt(x, y + 2), 0), curve(pt(x, y + 2), pt(x + Math.min(34, w * .3), y), -1)), b = join(curve(pt(x + w, y + 1), pt(x + w, y + h - 2), 0), curve(pt(x + w, y + h - 2), pt(x + w - Math.min(34, w * .3), y + h), -1));
        for (int q = 0; q < 3; q++) { limb(g, T, Art.head(a, k), 3, 1, q, t, 0); limb(g, T, Art.head(b, k), 3, 1, q, t, 4); }
        for (int i = 0; i < 2; i++) for (double[][] p : List.of(a, b)) { double[] q = p[(int) ((i == 0 ? .55 : .92) * (p.length - 1) * k)]; R(T.edge(), q[0] - 1, q[1] - 3, 5, 4); R(T.leaf()[i], q[0], q[1] - 2, 3, 2); }
    }

    private void diamond(double x, double y, int color) {
        for (int i = 0; i < 4; i++) R(BLACK, x - 4 + i, y - i, 8 - 2 * i, 1 + 2 * i);
        for (int i = 0; i < 3; i++) R(color, x - 3 + i, y - i, 6 - 2 * i, 1 + 2 * i);
    }
}
