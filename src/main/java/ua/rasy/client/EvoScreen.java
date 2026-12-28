package ua.rasy.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.*;
import net.neoforged.neoforge.network.PacketDistributor;
import ua.rasy.*;
import ua.rasy.client.gfx.*;
import ua.rasy.client.gfx.Races.*;

import static ua.rasy.client.gfx.Art.*;

/** Дерево навичок раси: п'ять орбів із квестами, гілки навичок і прокачування за досвід. */
public class EvoScreen extends CanvasScreen {
    static final String[] ROMAN = {"I", "II", "III", "IV", "V"}, RANK = {"Новачок", "Учень", "Майстер", "Герой", "Легенда"};
    private static final int PX = 1092, PY = 36, PW = 472, PH = 760, BX = 1092, BY = 834, BW = 472, BH = 48;
    private static final double TIME = 1.6;
    private static RasyNet.State state;
    private static AbstractContainerScreen<?> origin;

    private final Tree tree;
    private final AbstractContainerScreen<?> from;
    private Sheet badge;
    private String selected, shown;
    private double fade = 1, xp = -1, p = 1;
    private int dir;
    /** Рівень, який гравець обрав порівняти; 0 — наступний. */
    private int look;
    private float scroll, rest, chipY;
    private SkillCard card;
    private String cardOf;
    private int cardAge;

    private EvoScreen(int race, AbstractContainerScreen<?> from) {
        super(Rasy.t("screen.title"));
        tree = new Tree(Races.ALL[race]);
        this.from = from;
        selected = shown = "q" + Math.min(4, passed());
        if (from != null) { p = 0; dir = 1; tree.reset(false, view()); tree.lightRoot(view()); }
        else tree.reset(false, view());
    }

    static void forget() { state = null; origin = null; }

    static void from(AbstractContainerScreen<?> s) { origin = s; }

    /** Чи є що робити в дереві: новий квест або готова еволюція. */
    static boolean news() { return state == null || state.tier() > 0 && passed() < 5 && state.state() != RasyNet.ACTIVE; }

    public static void show(RasyNet.State s) {
        Minecraft mc = Minecraft.getInstance();
        int was = state == null ? -1 : passed();
        state = s;
        if (mc.screen instanceof EvoScreen e && e.tree.race.index == s.race() && s.tier() > 0) { if (passed() != was) e.pick("q" + Math.min(4, passed())); return; }
        AbstractContainerScreen<?> f = mc.screen == origin && origin instanceof InventoryScreen ? origin : null;
        if (s.open() && s.tier() > 0) mc.setScreen(new EvoScreen(s.race(), f));
        if (s.open()) origin = null;
    }

    /** Скільки орбів пройдено. */
    private static int passed() { return state.first() ? state.tier() : 0; }

    private Tree.View view() { return new Tree.View(passed(), state.tier(), state.state(), state.levels(), selected); }

    @Override protected void init() { super.init(); if (badge == null) badge = new Sheet(18, 18); }

    @Override public void removed() { super.removed(); if (badge != null) { badge.close(); badge = null; } }

    private void pick(String id) { selected = id; }

