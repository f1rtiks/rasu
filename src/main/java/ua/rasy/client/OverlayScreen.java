package ua.rasy.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.ModConfigSpec.*;
import org.lwjgl.glfw.GLFW;
import ua.rasy.Rasy;
import ua.rasy.client.OverlayConfig.Place;
import ua.rasy.client.gfx.*;

import static ua.rasy.client.CanvasScreen.*;

/** Меню оверлеїв навичок, квесту, часу дії закляття й лінії до мети: варіант, місце, розмір. Сам оверлей видно на своєму місці, і його можна тягнути мишкою. */
final class OverlayScreen extends Screen {
    /** Розміри віконця в одиницях сітки 1600×900; у вкладці закляття воно вужче, щоб не закривати приціл. */
    private static final int LX = 24, TAB = 66, TOP = 126, LW = 360, ROW = 42, RX = 408, RW = 368, MH = 207, SY = 384, BY = 494, BH = 48, OY = 474, KY = 636;
    private static final int SKILLS = 0, QUEST = 1, CAST = 2, LINE = 3, TABS = 4;
    private static final int GOLD = 0xFFFFE08A, TEXT = 0xFFF2F2F2, DIM = 0xFFB4ADB8;
    private static final int COLOR = Races.ALL[0].color;

    /** Місця на маленькому екрані в меню. */
    private record Pin(Place place, int x, int y) {}
    private static final List<Pin> PINS = List.of(new Pin(Place.TL, 8, 8), new Pin(Place.T, 164, 8), new Pin(Place.TR, 320, 8),
            new Pin(Place.L, 8, 88), new Pin(Place.C, 164, 88), new Pin(Place.R, 320, 88),
            new Pin(Place.BL, 8, 167), new Pin(Place.H, 56, 167), new Pin(Place.B, 272, 167), new Pin(Place.BR, 320, 167));
    private static final int PIN_W = 40, PIN_H = 32;
    private static final List<BooleanValue> SHOW = List.of(OverlayConfig.SHOW, OverlayConfig.QUEST_SHOW, OverlayConfig.CAST_SHOW, OverlayConfig.LINE_SHOW);
    private static final List<IntValue> VARIANT = List.of(OverlayConfig.VARIANT, OverlayConfig.QUEST_VARIANT, OverlayConfig.CAST_VARIANT, OverlayConfig.LINE_VARIANT),
            SIZE = List.of(OverlayConfig.SIZE, OverlayConfig.QUEST_SIZE, OverlayConfig.CAST_SIZE, OverlayConfig.LINE_SIZE);
    private static final int[] COUNT = {Hud.COUNT, QuestHud.COUNT, CastHud.COUNT, GuideLine.COUNT};
    /** Відкрита вкладка; меню пам'ятає її до виходу з гри. */
    private static int tab;

    private final Screen parent;
    private float scale;
    private double px, py, grabX, grabY;
    private boolean drag;

    OverlayScreen(Screen parent) { super(Rasy.t("overlay.title")); this.parent = parent; }

    @Override protected void init() { scale = Math.min(width / (float) W, height / (float) H); }

    // ── малювання ──────────────────────────────────────────────────────────

    /** У грі тло лишаємо чистим: оверлей треба бачити там, де він стоятиме. */
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { if (minecraft.level == null) super.renderBackground(g, mx, my, pt); }

    private static int pw() { return tab >= CAST ? 620 : 800; }
    private static int ph() { return tab >= CAST ? 444 : tab == SKILLS ? 736 : 570; }
    private static int sizeX() { return tab >= CAST ? LX : RX; }
    private static int sizeW() { return tab >= CAST ? pw() - LX * 2 : RW; }
    private static int sizeY() { return tab >= CAST ? 258 : SY; }
    private static int doneY() { return tab >= CAST ? 372 : tab == SKILLS ? 532 : BY; }
    private static Overlay.Spot spot(int tab) { return tab == SKILLS ? Overlay.spot() : tab == QUEST ? QuestOverlay.spot() : tab == CAST ? CastOverlay.spot() : null; }
    private static boolean show() { return SHOW.get(tab).get(); }
    private static Place place() { return tab == SKILLS ? OverlayConfig.place(OverlayConfig.VARIANT.get()) : OverlayConfig.QUEST_PLACE.get(); }

