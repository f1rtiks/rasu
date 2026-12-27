package ua.rasy.client;

import com.cyberday1.neoorigins.client.ClientOriginState;
import com.cyberday1.neoorigins.network.payload.*;
import com.cyberday1.neoorigins.screen.PickerScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;
import ua.rasy.*;
import ua.rasy.client.gfx.*;
import ua.rasy.client.gfx.Races.Race;

/** Вибір раси під час першого входу у світ або Серцем перевтілення. Коліщатко крутить барабан; обрати можна готові раси з Kins. */
public class RaceScreen extends CanvasScreen implements PickerScreen {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath("neoorigins", "origin");
    private static final int BX = 1132, BY = 834, BW = 432, BH = 48;
    private final Drum drum = new Drum();
    private int shown;
    private double fade = 1, wheel;
    private boolean sent;

    /** Відкрито Серцем: раса вже є, вибір можна закрити, а підтвердження витрачає Серце. */
    private final boolean change;

    public RaceScreen() { this(false); }
    private RaceScreen(boolean change) { super(Rasy.t("race.title")); this.change = change; }

    public static void openChange() { net.minecraft.client.Minecraft.getInstance().setScreen(new RaceScreen(true)); }

    private boolean mine() { return change && drum.selected() == InventoryButton.race(); }

    /** Раси, у які вже можна грати. */
    static ResourceLocation origin(int race) { return RaceChange.origin(race); }