    // ── кадр ───────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (dir != 0) {
            p = c1(p + dt / TIME * (dir < 0 ? -1.4 : 1));
            if (p >= 1) dir = 0;
            else if (p <= 0 && dir < 0) { minecraft.setScreen(new InventoryScreen(minecraft.player)); return; }
        }
        if (ramp(p, .42) < .5) from.render(g, -999, -999, pt);
        g.pose().pushPose();
        g.pose().translate(0, 0, 500);
        super.render(g, mx, my, pt);
        g.pose().popPose();
        if (p >= 1) Toasts.render(g, 0);
    }

    @Override
    void paint(GuiGraphics g, double mx, double my) {
        if (!shown.equals(selected)) { fade -= dt / .15; if (fade <= 0) { fade = 0; shown = selected; look = 0; scroll = 0; } } else fade = Math.min(1, fade + dt / .18);
        double q = ramp(p, .42);
        Px c = sheet.px;
        if (q < .5) c.reset().clear();
        else { bars(g, tone(tree.race.color, -.93)); tree.draw(c, time, q > .8 ? dt : 0, view()); }
        if (p < 1 && from != null)
            tree.roots(c, q, time, cx(from.getGuiLeft() + 142) / 4, cy(from.getGuiTop() + 70) / 4);
        sheet.upload();
    }

    @Override
    void overlay(GuiGraphics g, double mx, double my) {
        float a = (float) seg(p, .92, 1);
        if (a < .04) return;
        Race r = tree.race;
        int c = r.color, light = tone(c, .62), soft = tone(c, .72);
        Txt.shaded(g, Kins.at(r.index).book().getDescription().getString(), 32, 32, soft, a);
        int size = r.name.length() > 10 ? 25 : r.name.length() > 8 ? 36 : 48;
        Txt.draw(g, r.name, 32, 68, size, light, Txt.HEAD, 5, tone(c, -.6), a);
        Txt.shaded(g, "Ступінь " + ROMAN[state.tier() - 1] + " · " + RANK[state.tier() - 1], 32, 80 + size, 0xFFF2F2F2, a);
        for (Races.Label q : r.labels) Txt.draw(g, q.name(), q.x(), q.y(), 32, 0xFFFFE08A, Txt.BODY, 4, 0xFF000000, a);
        for (Node n : r.nodes) {
            float w = Txt.width(n.name(), Txt.BODY, 24), x = n.x() * 4 - w / 2;
            int y = n.y() * 4 + 50;
            g.fill((int) x - 6, y, (int) (x + w) + 5, y + 28, Txt.fade(tone(c, -.93), a));
            Txt.body(g, n.name(), x, y + 4, n.tier() <= state.tier() ? 0xFFFFFFFF : 0xFFBDB4C2, a);
        }
        panel(g, PX, PY, PW, PH, tone(c, -.88), tone(c, -.25), a);
        details(g, a * (float) fade, light, soft);
        experience(g, a);
        Act act = action();
        boolean hover = in(mx, my, BX, BY, BW, BH);
        bigButton(g, BX, BY, BW, BH, hover && act.hover != null ? act.hover : act.label, c, act.run != null, hover, a);
    }

    private void experience(GuiGraphics g, float a) {
        int lv = minecraft.player.experienceLevel, need = state.tier() < 5 ? state.costs()[state.tier() - 1] : 100;
        double to = c1(lv / (double) Math.max(1, need));
        xp = xp < 0 ? to : xp + (to - xp) * Math.min(1, dt * 7);
        String n = String.valueOf(lv), note = state.tier() < 5 ? "До ступеня " + ROMAN[state.tier()] + ": " + need + " рівнів" : "Найвищий ступінь";
        Txt.draw(g, n, 32, 846, 24, 0xFF8DFA5A, Txt.HEAD, 3, 0xFF000000, a);
        float nw = Txt.width(n, Txt.HEAD, 24), tw = Txt.width(note, Txt.BODY, 24);
        int x = (int) (50 + nw), w = (int) (1032 - tw - 18) - x, f = (int) (w * xp);
        g.fill(x - 4, 844, x + w + 4, 872, Txt.fade(0xFF000000, a));
        g.fill(x, 848, x + w, 868, Txt.fade(0xFF17230F, a));
        g.fill(x, 848, x + f, 868, Txt.fade(0xFF7DDC3C, a));
        g.fill(x, 848, x + f, 852, Txt.fade(0xFFC4FF8A, a));
        g.fill(x, 864, x + f, 868, Txt.fade(0xFF4A9A1E, a));
        Txt.shaded(g, note, 1032 - tw, 847, 0xFFF2F2F2, a);
    }

    // ── бокова панель ──────────────────────────────────────────────────────

    private void details(GuiGraphics g, float a, int light, int soft) {
        if (badge == null || a < .04) return;
        tree.badge(badge.px, time, view(), shown);
        badge.upload();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, a);
        badge.draw(g, PX + 24, PY + 24, 90, 90);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, 1);
        Node n = tree.race.node(shown);
        float x = PX + 24, w = PW - 48, y;
        if (n != null) { skill(g, n, a, light, soft); return; }
        int i = shown.charAt(1) - '0', st = state.state();
        Quest q = tree.race.quests[i];
        boolean done = i < passed(), next = i == passed();
        String[] now = {"квест доступний", "квест узято", "квест виконано"};
        head(g, "Орб " + ROMAN[i] + " · " + (done ? "пройдено" : next ? now[st] : "запечатано"), done ? 0xFF8DFA8D : next ? 0xFFFFE08A : 0xFFB4ADB8, q.name(), light, a);
        y = Txt.para(g, words(q.text()), x, PY + 136, w, 27, 0xFFF2F2F2, false, a) + 20;
        Txt.body(g, "Випробування", x, y, 0xFFFFE08A, a);
        y += 33;
        for (int s = 0; s < q.steps().length; s++) {
            boolean ok = done || next && (st == RasyNet.DONE || (state.steps() >> s & 1) != 0);
            Txt.body(g, ok ? "+" : "–", x, y + 7, ok ? 0xFF8DFA8D : next && st == RasyNet.ACTIVE ? 0xFFFFE08A : 0xFFB4ADB8, a);
            y = Txt.para(g, words(q.steps()[s]), x + 36, y + 7, w - 36, 27, done || next ? 0xFFFFFFFF : 0xFFB4ADB8, false, a) + 7;
        }
        y += 20;
        Txt.body(g, "Нагорода", x, y, 0xFFFFE08A, a);
        y += 33;
        String burn = i == 0 ? "" : "спалити " + state.costs()[i - 1] + " рів.";
        Txt.body(g, burn, x + w - Txt.width(burn, Txt.BODY, 24), y + 7, 0xFFFFFFFF, a);
        y = gift(g, q.reward(), x, y, a);
        for (Node k : tree.race.nodes) if (k.tier() == i + 1) y = gift(g, k.name(), x, y, a);
        int lack = i > 0 && next && st == RasyNet.DONE ? state.costs()[i - 1] - minecraft.player.experienceLevel : 0;
        String note = !done && !next ? "Спершу пройди орб " + ROMAN[i - 1] + "." : next && st == RasyNet.ACTIVE ? "Провал повертає до початку, але ступінь лишається."
                : lack > 0 ? "Бракує " + lack + " рівнів досвіду." : "";
        Txt.para(g, note, x, y + 20, w, 27, soft, false, a);
    }

    /** Навичка: опис, рівні, характеристики «зараз → стане», умови. Що не влізло, прокручується. */
    private void skill(GuiGraphics g, Node n, float a, int light, int soft) {
        boolean open = n.tier() <= state.tier();
        int max = n.levels().length, l = open ? Math.max(1, level(n)) : 0, to = look > 0 ? Math.min(look, max) : Math.min(max, l + 1);
        if (!n.id().equals(cardOf) || --cardAge < 0) {
            card = SkillCard.of(Kins.at(tree.race.index).skills.get(List.of(tree.race.nodes).indexOf(n)), n.id(), minecraft.player);
            cardOf = n.id();
            cardAge = 20;
        }
        head(g, "Гілка «" + n.branch() + "» · " + (n.spell() ? "чари" : "дар"), 0xFFFFE08A, n.name(), light, a);
        float x = PX + 24, w = PW - 48, top = PY + 132, y = top + 4 - scroll;
        clip(g, PX + 4, (int) top, PW - 8, PY + PH - 8 - (int) top);
        y = Txt.para(g, card == null ? n.text() : card.text(), x, y, w, 27, 0xFFF2F2F2, false, a) + 14;
        chipY = y;
        if (max > 1) y = chips(g, max, l, to, x, y, w, a) + 14;
        else { Txt.body(g, "Один рівень", x, y, 0xFFFFE08A, a); y += 34; }
        if (card == null) {
            y = Txt.para(g, n.levels()[to - 1], x, y, w, 27, l > 0 && to > l ? 0xFF8DFA8D : 0xFFFFFFFF, false, a) + 10;
        } else {
            for (SkillCard.Row r : card.rows()) y = row(g, r, l, to, x, y, w, a);
            y += 10;
            for (String c : card.notes()) {
                boolean good = c.charAt(0) == '+';
                Txt.body(g, good ? "+" : "–", x, y, good ? 0xFF8DFA8D : 0xFFFF9A8A, a);
                for (String q : Txt.wrap(c.substring(2), w - 28)) { rich(g, q, x + 28, y, 0xFFD8D2DC, a); y += 27; }
                y += 3;
            }
        }
        if (!open) y = Txt.para(g, "Відкриється на ступені " + ROMAN[n.tier() - 1] + " після квесту «" + tree.race.quests[n.tier() - 1].name() + "».", x, y + 10, w, 27, soft, false, a);
        g.disableScissor();
        float seen = PY + PH - 16 - top;
        rest = Math.max(0, y + scroll - top - seen);
        scroll = Math.min(scroll, rest);
        if (rest > 0) {                               // тонка смужка праворуч: видно, що нижче є ще
            int bar = (int) (seen * seen / (seen + rest)), at = (int) (top + (seen - bar) * scroll / rest), sx = PX + PW - 14;
            g.fill(sx, (int) top, sx + 4, (int) (top + seen), Txt.fade(tone(tree.race.color, -.75), a));
            g.fill(sx, at, sx + 4, at + bar, Txt.fade(tone(tree.race.color, .35), a));
        }
    }

    /** Комірки рівнів: наявні світлі, поточний у рамці, обраний для порівняння підсвічено. */
    private float chips(GuiGraphics g, int max, int l, int to, float x, float y, float w, float a) {
        int c = tree.race.color, cw = chip(max);
        for (int i = 1; i <= max; i++) {
            int x0 = (int) x + (i - 1) * (cw + 8), y0 = (int) y;
            boolean on = i == to;
            g.fill(x0, y0, x0 + cw, y0 + 60, Txt.fade(on ? tone(c, .35) : i <= l ? tone(c, -.35) : 0xFF4A434F, a));
            g.fill(x0 + 4, y0 + 4, x0 + cw - 4, y0 + 56, Txt.fade(on ? tone(c, -.5) : i <= l ? tone(c, -.7) : 0xFF1B181F, a));
            String n = String.valueOf(i), s = i == l ? "зараз" : i < l ? "є" : i == 1 ? "перший" : Skill.COST[i] + " рів.";
            Txt.draw(g, n, x0 + (cw - Txt.width(n, Txt.BODY, 24)) / 2, y0 + 8, 24, i <= l ? 0xFFFFD84A : 0xFFE0DAE4, Txt.BODY, 0, 0, a);
            Txt.draw(g, s, x0 + (cw - Txt.width(s, Txt.BODY, 16)) / 2, y0 + 36, 16, i == l ? 0xFFFFE08A : 0xFFC9C2CE, Txt.BODY, 0, 0, a);
        }
        return y + 60;
    }

    private static int chip(int max) { return Math.min(110, (PW - 48 - (max - 1) * 8) / max); }

    /** Рядок характеристики; довге значення сповзає під назву. */
    private float row(GuiGraphics g, SkillCard.Row r, int l, int to, float x, float y, float w, float a) {
        String now = r.at(l > 0 && to > l ? l : to), then = r.at(to), unit = r.unit().isEmpty() ? "" : (r.unit().charAt(0) == '%' ? "" : " ") + r.unit();
        boolean grows = !now.equals(then);
        float vw = richWidth(now + (grows ? "" : unit)) + (grows ? 36 + richWidth(then + unit) : 0);
        boolean two = 34 + Txt.width(r.name(), Txt.BODY, 24) + 14 + vw > w;
        Icons.draw(g, r.icon(), x, y, 3, a);
        Txt.body(g, r.name(), x + 34, y + 1, 0xFFC9C2CE, a);
        if (two) y += 27;
        float at = x + w - vw;
        rich(g, now + (grows ? "" : unit), at, y + 1, grows ? 0xFFD8D2DC : 0xFFFFFFFF, a);
        if (grows) {
            at += richWidth(now) + 6;
            Icons.draw(g, "arrow", at, y, 3, a);
            rich(g, then + unit, at + 30, y + 1, r.cost() ? 0xFFFFD84A : 0xFF8DFA8D, a);
        }
        g.fill((int) x, (int) y + 29, (int) (x + w), (int) y + 31, Txt.fade(tone(tree.race.color, -.75), a));
        return y + 36;
    }

    /** Рядок, у якому ♥ намальовано серцем. */
    private static void rich(GuiGraphics g, String s, float x, float y, int ink, float a) {
        String[] part = s.split("♥", -1);
        for (int i = 0; i < part.length; i++) {
            if (i > 0) { Icons.draw(g, "heart", x, y - 1, 3, a); x += 25; }
            Txt.body(g, part[i], x, y, ink, a);
            x += Txt.width(part[i], Txt.BODY, 24);
        }
    }

    private static float richWidth(String s) { return Txt.width(s.replace("♥", ""), Txt.BODY, 24) + 25 * s.chars().filter(c -> c == '♥').count(); }

    private float gift(GuiGraphics g, String s, float x, float y, float a) {
        Txt.body(g, "+", x, y + 7, tone(tree.race.color, .45), a);
        Txt.body(g, s, x + 36, y + 7, 0xFFFFFFFF, a);
        return y + 41;
    }

    private void head(GuiGraphics g, String kind, int ink, String name, int light, float a) {
        Txt.body(g, kind, PX + 132, PY + 42, ink, a);
        float y = PY + 72;
        for (String l : Txt.wrap(name, (PW - 150) * .75f)) { Txt.draw(g, l, PX + 132, y, 32, light, Txt.BODY, 0, 0, a); y += 32; }
    }

    /** Числа й боси цього сервера замість тих, що в races.json. */
    private static String words(String s) {
        for (int i = 0; i + 1 < state.words().size(); i += 2) s = s.replace(state.words().get(i), state.words().get(i + 1));
        return s;
    }

    /** Рівень навички для оверлея; поки сервер не надіслав стан, перший. */
    static int level(Race r, String node) {
        for (int i = 0; state != null && i < r.nodes.length && i < state.levels().length; i++) if (r.nodes[i].id().equals(node)) return Math.max(1, state.levels()[i]);
        return 1;
    }

    private int level(Node n) { for (int i = 0; i < tree.race.nodes.length; i++) if (tree.race.nodes[i] == n) return state.levels()[i]; return 1; }

    // ── дії ────────────────────────────────────────────────────────────────

    private record Act(String label, String hover, Runnable run) {}

    private Act action() {
        int lv = minecraft.player.experienceLevel;
        Node n = tree.race.node(selected);
        if (n != null) {
            if (n.tier() > state.tier()) return new Act("Запечатано", null, null);
            int l = level(n);
            if (l >= n.levels().length) return new Act("Найвищий рівень", null, null);
            int cost = Skill.COST[l + 1];
            if (lv < cost) return new Act("Треба " + cost + " рівнів", null, null);
            return new Act("Прокачати: " + cost + " рів.", null, () -> { look = 0; tree.sparks.burst(n.x(), n.y(), 22, 42); send(RasyNet.LEVEL, List.of(tree.race.nodes).indexOf(n)); });
        }
        int i = selected.charAt(1) - '0';
        if (i < passed()) return new Act("Пройдено", null, null);
        if (i > passed()) return new Act("Запечатано", null, null);
        if (state.state() == RasyNet.ACTIVE) return new Act("Квест триває", "Здатися", () -> send(RasyNet.CANCEL, 0));
        if (state.state() == RasyNet.IDLE) return new Act("Взяти квест", null, () -> { tree.sparks.burst(tree.race.orbX[i], tree.race.orbY[i], 18, 42); send(RasyNet.START, 0); });
        int burn = i == 0 ? 0 : state.costs()[i - 1];
        return lv < burn ? new Act("Треба " + burn + " рівнів", null, null) : new Act("Еволюціонувати", null, () -> send(RasyNet.EVOLVE, 0));
    }

    private void send(int what, int arg) { PacketDistributor.sendToServer(new RasyNet.Action(what, arg)); }

    private void click(Holder s, float pitch, float vol) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s.get(), pitch, vol)); }
    private interface Holder { SoundEvent get(); }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (p < 1) return true;
        double x = cx(mx), y = cy(my);
        if (in(x, y, BX, BY, BW, BH)) {
            Act a = action();
            if (a.run != null) { click(SoundEvents.UI_BUTTON_CLICK::value, 1, .4f); a.run.run(); }
            return true;
        }
        Node open = tree.race.node(shown);
        if (open != null && in(x, y, PX, PY + 132, PW, PH - 140)) {
            int max = open.levels().length, cw = chip(max), i = (int) ((x - PX - 24) / (cw + 8));
            if (max > 1 && x >= PX + 24 && i < max && (x - PX - 24) % (cw + 8) < cw && y >= chipY && y < chipY + 60) { look = i + 1; click(SoundEvents.UI_BUTTON_CLICK::value, 1.6f, .15f); }
            return true;
        }
        for (int i = 0; i < 5; i++) if (Math.hypot(x / 4 - tree.race.orbX[i], y / 4 - tree.race.orbY[i]) < 13) { choose("q" + i); return true; }
        for (Node n : tree.race.nodes) {
            double hw = Math.max(40, Txt.width(n.name(), Txt.BODY, 24) / 2 + 6);
            if (Math.abs(x - n.x() * 4) < hw && y > n.y() * 4 - 40 && y < n.y() * 4 + 80) { choose(n.id()); return true; }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!in(cx(mx), cy(my), PX, PY, PW, PH)) return super.mouseScrolled(mx, my, dx, dy);
        scroll = (float) Math.max(0, Math.min(rest, scroll - dy * 54));
        return true;
    }

    private void choose(String id) { if (!id.equals(selected)) { pick(id); click(SoundEvents.UI_BUTTON_CLICK::value, 1.6f, .15f); } }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (minecraft.options.keyInventory.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    /** З інвентаря повертаємось тим самим корінням назад. */
    @Override public void onClose() { if (from != null) dir = -1; else super.onClose(); }
}