    /** Чи є в цій вкладці таке місце. */
    private static boolean fits(Place p) {
        return tab == SKILLS ? OverlayConfig.fits(OverlayConfig.VARIANT.get(), p) : tab == QUEST && (p == Place.TL || p == Place.TR || p == Place.L || p == Place.R);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        boolean show = show();
        if (tab == SKILLS ? show : Overlay.shown()) Overlay.draw(g, tab == SKILLS);
        if (tab == QUEST ? show : QuestOverlay.shown()) QuestOverlay.draw(g, tab == QUEST);
        if (tab == CAST && show) CastOverlay.draw(g, true);
        Overlay.Spot s = spot(tab);
        if (drag && show && s != null) {
            int a = (int) Math.floor(s.x0()) - 2, b = (int) Math.floor(s.y0()) - 2, c = (int) Math.ceil(s.x1()) + 2, d = (int) Math.ceil(s.y1()) + 2;
            g.renderOutline(a, b, c - a, d - b, GOLD);
            return;
        }
        put(show ? s : null);
        g.pose().pushPose();
        g.pose().translate(px, py, 400);
        g.pose().scale(scale, scale, 1);
        menu(g, (mx - px) / scale, (my - py) / scale);
        g.pose().popPose();
    }

    /** Віконце стає там, де найменше закриває оверлей: спершу посередині, потім збоку. */
    private void put(Overlay.Spot s) {
        double w = pw() * scale, h = ph() * scale, best = -1;
        for (double fy : new double[]{.45, .1, .75}) for (double fx : new double[]{.5, .04, .96}) {
            double x = Math.round((width - w) * fx), y = Math.round((height - h) * fy);
            double hit = s == null ? 0 : Math.max(0, Math.min(x + w, s.x1()) - Math.max(x, s.x0())) * Math.max(0, Math.min(y + h, s.y1()) - Math.max(y, s.y0()));
            if (best < 0 || hit < best) { best = hit; px = x; py = y; }
        }
    }

    private void menu(GuiGraphics g, double mx, double my) {
        int v = VARIANT.get(tab).get(), sx = sizeX(), sw = sizeW(), sy = sizeY(), by = doneY();
        boolean show = show();
        panel(g, 0, 0, pw(), ph(), Art.tone(COLOR, -.88), Art.tone(COLOR, -.25), 1);
        Txt.draw(g, title.getString(), LX, 20, 32, Art.tone(COLOR, .62), Txt.BODY, 4, 0xFF000000, 1);
        for (int i = 0; i < TABS; i++) button(g, tabX(i), TAB, tabW(), 44, Rasy.t("overlay.tab." + (i + 1)).getString(), tab == i, true, true, mx, my);
        String names = tab == SKILLS ? "overlay." : tab == QUEST ? "overlay.quest." : tab == CAST ? "overlay.cast." : "overlay.line.";
        for (int i = 0; i < COUNT[tab]; i++)
            button(g, LX, TOP + i * ROW, tab >= CAST ? sw : LW, ROW - 6, i + 1 + ". " + Rasy.t(names + (i + 1)).getString(), v == i + 1, true, true, mx, my);
        if (tab == QUEST) Txt.para(g, Rasy.t("overlay.drag").getString(), LX, TOP + 3 * ROW + 14, LW, 30, DIM, false, 1);
        if (tab < CAST) screen(g, mx, my);

        Txt.body(g, Rasy.t(tab == LINE ? "overlay.line.size" : "overlay.size").getString(), sx, sy, TEXT, 1);
        int size = SIZE.get(tab).get(), real = !show ? 0 : tab == SKILLS ? Overlay.size() : tab == QUEST ? QuestOverlay.size() : tab == CAST ? CastOverlay.size() : size;
        if (real > 0 && real < size) {
            String note = Rasy.t("overlay.fits", real).getString();
            Txt.body(g, note, sx + sw - Txt.width(note, Txt.BODY, 24), sy, DIM, 1);
        }
        int half = (sw - 8) / 2;
        button(g, sx, sy + 32, 60, 44, "–", false, size > OverlayConfig.MIN, true, mx, my);
        button(g, sx + 68, sy + 32, sw - 136, 44, size + "%", false, true, true, mx, my);
        button(g, sx + sw - 60, sy + 32, 60, 44, "+", false, size < OverlayConfig.MAX, true, mx, my);
        if (tab == SKILLS) {
            boolean own = OverlayConfig.SPELLS.get();
            button(g, sx, OY, sw, 44, Rasy.t(own ? "overlay.spells.on" : "overlay.spells.off").getString(), own, true, true, mx, my);
        }
        if (tab == SKILLS) {
            boolean wheel = OverlayConfig.WHEEL.get();
            g.fill(LX, KY - 40, pw() - LX, KY - 37, GOLD);
            Txt.body(g, Rasy.t("wheel.title").getString(), LX, KY - 26, GOLD, 1);
            for (int i = 0; i < 2; i++) button(g, LX + i * (halfW() + 8), KY + 6, halfW(), 44, Rasy.t(i == 0 ? "wheel.off" : "wheel.on").getString(), wheel == (i == 1), true, true, mx, my);
            Txt.body(g, (wheel ? Rasy.t("wheel.keys", Overlay.ironKey("spell_wheel"), Overlay.ironKey("spellbook_cast")) : Rasy.t("wheel.old")).getString(), LX, KY + 60, DIM, 1);
        }
        button(g, sx, by, half, BH, Rasy.t(show ? "overlay.on" : "overlay.off").getString(), show, true, true, mx, my);
        button(g, sx + half + 8, by, half, BH, Rasy.t("overlay.done").getString(), false, true, true, mx, my);
    }

