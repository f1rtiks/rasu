package ua.rasy.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ua.rasy.client.gfx.*;

/** Екран із власною сіткою 1600×900 (один піксель малюнка = 4 одиниці), вписаний у вікно за будь-якого масштабу інтерфейсу. */
abstract class CanvasScreen extends Screen {
    static final int W = 1600, H = 900;
    protected Sheet sheet;
    private float scale, ox, oy;
    private long last;
    /** Секунди для анімацій і крок кадру. */
    protected double time, dt;

    CanvasScreen(Component title) { super(title); }

    @Override
    protected void init() {
        if (sheet == null) sheet = new Sheet(400, 225);
        scale = Math.min(width / (float) W, height / (float) H);
        ox = (width - W * scale) / 2;
        oy = (height - H * scale) / 2;
    }

    @Override public void removed() { if (sheet != null) { sheet.close(); sheet = null; } }

    double cx(double mx) { return (mx - ox) / scale; }
    double cy(double my) { return (my - oy) / scale; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        long now = System.nanoTime();
        dt = last == 0 ? .016 : Math.min(.05, (now - last) / 1e9);
        last = now;
        time += dt;
        if (sheet == null) return;
        paint(g, cx(mx), cy(my));
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(scale, scale, 1);
        sheet.draw(g, 0, 0, W, H);
        overlay(g, cx(mx), cy(my));
        g.pose().popPose();
    }

    /** Малює на полотні й завантажує його. */
    abstract void paint(GuiGraphics g, double mx, double my);

    /** Текст і панелі поверх полотна. */
    abstract void overlay(GuiGraphics g, double mx, double my);

    void bars(GuiGraphics g, int color) { g.fill(0, 0, width, height, color); }

    /** Обрізає все поза прямокутником полотна, доки не покличуть g.disableScissor(). */
    void clip(GuiGraphics g, int x, int y, int w, int h) {
        g.enableScissor((int) (ox + x * scale), (int) (oy + y * scale), (int) Math.ceil(ox + (x + w) * scale), (int) Math.ceil(oy + (y + h) * scale));
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h, int bg, int edge, float a) {
        int k = Txt.fade(0xFF000000, a);
        g.fill(x, y - 4, x + w, y, k); g.fill(x, y + h, x + w, y + h + 4, k);
        g.fill(x - 4, y, x, y + h, k); g.fill(x + w, y, x + w + 4, y + h, k);
        int e = Txt.fade(edge, a);
        g.fill(x, y, x + w, y + 4, e); g.fill(x, y + h - 4, x + w, y + h, e);
        g.fill(x, y + 4, x + 4, y + h - 4, e); g.fill(x + w - 4, y + 4, x + w, y + h - 4, e);
        g.fill(x + 4, y + 4, x + w - 4, y + h - 4, Txt.fade(bg, a));
    }

    static void bigButton(GuiGraphics g, int x, int y, int w, int h, String label, int color, boolean on, boolean hover, float a) {
        int bg = on ? Art.tone(color, hover ? .02 : -.18) : 0xFF38343C, hi = on ? Art.tone(color, hover ? .6 : .38) : 0xFF56505C, lo = on ? Art.tone(color, -.55) : 0xFF26232A;
        panel(g, x, y, w, h, bg, hi, a);
        g.fill(x + 4, y + h - 12, x + w - 4, y + h - 4, Txt.fade(lo, a));
        float tw = Txt.width(label, Txt.HEAD, 20);
        Txt.draw(g, label, x + (w - tw) / 2, y + 11, 20, on ? 0xFFFFFFFF : 0xFFC9C2CE, Txt.HEAD, 3, 0xFF000000, a);
    }

    static boolean in(double x, double y, int x0, int y0, int w, int h) { return x >= x0 && y >= y0 && x < x0 + w && y < y0 + h; }

    @Override public boolean isPauseScreen() { return false; }
}