    private void go(int i) {
        int was = drum.selected();
        drum.go(i);
        if (was != drum.selected()) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, .12f));
    }

    @Override
    void paint(GuiGraphics g, double mx, double my) {
        if (shown != drum.selected()) { fade -= dt / .16; if (fade <= 0) { fade = 0; shown = drum.selected(); } }
        else fade = Math.min(1, fade + dt / .18);
        drum.draw(sheet.px, time, dt);
        sheet.upload();
        bars(g, Art.tone(Races.ALL[drum.selected()].color, -.9));
    }

    @Override
    void overlay(GuiGraphics g, double mx, double my) {
        Race r = Races.ALL[shown];
        float a = (float) fade;
        int c = r.color, light = Art.tone(c, .62), soft = Art.tone(c, .72), panel = Art.tone(c, -.86), edge = Art.tone(c, -.25);
        Txt.shaded(g, r.tag, 32, 32, soft, a);
        int size = r.name.length() > 10 ? 28 : r.name.length() > 8 ? 40 : 48;
        Txt.draw(g, r.name, 32, 68, size, light, Txt.HEAD, 5, Art.tone(c, -.6), a);
        float y = Txt.para(g, r.about, 32, 80 + size, 440, 27, 0xFFF2F2F2, true, a) + 22;
        int lines = Txt.wrap(r.story, 400).size();
        panel(g, 32, (int) y, 440, 76 + lines * 27, panel, edge, a);
        Txt.draw(g, "Історія", 52, y + 18, 32, light, Txt.BODY, 0, 0, a);
        Txt.para(g, r.story, 52, y + 60, 400, 27, 0xFFF2F2F2, false, a);
        int end = list(g, "Плюси", "+", r.plus, 36, 0xFF0F2114, 0xFF3F8F4F, 0xFF8DFA8D, 0xFFB5CDB8, a);
        list(g, "Мінуси", "−", r.minus, end + 20, 0xFF2A0F12, 0xFFB13C44, 0xFFFF9494, 0xFFDAB4B7, a);
        tiers(g, r, light, panel, edge, a);
        Txt.shaded(g, "Крути коліщатко, щоб змінити расу", 32, 848, 0xFFE0E0E6, 1);
        String n = drum.selected() + 1 + " / " + Races.ALL.length;
        Txt.shaded(g, n, 800 - Txt.width(n, Txt.BODY, 24) / 2, 848, 0xFFE0E0E6, 1);
        boolean on = origin(drum.selected()) != null && !sent && !mine();
        bigButton(g, BX, BY, BW, BH, mine() ? "Це твоя раса" : on || sent ? change ? "Перевтілитися" : "Обрати расу" : "Скоро", Races.ALL[drum.selected()].color, on, on && in(mx, my, BX, BY, BW, BH), 1);
    }

    private int list(GuiGraphics g, String title, String sign, String[][] rows, int y, int bg, int edge, int ink, int dim, float a) {
        int h = 76;
        for (String[] r : rows) h += Txt.wrap(r[0], 320 - Txt.width(r[1], Txt.BODY, 24)).size() * 27 + 8;
        panel(g, 1128, y, 440, h, bg, edge, a);
        Txt.draw(g, title, 1148, y + 18, 32, ink, Txt.BODY, 0, 0, a);
        float ty = y + 62;
        for (String[] r : rows) {
            float w = Txt.width(r[1], Txt.BODY, 24);
            Txt.body(g, sign, 1148, ty, ink, a);
            Txt.body(g, r[1], 1548 - w, ty, dim, a);
            ty = Txt.para(g, r[0], 1174, ty, 320 - w + 44, 27, 0xFFF2F2F2, false, a) + 8;
        }
        return y + h;
    }

    private void tiers(GuiGraphics g, Race r, int light, int panel, int edge, float a) {
        double sum = 0;
        for (String t : r.tiers) sum += Math.max(150, 70 + t.length() * 2);
        double x = 32;
        for (int i = 0; i < 5; i++) {
            double w = Math.max(150, 70 + r.tiers[i].length() * 2) / sum * (1536 - 56);
            panel(g, (int) x, 648, (int) w, 166, panel, edge, a);
            Txt.body(g, "Ступінь " + EvoScreen.ROMAN[i], (float) x + 13, 659, light, a);
            float y = 687;
            for (String s : r.tiers[i].split(";")) {
                int q = s.indexOf(':');
                String name = q < 0 ? s : s.substring(0, q + 1);
                int left = name.length();
                for (String l : Txt.wrap(s, (float) w - 26)) {       // назва жовта, пояснення світле
                    int cut = Math.min(left, l.length());
                    Txt.body(g, l.substring(0, cut), (float) x + 13, y, 0xFFFFE08A, a);
                    if (cut < l.length()) Txt.body(g, l.substring(cut), (float) x + 13 + Txt.width(l.substring(0, cut), Txt.BODY, 24), y, 0xFFECECF0, a);
                    left = Math.max(0, left - l.length() - 1);
                    y += 23;
                }
                y += 4;
            }
            x += w + 14;
        }
    }

    private void choose() {
        ResourceLocation o = origin(drum.selected());
        if (o == null || sent || mine()) return;
        sent = true;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1));
        if (change) PacketDistributor.sendToServer(new RasyNet.Heart(drum.selected()));
        else PacketDistributor.sendToServer(new ChooseOriginPayload(LAYER, o));
        minecraft.setScreen(null);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        wheel += sy;
        while (Math.abs(wheel) >= 1) { go(drum.selected() - (int) Math.signum(wheel)); wheel -= Math.signum(wheel); }
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        double x = cx(mx), y = cy(my);
        if (in(x, y, BX, BY, BW, BH)) { choose(); return true; }
        for (int i = 0; i < Races.ALL.length; i++)
            if (Math.hypot(x / 4 - Drum.x(i, Drum.RING), y / 4 - Drum.y(i, Drum.RING)) < 9.5) { go(i); return true; }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        switch (key) {
            case 262, 264 -> go(drum.selected() + 1);
            case 263, 265 -> go(drum.selected() - 1);
            case 257, 335 -> choose();
            default -> { return super.keyPressed(key, scan, mods); }
        }
        return true;
    }

    /** Першого разу раса обов'язкова; сферою або командою вибір можна закрити. */
    @Override public boolean shouldCloseOnEsc() { return change || ClientOriginState.isHadAllOrigins(); }

    @Override
    public void onClose() {
        if (!sent && !change) PacketDistributor.sendToServer(new CancelOrbPayload());
        super.onClose();
    }
}