    private static int halfW() { return (pw() - LX * 2 - 8) / 2; }
    private static int tabW() { return (pw() - LX * 2 - 8 * (TABS - 1)) / TABS; }
    private static int tabX(int i) { return LX + i * (tabW() + 8); }

    /** Маленький екран із місцями. */
    private static void screen(GuiGraphics g, double mx, double my) {
        Place now = place();
        g.fill(RX, TOP, RX + RW, TOP + MH, 0xFF000000);
        g.fill(RX + 3, TOP + 3, RX + RW - 3, TOP + MH - 3, Art.tone(COLOR, -.72));
        g.fill(RX + 103, TOP + MH - 24, RX + 265, TOP + MH - 6, 0xFF000000);
        for (int i = 0; i < 9; i++) g.fill(RX + 105 + i * 18, TOP + MH - 22, RX + 119 + i * 18, TOP + MH - 8, 0xFF5C5460);
        Pin hover = null;
        for (Pin p : PINS) {
            if (!fits(p.place)) continue;
            boolean in = in(mx, my, RX + p.x, TOP + p.y, PIN_W, PIN_H);
            if (in) hover = p;
            button(g, RX + p.x, TOP + p.y, PIN_W, PIN_H, "", now == p.place, true, false, mx, my);
        }
        String where = Rasy.t("overlay.place." + (hover == null ? now : hover.place).name().toLowerCase(java.util.Locale.ROOT)).getString();
        Txt.body(g, where, RX, TOP + MH + 14, GOLD, 1);
    }

