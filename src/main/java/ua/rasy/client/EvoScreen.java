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
        if (!shown.equals(selected)) { fade -= dt / .15; if (fade <= 0) { fade = 0; shown = selected; } } else fade = Math.min(1, fade + dt / .18);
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
        if (n != null) {
            boolean open = n.tier() <= state.tier();
            int l = open ? level(n) : 0;
            head(g, "Гілка «" + n.branch() + "» · " + (n.spell() ? "чари" : "дар"), 0xFFFFE08A, n.name(), light, a);
            y = Txt.para(g, n.text(), x, PY + 136, w, 27, 0xFFF2F2F2, false, a) + 20;
            Txt.body(g, open ? "Рівень " + l + " із " + n.levels().length : "Рівні", x, y, 0xFFFFE08A, a);
            y += 33;
            for (int i = 0; i < n.levels().length; i++) {
                String cost = i < l || i == 0 ? "" : Skill.COST[i + 1] + " рів.";
                float cw = Txt.width(cost, Txt.BODY, 24);
                List<String> rows = Txt.wrap(n.levels()[i], w - 36 - cw - (cw > 0 ? 12 : 0));
                int h = rows.size() * 27 + 14, ink = i < l ? 0xFFFFFFFF : 0xFFB4ADB8;
                if (i == l - 1) g.fill((int) x - 10, (int) y, (int) (x + w) + 10, (int) y + h, Txt.fade(tone(tree.race.color, -.6), a));
                Txt.body(g, String.valueOf(i + 1), x, y + 9, i < l ? 0xFFFFD84A : ink, a);
                for (int j = 0; j < rows.size(); j++) Txt.body(g, rows.get(j), x + 36, y + 9 + j * 27, ink, a);
                Txt.body(g, cost, x + w - cw, y + 9, ink, a);
                y += h;
            }
            String note = !open ? "Відкриється на ступені " + ROMAN[n.tier() - 1] + ". Виконай квест «" + tree.race.quests[n.tier() - 1].name() + "»." : l >= n.levels().length ? "Найвищий рівень." : "";
            Txt.para(g, note, x, y + 20, w, 27, soft, false, a);
            return;
        }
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
            return new Act("Прокачати: " + cost + " рів.", null, () -> { tree.sparks.burst(n.x(), n.y(), 22, 42); send(RasyNet.LEVEL, List.of(tree.race.nodes).indexOf(n)); });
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
        for (int i = 0; i < 5; i++) if (Math.hypot(x / 4 - tree.race.orbX[i], y / 4 - tree.race.orbY[i]) < 13) { choose("q" + i); return true; }
        for (Node n : tree.race.nodes) {
            double hw = Math.max(40, Txt.width(n.name(), Txt.BODY, 24) / 2 + 6);
            if (Math.abs(x - n.x() * 4) < hw && y > n.y() * 4 - 40 && y < n.y() * 4 + 80) { choose(n.id()); return true; }
        }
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
