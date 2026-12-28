package ua.rasy.client;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.*;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import ua.rasy.*;
import ua.rasy.client.gfx.*;

/** Показує все, що мод каже словами: рядок над хотбаром, картки розмов і питання. Чату й голого тексту на екрані немає. */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class Speech {
    private static final double OPEN = .22, SHUT = .28;

    private static final class Face { Sheet sheet = new Sheet(Words.W, Words.H); Words words = new Words(sheet.px, s -> Txt.width(s, Txt.BODY, 6)); }
    private static Face low, high;

    private static String line = "";
    private static int color, kind;
    private static double value, shown, born = -99, until = -99, pop;

    private static final ArrayDeque<RasyNet.Talk> QUEUE = new ArrayDeque<>();
    private static List<Words.Voice> card;
    private static double begun, life;
    private static RasyNet.Talk question;

    private static double clock;
    private static long last;

    // ── що прийшло ─────────────────────────────────────────────────────────

    public static void line(RasyNet.Line l) {
        String s = l.text().getString().strip();
        if (s.isEmpty() && l.kind() == Say.PLAIN) return;
        if (clock > until + SHUT) { born = clock; shown = l.value(); }
        else if (!s.equals(line)) pop = 1;
        if (l.kind() != kind || l.kind() == Say.BEAT && l.value() < value) shown = l.value();
        line = s; color = ink(l.text()); kind = l.kind(); value = l.value();
        until = clock + (l.kind() == Say.PLAIN ? 2.4 + Math.min(2, s.length() * .02) : .7);
    }

    public static void talk(RasyNet.Talk t) {
        if (!t.options().isEmpty()) {
            if (Minecraft.getInstance().screen instanceof Ask a && a.same(t)) return;
            question = t;
        } else if (QUEUE.size() < 5) QUEUE.add(t);
    }

    /** Колір, яким сервер позначив рядок, приглушений під рамку. */
    private static int ink(Component c) {
        TextColor k = c.getStyle().getColor();
        if (k == null) for (Component q : c.getSiblings()) if ((k = q.getStyle().getColor()) != null) break;
        String n = k == null ? "" : k.serialize();
        return switch (n) { case "red", "dark_red" -> 0xFFFF9494; case "gold", "yellow" -> 0xFFFFE08A; case "green" -> 0xFFB6F59A; case "aqua", "blue" -> 0xFFBFE9FF; case "gray", "dark_gray" -> 0xFFD8D0DC; case "light_purple" -> 0xFFF0C4FF; default -> 0xFFFFFFFF; };
    }

    private static List<Words.Voice> voices(RasyNet.Talk t) { return t.all().stream().map(v -> new Words.Voice(v.who().getString(), v.text().getString())).toList(); }

    // ── малюнок ────────────────────────────────────────────────────────────

    @SubscribeEvent
    static void layer(RegisterGuiLayersEvent e) { e.registerBelow(Rasy.id("toasts"), Rasy.id("speech"), (g, delta) -> render(g)); }

    private static Races.Race race() { return Races.ALL[Math.max(0, InventoryButton.race())]; }

    private static double advance() {
        long n = System.nanoTime();
        double dt = Math.min(.05, (n - last) / 1e9);
        last = n; clock += dt;
        return dt;
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof Ask) return;
        double dt = advance();
        if (question != null && mc.screen == null && mc.player != null) { RasyNet.Talk q = question; question = null; mc.setScreen(new Ask(q)); return; }
        if (mc.options.hideGui) return;
        int y = g.guiHeight() - 52 - Math.max(0, Math.max(mc.gui.leftHeight, mc.gui.rightHeight) - 49) - (Toasts.busy() ? 34 : 0);
        if (clock < until + SHUT && !line.isEmpty()) {
            if (low == null) low = new Face();
            pop = Math.max(0, pop - dt * 7);
            shown += (value - shown) * Math.min(1, dt * (kind == Say.BEAT ? 30 : 14));
            low.words.line(race(), line, color, kind, shown, Math.min(Art.c1((clock - born) / OPEN), Art.c1((until + SHUT - clock) / SHUT)), pop, clock);
            put(g, low, y + 6);
            y -= 26;
        }
        if (card == null && !QUEUE.isEmpty()) {
            card = voices(QUEUE.poll());
            begun = clock;
            life = 2.6 + card.stream().mapToInt(v -> v.text().length()).sum() * .062;
            click(1.5f);
        }
        if (card == null) return;
        double s = clock - begun;
        if (s > life + SHUT) { card = null; return; }
        if (high == null) high = new Face();
        int was = (int) ((s - dt - .2) * 42), now = (int) ((s - .2) * 42), all = card.stream().mapToInt(v -> v.text().length()).sum();
        if (now / 4 != was / 4 && now > 0 && now < all) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CHISELED_BOOKSHELF_PICKUP, 1.5f + (now * 7 % 5) * .08f, .16f));
        high.words.card(race(), card, List.of(), -1, now, Math.min(Art.c1(s / OPEN), Art.c1((life + SHUT - s) / SHUT)), "", clock);
        put(g, high, y - 6);
    }

    /** Полотно посередині, низом на y. */
    private static void put(GuiGraphics g, Face f, int y) {
        f.sheet.upload();
        g.pose().pushPose();
        g.pose().translate(g.guiWidth() / 2 - Words.W / 2, y - Words.H, 90);
        f.sheet.draw(g, 0, 0, Words.W, Words.H);
        Overlay.labels(g, f.words.labels);
        g.pose().popPose();
    }

    private static void click(float pitch) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, .15f)); }

    // ── питання ────────────────────────────────────────────────────────────

    /** Картка з відповідями: мишею або клавішами 1–9. Гра не стає на паузу. */
    public static final class Ask extends Screen {
        private final RasyNet.Talk talk;
        private final List<Words.Voice> said;
        private final List<String> options;
        private final double from;
        private int hover = -1;

        Ask(RasyNet.Talk t) { super(t.all().getFirst().text()); talk = t; said = voices(t); options = t.options().stream().map(Component::getString).toList(); from = clock; if (high == null) high = new Face(); }

        boolean same(RasyNet.Talk t) { return voices(t).equals(said); }

        private int left() { return width / 2 - Words.W / 2; }
        private int top() { return height / 2 + 74 - Words.H; }

        private int at(double x, double y) {
            for (int i = 0; i < high.words.buttons.size(); i++) { int[] b = high.words.buttons.get(i); double u = x - left() - b[0], v = y - top() - b[1]; if (u >= 0 && v >= 0 && u < b[2] && v < b[3]) return i; }
            return -1;
        }

        @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fillGradient(0, 0, width, height, 0x20000000, 0x70000000); }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt);
            advance();
            int now = at(mx, my);
            if (now != hover && now >= 0) click(1.8f);
            hover = now;
            double s = clock - from;
            high.words.card(race(), said, options, hover, (s - .2) * 60, Art.c1(s / OPEN), Rasy.t("ask.keys", options.size()).getString(), clock);
            put(g, high, top() + Words.H);
        }

        private boolean pick(int i) {
            if (i < 0 || i >= options.size() || clock - from < .3) return false;
            click(1);
            onClose();
            PacketDistributor.sendToServer(new RasyNet.Action(RasyNet.ANSWER, talk.ids().get(i)));
            return true;
        }

        @Override public boolean mouseClicked(double x, double y, int b) { return b == 0 && pick(at(x, y)) || super.mouseClicked(x, y, b); }
        @Override public boolean keyPressed(int key, int scan, int mods) { return key >= 49 && key <= 57 && pick(key - 49) || super.keyPressed(key, scan, mods); }
        @Override public boolean isPauseScreen() { return false; }
    }

    @EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
    static final class Game { @SubscribeEvent static void quit(ClientPlayerNetworkEvent.LoggingOut e) { QUEUE.clear(); card = null; question = null; until = -99; } }

    private Speech() {}
}