    private static void button(GuiGraphics g, int x, int y, int w, int h, String s, boolean on, boolean live, boolean text, double mx, double my) {
        boolean hot = live && in(mx, my, x, y, w, h);
        int bg = on ? Art.tone(COLOR, hot ? .02 : -.18) : hot ? 0xFF4A4550 : 0xFF38343C, hi = on ? Art.tone(COLOR, .45) : 0xFF56505C;
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, hi);
        g.fill(x + 6, y + 6, x + w - 3, y + h - 3, bg);
        if (text) Txt.shaded(g, s, x + (w - Txt.width(s, Txt.BODY, 24)) / 2, y + (h - 25) / 2f, live ? 0xFFFFFFFF : 0xFF77707C, 1);
    }

    // ── миша ───────────────────────────────────────────────────────────────

    private void click() { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1, .3f)); }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int b) {
        if (b != 0) return true;
        double x = (mouseX - px) / scale, y = (mouseY - py) / scale;
        if (!in(x, y, 0, 0, pw(), ph())) { grab(mouseX, mouseY); return true; }
        for (int i = 0; i < TABS; i++) if (i != tab && in(x, y, tabX(i), TAB, tabW(), 44)) { tab = i; click(); return true; }
        int size = SIZE.get(tab).get(), sx = sizeX(), sw = sizeW(), sy = sizeY(), by = doneY(), half = (sw - 8) / 2;
        for (int i = 0; i < COUNT[tab]; i++) if (in(x, y, LX, TOP + i * ROW, tab >= CAST ? sw : LW, ROW - 6)) {
            Place p = place();
            VARIANT.get(tab).set(i + 1);
            if (tab == SKILLS) { OverlayConfig.PLACE.set(p); OverlayConfig.PLACE.set(OverlayConfig.place(i + 1)); }
            SHOW.get(tab).set(true);
            click();
        }
        if (tab < CAST) for (Pin p : PINS) if (fits(p.place) && in(x, y, RX + p.x, TOP + p.y, PIN_W, PIN_H)) { move(p.place); click(); }
        if (in(x, y, sx, sy + 32, 60, 44)) resize(size - OverlayConfig.STEP);
        if (in(x, y, sx + 68, sy + 32, sw - 136, 44)) resize(100);
        if (in(x, y, sx + sw - 60, sy + 32, 60, 44)) resize(size + OverlayConfig.STEP);
        if (tab == SKILLS && in(x, y, sx, OY, sw, 44)) { OverlayConfig.SPELLS.set(!OverlayConfig.SPELLS.get()); click(); }
        if (tab == SKILLS) for (int i = 0; i < 2; i++) if (in(x, y, LX + i * (halfW() + 8), KY + 6, halfW(), 44)) { OverlayConfig.WHEEL.set(i == 1); click(); }
        if (in(x, y, sx, by, half, BH)) { SHOW.get(tab).set(!show()); click(); }
        if (in(x, y, sx + half + 8, by, half, BH)) { click(); onClose(); }
        return true;
    }

    /** Береться за оверлей поза віконцем; якщо він з іншої вкладки, вона відкривається. Час дії закляття завжди біля прицілу. */
    private void grab(double mx, double my) {
        for (int i : new int[]{tab, SKILLS, QUEST}) {
            Overlay.Spot s = spot(i);
            boolean seen = i == tab ? show() : i == SKILLS ? Overlay.shown() : QuestOverlay.shown();
            if (i >= CAST || s == null || !seen || !s.over(mx, my)) continue;
            tab = i;
            drag = true;
            grabX = (i == SKILLS ? s.x() + 200 * s.z() : (s.x0() + s.x1()) / 2) - mx;
            grabY = (i == SKILLS ? s.y() + 112 * s.z() : (s.y0() + s.y1()) / 2) - my;
            return;
        }
    }

    private static void move(Place p) { (tab == SKILLS ? OverlayConfig.PLACE : OverlayConfig.QUEST_PLACE).set(p); }

    private void resize(int to) {
        SIZE.get(tab).set(Math.max(OverlayConfig.MIN, Math.min(OverlayConfig.MAX, to)));
        click();
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (!drag) return false;
        int v = OverlayConfig.VARIANT.get();
        if (tab == QUEST || Hud.free(v)) {
            move(Place.XY);
            (tab == QUEST ? OverlayConfig.QUEST_X : OverlayConfig.X).set(Math.max(0, Math.min(1, (mx + grabX) / width)));
            (tab == QUEST ? OverlayConfig.QUEST_Y : OverlayConfig.Y).set(Math.max(0, Math.min(1, (my + grabY) / height)));
        } else move(nearest(v, mx, my, width, height));
        return true;
    }

    /** Край, кут чи місце біля хотбара, найближче до миші. */
    static Place nearest(int v, double x, double y, double w, double h) {
        if (v == 4 && Math.hypot(x - w / 2, y - h / 2) < Math.min(w, h) / 5) return Place.C;
        double side = Math.min(x, w - x), rim = Math.min(y, h - y);
        boolean left = x < w / 2, top = y < h / 2;
        if (side < w / 5 && rim < h * .275) return top ? left ? Place.TL : Place.TR : left ? Place.BL : Place.BR;
        if (side <= rim * 1.6) return left ? Place.L : Place.R;
        return top ? Place.T : left ? Place.H : Place.B;
    }

    @Override public boolean mouseReleased(double mx, double my, int b) { drag = false; return true; }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (minecraft.level != null && key != GLFW.GLFW_KEY_ESCAPE && Overlay.isMenuKey(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }

    /** Чи відкрито вкладку лінії: тоді її видно й без квесту. */
    static boolean showsLine() { return tab == LINE && net.minecraft.client.Minecraft.getInstance().screen instanceof OverlayScreen; }

    @Override public void removed() { OverlayConfig.SPEC.save(); }

    @Override public boolean isPauseScreen() { return false; }
}
