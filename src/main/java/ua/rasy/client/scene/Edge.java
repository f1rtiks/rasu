package ua.rasy.client.scene;

import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import ua.rasy.Rasy;

/** Край екрана, спалахи, тряска камери й тиша. Усе це бачить лише сам гравець. */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
final class Edge {
    private static final int ROWS = 12;
    private static int color, flashColor;
    private static float edge, was, want, flash, shake;
    /** Поштовхи з боків: ліворуч, праворуч, угорі, внизу. */
    private static final float[] SIDE = new float[4];
    private static float veil, veilWas, veilWant;
    private static int veilColor;
    private static int hush;
    private static boolean hushed;

    /** Просить край цього кольору на цей такт. */
    static void glow(int c, double a) { if (a > want) { want = (float) Math.min(1, a); color = c; } }
    static void flash(int c, double a) { if (LookConfig.FLASH.get()) { flashColor = c; flash = Math.max(flash, (float) a); } }
    static void shake(double a) { if (LookConfig.SHAKE.get()) shake = Math.max(shake, (float) a); }
    static void side(int i) { SIDE[i] = 1; }
    /** Пелена на весь екран цього кольору, на цей такт. */
    static void veil(int c, double a) { if (a > veilWant) { veilWant = (float) Math.min(1, a); veilColor = c; } }
    /** Світ стихає на стільки тактів. */
    static void hush(int ticks) { hush = Math.max(hush, ticks); }

    /** Шкала над хотбаром: завод, шум, тривога. Просять щотакту, інакше тане. */
    private static float gauge, gaugeShown;
    private static int gaugeColor, gaugeAsked;
    static void gauge(double v, int c) { gauge += (float) (Mth.clamp(v, 0, 1) - gauge) * (gaugeShown < .05f ? 1 : .2f); gaugeColor = c; gaugeAsked = 3; }
    private static void gauge(GuiGraphics g, int w, int h) {
        if (gaugeShown < .04f) return;
        int n = 20, x = w / 2 - n * 2, y = h - 84, a = (int) (gaugeShown * 255) << 24;
        g.fill(x - 2, y - 2, x + n * 4 + 1, y + 6, (int) (gaugeShown * 170) << 24 | 0x140e0a);
        g.fill(x - 2, y - 2, x + n * 4 + 1, y - 1, a | gaugeColor & 0x7f7f7f);
        g.fill(x - 2, y + 5, x + n * 4 + 1, y + 6, a | gaugeColor & 0x7f7f7f);
        for (int i = 0; i < n; i++) if (gauge * n > i) { g.fill(x + i * 4, y, x + i * 4 + 3, y + 4, a | gaugeColor); g.fill(x + i * 4, y, x + i * 4 + 3, y + 1, (int) (gaugeShown * 90) << 24 | 0xffffff); }
    }

    static void tick() {
        gaugeShown += ((gaugeAsked-- > 0 ? 1 : 0) - gaugeShown) * .25f;
        was = edge;
        edge += (want - edge) * .25f;
        want = 0;
        veilWas = veil;
        veil += (veilWant - veil) * .2f;
        veilWant = 0;
        flash *= .72f;
        shake *= .88f;
        for (int i = 0; i < 4; i++) SIDE[i] *= .86f;
        if (hush > 0) hush--;
        if (hush > 0 != hushed) {
            hushed = hush > 0;
            Minecraft mc = Minecraft.getInstance();
            mc.getSoundManager().updateSourceVolume(SoundSource.MASTER, mc.options.getSoundSourceVolume(SoundSource.MASTER) * (hushed ? .15f : 1));
        }
    }

    static void reset() { gaugeShown = 0; gaugeAsked = 0; veil = veilWas = veilWant = edge = was = want = flash = shake = 0; hush = 0; }

    @SubscribeEvent
    static void draw(RenderGuiEvent.Pre e) {
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false), a = Mth.lerp(pt, was, edge);
        if (LookConfig.EDGE.get()) {
            int cell = Math.max(2, h / 90);
            if (a > .02) for (int i = 0; i < ROWS; i++) {
                float k = 1 - i / (float) ROWS;
                int c = (int) (a * k * k * 190) << 24 | color, d = i * cell;
                if (d * 2 + cell * 2 > h) break;
                g.fill(d, d, w - d, d + cell, c); g.fill(d, h - d - cell, w - d, h - d, c);
                g.fill(d, d + cell, d + cell, h - d - cell, c); g.fill(w - d - cell, d + cell, w - d, h - d - cell, c);
            }
            for (int s = 0; s < 4; s++) if (SIDE[s] > .03) for (int i = 0; i < 9; i++) {
                int c = (int) (SIDE[s] * (1 - i / 9f) * 170) << 24 | 0xd1122b, d = i * cell, x = w / 5 + i * cell * 2, y = h / 5 + i * cell * 2;
                if (s < 2) { if (y * 2 < h) g.fill(s == 0 ? d : w - d - cell, y, s == 0 ? d + cell : w - d, h - y, c); }
                else if (x * 2 < w) g.fill(x, s == 2 ? d : h - d - cell, w - x, s == 2 ? d + cell : h - d, c);
            }
        }
        gauge(g, w, h);
        float v = Mth.lerp(pt, veilWas, veil);
        if (v > .02 && LookConfig.EDGE.get()) g.fill(0, 0, w, h, (int) (v * 255) << 24 | veilColor);
        if (flash > .03) g.fill(0, 0, w, h, (int) (Math.min(1, flash) * 150) << 24 | flashColor);
    }

    @SubscribeEvent
    static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (shake < .02) return;
        double t = Props.time(e.getPartialTick()) * 40;
        e.setYaw(e.getYaw() + (float) (Math.sin(t) * shake * 1.6));
        e.setPitch(e.getPitch() + (float) (Math.sin(t * 1.37 + 1) * shake * 1.2));
        e.setRoll(e.getRoll() + (float) (Math.sin(t * .83 + 2) * shake * 1.4));
    }

    private Edge() {}
}
